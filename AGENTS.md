# AGENTS.md — Card Dogam

Android app that reads Korean Pokémon TCG cards and shows the game information in English.

## Screen flow

Home → Add card (choose category, scan or gallery) → Reading (Gemini reads the photo) → Card Review → Save → Game (card list)

- One Activity per screen, move with `Intent`. No Fragments / Navigation (not covered in class yet).
- Add card → Reading: use `ReadingContract` (image `Uri`, JPEG max 768px via FileProvider; category extra will be added).
- Reading → Review: a `CardInfo` object. Fields follow the team's "CardInfo Fields — WIP Version" (see the `gemini-card-reading` skill).

## Stack

- Kotlin, XML Views, View Binding, Material 3 theme (`Theme.CardDogam`). No Compose.
- Firebase AI Logic with `gemini-3.5-flash-lite` only. ML Kit Document Scanner. Room for saving.
- Add libraries only via `gradle/libs.versions.toml`, and only after asking.
- minSdk 26: use version checks for newer APIs (e.g. `getParcelableExtra`).

## Code rules

- Network, image and DB work off the main thread (`lifecycleScope` + `Dispatchers.IO`).
- Log errors with `Log.e(TAG, "...", e)`. Never swallow exceptions. Rethrow `CancellationException`.
- User-facing text goes in `strings.xml`.
- No hardcoded colors or sizes — use the theme. Design details will come from `DESIGN.md`.
- Keep code simple and readable — every member must explain it without AI.

## Owners

- Seoha: scan, gallery, resize, `ReadingContract` · Home, Add card · `DESIGN.md`
- Soyeon: Gemini → `CardInfo`, `CardPrompt` · Reading, Card Review
- Michael: Room DB, Repository, save · Game (card list)

Do not edit another member's files unless the user says so.

## Don't touch

- App Check: `src/debug/`, `src/release/`, `CardDogamApplication`.
- Never read, print, or commit `google-services.json`, `local.properties`, `mcp.json`, API keys, or debug tokens.

## Agent tools

- Skills: `.agents/skills/` (one folder per skill).
- MCP: Stitch. Shared copy without keys: `docs/agent-tools/mcp.redacted.json`. Real keys stay in each member's Android Studio settings.
- Project rules: `.idea/project.prompts.xml`.

## Workflow

- Plan first and wait for "go" (see project rules).
- `assembleDebug` must build after changes. Run the unit tests if you changed tested code.
- Finish by listing new and changed files. New files must be `git add`-ed.
