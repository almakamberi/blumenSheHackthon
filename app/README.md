# b.lumen Android app

Native Android (Kotlin, Jetpack Compose). Package `com.blumen.app`, minSdk 26.

## Open and run
1. Open the `app/` folder in Android Studio. Let it sync (it creates the Gradle wrapper).
2. Set up Supabase (see `../supabase/README.md`) and put your project URL and anon key in `gradle.properties`.
3. Run on two phones. On both, allow location and notifications.

## Push (Firebase)
Create a Firebase project, add an Android app with id `com.blumen.app`, and put `google-services.json` in `app/app/`.
Give the service account key to the Supabase function as the `FIREBASE_SERVICE_ACCOUNT` secret (see `../supabase/README.md`).
Without these the app builds and runs, but helpers will not get the push.

## Demo flow on two phones
1. Phone B: sign in, turn on "Help women nearby".
2. Phone A: sign in, tap Send alert, wait 7 seconds (or Send now).
3. Phone B gets a neutral notification, opens the "A woman near you needs help" screen, taps I'll help, then I'm coming.
4. Phone A's Sent screen shows "1 on the way". Tap I'm safe, end alert.

## Known limits
- Distance and direction use the phone's position and a compass word (north, northeast...). There is no live arrow yet.
- Walk me home, Fake call and Circles are placeholders.
- The Bluetooth/Nearby relay is not built yet; alerts go through the server and Firebase.
- Not yet compiled: this code was written without Android build tools, so expect a few compile errors on first sync.
