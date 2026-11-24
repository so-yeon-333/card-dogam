---
name: firestore-card-storage
description: Use when adding or changing code that saves cards, reads saved cards, or shows the Collection tab (card list) or Card info in Card Dogam — CardRepository, Firestore, Anonymous Auth, the saved image files, CollectionFragment or CardDetailFragment.
---

# Saving cards, the Collection tab and Card info (Michael's part)

Flow: **Card Review** has a `CardInfo` + image `Uri` + category → `CardRepository.saveCard(...)` stores it in **Firestore** → the **Collection** tab (`CollectionFragment`) shows all saved cards in a grid → tapping a card opens **Card info** (`CardDetailFragment`).

> All screens are Fragments inside `MainActivity` (see `AGENTS.md`). The old `GameActivity` / `GameContract` are gone: open the Collection tab with `(activity as? MainActivity)?.showTab(MainContract.TAB_COLLECTION, query)`, Card info with `openScreen(CardDetailFragment.newInstance(cardId))`.

> Cards are saved in **Cloud Firestore** (team decision, Nov 7). After the 2nd WIP we decided to **add Room** for offline saving (Michael). Until that work is merged, keep using `CardRepository` with Firestore and do not add Room code unless the prompt asks for it.

## Before you start

- Read `AGENTS.md`. Follow its rules (single Activity: every screen is a Fragment in `MainActivity`, coroutines, `Log.e`, strings in `strings.xml`, simple code).
- Explain your plan and list the files you will change. Wait for "go" before editing.
- Only edit Michael's files (below). `CardInfo.kt`, Review, Reading, Home and Add card belong to others — ask first.
- Do not touch App Check files (`src/debug/`, `src/release/`, `CardDogamApplication`).

## Files (Michael)

| File | What |
| --- | --- |
| `data/CardRepository.kt` | The only class that talks to Firestore and Firebase Auth |
| `data/SavedCard.kt` | Small data class for the Collection list |
| `data/CardInfoMapper.kt` | `CardInfo` → `Map` for Firestore |
| `CollectionFragment.kt` | Collection tab (was `GameActivity`) |
| `CardDetailFragment.kt`, `CardDetailViewModel.kt`, `CardDetailContract.kt` | Card info screen |
| `CardAdapter.kt` | RecyclerView adapter for the grid |
| `fragment_collection.xml`, `fragment_card_detail.xml`, `item_saved_card.xml` | Layouts |
| `widget/` | Favorite cards home screen widget |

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
- Use `applicationContext`. Don't catch exceptions in the repository except to clean up — the Fragment logs and shows a message.
- `set(...).await()` waits for the server. Offline it waits until online — OK for the WIP demo.

`SavedCard(id, nameEn, nameKo, category, cardKind, imagePath, createdAt)` — only what the list needs.

## Collection tab (`CollectionFragment`)

- A bottom navigation tab: `MainActivity.showTab(MainContract.TAB_COLLECTION, query)`; `CollectionFragment.newInstance(query)` puts the search text in `arguments`. `gameId` is `"pokemon"`.
- The shared toolbar in `MainActivity` shows the title "Pokémon" (no back arrow — it is a tab).
- Header: card count with a plurals string (`1 card` / `N cards`).
- Material `ChipGroup` (single selection, selection required): **All / Pokémon / Trainer / No category**. Filter the loaded list in Kotlin; don't query Firestore again.
- `RecyclerView` + `GridLayoutManager(requireContext(), resources.getInteger(R.integer.card_grid_columns))` (3 columns, 6 in landscape). Item: image (card ratio `63:88`, `centerCrop`) + `nameEn` (fallback `nameKo`).
- Image: `setImageURI(null)` then `setImageURI(Uri.fromFile(File(card.imagePath)))`.
- Empty text when there are no cards, `ProgressBar` while loading.
- Load in `onResume()` with `viewLifecycleOwner.lifecycleScope.launch`, so a newly saved card shows when coming back.
- **Debug only** (`BuildConfig.DEBUG`): an "Add dummy card" button that saves a test card (yellow `Bitmap` → JPEG in `cacheDir` → `Uri.fromFile`) with a fake `CardInfo` (Pikachu ex, HP 200, Lightning). This is the insert/read test.

## Connecting to other screens (ask the owner first)

- **Review (Soyeon):** Save button → `viewLifecycleOwner.lifecycleScope.launch { repository.saveCard(cardInfo, imageUri, category) }` → `(activity as? MainActivity)?.showTab(MainContract.TAB_COLLECTION, null)`. Disable the button while saving; on error `Log.e` + short message.
- **Home (Seoha):** the Pokémon collection card → `(activity as? MainActivity)?.showTab(MainContract.TAB_COLLECTION, null)`.

## Errors

- try/catch in the Fragment around repository calls: `Log.e(TAG, "...", e)`, hide the spinner, short message from `strings.xml`.
- Rethrow `CancellationException`.
- `PERMISSION_DENIED` → user not signed in, or the path is not `users/{uid}/cards`.

## Check before you finish

- `assembleDebug` builds.
- On a phone/emulator: open the Collection tab → tap "Add dummy card" → the card appears in the grid, and in Firebase console → Firestore → `users/{uid}/cards` with all fields. A new anonymous user appears in Authentication → Users.
- Restart the app: the card is still there (same anonymous user, image still shows).
- List the files you changed so they can be reviewed and committed (new files must be `git add`-ed).
