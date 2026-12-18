-- Windows Watch Party moderation. Stage in a disposable copy of the RP1 schema first.
-- Keep the server authoritative for hosts using any client.
begin;
create schema if not exists brunio_party_private;
revoke all on schema brunio_party_private from public, anon, authenticated;

create table if not exists brunio_party_private.member_controls (
  room_code text not null references public.rp1_miflix_watch_parties(room_code) on delete cascade,
  user_id uuid not null references public.brunio_rp1_actors(id) on delete cascade,
  allow_playback boolean not null default true,
  mute_chat boolean not null default false,
  primary key (room_code, user_id)
);
alter table brunio_party_private.member_controls enable row level security;
revoke all on brunio_party_private.member_controls from public, anon, authenticated;

create or replace function public.brunio_rp1_room_member_controls(p_room text)
returns table(user_id uuid, allow_playback boolean, mute_chat boolean)
language sql stable security definer set search_path = '' as $$
  select m.user_id, coalesce(c.allow_playback, true), coalesce(c.mute_chat, false)
  from public.rp1_miflix_watch_parties r
  join public.rp1_miflix_party_members m on m.room_code = r.room_code
  left join brunio_party_private.member_controls c
    on c.room_code = m.room_code and c.user_id = m.user_id
  where r.room_code = p_room and r.expires_at > pg_catalog.now()
    and (r.host_user_id = public.brunio_rp1_actor() or
         (m.user_id = public.brunio_rp1_actor() and public.rp1_miflix_in_room(p_room)));
$$;

create or replace function public.brunio_rp1_moderate_member(
  p_room text, p_guest uuid, p_action text, p_enabled boolean default null
) returns void
language plpgsql security definer set search_path = '' as $$
declare v_host uuid;
begin
  select r.host_user_id into v_host from public.rp1_miflix_watch_parties r
    where r.room_code = p_room and r.expires_at > pg_catalog.now()
      and r.host_user_id = public.brunio_rp1_actor() for update;
  if not found or v_host is null then raise exception 'Only the active host can manage participants' using errcode = '42501'; end if;
  if p_guest is null or p_guest = v_host then raise exception 'Choose a guest'; end if;
  perform 1 from public.rp1_miflix_party_members m where m.room_code = p_room and m.user_id = p_guest for update;
  if not found then raise exception 'Guest is no longer in the room'; end if;
  case p_action
    when 'playback' then
      if p_enabled is null then raise exception 'Missing playback setting'; end if;
      insert into brunio_party_private.member_controls as c(room_code, user_id, allow_playback)
        values(p_room, p_guest, p_enabled)
        on conflict(room_code, user_id) do update set allow_playback = excluded.allow_playback;
      if not p_enabled then
        delete from public.rp1_miflix_party_pause_requests where room_code = p_room and user_id = p_guest;
      end if;
    when 'chat' then
      if p_enabled is null then raise exception 'Missing mute setting'; end if;
      insert into brunio_party_private.member_controls as c(room_code, user_id, mute_chat)
        values(p_room, p_guest, p_enabled)
        on conflict(room_code, user_id) do update set mute_chat = excluded.mute_chat;
    when 'remove' then
      delete from public.rp1_miflix_party_pause_requests where room_code = p_room and user_id = p_guest;
      delete from public.rp1_miflix_party_invites where room_code = p_room and recipient_id = p_guest;
      delete from public.rp1_miflix_party_access where room_code = p_room and user_id = p_guest;
      delete from brunio_party_private.member_controls where room_code = p_room and user_id = p_guest;
      delete from public.rp1_miflix_party_members where room_code = p_room and user_id = p_guest;
    else raise exception 'Unsupported moderation action';
  end case;
end;
$$;

-- Use the same room row lock as request_access, request_playback and moderation.
-- Recheck the live membership only after the lock; a removed guest must be approved again.
create or replace function public.rp1_miflix_join_room(code text)
returns void
language plpgsql security definer set search_path = '' as $$
declare v_actor uuid := public.brunio_rp1_actor();
begin
  if v_actor is null then raise exception 'Sign in first'; end if;
  perform 1 from public.rp1_miflix_watch_parties r
    where r.room_code = code and r.expires_at > pg_catalog.now() for update;
  if not found then raise exception 'Room closed or expired'; end if;
  if not public.rp1_miflix_in_room(code) then raise exception 'Request access and wait for host approval'; end if;
  insert into public.rp1_miflix_party_members(room_code, user_id)
    values(code, v_actor) on conflict do nothing;
end;
$$;

create or replace function brunio_party_private.enforce_member_controls()
returns trigger
language plpgsql security definer set search_path = '' as $$
declare v_host uuid;
declare v_rule brunio_party_private.member_controls;
begin
  select r.host_user_id into v_host from public.rp1_miflix_watch_parties r
    where r.room_code = new.room_code and r.expires_at > pg_catalog.now() for share;
  if not found then raise exception 'Room closed or expired'; end if;
  if new.user_id = v_host then return new; end if;
  if not exists (select 1 from public.rp1_miflix_party_members m
    where m.room_code = new.room_code and m.user_id = new.user_id) then
    raise exception 'Join the room first' using errcode = '42501';
  end if;
  select * into v_rule from brunio_party_private.member_controls c
    where c.room_code = new.room_code and c.user_id = new.user_id;
  if tg_table_name = 'rp1_miflix_party_pause_requests' then
    if v_rule.allow_playback = false then
      raise exception 'The host disabled playback control for this participant' using errcode = '42501';
    end if;
  elsif v_rule.mute_chat = true then
    raise exception 'The host muted this participant' using errcode = '42501';
  end if;
  return new;
end;
$$;

revoke all on function brunio_party_private.enforce_member_controls() from public, anon, authenticated;
revoke all on function public.brunio_rp1_room_member_controls(text) from public, anon, authenticated;
revoke all on function public.brunio_rp1_moderate_member(text,uuid,text,boolean) from public, anon, authenticated;
grant execute on function public.brunio_rp1_room_member_controls(text) to authenticated;
grant execute on function public.brunio_rp1_moderate_member(text,uuid,text,boolean) to authenticated;

drop trigger if exists brunio_rp1_per_guest_chat_guard on public.rp1_miflix_party_events;
create trigger brunio_rp1_per_guest_chat_guard
  before insert or update on public.rp1_miflix_party_events
  for each row when (new.kind in ('chat','phrase','emoji'))
  execute function brunio_party_private.enforce_member_controls();

drop trigger if exists brunio_rp1_per_guest_playback_guard on public.rp1_miflix_party_pause_requests;
create trigger brunio_rp1_per_guest_playback_guard
  before insert or update on public.rp1_miflix_party_pause_requests
  for each row execute function brunio_party_private.enforce_member_controls();
commit;
