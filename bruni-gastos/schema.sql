-- Bruni Gastos, initial schema for a dedicated Supabase project.
begin;
create table public.bruni_categories (
 owner_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
 id uuid not null default gen_random_uuid(),
 type text not null check (type in ('in','out')),
 name text not null check (length(btrim(name)) between 1 and 32 and name !~ '[[:cntrl:]]'),
 icon text not null check (icon ~ '^[A-Za-z0-9]{1,32}$'),
 color text not null check (color ~ '^#[A-Fa-f0-9]{6}$'),
 rev uuid not null default gen_random_uuid(),
 created_at timestamptz not null default now(),
 primary key (owner_id,id),
 unique(owner_id,id,type)
);
create unique index bruni_names on public.bruni_categories (owner_id,type,lower(btrim(name)));
create table public.bruni_entries (
 owner_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
 id uuid not null default gen_random_uuid(),
 type text not null check (type in ('in','out')),
 date date not null check (date between '1900-01-01' and '2199-12-31'),
 cur text not null check (cur in ('DOP','USD')),
 value bigint not null check (value between 1 and 999999999999),
 note text not null check (length(btrim(note)) between 1 and 80 and note !~ '[[:cntrl:]]'),
 method text not null check (method in ('Sin especificar','Tarjeta de débito','Efectivo','Transferencia','Tarjeta de crédito','Otro')),
 base_cat text,
 custom_cat uuid,
 rev uuid not null default gen_random_uuid(),
 created_at timestamptz not null default now(),
 primary key (owner_id,id),
 foreign key (owner_id,custom_cat,type) references public.bruni_categories(owner_id,id,type),
 check (num_nonnulls(base_cat,custom_cat)=1),
 check (base_cat is null or
   (type='in' and base_cat in ('pay','side','bonus','ret','misc')) or
   (type='out' and base_cat in ('food','ride','home','bill','fun','health','sub','buy','study','family','pet','travel','other')))
);
create index bruni_entries_custom on public.bruni_entries(owner_id,custom_cat,type);
create index bruni_entries_date on public.bruni_entries(owner_id,cur,date desc);
alter table public.bruni_categories enable row level security;
alter table public.bruni_entries enable row level security;
revoke all on public.bruni_entries, public.bruni_categories from public, anon, authenticated;
grant select,insert,update,delete on public.bruni_entries, public.bruni_categories to authenticated;
create policy bruni_own_categories on public.bruni_categories for all to authenticated
 using ((select auth.uid())=owner_id) with check ((select auth.uid())=owner_id);
create policy bruni_own_entries on public.bruni_entries for all to authenticated
 using ((select auth.uid())=owner_id) with check ((select auth.uid())=owner_id);

-- A single consistent snapshot. It runs with the caller's grants and row policies.
create function public.bruni_read() returns jsonb language sql stable security invoker set search_path='' as $$
 select jsonb_build_object('version',1,
  'categories',coalesce((select jsonb_agg(to_jsonb(c)-'owner_id'-'created_at' order by c.created_at,c.id)
    from public.bruni_categories c where c.owner_id=(select auth.uid())),'[]'::jsonb),
  'entries',coalesce((select jsonb_agg((to_jsonb(t)-'owner_id'-'created_at'-'base_cat'-'custom_cat')
    ||jsonb_build_object('cat',coalesce(t.base_cat,t.custom_cat::text)) order by t.created_at,t.id)
    from public.bruni_entries t where t.owner_id=(select auth.uid())),'[]'::jsonb));
$$;
revoke all on function public.bruni_read() from public,anon;
grant execute on function public.bruni_read() to authenticated;
commit;
begin;
create table public.bruni_bills (
 owner_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
 id uuid not null default gen_random_uuid(),
 note text not null check (length(btrim(note)) between 1 and 80 and note !~ '[[:cntrl:]]'),
 cur text not null check (cur in ('DOP','USD')),
 value bigint not null check (value between 1 and 999999999999),
 type text not null default 'out' check (type='out'),
 base_cat text check (base_cat in ('food','ride','home','bill','fun','health','sub','buy','study','family','pet','travel','other')),
 custom_cat uuid,
 method text not null check (method in ('Sin especificar','Tarjeta de débito','Efectivo','Transferencia','Tarjeta de crédito','Otro')),
 starts date not null check (starts between '1900-01-01' and '2199-12-31'),
 ends date check (ends between starts and '2199-12-31'),
 rev uuid not null default gen_random_uuid(),
 created_at timestamptz not null default now(),
 primary key(owner_id,id),
 unique (owner_id,id,cur),
 foreign key(owner_id,custom_cat,type) references public.bruni_categories(owner_id,id,type),
 check (num_nonnulls(base_cat,custom_cat)=1)
);
create index bruni_bill_category on public.bruni_bills(owner_id,custom_cat,type);
alter table public.bruni_bills enable row level security;
revoke all on public.bruni_bills from public,anon,authenticated;
grant select,insert,update,delete on public.bruni_bills to authenticated;
create policy bruni_own_bills on public.bruni_bills for all to authenticated
 using ((select auth.uid())=owner_id) with check ((select auth.uid())=owner_id);
alter table public.bruni_entries
 add column bill_id uuid,
 add constraint bruni_payments_out check(bill_id is null or type='out'),
 add constraint bruni_payments_owner foreign key (owner_id,bill_id,cur)
 references public.bruni_bills(owner_id,id,cur);
create index bruni_entry_bill on public.bruni_entries(owner_id,bill_id,cur);
create unique index bruni_one_payment on public.bruni_entries
 (owner_id,bill_id,(date-(extract(day from date)::integer-1))) where bill_id is not null;

create or replace function public.bruni_read() returns jsonb language sql stable security invoker set search_path='' as $$
 select jsonb_build_object('version',1,
  'categories',coalesce((select jsonb_agg(to_jsonb(c)-'owner_id'-'created_at' order by c.created_at,c.id)
    from public.bruni_categories c where c.owner_id=(select auth.uid())),'[]'::jsonb),
  'bills',coalesce((select jsonb_agg((to_jsonb(b)-'owner_id'-'created_at'-'base_cat'-'custom_cat')
    ||jsonb_build_object('cat',coalesce(b.base_cat,b.custom_cat::text)) order by b.created_at,b.id)
    from public.bruni_bills b where b.owner_id=(select auth.uid())),'[]'::jsonb),
  'entries',coalesce((select jsonb_agg((to_jsonb(t)-'owner_id'-'created_at'-'base_cat'-'custom_cat')
    ||jsonb_build_object('cat',coalesce(t.base_cat,t.custom_cat::text)) order by t.created_at,t.id)
    from public.bruni_entries t where t.owner_id=(select auth.uid())),'[]'::jsonb));
$$;
revoke all on function public.bruni_read() from public,anon;
grant execute on function public.bruni_read() to authenticated;
commit;
