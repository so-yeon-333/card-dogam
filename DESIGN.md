# Card Dogam — Design System & Screen Flow

> **Status:** Approved Design System (Forest Green & Citrus direction with bundled Google Fonts: Hanken Grotesk & Manrope).
>
> **Reference:** `stitch_card_dogam_android_ui (1).zip` (8 screens, `screen.png` and `code.html`), plus Card Dogam team architecture and feature plan. **Android implementation follows `AGENTS.md`.**

## 1. Product Focus & UX Principles

**Card Dogam helps users scan Korean Pokémon TCG cards, read and understand the information in English, review or correct the recognition result, and revisit saved translations.**

- **Translation-first:** Readable card text and translation have priority over decorative collection features.
- **Review before save:** AI recognition can be wrong; distinguish verified and uncertain fields, and support corrections where implemented.
- **Clear actions:** Each screen exposes its main action (Scan / Gallery, Review, Save and Reopen).
- **Honest states:** Loading, cancellation, errors, empty lists and saved states reflect real application behavior.
- **Saved translations, not completion tracking:** Show actual saved-card counts, not invented ratios.
- **Accessibility:** Readable Korean/English text, clear contrast, and sufficiently large touch areas.

## 2. Approved Visual Direction & Typography

**Theme:** Light mode is the official design standard. Restrained, clean, approachable Material 3-inspired interface with Forest Green as the dominant brand color and Citrus Yellow as a small accent. Large content surfaces remain light. (Dark mode support is out of scope for this release).

### Color tokens

| Role | Token suggestion | HEX | Usage |
| --- | --- | --- | --- |
| Primary | `colorPrimary` / `forest_green` | `#245C48` | Main actions, selected state, brand identity, toolbars |
| Citrus accent | `colorAccent` / `citrus_yellow` | `#F2C94C` | Selective highlights, small emphasis, supportive action |
| Background | `colorBackground` / `app_background` | `#F7F8F2` | Main app background |
| Surface | `colorSurface` / `white` | `#FFFFFF` | Cards, sheets, inputs |
| Primary text | `colorOnBackground` / `text_primary` | `#1E3028` | Titles and body text on light areas |
| Secondary text | `colorOnSurfaceVariant` / `text_secondary` | `#4E5F57` | Secondary descriptions, hints |
| Pale green container | `colorSecondaryContainer` / `pale_green_container` | `#D7ECE3` | Mild selected/informational surfaces, active category highlight |
| Subtle outline | `colorOutline` / `outline_color` | `#C8D1CC` | Borders and separators |

### Typography — Bundled Google Fonts (Hanken Grotesk & Manrope)

To match the authentic Stitch brand identity, we bundle open-source OFL-licensed Google Fonts locally in `res/font/`:
- **Hanken Grotesk** (`@font/hanken_grotesk`): Used for headlines (`headlineLarge`, `headlineMedium`), titles (`titleLarge`), and prominent labels/buttons.
- **Manrope** (`@font/manrope`): Used for body text (`bodyLarge`, `bodyMedium`, `bodySmall`) and supporting captions.

## 3. App Bar & Account Avatar

- **App Bar**: Forest Green background (`#245C48`) with white title and navigation/action items.
- **Profile / Account Entry**: Replaces the generic ACCOUNT text button with an accessible circular profile icon avatar (`contentDescription="Account & Profile"`), which opens the account screen (`LoginFragment`, shown on top of Home with an Up arrow).

## 4. Reusable Components & Selection States

- **Buttons**:
  - *Primary Button*: Forest Green fill (`#245C48`), white text and icon, 12dp rounded corners.
  - *Secondary Button*: Outlined style with Forest Green stroke and text (`#245C48`).
- **Input Fields**: Outline box style (`TextInputLayout`), 12dp corner radius, compact height (48dp).
- **Cards**: Surface white background (`#FFFFFF`), outline variant border (`#C8D1CC`), 12dp corner radius (`@dimen/card_corner_radius`).
- **Selection States**: Selected category cards in Add Card feature a distinct pale green container background (`#D7ECE3`) and 2dp Forest Green border (`#245C48`), accompanied by matching Forest Green radio button selection styling.

## 5. Screen Scope & Future Application

- **Approved Baseline**: Home and Add Card screens currently implement the approved visual system.
- **Future Application**: The same design system tokens, typography, and component styling will be systematically applied to Reading, Review, Game, and Database screens in subsequent integration steps without altering underlying functionality or feature scope.
- **Edge-to-Edge & WindowInsets**: Consistent handling via `ViewCompat.setOnApplyWindowInsetsListener` across Activities.
