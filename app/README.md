# b.lumen Android app

Native Android (Kotlin, Jetpack Compose). Package `com.blumen.app`, minSdk 26.

## Open and run
1. Open the `app/` folder in Android Studio. Let it sync (it creates the Gradle wrapper).
2. Start the backend (see `../backend`). In `gradle.properties` set `blumenApiUrl`:
   - emulator: `http://10.0.2.2:8000/api/`
   - real phone on the same Wi-Fi: `http://<your computer's IP>:8000/api/`
3. Run on two phones. On both, allow location and notifications.

## Push (Firebase)
Create a Firebase project, add an Android app with id `com.blumen.app`, and put `google-services.json` in `app/app/`.
Put the service account JSON on the backend and set `FIREBASE_CREDENTIALS` in the backend `.env`.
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
