create table if_staff(id uuid primary key references auth.users on delete cascade, name text not null, role text not null default 'pending' check(role in('pending','volunteer','admin')));
create table if_zones(name text primary key);
insert into if_zones values('رجال'),('نساء'),('محلي'),('حي شاكر'),('SDF'),('المدينة'),('الزهراء');
create table if_ben(code text primary key check(code ~ '^RK-[0-9]{3}-[0-9A-F]{6}$'), name text not null, phone text, zone text not null references if_zones, meals int not null check(meals between 1 and 100));
create table if_dist(id bigint generated always as identity primary key, code text not null references if_ben on delete cascade, day date not null, qty int not null check(qty>0), by_id uuid default auth.uid(), at timestamptz default now());

create function if_new_user() returns trigger language plpgsql security definer set search_path=public as $$
begin insert into if_staff(id,name) values(new.id,coalesce(new.raw_user_meta_data->>'name',new.email)); return new; end $$;
create trigger if_on_signup after insert on auth.users for each row execute function if_new_user();
create function if_role() returns text language sql stable security definer set search_path=public as $$ select role from if_staff where id=auth.uid() $$;

create function if_give(p_code text, p_qty int) returns void language plpgsql security definer set search_path=public as $$
declare m int; s int; d date := (now() at time zone 'Africa/Tunis')::date;
begin
 if coalesce(if_role(),'') not in('admin','volunteer') then raise exception 'ما عندكش صلاحية'; end if;
 select meals into m from if_ben where code=p_code for update;
 if m is null then raise exception 'الكود موش مسجّل'; end if;
 select coalesce(sum(qty),0) into s from if_dist where code=p_code and day=d;
 if p_qty is null or p_qty<1 or s+p_qty>m then raise exception 'الكمية أكثر من الباقي'; end if;
 insert into if_dist(code,day,qty) values(p_code,d,p_qty);
end $$;

alter table if_staff enable row level security; alter table if_zones enable row level security;
alter table if_ben enable row level security; alter table if_dist enable row level security;
create policy r on if_staff for select using(id=auth.uid() or if_role()='admin');
create policy a on if_staff for update using(if_role()='admin') with check(if_role()='admin');
create policy r on if_zones for select using(if_role() in('admin','volunteer'));
create policy a on if_zones for all using(if_role()='admin') with check(if_role()='admin');
create policy r on if_ben for select using(if_role() in('admin','volunteer'));
create policy i on if_ben for insert with check(if_role() in('admin','volunteer'));
create policy a on if_ben for all using(if_role()='admin') with check(if_role()='admin');
create policy r on if_dist for select using(if_role() in('admin','volunteer'));
create policy a on if_dist for delete using(if_role()='admin');

-- أوّل أدمين: سجّل في التطبيق ومبعد
-- update if_staff set role='admin' where id=(select id from auth.users where email='EMAIL@TE3EK');
