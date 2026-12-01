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

The repository and the submitted zip have **no keys or Firebase config** (no `google-services.json`), so a fresh copy needs your own Firebase project. If you can't set this up, every feature that needs it is shown in the demo video.

### Credentials and setup

| What | Where it goes | Needed for | Without it |
| --- | --- | --- | --- |
| `google-services.json` from your own Firebase project | `app/google-services.json` (not in the repo) | Building the app at all (Firebase plugin), all Firebase features | The build fails |
| Firebase AI Logic (Gemini Developer API) enabled | Firebase console → AI Logic | Reading cards with Gemini (`gemini-3.5-flash-lite`) | Reading fails → the app shows the ML Kit OCR fallback |
| App Check **debug token** | Firebase console → App Check → Manage debug tokens | Gemini calls from a debug build (App Check is enforced for AI Logic) | Gemini calls are rejected → OCR fallback |
| Authentication: Email/Password, Google, Anonymous enabled | Firebase console → Authentication → Sign-in method | Login (email, Google, guest) and saving cards per account | Login fails |
| Your debug key's **SHA-1** + a Web client ID | Firebase console → Project settings → Your apps | Google sign-in only | Google sign-in fails; email and guest still work |
| Cloud Firestore database | Firebase console → Firestore | Syncing cards to the cloud (`users/{uid}/cards`) | Cards still save on the phone (Room); only sync is skipped |

No key is needed for **PokéAPI** (public) or **ML Kit** (on device; the translation model downloads once, so the first OCR fallback needs internet).

### Steps

1. Create a Firebase project and add an Android app with package name `com.team2.carddogam`.
2. Turn on Authentication (Email/Password, Google, Anonymous), Firestore, AI Logic (Gemini Developer API) and App Check (enforce it for AI Logic if you want the same setup as ours).
3. Add your debug SHA-1 (`./gradlew signingReport`), **then** download `google-services.json` and put it in `app/`. Download it after Google sign-in is turned on: the app reads the Web client ID (`default_web_client_id`) from this file, and the build fails without it.
4. Open the project in Android Studio and run a **debug** build on a phone.
5. Find the App Check debug token in Logcat (search `DebugAppCheckProvider`) and add it in the console (App Check → Apps → Manage debug tokens). After that Gemini works. Clearing the app data creates a new token.

Never commit `google-services.json`, `local.properties`, keystores, keys or tokens (they are listed in `.gitignore` / `.aiexclude`).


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
