\set ON_ERROR_STOP on
create role anon nologin;
create role authenticated nologin;
create table public.brunio_rp1_actors(id uuid primary key);
create function public.brunio_rp1_actor() returns uuid language sql stable as $$
  select nullif(current_setting('brunio_fixture.actor', true), '')::uuid
$$;
create table public.rp1_miflix_watch_parties(
  room_code text primary key, host_user_id uuid not null references public.brunio_rp1_actors(id),
  expires_at timestamptz not null
);
create table public.rp1_miflix_party_members(
  room_code text references public.rp1_miflix_watch_parties(room_code) on delete cascade,
  user_id uuid references public.brunio_rp1_actors(id), primary key(room_code,user_id)
);
create table public.rp1_miflix_party_access(room_code text, user_id uuid, status text);
create table public.rp1_miflix_party_invites(room_code text, recipient_id uuid);
create table public.rp1_miflix_party_events(room_code text, user_id uuid, kind text, body text);
create table public.rp1_miflix_party_pause_requests(room_code text primary key, user_id uuid);
create function public.rp1_miflix_in_room(code text) returns boolean language sql stable as $$
  select exists(select 1 from public.rp1_miflix_watch_parties r
    where r.room_code=code and r.expires_at>now() and (r.host_user_id=public.brunio_rp1_actor()
      or exists(select 1 from public.rp1_miflix_party_members m
        where m.room_code=code and m.user_id=public.brunio_rp1_actor())))
$$;
alter table public.rp1_miflix_party_events enable row level security;
create policy fixture_events_send on public.rp1_miflix_party_events for insert to authenticated
  with check (user_id=public.brunio_rp1_actor() and public.rp1_miflix_in_room(room_code));
grant select on public.rp1_miflix_watch_parties,public.rp1_miflix_party_members to authenticated;
grant insert on public.rp1_miflix_party_events to authenticated;

\ir ../supabase/optional-sql/brunio_windows_party_member_controls.sql

insert into public.brunio_rp1_actors values
  ('10000000-0000-0000-0000-000000000001'),
  ('10000000-0000-0000-0000-000000000002'),
  ('10000000-0000-0000-0000-000000000003');
insert into public.rp1_miflix_watch_parties values
  ('123456','10000000-0000-0000-0000-000000000001',now()+interval '1 hour');
insert into public.rp1_miflix_party_members values
  ('123456','10000000-0000-0000-0000-000000000002'),
  ('123456','10000000-0000-0000-0000-000000000003');
insert into public.rp1_miflix_party_access values
  ('123456','10000000-0000-0000-0000-000000000002','approved');
insert into public.rp1_miflix_party_invites values
  ('123456','10000000-0000-0000-0000-000000000002');
insert into public.rp1_miflix_party_pause_requests values
  ('123456','10000000-0000-0000-0000-000000000002');

set role authenticated;
select set_config('brunio_fixture.actor','10000000-0000-0000-0000-000000000002',false);
do $$
begin
  if (select count(*) from public.brunio_rp1_room_member_controls('123456')) <> 1
    then raise exception 'Guest should see only own settings'; end if;
  begin
    perform public.brunio_rp1_moderate_member('123456','10000000-0000-0000-0000-000000000003','remove');
    raise exception 'Guest moderation unexpectedly succeeded';
  exception when insufficient_privilege then null;
  end;
end;
$$;
insert into public.rp1_miflix_party_events values
  ('123456','10000000-0000-0000-0000-000000000002','chat','before mute');

select set_config('brunio_fixture.actor','10000000-0000-0000-0000-000000000001',false);
select public.brunio_rp1_moderate_member('123456','10000000-0000-0000-0000-000000000002','chat',true);
select public.brunio_rp1_moderate_member('123456','10000000-0000-0000-0000-000000000002','playback',false);
select set_config('brunio_fixture.actor','10000000-0000-0000-0000-000000000002',false);
do $$
begin
  begin
    insert into public.rp1_miflix_party_events values
      ('123456','10000000-0000-0000-0000-000000000002','chat','after mute');
    raise exception 'Muted chat unexpectedly succeeded';
  exception when insufficient_privilege then
    if sqlerrm <> 'The host muted this participant' then raise; end if;
  end;
end;
$$;

reset role;
do $$
begin
  if exists(select 1 from public.rp1_miflix_party_pause_requests) then
    raise exception 'Revoking playback did not clear the queued request';
  end if;
  begin
    insert into public.rp1_miflix_party_pause_requests values
      ('123456','10000000-0000-0000-0000-000000000002');
    raise exception 'Disabled playback unexpectedly succeeded';
  exception when insufficient_privilege then
    if sqlerrm <> 'The host disabled playback control for this participant' then raise; end if;
  end;
end;
$$;
set role authenticated;
select set_config('brunio_fixture.actor','10000000-0000-0000-0000-000000000001',false);
select public.brunio_rp1_moderate_member('123456','10000000-0000-0000-0000-000000000002','playback',true);
select public.brunio_rp1_moderate_member('123456','10000000-0000-0000-0000-000000000002','chat',false);
select set_config('brunio_fixture.actor','10000000-0000-0000-0000-000000000002',false);
insert into public.rp1_miflix_party_events values
  ('123456','10000000-0000-0000-0000-000000000002','chat','after unmute');
reset role;
insert into public.rp1_miflix_party_pause_requests values
  ('123456','10000000-0000-0000-0000-000000000002');

set role authenticated;
select set_config('brunio_fixture.actor','10000000-0000-0000-0000-000000000001',false);
select public.brunio_rp1_moderate_member('123456','10000000-0000-0000-0000-000000000002','remove');
select set_config('brunio_fixture.actor','10000000-0000-0000-0000-000000000002',false);
do $$
begin
  begin
    perform public.rp1_miflix_join_room('123456');
    raise exception 'Removed member unexpectedly rejoined';
  exception when raise_exception then
    if sqlerrm <> 'Request access and wait for host approval' then raise; end if;
  end;
end;
$$;
select set_config('brunio_fixture.actor','10000000-0000-0000-0000-000000000003',false);
insert into public.rp1_miflix_party_events values
  ('123456','10000000-0000-0000-0000-000000000003','chat','other member unaffected');

reset role;
do $$
begin
  if (select count(*) from public.rp1_miflix_party_members) <> 1
      or exists(select 1 from public.rp1_miflix_party_access)
      or exists(select 1 from public.rp1_miflix_party_invites)
      or exists(select 1 from public.rp1_miflix_party_pause_requests) then
    raise exception 'Removal did not isolate and clear the target guest';
  end if;
end;
$$;
