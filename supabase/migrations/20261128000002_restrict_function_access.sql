-- Only signed-in users may call the app's database functions.
revoke execute on function public.set_pin(text) from public, anon;
revoke execute on function public.verify_pin(text) from public, anon;
revoke execute on function public.set_helper(boolean) from public, anon;
revoke execute on function public.ping_location(double precision, double precision, text) from public, anon;
revoke execute on function public.get_helper_alert(uuid) from public, anon;
revoke execute on function public.respond_to_alert(uuid, text) from public, anon;
revoke execute on function public.alert_status(uuid) from public, anon;
revoke execute on function public.end_alert(uuid) from public, anon;
revoke execute on function public.handle_new_user() from public, anon, authenticated;

grant execute on function public.set_pin(text) to authenticated;
grant execute on function public.verify_pin(text) to authenticated;
grant execute on function public.set_helper(boolean) to authenticated;
grant execute on function public.ping_location(double precision, double precision, text) to authenticated;
grant execute on function public.get_helper_alert(uuid) to authenticated;
grant execute on function public.respond_to_alert(uuid, text) to authenticated;
grant execute on function public.alert_status(uuid) to authenticated;
grant execute on function public.end_alert(uuid) to authenticated;
