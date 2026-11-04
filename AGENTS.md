# AGENTS.md — Card Dogam

Android app that reads Korean Pokémon TCG cards and shows them in English. Flow: scan/pick photo → Gemini reads the card → review → save.

## Stack

- Kotlin, XML Views, View Binding. No Compose.
- Firebase AI Logic, model `gemini-3.5-flash-lite` only.
- Add libraries via `gradle/libs.versions.toml`.

## Rules

- One Activity per screen, navigate with `Intent`. No Fragments / Navigation.
- Network and DB work in coroutines, not on the main thread.
- Log errors with `Log.e(TAG, "...", e)`. Don't swallow exceptions.
- Keep code simple and readable — we must explain it without AI.

## Owners (don't edit others' files unless asked)

- Seoha: scan, gallery, resize · Home, Add card
- Soyeon: Gemini → `CardInfo` · Reading, Card Review
- Michael: Room DB, Repository · Game list

## Don't touch

- App Check: `src/debug/`, `src/release/`, `CardDogamApplication`
- Never read, print, or commit `google-services.json`, `local.properties`, debug tokens.

## Workflow

- Explain the plan and list files to change before editing.
- Make sure `assembleDebug` builds after changes.