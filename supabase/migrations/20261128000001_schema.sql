-- b.lumen database. Run once in the Supabase SQL editor (or with `supabase db push`).

create extension if not exists pgcrypto with schema extensions;

-- People -------------------------------------------------------------
create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  name text not null default '',
  is_admin boolean not null default false,
  helper_opt_in boolean not null default false,
  last_lat double precision,
  last_lng double precision,
  last_seen_at timestamptz,
  fcm_token text,
  created_at timestamptz not null default now()
);

-- PIN hashes live apart, with no policy at all: only the functions below can touch them.
create table public.user_secrets (
  user_id uuid primary key references auth.users(id) on delete cascade,
  pin_hash text not null
);

-- Alerts -------------------------------------------------------------
create table public.alerts (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  pseudonym text not null,
  lat double precision not null,
  lng double precision not null,
  status text not null default 'active' check (status in ('active', 'ended')),
  notified_count integer not null default 0,
  created_at timestamptz not null default now(),
  ended_at timestamptz
);

create table public.alert_recipients (
  alert_id uuid not null references public.alerts(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  primary key (alert_id, user_id)
);

create table public.alert_responses (
  alert_id uuid not null references public.alerts(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  status text not null check (status in ('coming', 'cannot')),
  created_at timestamptz not null default now(),
  primary key (alert_id, user_id)
);

create index alerts_created_idx on public.alerts (created_at desc);

-- New user -> profile row ---------------------------------------------
create function public.handle_new_user() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  insert into public.profiles (id, name)
  values (new.id, coalesce(new.raw_user_meta_data->>'name', ''));
  return new;
end $$;

create trigger on_auth_user_created after insert on auth.users
for each row execute function public.handle_new_user();

-- Admin check ----------------------------------------------------------
create function public.is_admin() returns boolean
language sql stable security definer set search_path = public as $$
  select coalesce((select is_admin from public.profiles where id = auth.uid()), false)
$$;

-- Row level security ---------------------------------------------------
alter table public.profiles enable row level security;
alter table public.user_secrets enable row level security;
alter table public.alerts enable row level security;
alter table public.alert_recipients enable row level security;
alter table public.alert_responses enable row level security;

revoke all on public.user_secrets from anon, authenticated;

-- Nobody can write these tables directly from the app: all writes go through the functions below.
create policy profiles_read on public.profiles for select
  using (id = auth.uid() or public.is_admin());

create policy alerts_read on public.alerts for select
  using (user_id = auth.uid() or public.is_admin());

create policy responses_read on public.alert_responses for select
  using (
    public.is_admin()
    or exists (select 1 from public.alerts a where a.id = alert_id and a.user_id = auth.uid())
  );

create policy recipients_read on public.alert_recipients for select
  using (public.is_admin());

revoke insert, update, delete on public.profiles, public.alerts, public.alert_recipients, public.alert_responses
  from anon, authenticated;

-- PIN ---------------------------------------------------------------------
create function public.set_pin(p_pin text) returns void
language plpgsql security definer set search_path = public, extensions as $$
begin
  if auth.uid() is null then raise exception 'not signed in'; end if;
  if p_pin !~ '^[0-9]{4}$' then raise exception 'PIN must be 4 digits'; end if;
  insert into public.user_secrets (user_id, pin_hash) values (auth.uid(), crypt(p_pin, gen_salt('bf')))
  on conflict (user_id) do update set pin_hash = excluded.pin_hash;
end $$;

create function public.verify_pin(p_pin text) returns boolean
language sql security definer set search_path = public, extensions as $$
  select coalesce((select pin_hash = crypt(p_pin, pin_hash) from public.user_secrets where user_id = auth.uid()), false)
$$;

-- Helpers -------------------------------------------------------------------
create function public.set_helper(p_on boolean) returns void
language sql security definer set search_path = public as $$
  update public.profiles set helper_opt_in = p_on where id = auth.uid();
$$;

create function public.ping_location(p_lat double precision, p_lng double precision, p_token text default null) returns void
language sql security definer set search_path = public as $$
  update public.profiles
     set last_lat = p_lat, last_lng = p_lng, last_seen_at = now(), fcm_token = coalesce(p_token, fcm_token)
   where id = auth.uid() and helper_opt_in;
$$;

-- Used only by the send-alert edge function (service role).
create function public.nearby_helpers(p_lat double precision, p_lng double precision, p_radius double precision, p_except uuid)
returns table (user_id uuid, fcm_token text)
language sql security definer set search_path = public as $$
  select p.id, p.fcm_token
    from public.profiles p
   where p.helper_opt_in
     and p.id <> p_except
     and p.last_lat is not null
     and p.fcm_token is not null
     and p.last_seen_at >= now() - interval '15 minutes'
     and 2 * 6371000 * asin(sqrt(least(1,
           power(sin(radians(p.last_lat - p_lat) / 2), 2)
         + cos(radians(p_lat)) * cos(radians(p.last_lat)) * power(sin(radians(p.last_lng - p_lng) / 2), 2)
         ))) <= p_radius
$$;
revoke execute on function public.nearby_helpers(double precision, double precision, double precision, uuid)
  from public, anon, authenticated;
grant execute on function public.nearby_helpers(double precision, double precision, double precision, uuid) to service_role;

-- What a helper may see: only for alerts sent to her, and only while active.
create function public.get_helper_alert(p_alert uuid)
returns table (pseudonym text, lat double precision, lng double precision, status text)
language sql stable security definer set search_path = public as $$
  select a.pseudonym, a.lat, a.lng, a.status
    from public.alerts a
    join public.alert_recipients r on r.alert_id = a.id
   where a.id = p_alert and r.user_id = auth.uid() and a.status = 'active'
$$;

create function public.respond_to_alert(p_alert uuid, p_status text) returns void
language plpgsql security definer set search_path = public as $$
begin
  if p_status not in ('coming', 'cannot') then raise exception 'bad status'; end if;
  if not exists (
    select 1 from public.alerts a join public.alert_recipients r on r.alert_id = a.id
     where a.id = p_alert and r.user_id = auth.uid() and a.status = 'active'
  ) then raise exception 'alert not available'; end if;
  insert into public.alert_responses (alert_id, user_id, status) values (p_alert, auth.uid(), p_status)
  on conflict (alert_id, user_id) do update set status = excluded.status, created_at = now();
end $$;

-- Sender --------------------------------------------------------------------
create function public.alert_status(p_alert uuid)
returns table (notified_count integer, on_the_way bigint, status text)
language sql stable security definer set search_path = public as $$
  select a.notified_count,
         (select count(*) from public.alert_responses r where r.alert_id = a.id and r.status = 'coming'),
         a.status
    from public.alerts a
   where a.id = p_alert and a.user_id = auth.uid()
$$;

create function public.end_alert(p_alert uuid) returns void
language sql security definer set search_path = public as $$
  update public.alerts set status = 'ended', ended_at = now()
   where id = p_alert and user_id = auth.uid() and status = 'active';
$$;
