# Card Dogam — Design System & Screen Flow

> **Status:** Team design reference — Forest Green & Citrus direction approved for documentation. Visual implementation is scheduled **after core feature integration**. This document describes intended UI rules; it does not mean every Stitch screen or feature is already implemented.
>
> **Reference:** `stitch_card_dogam_android_ui (1).zip` (8 screens, each with `screen.png` and `code.html`), plus the Card Dogam team architecture and feature plan. **Android implementation must follow `AGENTS.md`.**
>
> **Important:** The bundled `verdant_vault/DESIGN.md` describes a different dark, collector/appraisal-oriented concept. It is not the source of truth for this app. The actual Stitch screens are visual references; their HTML/CSS is not app code.

## 1. Product Focus & UX Principles

**Card Dogam helps users scan Korean Pokémon TCG cards, read and understand the information in English, review or correct the recognition result, and revisit saved translations.**

- **Translation-first:** Readable card text and translation have priority over decorative collection features.
- **Review before save:** AI recognition can be wrong; distinguish verified and uncertain fields, and support corrections where implemented.
- **Clear actions:** Each screen should expose its main action, including Scan / Gallery, Review, Save and Reopen.
- **Honest states:** Loading, cancellation, errors, empty lists and saved states must reflect real application behavior.
- **Saved translations, not completion tracking:** Show actual saved-card counts, not invented ratios (such as `5/103`).
- **Accessibility:** Readable Korean/English text, clear contrast and sufficiently large touch areas.

## 2. Approved Visual Direction

**Theme:** Light, restrained, clean, approachable Material 3-inspired interface with Forest Green as the dominant brand color and Citrus Yellow as a small accent. Large content surfaces remain light. Do not redesign or recolor the Pokémon card artwork.

### Color tokens

| Role | Token suggestion | HEX | Usage |
| --- | --- | --- | --- |
| Primary | `colorPrimary` | `#245C48` | Main actions, selected state, brand identity |
| Citrus accent | `colorAccent` | `#F2C94C` | Selective highlights, small emphasis, supportive action |
| Background | `colorBackground` | `#F7F8F2` | Main app background |
| Surface | `colorSurface` | `#FFFFFF` | Cards, sheets, inputs |
| Primary text | `colorOnBackground` | `#1E3028` | Titles and body text on light areas |
| Secondary text | `colorOnSurfaceVariant` | `#4E5F57` | Secondary descriptions, hints |
| Subtle surface | `colorSurfaceVariant` | `#ECEFE8` | Muted blocks and disabled-like background (not actual state logic) |
| Subtle outline | `colorOutline` | `#C8D1CC` | Borders and separators |
| Dark green container | `colorPrimaryContainerDark` | `#1B4839` | Strong green content area |
| Pale green container | `colorSecondaryContainer` | `#D7ECE3` | Mild selected/informational surfaces |
| Error | `colorError` | `#BA1A1A` | Actual error messages |

**Usage rules**

- Prefer white text (`#FFFFFF`) on Forest Green and dark text (`#1E3028`) on Citrus Yellow.
- Citrus is an **accent**, not a second large background color. Avoid large yellow paragraphs or surfaces.
- Use labels/icons in addition to color for errors and status.
- Preserve contrast and card image fidelity. Avoid unnecessary gradients and strong visual effects.
- Apply these tokens **consistently across all Activities**; no screen-specific brown palette.

**Export cleanup:** Several Stitch `code.html` files still contain legacy brown theme declarations (for example `#8D4B00`) despite green visual overrides. These old declarations are **not approved tokens**. Implement using the table above, not by blindly copying the HTML/Tailwind theme.

### Typography — Android system font (confirmed)

Use the **Android default system sans-serif font**; do **not** import the Stitch fonts (Hanken Grotesk, Manrope) or bundle custom fonts. Let the OS provide appropriate Korean glyph fallback. Use Material 3 TextAppearance roles and Android `sp` for sizing.

