---
name: gemini-card-reading
description: Use when adding or changing code that sends a card photo to Gemini and turns the reply into CardInfo — the Reading screen, the card prompt, JSON parsing, the OCR fallback, offline scans that are read again later, or Gemini error handling in Card Dogam.
---

# Gemini card reading (Soyeon's part)

Flow: `AddCardFragment` gives an image `Uri` → **`ReadingFragment`** (with `ReadingViewModel`) sends the photo to Gemini → the JSON reply becomes a `CardInfo` → **`ReviewFragment`** shows it.

> All screens are Fragments inside `MainActivity` (see `AGENTS.md`). Reading hands over to Review with `(activity as? MainActivity)?.replaceScreen(ReviewFragment.newInstance(uri, category, rawJson))`.

## Before you start

- Read `AGENTS.md`. Follow its rules (single Activity: every screen is a Fragment in `MainActivity`, coroutines, `Log.e`, simple code).
- Explain your plan and list the files you will change. Wait for approval before editing.
- Only edit Soyeon's files (Reading, Card Review, Gemini, CardInfo, `GeminiPendingReader`). Ask before touching anyone else's file (`data/` is Michael's).

## Getting the image

- Read the `Uri` from the Fragment `arguments` with the key `ReadingContract.EXTRA_IMAGE_URI`, and the category with `ReadingContract.EXTRA_CATEGORY`. Do not invent new keys.
- `getParcelable` needs the API 33+ version with a fallback, because minSdk is 26.
- If the `Uri` is missing: `Log.e`, show a short message, and `parentFragmentManager.popBackStack()`.
- The image is already resized to max 768 px by Seoha's `ImageProcessor`. Do not resize it again.

## Calling Gemini

- Use Firebase AI Logic like `ReadingViewModel` does: `Firebase.ai(backend = GenerativeBackend.googleAI())`.
- Model: **`gemini-3.5-flash-lite` only**. Do not switch models.
- Send the image and the text prompt together in one `content { image(bitmap); text(CardPrompt.TEXT) }` request.
- Wrap the call in `withTimeoutOrNull(GEMINI_TIMEOUT_MS)` (20 s). Never `withTimeout`.
- Decode the bitmap on `Dispatchers.IO` (`BitmapFactory` returns null instead of throwing — check it). Call Gemini inside `viewModelScope.launch` in `ReadingViewModel` (so it survives rotation). Never block the main thread.
- Do not touch App Check files (`src/debug/`, `src/release/`, the `AppCheckSetup.install()` line).

## The prompt (`CardPrompt.kt`)

- Keep the prompt text in one place: `CardPrompt.TEXT`. Do not write prompt text inside Fragments or ViewModels.
- The prompt asks for **JSON only**, with the exact keys of `CardInfo`: camelCase, `weaknessType` / `weaknessValue`, `resistanceType` / `resistanceValue`, `hp` / `retreat` / `prize` as numbers or null, `damage` as a string, `cost` as a list of energy names.
- STEP 2a is for Pokémon, STEP 2b for Trainer and Energy cards. In STEP 2b the bottom rule box (Pokémon Tool, Supporter, Stadium, ACE SPEC) goes to `rules`, and a Tool that gives an attack goes to `attacks` — never into `effectEn`.
- `notes` is only for unreadable or unsure parts. New cards (2025, 2026 …) are real; Gemini must never call a card fake, custom or a fan card.
- If a field name changes, update `CardPrompt.kt`, `CardInfo`, `CardInfoParser` and Michael's mappers together.

## Parsing the reply (`CardInfoParser`)

- Gemini sometimes wraps JSON in ``` fences. Remove them before parsing.
- Parse with `org.json` (no new library). Missing or `null` values → Kotlin `null` or an empty list. Do not crash on one bad field. `optString()` returns the text "null" for JSON null — check `isNull` first.
- Log the raw reply with `Log.d("Reading", ...)` so we can compare it with the parsed result.

## When Gemini fails

- Any failure (`timeout`, `response_text_null`, `parse_null`, `exception`) → `runOcrFallback`: ML Kit Korean text recognition + Korean→English translate (`OcrFallback`), shown as `UiState.OcrFallback`. If OCR finds nothing → `UiState.Error`.
- If the phone is **offline** at that moment (`NetworkStatus.isOnline`), also save the scan once with `PendingScanRepository(context).add(uri, category)` and keep the `pendingId` in the ViewModel (`savedForLater = true` changes the status text). If Retry later succeeds, `remove(pendingId)`.
- The retry itself is Michael's `TranslationRecovery`; it uses our `GeminiPendingReader` (set in `CardDogamApplication`), which returns the raw JSON only when `CardInfoParser` can parse it.
- A finished scan opens from the notification through `MainActivity.openPendingReview()` → `ReviewFragment.newInstance(uri, category, rawJson, pendingId)`. Review's Save calls `removePendingScan`, which must never throw.
- Every `catch`: rethrow `CancellationException` first, then `Log.e(TAG, "...", e)`.

## Check before you finish

- `assembleDebug` builds and the unit tests pass (e.g. `CardInfoEditorTest`, `CardSearchTest`, `PokemonNameNormalizerTest`).
- Run on a phone with a real card photo: the raw JSON and the parsed `CardInfo` both appear in Logcat (`tag:Reading`).
- Known correct test cards: Pikachu ex (HP 200, Lightning, weakness Fighting ×2, retreat 1, prize 2), Ditto (HP 70, Colorless, retreat 1), Azurill / 루리리 (attack cost [] — no energy, retreat 0), Mega Rayquaza Cap (Pokémon Tool: rule box in `rules`, attack in `attacks`).
- Offline test: airplane mode scan → "We saved the photo" → back online with the app open → notification → Review.
- List the files you changed so they can be reviewed and committed (new files must be `git add`-ed).
