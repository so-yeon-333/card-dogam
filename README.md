# Card Dogam

Card Dogam reads Korean Pokémon TCG cards and shows the game information in English. Scan a card, let Gemini read it, check and fix the result, and keep your collection on your phone. You can also pick one of your Pokémon as a pet and raise it by walking.

Team project for Mobile Programming (2026, Team 2).

## Features

- **Scan and read**: scan a card with the document scanner (or pick a photo, or share one from another app). Gemini reads the Korean card and returns the game information in English. If Gemini fails, an ML Kit OCR + translation fallback shows the text.
- **Review before saving**: every field is shown in its own box and can be edited before saving.
- **Collection**: grid of saved cards, search by Korean name, English name or Pokédex number, filter chips (All / Favorites / Pokémon / Trainer / Energy), favorites.
- **Card info**: card image that tilts in 3D with the gyroscope, Attack / Ability / Rule boxes, a voice note you record yourself, edit and delete.
- **Works offline**: cards are saved in Room first and synced to Firestore when the phone is online. A scan made offline is read again when the app is back online, and a notification opens it in Review.
- **Pokémon pet**: choose a pet from your cards. Walking gives XP (step counter), shaking the phone makes it happier, tapping it feeds it. Stats go down over time. The pet is saved per account.
- **Shortcuts**: Quick Settings tile (scan), home screen widget (favorite cards), share an image to the app.
- **Accounts**: email, Google, or guest.

## Tech stack

- Kotlin, XML Views + View Binding, Material 3. One Activity (`MainActivity`) with Fragments and a bottom navigation bar (Home · Collection · Pet). ViewModel + StateFlow.
- Firebase: AI Logic (`gemini-3.5-flash-lite`), Firestore, Authentication, App Check.
- Room (local database), Retrofit + Gson (PokéAPI), Coil, Credential Manager.
- ML Kit: Document Scanner, Korean text recognition, translation.
- Device features: camera, step counter, accelerometer, gyroscope, microphone, network callback, notifications.
- minSdk 26, targetSdk 37, AGP 9.4.1.

## Build and run

1. Open the project in Android Studio.
2. Add your own `app/google-services.json` from the Firebase console. It is not in the repository.
3. Run a debug build on a phone. App Check is enforced: copy the debug token from Logcat and add it in the Firebase console (App Check → Manage debug tokens). Otherwise Gemini calls are rejected (the app then shows the OCR fallback).
4. Google sign-in works only if your debug key's SHA-1 is added to the Firebase project. Email and guest sign-in work without it.

Never commit `google-services.json`, `local.properties`, keys or tokens (see `.aiexclude`).

## Team

| Member | Main parts |
| --- | --- |
| Soyeon | Gemini reading and prompt, OCR fallback, Review, login, single-Activity navigation, search, pet logic, offline scan recovery (Reading side), app icon |
| Seoha | Scan and image processing, Home and Add card UI, design system, share and Quick Settings tile, Pet screen, step and shake sensors, notifications |
| Michael | Room + Firestore sync, Collection, Card info, gyroscope tilt, voice note and sound effects, favorites widget, offline scan storage and retry |

Exact file owners are listed in `AGENTS.md`.

## Repository guide

- `AGENTS.md`: rules and project facts for Android Studio Agent Mode (Gemini). Every member's agent follows it.
- `.agents/skills/`: team skills (`gemini-card-reading`, `firestore-card-storage`).
- `.idea/project.prompts.xml`: Agent Mode project rules.
- `DESIGN.md`: design system and screen flow.
- `docs/agent-tools/mcp.redacted.json`: shared MCP settings without keys.
- `docs/design-reference/`: Stitch design references.
- `LICENSE-FONTS.md`: licenses of the bundled fonts.