| Material type role | Initial `sp` guide | Purpose |
| --- | --- | --- |
| `headlineLarge` | 28 | Main screen heading |
| `headlineMedium` | 24 | Major content heading |
| `titleLarge` | 22 | Section title |
| `titleMedium` | 16 | Card/section title |
| `bodyLarge` | 16 | Main instructions and translations |
| `bodyMedium` | 14 | Regular descriptions and card details |
| `labelLarge` | 14 | Buttons and interactive labels |
| `labelMedium` | 12 | Supporting labels |

These are **implementation starting points**, not pixel-exact values extracted from the Stitch HTML. Respect system font-scale accessibility settings; verify text wrapping on small screens. Do not hardcode a browser pixel size as Android `sp`.

### Spacing, shapes, components

- Use a simple spacing scale of **4 / 8 / 12 / 16 / 24 / 32 dp** as a consistent starting point; typical horizontal screen padding **16 dp**.
- Use consistent corners, approximately **8–12 dp** for cards and fields; pill shapes only for intentional chips/buttons.
- **Primary button:** Forest Green fill + white label. Example: Scan Card or Save.
- **Secondary button:** Light surface + green label/border. Example: Gallery, Cancel.
- **Selection:** Real mutually exclusive selection with a distinct checked state; support changing the selection.
- **Information cards:** White on soft ivory, gentle borders, minimal decoration.
- **Images:** Keep original card aspect ratio unless the user explicitly crops; do not hide card borders/text.
- **Progress indicators:** Communicate actual loading; never show fake AI certainty, timing or percentages.

## 3. Screen Flow & Technical Constraints

```text
Home → Add Card → Scanner / Gallery → Processed image Uri
                                          ↓
                                  Reading (loading)
                                          ↓
                                Card Review / Edit
                                          ↓
                                       Save
                                          ↓
                                Saved Cards / Game List
                                          ↓
                                  Card View / Reopen
```

- Kotlin, **XML Views + View Binding**. One `Activity` per screen. Navigate using **explicit `Intent`**; no new Fragments, Compose or Navigation library for design-matching purposes.
- **Add Card → Reading:** On successful image processing, navigate automatically. Pass both the processed `Uri` and selected category through `ReadingContract` extras.
- **Reading → Review:** Only after recognition/translation has produced a usable result; display real loading or failure states.
- **Review → Save:** Confirm success only after persistence succeeds. Save destination is determined by the team's current implemented flow.
- **Category distinction:** User-selected storage `category` is different from Gemini-inferred `CardInfo.cardKind`.
- **Bottom Navigation:** Some Stitch pages depict it. **Do not add it now**; it remains a visual proposal unless the team explicitly agrees on destinations and Activity routing.
- **Live Camera Translation Overlay:** Not in active scope due to technical blockers. Do not treat it as a required screen.

## 4. Screen Scope (What the Team Should Implement)

| Stitch folder | Purpose | Status for design adoption |
| --- | --- | --- |
| `card_dogam_home` | Scan entry, saved translation access, recent results | **Core visual reference** |
| `card_dogam_add_card_forest_green_citrus` | Category, Scanner, Gallery | **Core visual reference** |
| `card_dogam_reading_card_forest_green_citrus` | Gemini reading/loading/error | **Core visual reference** |
| `card_dogam_card_review_forest_green_citrus` | Recognized values, English translation, verification, save | **Core visual reference** |
| `card_dogam_edit_card_forest_green_citrus` | Correct recognized data | **Supporting proposal**; apply only to agreed/implemented edit capabilities |
| `card_dogam_card_view` | Reopen a saved translation | **Supporting reference**; remove appraisal/price/rarity emphasis |
| `card_dogam_game_collection_forest_green_citrus` | Stored cards/group list | **Supporting reference**; prioritize saved translation retrieval over completion tracking |
| `card_dogam_digital_card_binder` | Collectible binder experience | **Future concept only**; not required for MVP |

Stitch's grading, valuation, marketplace, completion ratio or binder-inspired labels are **visual mockups**, not approved features. Do not automatically implement them or modify the app data model to match them.

## 5. System Bars & Edge-to-Edge (Required Implementation Rule)

