---
name: firestore-card-storage
description: Use when adding or changing code that saves, edits, deletes or reads saved cards, syncs them with Firestore, or shows the Collection tab (card list) or Card info in Card Dogam — Room (CardDatabase, CardDao, CardEntity), CardRepository, CardSync, AppOnlineTriggers, pending scans, voice notes, CollectionFragment, CardDetailFragment or the favorites widget.
---

# Saving cards, sync, the Collection tab and Card info (Michael's part)

Flow: **Card Review** has a `CardInfo` + image `Uri` + category → `CardRepository.saveCard(...)` stores it in **Room** (works offline) → `CardSync` copies it to **Firestore** when online → the **Collection** tab (`CollectionFragment`) shows the saved cards in a grid → tapping a card opens **Card info** (`CardDetailFragment`).

> All screens are Fragments inside `MainActivity` (see `AGENTS.md`). Open the Collection tab with `(activity as? MainActivity)?.showTab(MainContract.TAB_COLLECTION, query)`, Card info with `openScreen(CardDetailFragment.newInstance(cardId))`.

## Before you start

- Read `AGENTS.md`. Follow its rules (single Activity, coroutines, `Log.e`, strings in `strings.xml` / `strings_card_detail.xml`, simple code).
- Explain your plan and list the files you will change. Wait for "go" before editing.
- Only edit Michael's files (below). `CardInfo.kt`, Review, Reading, Home, Add card and the Pet files belong to others — ask first.
- Do not touch App Check files (`src/debug/`, `src/release/`, the `AppCheckSetup.install()` line in `CardDogamApplication`).

## Files (Michael)

