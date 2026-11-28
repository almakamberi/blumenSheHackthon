# b.lumen

A women's safety and mentorship app for Prishtina, Kosovo. "b.lumen" means "be enlightened".
Built for the SheSafe Online hackathon (Nov 2026) by Alma Kamberi and Elsa Halili.

## What it does
A woman in danger sends a discreet alert. Nearby opted-in helpers get it and can respond.
The app also has mentor sessions, Walk me home, a fake call and circles.

## Structure
- `supabase/` database schema, security rules and the `send-alert` function
- `admin/` admin web page (open `admin/index.html`, fill in `admin/config.js`)
- `app/` Android app (Kotlin, Jetpack Compose)
- `docs/PROJECT_CONTEXT.md` project context and decisions

## Run it
1. Backend: follow `supabase/README.md`.
2. App: open `app/` in Android Studio, see `app/README.md`.
3. Admin: sign in at `admin/index.html` with an admin account.

## Status
Supabase backend, admin page and Android screens written, not yet built or tested on devices. Palette: violet and gold. Logo still to redraw.

## Web version

`web/index.html` is a browser version of the five screens (sign in, home, countdown, sent, helper) that uses the same Supabase project. Open it from any static host or with `python3 -m http.server` in the `web` folder. The browser has no push, so a helper's page checks for alerts every few seconds. Apply `supabase/migrations/20261128000003_my_pending_alert.sql` first (already applied to the live project).
