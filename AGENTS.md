# AGENTS.md — Card Dogam

Instructions for AI agents (Android Studio Agent Mode) working on this project.
Team 2, Mobile Programming (SeoulTech): Soyeon, Seoha, Michael.

## What the app does

Card Dogam reads Korean Pokémon TCG cards and shows them in English.
Flow: pick/scan a card photo → Gemini reads the card (photo → card info JSON) → user reviews the result → save to a local collection.

## Tech stack

- Kotlin, **XML Views** (no Jetpack Compose), View Binding (`viewBinding = true`)
- Package: `com.team2.carddogam`, minSdk 26, targetSdk 37, Java 11
- Gradle Kotlin DSL + version catalog (`gradle/libs.versions.toml`). Add new libraries through the version catalog.
- Firebase AI Logic (Gemini Developer API backend: `GenerativeBackend.googleAI()`)
- Model: `gemini-3.5-flash-lite` only. Do not switch to another model unless the user asks.
- Firebase App Check: debug provider in `src/debug`, Play Integrity in `src/release`, set up in `CardDogamApplication`
- Planned: ML Kit Document Scanner, Room DB (Game, Category, Card)

## Architecture rules

- **Multiple Activities, one per screen.** Navigate with `Intent`. Pass simple data (e.g. image `Uri`) as Intent extras.
- **No Fragments and no Navigation component** for now (we have not learned them yet).
- Run network / Gemini / DB work in coroutines (`lifecycleScope` or a ViewModel), never on the main thread.
- Log errors with `Log.e(TAG, "...", e)`. Do not swallow exceptions.
- Keep each person's work in their own files where possible to avoid merge conflicts.

## Ownership

| Person | Feature | Screens |
|---|---|---|
| Seoha | Gallery + ML Kit Document Scanner, resize to 768px | Home, Add card |
| Soyeon | Gemini recognition (photo → `CardInfo`) | Reading, Card Review |
| Michael | Room DB + Repository + save | Game (card list) |

Interfaces between parts:
- Scan → Reading: one image `Uri` (768px) as an Intent extra
- Gemini → DB: the `CardInfo` data class (defined by Soyeon); Michael maps it to the Card entity

Do not change another person's files unless the user explicitly asks.

## Do not touch

- App Check setup: `app/src/debug/`, `app/src/release/`, `CardDogamApplication`
- Firebase / Google Services plugin configuration in Gradle

## Secrets — never read, print, or commit

- `google-services.json`, `local.properties`, App Check debug tokens, API keys
- Never put secrets in code, logs, comments, or commit messages.

## How to work

- **Explain your plan first** and wait for approval before changing files.
- List every file you will create, change, or delete.
- Make small changes. After changes, make sure `assembleDebug` builds.
- Do not delete files or resources without listing them first.
- Write code the team can explain without AI (the final interview asks us to walk through our own and teammates' code), so prefer simple, readable code over clever code, and add short comments for non-obvious parts.