- Handle Android **Edge-to-Edge** layouts consistently across Activities.
- Use `WindowInsets` (`ViewCompat.setOnApplyWindowInsetsListener` or an equivalent appropriate pattern) to apply system bar spacing dynamically.
- Keep headers, actionable controls and essential content out of the status bar and navigation bar overlap areas.
- Do **not** fix overlap by hardcoding device-specific top/bottom offsets.
- Preserve intended base padding when applying insets; check that padding is not accidentally added twice.
- Follow the project's existing **ReadingActivity** and **AddCardActivity** patterns where appropriate, and verify the results on real devices and with font scaling.
- This section documents design/implementation guidance. The reported `AddCardActivity.kt` + `activity_add_card.xml` fix is **separate source-code work**, not a change made by this file. The reported Gradle build and unit-test passes do not substitute for an actual screen check.

## 6. Screen Behavior Guidelines

### Home
- Clear Scan/Add Card entry, not an unlabeled ambiguous `+`.
- Display actual saved translation count (once connected to Room), plus recent or saved cards when supported.
- Empty state explains how to scan the first card.

### Add Card
- Make Scan and Gallery distinct, clearly labeled actions.
- Use mutually exclusive category selection; let users change a choice.
- Unsupported `New category` explains the limitation rather than entering a broken flow.
- Scanning tip: avoid reflections, remove sleeves when helpful. Do not promise Gallery import **inside** ML Kit Scanner when disabled.
- Success → Reading; failure/cancel → remain in Add Card with helpful feedback.

### Reading
- Show actual processing progress without fabricated percentage values.
- Handle slow recognition, failure and cancellation. Do not enter Review with missing required information.

### Review / Edit
- Make recognized original text and English translation readable and distinguishable.
- Surface uncertainty and edits where already supported by the app.
- Saving is an explicit user action; show saved state only after DB confirmation.

### Saved Cards / Card View
- Revisit translations without running the full scan/recognition process again.
- Display real saved records and card art; no hardcoded demo statistics in released UI.
- Collection completion metrics, full binder gestures and market values are future options, not this document's core requirements.

## 7. Implementation Timing & Ownership

**Timing decision:** Document the system now; apply redesigned UI **after core feature integration** (Scan → Reading → Review → Save → Reopen). UI implementation should not disrupt the WIP flow.

**Owner boundaries per `AGENTS.md`:**
- **Seoha:** Home, Add Card; scanner, gallery and resizing.
- **Soyeon:** Reading, Card Review and Gemini recognition.
- **Michael:** Room DB, Repository and Game/Card List.

For implementation:
1. Check the current `AGENTS.md` and code before editing.
2. Use Android Studio Agent Mode for app development as required by the course.
3. Adapt Stitch visual concepts to Kotlin/XML; do **not** paste HTML or Tailwind as Android layout code.
4. Avoid modifying teammates' files without coordination.
5. Test `assembleDebug` and relevant tests, then **run each screen on an Android device/emulator**, especially insets, scrolling, category selection and navigation.
6. Compare with the corresponding Stitch `screen.png`; prefer consistency over pixel-perfect imitation when Android constraints differ.
7. Keep secrets and local configuration out of commits.

## 8. Decisions Recorded & Deferred Details

### Confirmed for this design document
- Forest Green `#245C48` + Citrus Yellow `#F2C94C`, with Soft Ivory `#F7F8F2` and Dark Forest `#1E3028`.
- **Android default system font**, not custom Stitch fonts.
- Core visual references: Home, Add Card, Reading, Card Review.
- Edit and Card View are supporting references; Binder is future-only.
- Existing multi-Activity + Intent structure stays; Bottom Navigation is not approved for immediate implementation.
- Edge-to-Edge and WindowInsets handling is a shared layout rule.
- Redesign implementation occurs after core feature integration.

### Adjust when the actual team functionality is finalized
- Exact destination after Save and the finalized category names.
- Which editable Review fields are implemented, rather than only designed.
- Whether supporting Card View or future Binder UI will actually ship.

---

**Provenance and limits:** The 8-screen Stitch ZIP supplies visual reference and sample HTML/CSS, not authoritative Kotlin/XML values. The palette and application direction above reflect the team's selected design direction; spacing and type sizes are implementation guides. This document alone changes **no app screens, source files or Stitch project**.
