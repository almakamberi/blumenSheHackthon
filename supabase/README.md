# b.lumen backend (Supabase)

Supabase gives us the database, login, and the API. Nothing to host yourself.

## Set up
The project `blumen` (ref `cncjftnwyepfjjfhiytj`, Frankfurt) is already created, with the schema applied, the function `send-alert` deployed, and the URL and anon key filled in. Steps 1 to 3 are done; do step 2 below and step 4.

1. (Done) Create a project at supabase.com.
2. Authentication > Providers > Email: turn **off** "Confirm email" (so sign-up gives a session straight away during the demo).
3. (Done) Schema applied from `migrations/20261128000001_schema.sql`. A follow-up migration `20261128000002_restrict_function_access.sql` limits the functions to signed-in users.
4. Make yourself admin (after you have registered once in the app or created a user in Authentication > Users):
   ```sql
   update public.profiles set is_admin = true
   where id = (select id from auth.users where email = 'you@example.com');
   ```
5. Project Settings > API: copy the Project URL and the anon (publishable) key into
   - `app/gradle.properties` (`supabaseUrl`, `supabaseAnonKey`)
   - `admin/config.js`

## Push to the second phone (Firebase)
1. Firebase console: create a project, add an Android app with id `com.blumen.app`, download `google-services.json` into `app/app/`.
2. Firebase > Project settings > Service accounts > Generate new private key.
3. Deploy the function and give it the key:
   ```
   supabase login
   supabase link --project-ref <your-project-ref>
   supabase secrets set FIREBASE_SERVICE_ACCOUNT="$(cat service-account.json)"
   supabase functions deploy send-alert
   ```
Without the Firebase secret, alerts are still stored and counted, but no push is sent.

## How an alert flows
1. Phone A calls the `send-alert` function with her position.
2. The function stores the alert, picks opted-in helpers within 500 m who were seen in the last 15 minutes, records them as recipients, and pushes to them.
3. Phone B opens the notification and calls `get_helper_alert`. It returns data only for helpers the alert was sent to, and only while it is active.
4. Phone B calls `respond_to_alert`. Phone A polls `alert_status` and shows "on the way".
5. Phone A calls `end_alert`.

## Privacy rules built into the database
- Apps cannot write to tables directly; they can only call the functions above.
- PIN hashes are in a table nobody can read from the app.
- Helpers never see who the sender is, only a pseudonym and a position, and only while the alert is active.
- Only users with `is_admin` can read all alerts and profiles (the admin page).

## Known limits
- The PIN check has no attempt limit yet.
- There is no rate limit on sending alerts yet.