| File | What |
| --- | --- |
| `data/CardDatabase.kt` | Room database (version 2, `MIGRATION_1_2` adds `pending_scans`). `CardDatabase.get(context)` |
| `data/CardEntity.kt`, `data/CardDao.kt`, `data/SyncState.kt` | `cards` table and queries. `syncState` = `synced` / `pending_upsert` / `pending_delete` |
| `data/CardEntityMapper.kt`, `data/CardInfoMapper.kt` | `CardInfo` ↔ JSON (Room column `cardInfoJson`) ↔ `Map` for Firestore |
| `data/CardRepository.kt` | The only class Fragments use for cards: `saveCard`, `getCards`, `getCard`, `updateCard`, `deleteCard`, `setFavorite`, `getFavoriteCards`, `getCardCount` |
| `data/CardSync.kt`, `data/CardSyncRules.kt` | Upload waiting rows, delete removed cards, download missing cards. One run at a time (`Mutex`) |
| `data/AppOnlineTriggers.kt`, `data/NetworkStatus.kt` | Network callback started in `MainActivity.onStart`, stopped in `onStop` |
| `data/PendingScan*.kt`, `data/TranslationRecovery.kt` | Offline scans waiting for Gemini (with Soyeon's `GeminiPendingReader`) |
| `data/SavedCard.kt`, `data/SavedCardDetail.kt` | What the list and Card info need |
| `data/VoiceNoteFiles.kt`, `VoiceNoteController.kt`, `SoundEffects.kt` | Voice note files (`filesDir/voice/{cardId}.m4a`), record / play, save chime |
| `CollectionFragment.kt`, `CardAdapter.kt`, `item_saved_card.xml` | Collection tab (`fragment_collection.xml` too) |
| `CardDetailFragment.kt`, `CardDetailViewModel.kt`, `CardDetailContract.kt` | Card info screen |
| `fragment_card_detail.xml`, `item_card_detail_*.xml`, `strings_card_detail.xml` | Card info layouts (boxes and chips were added by Soyeon in #48) |
| `CardTiltController.kt`, `CardTiltMath.kt` | Gyroscope 3D tilt of the card image (max 25°) |
| `widget/` | Favorite cards home screen widget |

Package for data files: `com.team2.carddogam.data`.

## Libraries (already added — ask before adding more)

- Room `2.8.5` with KSP `2.3.14` (`room-runtime`, `room-ktx`, `ksp(room-compiler)`).
- `firebase-firestore`, `firebase-auth` (pinned `strictly 24.2.0` — do not change), `kotlinx-coroutines-play-services` for `.await()`.
- `androidx.recyclerview:recyclerview` `1.4.0`.

## Room is the main store

- Every change writes Room first, sets `syncState = PENDING_UPSERT` (save, edit, favorite) or `PENDING_DELETE` (delete), then calls `CardSync.requestSync(context)`. So everything works offline and the screen updates at once.
- A deleted card stays as a hidden `PENDING_DELETE` row until Firestore has deleted it, so a download can never bring it back. List and count queries hide `PENDING_DELETE` rows.
- `markSynced(id, updatedAt)` only marks the row if it was not changed again during the upload.
- `ownerUid`: `Firebase.auth.currentUser ?: signInAnonymously()`. Rows are always filtered by `ownerUid`.
- Image: copy the `Uri` (via `contentResolver.openInputStream`) to `filesDir/cards/{cardId}.jpg` on `Dispatchers.IO` before inserting. If the insert fails: delete the copied file, `Log.e`, rethrow. Deleting a card also deletes its image and voice note.

## Firestore is for sync

```
users/{uid}/cards/{cardId}
```

- The security rule lets a user read/write only their own `users/{uid}/...`.
- One document = one card: `gameId` (`"pokemon"`), `category`, `imagePath`, `createdAt`, `updatedAt`, `favorite`, and all `CardInfo` fields with the same names. Lists stay lists (`special`, `attacks`, `abilities`, `rules`). Keep `null` values.
- `CardSync`: stops when offline or with no user (never signs in itself). Each Firestore call is inside `withTimeoutOrNull(15_000)`; on timeout the rows stay and are tried next time. After the upload it downloads cards that exist only in Firestore (`CardSyncRules.idsToDownload`) and emits `CardSync.downloaded`, so `CollectionFragment` reloads.
- No background work: sync runs only while the app is open (start, internet back, after each change).

## Categories and card kinds

- `category` (Add card choice): `"Pokemon"`, `"Trainer"`, `"Energy"`. Old cards may have `"NoCategory"`.
- `cardKind` (from Gemini): `Pokemon`, `Item`, `Supporter`, `Stadium`, `Pokemon Tool`, `Basic Energy`, `Special Energy`.

## Collection tab (`CollectionFragment`)

- `CollectionFragment.newInstance(query)` puts the search text in `arguments`. `gameId` is `"pokemon"`.
- Header: card count with the plurals string `card_count`.
- `ChipGroup` (single selection): **All / Favorites / Pokémon / Trainer / Energy**. Filter the loaded list in Kotlin. Pokémon, Trainer and Energy match the `category` **or** the `cardKind` (`TRAINER_KINDS` = Item, Supporter, Stadium, Pokemon Tool).
- Search box: `CardSearch.matches` (Korean name, English name, Pokédex number).
- `RecyclerView` + `GridLayoutManager` (`R.integer.card_grid_columns`: 3, 6 in landscape). Star on each item toggles `setFavorite`.
- Load in `onResume()`; also reload on `CardSync.downloaded`.

## Card info (`CardDetailFragment`)

- Order: card image (rounded, tilts with the gyroscope) → names → **Set as Pet** (only when the card has a Pokédex number; calls `PetCore.selectPet`) → detail boxes → Voice note box (Record / Play) → **Edit | Delete** (Delete asks first).
- Details are built in code: `addHeader(text, chip, damage)` starts a new `item_card_detail_box`; `addRow` adds label + value; `addLongRow` puts the label above long text (Effect, Notes); `addText` adds full-width text. Abilities, attacks and rules get an Ability / Attack / Rule chip (`DetailChip`).
- Edit opens `ReviewFragment.newInstanceForSaved(cardId)`; Review saves with `CardRepository.updateCard`.

## Connecting to other screens (ask the owner first)

- **Review (Soyeon):** Save → `repository.saveCard(...)` → `SoundEffects.play(...)` → `showTab(MainContract.TAB_COLLECTION, null)`. Keep this block exactly as it is.
- **Home (Seoha):** the Pokémon collection card → `showTab(MainContract.TAB_COLLECTION, null)`.
- **Pet (Soyeon):** the Set as Pet button code inside `CardDetailFragment` (`setAsPet`, `PetCore.selectPet`) is Soyeon's.
- **Reading (Soyeon):** `PendingScanRepository.add` is called from `ReadingViewModel`, and `TranslationRecovery.reader` is set to `GeminiPendingReader` in `CardDogamApplication`.

## Errors

- try/catch in the Fragment / ViewModel around repository calls: rethrow `CancellationException` first, then `Log.e(TAG, "...", e)`, hide the spinner, short message from strings.
- In the repository, catch only to clean up (delete a copied file), then rethrow.
- `PERMISSION_DENIED` → user not signed in, or the path is not `users/{uid}/cards`.

## Check before you finish

- `assembleDebug` builds and the unit tests pass (`CardEntityMapperTest`, `CardInfoMapperTest`, `CardSyncRulesTest`, `PendingScanRulesTest`, `VoiceNoteFilesTest`, `CardTiltMathTest`).
- On a phone, in airplane mode: save, favorite, edit and delete a card → the screen updates at once. Turn the internet back on with the app open → Firestore console `users/{uid}/cards` matches, and the deleted card does not come back.
- Restart the app: cards, images and voice notes are still there.
- List the files you changed so they can be reviewed and committed (new files must be `git add`-ed).
