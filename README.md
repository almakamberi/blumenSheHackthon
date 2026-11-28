# b.lumen

A women's safety and mentorship app for Prishtina, Kosovo. "b.lumen" means "be enlightened".
Built for the SheSafe Online hackathon (Nov 2026) by Alma Kamberi and Elsa Halili.

## What it does
A woman in danger sends a discreet alert. Nearby opted-in helpers get it and can respond.
The app also has mentor sessions, Walk me home, a fake call and circles.

## Planned structure
- `backend/` Laravel API, PostgreSQL, Filament admin, Firebase push (Docker)
- `app/` Android app
- `design/` app screens and logo
- `docs/PROJECT_CONTEXT.md` project context and decisions

## Run it
1. Backend: `cd backend && sh setup.sh` (needs Docker), then `docker compose up`. API at http://localhost:8000/api
2. App: open `app/` in Android Studio, see `app/README.md`.

## Status
Backend API and Android screens written, not yet built or tested on devices. Palette: violet and gold. Logo still to redraw.
