-- Lets a helper's browser check for an active alert sent to her (the web version has no push).
create function public.my_pending_alert()
returns table (alert_id uuid, pseudonym text, lat double precision, lng double precision)
language sql stable security definer set search_path = public as $$
  select a.id, a.pseudonym, a.lat, a.lng
    from public.alerts a
    join public.alert_recipients r on r.alert_id = a.id
   where r.user_id = auth.uid() and a.status = 'active'
     and not exists (select 1 from public.alert_responses x where x.alert_id = a.id and x.user_id = auth.uid())
   order by a.created_at desc
   limit 1
$$;
revoke execute on function public.my_pending_alert() from public, anon;
grant execute on function public.my_pending_alert() to authenticated;
