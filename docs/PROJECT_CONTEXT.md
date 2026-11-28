# b.lumen: project context

## What we are building
b.lumen ("be enlightened") is a women's safety and mentorship app for Prishtina, Kosovo. It is a hackathon entry for SheSafe Online (late Nov 2026). Team: Alma Kamberi (product) and Elsa Halili (developer).
Core idea: a woman in danger sends a discreet alert. Nearby opted-in helper phones receive it and can respond. The app also offers mentor sessions, "Walk me home", fake call and circles.

## Stack
- Backend: Supabase (Postgres, Auth, edge function `send-alert`), see supabase/
- Admin dashboard: static web page in admin/ (Supabase JS)
- Push: Firebase Cloud Messaging, sent from the edge function
- Mobile: native Android (Kotlin), iPhone is not in v1
- Nearby alerts: Android Nearby Connections / Bluetooth LE (Bridgefy mesh SDK as an option)

## Hard technical limits (do not design around things that cannot be done)
- Third-party apps cannot read the power button.
- Voice code words in the background are not feasible.
- iOS background BLE advertising is best-effort only.
- Trigger = lock-screen shortcut or in-app button.
- Helpers are opt-in. Location is shared only during an active alert.
- Alert message fields: alert id (dedupe), rotating sender pseudonym, lat/lng, hops-left TTL, signature.
- Android permissions needed: BLUETOOTH_SCAN/ADVERTISE/CONNECT (nearby devices on Android 13), precise location, notifications, foreground service.
- No legal sections in docs or screens.

## Screens (design is in the "b.lumen App Screens" canvas)
1. Home: one red "Send alert" button, next mentor session, tiles (Walk me home, Fake call, Circles), bottom nav.
2. Countdown: large 7-second timer, 4-box PIN, "Send now", "Cancel with PIN".
3. Sent: "Your alert is out", phones reached, responders list, "Call 112", "I'm safe, end alert".
4. Helper: "A woman nearby needs help", distance and direction, "I'm coming", "I can't right now".
5. Light wave: full-screen alert for a helper, "I'll help", "Stop the alarm".

## Look and feel
Clean, trustworthy, discreet and ordinary (the app should not look like a panic app on a shared screen). Palette chosen: violet and gold. The logo (flower plus light) still needs a redraw. Keep all colours as design tokens in one place.
Tokens: ink #2E1A47, primary #6B4BA8, soft #B9A3E3, gold #F2B84B, background #F6F1FB, alert red #C8352D (alert flow only). Font: Public Sans.

## Decisions
- Demo scope: alert by push (Firebase) between two real phones. Bluetooth/Nearby relay comes after, only if time allows.
- Backend moved from Laravel to Supabase (the earlier Laravel code is in git history).

## UX and UI rules to follow when writing code
Sources: Nielsen Norman Group heuristics, WCAG 2.2, Smashing Magazine "Designing for stress and emergency", Cornell trauma-informed computing.

Under stress, users get tunnel vision, read less and have poorer fine motor control. So:
- One primary action per screen, biggest and most visible.
- Highest-priority action first in the order of buttons.
- Few words, plain language. English only for now; keep all strings in resource files so Albanian can be added later. "Send alert", "I'm safe", "Call 112".
- Fewest possible taps to send an alert.
- Always show system status (e.g. "14 phones reached, 2 on the way").
- Always give a way out: countdown plus Cancel with PIN prevents accidental alerts.
- Familiar patterns only, no hidden gestures.

Accessibility (WCAG 2.2 AA):
- Text contrast at least 4.5:1; large text and UI components at least 3:1.
- Touch targets at least 44x44 px (WCAG minimum is 24x24); alert buttons much larger.
- Never use colour alone for meaning: add text or an icon.
- Do not lock screen orientation; every control needs a label for screen readers.
- Visible focus state.

Trauma-informed:
- Discreet app icon and neutral notification text that reveals nothing.
- State clearly who can see location and when.
- The user chooses her helpers and can leave anytime.
- Never shame or blame in copy; no alarming red outside the alert flow.

## Working style
- Build in small steps and run tests after each. Keep the demo path (Home, Countdown, Sent, Helper) working on two real Android phones above all.
- Use "Alma Kamberi" as the only author name in git commits.
- When unsure whether something is technically possible on Android, say so instead of faking it.
