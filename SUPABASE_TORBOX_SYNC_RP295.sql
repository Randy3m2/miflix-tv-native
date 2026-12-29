-- Run as project administrator. User API roles cannot query this table.
begin;
create table if not exists public.brunio_torbox_accounts_rp295 (
  user_id uuid primary key references auth.users(id) on delete cascade,
  encrypted_token text,
  nonce text,
  enabled boolean not null default false,
  updated_at timestamptz not null default now(),
  constraint brunio_torbox_consistent_rp295 check (
    (encrypted_token is null and nonce is null and enabled = false)
    or (encrypted_token is not null and nonce is not null)
  )
);
alter table public.brunio_torbox_accounts_rp295 enable row level security;
revoke all on public.brunio_torbox_accounts_rp295 from public, anon, authenticated;
grant select, insert, update, delete on public.brunio_torbox_accounts_rp295 to service_role;
-- No user-facing RLS policies: the authenticated Edge Function owns the only access path.
commit;
