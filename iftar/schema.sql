-- ROUED AL KHAIR | IFTAR SAEM 15 — fresh database setup
create extension if not exists pgcrypto;

create table if not exists public.iftar_people (
 id uuid primary key default gen_random_uuid(),
 qr_payload text not null unique,
 full_name text not null,
 phone text,
 zone text,
 meals_allocated integer not null check(meals_allocated > 0),
 meals_delivered integer not null default 0 check(meals_delivered >= 0),
 last_delivery_at timestamptz,
 created_by uuid references auth.users(id),
 created_at timestamptz not null default now(),
 constraint iftar_delivery_limit check(meals_delivered <= meals_allocated)
);

alter table public.iftar_people enable row level security;
drop policy if exists "iftar_people_admin_select" on public.iftar_people;
drop policy if exists "iftar_people_admin_insert" on public.iftar_people;
drop policy if exists "iftar_people_admin_update" on public.iftar_people;
drop policy if exists "iftar_people_admin_delete" on public.iftar_people;

create policy "iftar_people_admin_select" on public.iftar_people for select to authenticated using(public.is_admin());
create policy "iftar_people_admin_insert" on public.iftar_people for insert to authenticated with check(public.is_admin() and created_by=auth.uid());
create policy "iftar_people_admin_update" on public.iftar_people for update to authenticated using(public.is_admin()) with check(public.is_admin());
create policy "iftar_people_admin_delete" on public.iftar_people for delete to authenticated using(public.is_admin());

create index if not exists iftar_people_created_at_idx on public.iftar_people(created_at desc);
create index if not exists iftar_people_zone_idx on public.iftar_people(zone);
