-- Migration: 12-hour delivery lock and delivery audit log
-- Run once in Supabase SQL Editor. Existing app tables: profiles and iftar_people.
create table if not exists public.iftar_delivery_log (
 id bigint generated always as identity primary key,
 person_id uuid not null references public.iftar_people(id) on delete cascade,
 quantity integer not null check (quantity > 0),
 delivered_at timestamptz not null default now(),
 delivered_by uuid references auth.users(id)
);
alter table public.iftar_delivery_log enable row level security;
drop policy if exists "iftar delivery log admin read" on public.iftar_delivery_log;
create policy "iftar delivery log admin read" on public.iftar_delivery_log
 for select to authenticated using (
  exists(select 1 from public.profiles p where p.id=auth.uid() and p.role='admin')
 );
drop policy if exists "iftar delivery log admin insert" on public.iftar_delivery_log;
create policy "iftar delivery log admin insert" on public.iftar_delivery_log
 for insert to authenticated with check (
  delivered_by=auth.uid() and exists(select 1 from public.profiles p where p.id=auth.uid() and p.role='admin')
 );
