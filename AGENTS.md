# AGENTS.md — Card Dogam

Android app that reads Korean Pokémon TCG cards with Gemini, shows the game information in English, saves a collection (offline first) and lets the user raise a Pokémon pet.

## MUST (check every one before you finish)

1. Plan first, then STOP and wait for "go". Edit only the files in the plan.
2. Edit the CURRENT file. Never rewrite a whole file from memory or from an old version. Keep code you were not asked to change exactly as it is (especially other members' code, e.g. the Save button in `ReviewFragment`).
3. No `!!`. Use `?: return`, `?.let`, or a null check.
4. No hardcoded text, colors or sizes in code or layouts: text → `strings.xml` (or `strings_card_detail.xml`), sizes → `dimens.xml` (`space_4/8/12/16/24`), colors → `colors.xml` or theme attributes (`?attr/colorPrimary`, `?attr/colorError`).
5. Every `catch`: rethrow `CancellationException` first, then `Log.e(TAG, "...", e)`. Never swallow exceptions. For timeouts use `withTimeoutOrNull`, not `withTimeout`.
6. Keep LF line endings. Do not reformat lines you did not change. Do not run Optimize Imports or Reformat Code on whole files.
7. After editing: run `assembleDebug` and the unit tests, list every new and changed file with one line about what changed, and `git add` new files.

## Screen flow

Home → Add card (Pokémon / Trainer / Energy, scan or gallery) → Reading (Gemini reads the photo) → Card Review (check / edit) → Save → Collection tab → Card info → Set as Pet → Pet tab

Bottom navigation tabs: `HomeFragment` · `CollectionFragment` · `PetFragment`. Other screens open on top of the tabs: `AddCardFragment` → `ReadingFragment` → `ReviewFragment`, `CardDetailFragment` → `ReviewFragment` (edit a saved card), `LoginFragment` (account icon).

- Single Activity: `MainActivity` is the only Activity (and the launcher). Every screen is a Fragment shown with `supportFragmentManager`. No Navigation component, no Compose. Do not add new Activities.
- Navigate only through `MainActivity`: `showTab(tab, query)` (pops the whole back stack with `popBackStackImmediate`, then replaces the tab, NO back stack), `openScreen(fragment)` (`replace` + `addToBackStack(null)`), `replaceScreen(fragment)` (pop one, then open — Reading → Review), `showLoginGate()` (Login as the root, no back stack). Call them with `(activity as? MainActivity)?.…`.
- `refreshChrome()` (back stack listener) hides the bottom bar and the Add card FAB and shows the Up arrow while the back stack is not empty, and also on the login gate.
- Insets: `MainActivity` adds the navigation bar height as bottom padding only while the bottom bar is hidden (`updateBottomPadding()`, called at the end of `showTab`, `refreshChrome` and `showLoginGate`).
- Open a screen with `XxxFragment.newInstance(...)` when it needs values (in `arguments`, keys from its `*Contract`), otherwise `XxxFragment()`. Never with an `Intent`.
- One shared toolbar in `MainActivity`: each Fragment sets its title in `onResume`. The account icon stays in the toolbar menu.
- One Add card FAB in `MainActivity`: shown on Home and Collection, hidden everywhere else.
- Launch: on a launcher start (`ACTION_MAIN`) a user who is not signed in (null or anonymous) sees the login gate; a signed-in user goes to Home. Login: email, Google (Credential Manager) or "Continue as guest" (anonymous).
- Outside entry points open `MainActivity` with `MainContract` extras or `ACTION_SEND`; `handleEntryIntent()` reads them in `onCreate` (only when `savedInstanceState == null`) and in `onNewIntent`:
  - share an image → Add card (`ACTION_SEND`)
  - Quick Settings tile (`ScanCardTileService`) → `SCREEN_ADD_CARD`
  - home screen widget (`widget/FavoriteCardsWidget`) → `SCREEN_CARD_DETAIL` + `CardDetailContract.EXTRA_CARD_ID`
  - "Card translation completed" notification → `SCREEN_PENDING_REVIEW` + `EXTRA_PENDING_ID` → `openPendingReview()` opens Review with the saved Gemini JSON
- Fragment rules:
  - View Binding: create it in `onViewCreated` with `XxxBinding.bind(view)`. If you keep it in a field, make the field nullable and set it to `null` in `onDestroyView`. Never write `_binding!!` (MUST 3).
  - Collect flows with `viewLifecycleOwner.lifecycleScope` + `viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED)`, not the Fragment's own `lifecycleScope`.
  - ViewModel: `by viewModels()`; `by activityViewModels()` only to share state with `MainActivity`.
  - Keep the no-argument constructor. Pass values with `arguments` (a `newInstance` function), never constructor parameters.
  - In `MainActivity.onCreate`, add the first Fragment only when `savedInstanceState == null`, so rotation keeps the selected tab.
  - After a suspend call, use `context ?: return` / `view ?: return` instead of `requireContext()` / `requireView()`, because the Fragment can be gone.

## Card reading

- Reading → Review passes the raw Gemini JSON; Review parses it with `CardInfoParser`. The prompt is in `CardPrompt` (one constant).
- If Gemini fails or times out (20 s), Reading shows an ML Kit OCR + translation fallback (`OcrFallback`).
- If Gemini fails while the phone is offline, Reading also saves the scan with `PendingScanRepository.add()`. `TranslationRecovery` reads it again with `GeminiPendingReader` when the app is open and back online, then sends `TranslationEvents.done(pendingId)`. `MainActivity` collects `TranslationEvents.completed` and shows the notification (`NotificationHelper`). Saving the card in Review removes the pending scan.

## Data

- **Room is the main store** (`data/CardDatabase`, tables `cards` and `pending_scans`). Save, edit, favorite and delete work offline. Use `CardRepository` / `PendingScanRepository`; never call the DAOs from a Fragment.
- **Firestore is for sync** (`users/{uid}/cards/{cardId}`): `CardSync` uploads rows that are not `SyncState.SYNCED`, deletes `PENDING_DELETE` rows, and downloads missing cards. `AppOnlineTriggers` (started in `MainActivity.onStart`, stopped in `onStop`) runs the sync and the translation retry when the app opens and when the internet comes back. No background work.
- Card photos are copied to `filesDir/cards/`, pending scan photos to `filesDir/pending/`, voice notes to `filesDir/voice/`.
- Category values: `"Pokemon"`, `"Trainer"`, `"Energy"` (old cards may have `"NoCategory"`). Gemini's `cardKind` is one of `Pokemon`, `Item`, `Supporter`, `Stadium`, `Pokemon Tool`, `Basic Energy`, `Special Energy`.

## Pet

- `pet/PetCore` (object, implements `PetController`) holds the pet as a `StateFlow<PetState?>`. Game rules are pure functions in `PetRules`; every number is in `PetBalance`. Level and bonus are computed in `PetState`, never stored.
- Saved per account in SharedPreferences `pet_<uid>`. Every `PetCore` function checks the current uid first, so signing out never shows another account's pet.
- Time decay is applied before every action (no timer). `levelUps` is a `SharedFlow` with a buffer of 1: if the Pet tab is closed, the message is dropped.
- Sensors live in `MainActivity`: `StepSensorManager` → `PetCore.onStepsAdded`, `ShakeSensorManager` → `PetCore.onShake`, started in `onResume`, stopped in `onPause`. Steps count only while the app is open. `PetFragment` asks for `ACTIVITY_RECOGNITION` and calls `onFeed()` when the artwork is tapped.
- Set as Pet is on Card info, hidden when the card has no Pokédex number.

## Stack

- Kotlin, XML Views, View Binding, Material 3 (`Theme.CardDogam`). minSdk 26, targetSdk 37, AGP 9.4.1, Kotlin DSL, version catalog.
- Screen state that must survive rotation: a plain `ViewModel` with `StateFlow` (`ReadingViewModel`, `ReviewViewModel`, `CardDetailViewModel`). Collect with `repeatOnLifecycle(Lifecycle.State.STARTED)`.
- Firebase: AI Logic with `gemini-3.5-flash-lite` only, Firestore, Auth (anonymous, email, Google), App Check (enforced, debug provider in debug builds).
- Room 2.8.5 (KSP), Retrofit 3 + Gson for PokéAPI (`dictionary/`), Coil 2.7.0 for the pet artwork, Credential Manager + googleid for Google sign-in, ML Kit Document Scanner, Korean text recognition and translate.
- `firebase-auth` is pinned with `strictly 24.2.0` (a newer BoM version breaks the Kotlin build). Do not change it.
- Coroutines: `lifecycleScope` / `viewModelScope`, network / image / DB work on `Dispatchers.IO`. Use `Task.await()` for Firebase and ML Kit tasks.
- Add libraries only via `gradle/libs.versions.toml`, and only after asking.
- minSdk 26: version checks for newer APIs (e.g. `getParcelable`, `POST_NOTIFICATIONS`).
- Design: follow `DESIGN.md` (tokens, spacing, components). Light mode only.

## Owners — do not edit another member's files unless the user says so

- Seoha: Add card (`AddCardFragment`, `fragment_add_card.xml`, `ImageProcessor`, `ImageSizeCalculator`, `ReadingContract`), Home (`HomeFragment`, `fragment_home.xml`), `ScanCardTileService`, Pet screen (`PetFragment`, `fragment_pet.xml`), sensors (`pet/StepSensorManager`, `pet/StepCalculator`, `pet/ShakeSensorManager`, `pet/ShakeCalculator`), `NotificationHelper`, design system (`DESIGN.md`, `themes.xml`, `colors.xml`, `dimens.xml`, fonts)
- Soyeon: `MainActivity` + `MainContract` (navigation host), `CardDogamApplication`, Reading (`ReadingFragment`, `ReadingViewModel`, `GeminiPendingReader`, `CardPrompt`, `OcrFallback`), `CardInfo`, `CardInfoParser`, `CardInfoEditor`, `CardSearch`, Review (`ReviewFragment`, `ReviewViewModel`, `ReviewField`, `ReviewContract`), Login (`LoginFragment`, `LoginViewModel`), Pet Core (`pet/PetState`, `PetController`, `PetCore`, `PetBalance`, `PetRules`), `TranslationEvents`, `dictionary/`
- Michael: `data/` (Room, `CardRepository`, `CardSync`, `AppOnlineTriggers`, `PendingScan*`, `TranslationRecovery`, `NetworkStatus`, `VoiceNoteFiles`, mappers), Collection (`CollectionFragment`, `CardAdapter`, `item_saved_card.xml`), Card info (`CardDetailFragment`, `CardDetailViewModel`, `CardDetailContract`, `fragment_card_detail.xml`, `item_card_detail_*.xml`, `strings_card_detail.xml`), `CardTiltController`, `CardTiltMath`, `VoiceNoteController`, `SoundEffects`, `widget/`
- `strings.xml` is shared: add your own strings, do not edit others'.
- Shared code inside someone else's file belongs to the person who wrote it: Michael's save call inside `ReviewFragment`; Seoha's notification code (`handleTranslationCompleted`, notification permission) and Michael's `AppOnlineTriggers` calls inside `MainActivity`; Soyeon's Set as Pet code (`setAsPet`) and detail boxes and chips (`addHeader`, `addText`, `addLongRow`, `DetailChip`) inside `CardDetailFragment`; Soyeon's search and chip filter inside `CollectionFragment`.

## Don't touch

- App Check: `src/debug/`, `src/release/`, and the `AppCheckSetup.install()` line in `CardDogamApplication` (the same file also sets `TranslationRecovery.reader`; keep both lines).
- Never read, print, or commit `google-services.json`, `local.properties`, `mcp.json`, API keys, or debug tokens (see `.aiexclude`).

## Agent tools

- Skills: `.agents/skills/` — `gemini-card-reading` (Soyeon), `firestore-card-storage` (Michael).
- Project rules: `.idea/project.prompts.xml`. MCP: Stitch (`docs/agent-tools/mcp.redacted.json`, no keys).
- Keep code simple and readable — every member must be able to explain it without AI.
