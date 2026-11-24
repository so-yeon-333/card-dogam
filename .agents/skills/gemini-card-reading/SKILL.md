---
name: gemini-card-reading
description: Use when adding or changing code that sends a card photo to Gemini and turns the reply into CardInfo — the Reading screen, the card prompt, JSON parsing, or Gemini error handling in Card Dogam.
---

# Gemini card reading (Soyeon's part)

Flow: `AddCardFragment` gives an image `Uri` → **`ReadingFragment`** (with `ReadingViewModel`) sends the photo to Gemini → the JSON reply becomes a `CardInfo` → **`ReviewFragment`** shows it.

> All screens are Fragments inside `MainActivity` (see `AGENTS.md`). Reading hands over to Review with `(activity as? MainActivity)?.replaceScreen(ReviewFragment.newInstance(uri, category, rawJson))`.

## Before you start

- Read `AGENTS.md`. Follow its rules (single Activity: every screen is a Fragment in `MainActivity`, coroutines, `Log.e`, simple code).
- Explain your plan and list the files you will change. Wait for approval before editing.
- Only edit Soyeon's files (Reading, Card Review, Gemini, CardInfo). Ask before touching anyone else's file.

## Getting the image

- Read the `Uri` from the Fragment `arguments` with the key `ReadingContract.EXTRA_IMAGE_URI`. Do not invent a new key.
- `getParcelable` needs the API 33+ version with a fallback, because minSdk is 26.
- If the `Uri` is missing: `Log.e`, show a short message, and `parentFragmentManager.popBackStack()`.
- The image is already resized to max 768px by Seoha's code. Do not resize it again.

## Calling Gemini

- Use Firebase AI Logic like `ReadingViewModel` does: `Firebase.ai(backend = GenerativeBackend.googleAI())`.
- Model: **`gemini-3.5-flash-lite` only**. Do not switch models.
- Send the image and the text prompt together in one `content { }` request.
- Decode the bitmap on `Dispatchers.IO`. Call Gemini inside `viewModelScope.launch` in `ReadingViewModel` (so it survives rotation). Never block the main thread.
- Do not touch App Check files (`src/debug/`, `src/release/`, `CardDogamApplication`).

## The prompt

- Keep the prompt text in one place: `CardPrompt.kt` (a constant). Do not write prompt text inside Fragments or ViewModels.
- The prompt asks for **JSON only**, with the exact field names from the CardInfo table (Notion "CardInfo Fields — WIP Version"): camelCase keys, `weaknessType` / `weaknessValue`, `resistanceType` / `resistanceValue`, `hp` / `retreat` / `prize` as numbers or null, `damage` as a string.
- If a field name changes, update `CardPrompt.kt` **and** `CardInfo` together.

## Parsing the reply

- Gemini sometimes wraps JSON in ``` fences. Remove them before parsing.
- Parse with `org.json` (no new library). Missing or `null` values → Kotlin `null` or an empty list. Do not crash on one bad field.
- Log the raw reply with `Log.d("Reading", ...)` so we can compare it with the parsed result.

## Errors

- Wrap the Gemini call in try/catch. On failure: `Log.e(TAG, "...", e)`, hide the loading spinner, show a short message the user understands.
- Rethrow `CancellationException`.

## Check before you finish

- `assembleDebug` builds.
- Run on the emulator or a phone with a real card photo: the raw JSON and the parsed `CardInfo` both appear in Logcat.
- Known correct test cards: Pikachu ex (HP 200, Lightning, weakness Fighting ×2, retreat 1, prize 2), Ditto (HP 70, Colorless, retreat 1), Azurill / 루리리 (attack cost [] — no energy, retreat 0).
- List the files you changed so they can be reviewed and committed (new files must be `git add`-ed).
