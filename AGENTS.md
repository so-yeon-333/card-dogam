# AGENTS.md — Card Dogam

Android app that reads Korean Pokémon TCG cards and shows the game information in English.

## MUST (check every one before you finish)

1. Plan first, then STOP and wait for "go". Edit only the files in the plan.
2. Edit the CURRENT file. Never rewrite a whole file from memory or from an old version. Keep code you were not asked to change exactly as it is (especially other members' code, e.g. the Save button in `ReviewActivity`).
3. No `!!`. Use `?: return`, `?.let`, or a null check.
4. No hardcoded text, colors or sizes in code or layouts: text → `strings.xml`, sizes → `dimens.xml` (`space_4/8/12/16`), colors → theme attributes (`?attr/colorPrimary`, `?attr/colorOnSurfaceVariant`).
5. Every `catch`: rethrow `CancellationException` first, then `Log.e(TAG, "...", e)`. Never swallow exceptions. For timeouts use `withTimeoutOrNull`, not `withTimeout`.
6. Keep LF line endings. Do not reformat lines you did not change.
7. After editing: run `assembleDebug` and the unit tests, list every new and changed file with one line about what changed, and `git add` new files.

## Screen flow

Home → Add card (category, scan or gallery) → Reading (Gemini reads the photo) → Card Review (check / edit) → Save → Game (card list)

Home and the other main tabs are Fragments inside `MainActivity` (bottom navigation).

- Main tabs use a bottom navigation bar: `MainActivity` hosts the tab Fragments with a `BottomNavigationView` and `supportFragmentManager` transactions. No Navigation component, no Compose.
- Every other screen (Add card, Reading, Review, Card info, Login) stays one Activity, opened with `Intent` and a `*Contract` object (`ReadingContract`, `ReviewContract`, `GameContract`).
- Fragment rules:
  - View Binding: create it in `onViewCreated` with `XxxBinding.bind(view)`. If you keep it in a field, make the field nullable and set it to `null` in `onDestroyView`. Never write `_binding!!` (MUST 3).
  - Collect flows with `viewLifecycleOwner.lifecycleScope` + `viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED)`, not the Fragment's own `lifecycleScope`.
  - ViewModel: `by viewModels()`; `by activityViewModels()` only to share state with `MainActivity`.
  - Keep the no-argument constructor. Pass values with `arguments` (a `newInstance` function), never constructor parameters.
  - In `MainActivity.onCreate`, add the first Fragment only when `savedInstanceState == null`, so rotation keeps the selected tab.
  - After a suspend call, use `context ?: return` / `view ?: return` instead of `requireContext()` / `requireView()`, because the Fragment can be gone.
- Reading → Review passes the raw Gemini JSON; Review parses it with `CardInfoParser`.
- If Gemini fails or times out (20 s), Reading shows an ML Kit OCR + translation fallback (`OcrFallback`).

## Stack

- Kotlin, XML Views, View Binding, Material 3 (`Theme.CardDogam`).
- Screen state that must survive rotation: a plain `ViewModel` (`ReadingViewModel` with `StateFlow`, `ReviewViewModel`). Collect with `repeatOnLifecycle(Lifecycle.State.STARTED)`.
- Firebase AI Logic with `gemini-3.5-flash-lite` only. Cloud Firestore + Anonymous Auth for saving. Michael is adding Room for offline saving — do not add Room code unless the prompt asks for it.
- Retrofit 3 + Gson for PokéAPI (`dictionary/`). ML Kit: Document Scanner, Korean text recognition, translate.
- Coroutines: `lifecycleScope` / `viewModelScope`, network / image / DB work on `Dispatchers.IO`. Use `Task.await()` for Firebase and ML Kit tasks.
- Add libraries only via `gradle/libs.versions.toml`, and only after asking.
- minSdk 26: version checks for newer APIs (e.g. `getParcelableExtra`).
- Design: follow `DESIGN.md` (tokens, spacing, edge-to-edge insets on every screen).

## Design System & Integration Rules (Step 1/5)

- Use `DESIGN.md` as the official design standard for the app (light mode is the official design standard; dark mode support is out of scope for now).
- Protect the currently implemented Home and Add Card colors, typography, spacing, layout, and component styling as approved baseline screens.
- Apply the same design system to Reading, Review, Game, Database, etc., in future steps.
- Design system application and screen redesign are separate tasks.
- Changing hardcoded values to resources or theme attributes must not alter actual screen appearance and behavior.
- User-facing text must go to `strings.xml`, common spacing to `dimens.xml`, and theme-dependent colors to appropriate theme attributes.
- Do not mechanically replace layout special values like `0dp` or logical constants needed for calculation.
- Perform diff, build, test, and required screen comparisons before/after edits.
- Teammate-owned files can be included in integration cleanup scope where necessary, while preserving ownership boundaries and collaboration rules.

## Owners — do not edit another member's files unless the user says so

- Seoha: `AddCardActivity`, `ImageProcessor`, `ImageSizeCalculator`, `ReadingContract`, `MainActivity` (Home), `ScanCardTileService`, `DESIGN.md`
- Soyeon: `ReadingActivity`, `ReadingViewModel`, `CardPrompt`, `CardInfo`, `CardInfoParser`, `OcrFallback`, Review files (`ReviewActivity`, `ReviewViewModel`, `ReviewField`, `ReviewContract`), `dictionary/`
- Michael: `data/` (`CardRepository`, `CardInfoMapper`, `SavedCard`), `GameActivity`, `GameContract`, `CardAdapter`
- Shared code inside someone else's file (e.g. Michael's save call inside `ReviewActivity`) belongs to that person.

## Don't touch

- App Check: `src/debug/`, `src/release/`, `CardDogamApplication`.
- Never read, print, or commit `google-services.json`, `local.properties`, `mcp.json`, API keys, or debug tokens.

## Agent tools

- Skills: `.agents/skills/` — `gemini-card-reading` (Soyeon), `firestore-card-storage` (Michael).
- Project rules: `.idea/project.prompts.xml`. MCP: Stitch (`docs/agent-tools/mcp.redacted.json`, no keys).
- Keep code simple and readable — every member must be able to explain it without AI.
