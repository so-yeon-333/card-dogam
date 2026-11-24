---
name: firestore-card-storage
description: Use when adding or changing code that saves cards, reads saved cards, or shows the Game (card list) screen in Card Dogam — CardRepository, Firestore, Anonymous Auth, the saved image files, or GameActivity.
---

# Saving cards and the Game screen (Michael's part)

Flow: **Card Review** has a `CardInfo` + image `Uri` + category → `CardRepository.saveCard(...)` stores it in **Firestore** → **GameActivity** shows all saved cards in a grid.

> Screens are moving to Fragments (see `AGENTS.md`). The Game screen becomes the **Collection** tab: read `GameActivity` as `CollectionFragment` and `GameContract.createIntent` as "open `MainActivity` on the Collection tab" once it is converted. Card info becomes `CardDetailFragment` the same way.

> We use **Cloud Firestore**, not Room (team decision, Nov 7). `AGENTS.md` still says "Room" — ignore that line.

## Before you start

- Read `AGENTS.md`. Follow its rules (single Activity: every screen becomes a Fragment in `MainActivity`, coroutines, `Log.e`, strings in `strings.xml`, simple code).
- Explain your plan and list the files you will change. Wait for "go" before editing.
- Only edit Michael's files (below). `CardInfo.kt`, Review, Reading, Home and Add card belong to others — ask first.
- Do not touch App Check files (`src/debug/`, `src/release/`, `CardDogamApplication`).

## Files (Michael)

| File | What |
| --- | --- |
| `data/CardRepository.kt` | The only class that talks to Firestore and Firebase Auth |
| `data/SavedCard.kt` | Small data class for the Game screen list |
| `data/CardInfoMapper.kt` | `CardInfo` → `Map` for Firestore |
| `GameActivity.kt`, `GameContract.kt` | Game screen + its `createIntent` |
| `CardAdapter.kt` | RecyclerView adapter for the grid |
| `activity_game.xml`, `item_saved_card.xml` | Layouts |

Package for data files: `com.team2.carddogam.data`.

## Libraries (ask before adding)

Add via `gradle/libs.versions.toml` only:

- `com.google.firebase:firebase-firestore` and `com.google.firebase:firebase-auth` (versions from the Firebase BoM)
- `org.jetbrains.kotlinx:kotlinx-coroutines-play-services` `1.10.2` — for `.await()` on Firebase tasks
- `androidx.recyclerview:recyclerview` `1.4.0`

Known problem: BoM 35.1.0 gives `firebase-auth` 25.0.0, which fails with *"compiled with an incompatible version of Kotlin … 2.4.0, expected 2.2.0"*. Fix: `firebaseAuth = { strictly = "24.2.0" }` in `[versions]` and `version.ref = "firebaseAuth"` on `firebase-auth`. A normal version is not enough — the BoM wins.

## Firestore layout

```
users/{uid}/cards/{cardId}
```

- `{uid}` comes from **Anonymous Auth**. `{cardId}` is an automatic id: `collection.document()`.
- The security rule (already in the console) only lets a user read/write their own `users/{uid}/...`.
- One document = one saved card:

| Field | Type | From |
| --- | --- | --- |
| `gameId` | String | always `"pokemon"` for now |
| `category` | String | Add card choice: `"Pokemon"`, `"Trainer"`, `"NoCategory"` (`ReviewContract.EXTRA_CATEGORY`) |
| `imagePath` | String | absolute path of the copied image file |
| `createdAt` | Long | `System.currentTimeMillis()` |
| all `CardInfo` fields | same names and types | `cardKind`, `aceSpec`, `nameKo`, `nameEn`, `notes`, `stage`, `hp`, `pokemonType`, `weaknessType`, `weaknessValue`, `resistanceType`, `resistanceValue`, `retreat`, `prize`, `special`, `rules`, `abilities`, `attacks`, `effectEn`, `energyType` |

- Lists stay lists: `special` = array of strings; `attacks` / `abilities` / `rules` = arrays of maps (`attacks[0].nameEn` etc.). **No JSON strings, no TypeConverter** — Firestore stores them directly.
- Keep `null` values (write them as `null`), so every document has the same fields.

## Mapping (`CardInfoMapper.kt`)

- `CardInfo` has no default values, so Firestore's `toObject()` / `set(cardInfo)` can't be used safely. Write the map by hand:
  `fun CardInfo.toFirestoreMap(): Map<String, Any?>` with `mapOf("nameKo" to nameKo, ...)`, and small helpers for `Attack`, `Ability`, `RuleBox`.
- Do not change `CardInfo.kt` (Soyeon's). If a field is added there, add it to the mapper too.

## CardRepository

```kotlin
class CardRepository(context: Context) {
    suspend fun saveCard(cardInfo: CardInfo, imageUri: Uri, category: String): String // returns cardId
    suspend fun getCards(gameId: String): List<SavedCard>                             // newest first
}
```

- **Sign-in:** private `suspend fun cardsCollection()`: `Firebase.auth.currentUser ?: Firebase.auth.signInAnonymously().await().user`, then `users/{uid}/cards`. Sign in here, not in `CardDogamApplication`.
- **Image:** Seoha's images are in `cacheDir`, which Android can delete. In `saveCard`, copy the `Uri` (via `contentResolver.openInputStream`) to `filesDir/cards/{cardId}.jpg` on `Dispatchers.IO`, then save the document. If saving fails: delete the copied file, `Log.e`, rethrow.
- **Read:** `whereEqualTo("gameId", gameId).get().await()`, build `SavedCard` with `doc.getString(...)` / `doc.getLong(...)`, sort by `createdAt` in Kotlin (`sortedByDescending`). Do not use `orderBy` together with `whereEqualTo` — that needs a composite index.
- Use `applicationContext`. Don't catch exceptions in the repository except to clean up — the Activity logs and shows a message.
- `set(...).await()` waits for the server. Offline it waits until online — OK for the WIP demo.

`SavedCard(id, nameEn, nameKo, category, cardKind, imagePath, createdAt)` — only what the list needs.

## Game screen (`GameActivity`)

- `GameContract.createIntent(context, gameId)` with `EXTRA_GAME_ID`. Register the Activity in `AndroidManifest.xml`.
- Toolbar with back arrow, title "Pokémon".
- Header: card count with a plurals string (`1 card` / `N cards`).
- Material `ChipGroup` (single selection, selection required): **All / Pokémon / Trainer / No category**. Filter the loaded list in Kotlin; don't query Firestore again.
- `RecyclerView` + `GridLayoutManager(this, 3)`. Item: image (card ratio `63:88`, `centerCrop`) + `nameEn` (fallback `nameKo`).
- Image: `setImageURI(null)` then `setImageURI(Uri.fromFile(File(card.imagePath)))`.
- Empty text when there are no cards, `ProgressBar` while loading.
- Load in `onResume()` with `lifecycleScope.launch`, so a newly saved card shows when coming back.
- **Debug only** (`BuildConfig.DEBUG`): an "Add dummy card" button that saves a test card (yellow `Bitmap` → JPEG in `cacheDir` → `Uri.fromFile`) with a fake `CardInfo` (Pikachu ex, HP 200, Lightning). This is the insert/read test.

## Connecting to other screens (ask the owner first)

- **Review (Soyeon):** Save button → `lifecycleScope.launch { repository.saveCard(cardInfo, imageUri, category) }` → open `GameContract.createIntent(this, "pokemon")` and `finish()`. Disable the button while saving; on error `Log.e` + short message.
- **Home (Seoha):** the Pokémon collection card → `GameContract.createIntent(this, "pokemon")`.

## Errors

- try/catch in the Activity around repository calls: `Log.e(TAG, "...", e)`, hide the spinner, short message from `strings.xml`.
- Rethrow `CancellationException`.
- `PERMISSION_DENIED` → user not signed in, or the path is not `users/{uid}/cards`.

## Check before you finish

- `assembleDebug` builds.
- On a phone/emulator: open the Game screen → tap "Add dummy card" → the card appears in the grid, and in Firebase console → Firestore → `users/{uid}/cards` with all fields. A new anonymous user appears in Authentication → Users.
- Restart the app: the card is still there (same anonymous user, image still shows).
- List the files you changed so they can be reviewed and committed (new files must be `git add`-ed).
