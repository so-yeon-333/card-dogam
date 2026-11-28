# Card Dogam — Design System & Screen Flow

> **Status:** Final design system (Forest Green & Citrus direction with bundled Google Fonts: Hanken Grotesk & Manrope).
>
> **Reference:** `docs/design-reference/stitch/` (Stitch screens, `screen.png` and `code.html`), plus Card Dogam team architecture and feature plan. **Android implementation follows `AGENTS.md`.**

## 1. Product Focus & UX Principles

**Card Dogam helps users scan Korean Pokémon TCG cards, read and understand the information in English, review or correct the recognition result, keep a collection that works offline, and raise one of their Pokémon as a pet.**

- **Translation-first:** Readable card text and translation have priority over decorative features.
- **Review before save:** AI recognition can be wrong; every field can be checked and edited on Review before saving.
- **Clear actions:** Each screen exposes its main action (Scan / Gallery, Recognize, Save, Set as Pet).
- **Honest states:** Loading, offline ("We saved the photo"), errors, empty lists and saved states reflect real application behavior.
- **Saved translations, not completion tracking:** Show actual saved-card counts, not invented ratios.
- **Accessibility:** Readable Korean/English text, clear contrast, and sufficiently large touch areas.

## 2. Visual Direction & Typography

**Theme:** Light mode only (dark mode is out of scope). Restrained, clean Material 3 interface with Forest Green as the brand color and Citrus Yellow as a small accent. Large content surfaces stay light.

### Color tokens (`colors.xml`)

| Role | Token | HEX | Usage |
| --- | --- | --- | --- |
| Primary | `colorPrimary` / `forest_green` | `#245C48` | Main actions, selected state, toolbar, box titles |
| Primary dark | `forest_green_dark` | `#1B4839` | Text on pale green surfaces |
| Citrus accent | `citrus_yellow` | `#F2C94C` | Small highlights |
| Background | `app_background` | `#F7F8F2` | Main app background, app icon background |
| Surface | `white` | `#FFFFFF` | Cards, boxes, inputs |
| Primary text | `text_primary` | `#1E3028` | Titles, body text, attack damage |
| Secondary text | `text_secondary` | `#4E5F57` | Descriptions, hints, attack cost |
| Surface variant | `surface_variant` | `#ECEFE8` | Rule chip background |
| Pale green container | `pale_green_container` | `#D7ECE3` | Selected category, info strips, Attack chip background |
| Subtle outline | `outline_color` | `#C8D1CC` | Borders and separators |
| Ability chip | `chip_ability_background` / `chip_ability_text` | `#F8DCDC` / `#A12A2A` | Ability chip (red, like the 특성 label on real cards) |

### Typography — Bundled Google Fonts

OFL-licensed fonts bundled in `res/font/` (see `LICENSE-FONTS.md`):
- **Hanken Grotesk** (`@font/hanken_grotesk`): headlines, titles, prominent labels and buttons.
- **Manrope** (`@font/manrope`): body text and captions.
- Text styles: `TextAppearance.CardDogam.Headline`, `.Title`, `.BodyLarge`, `.BodyMedium`, `.BodySmall` (+ `.Secondary`), `.LabelLarge`, `.LabelMedium`.

### Spacing & shape (`dimens.xml`)

- Spacing: `space_4`, `space_6`, `space_8`, `space_12`, `space_16`, `space_24`, `space_32`.
- Corners: `card_corner_radius` 12dp (boxes, inputs, card image, chips), `card_corner_radius_small` 8dp. Outline: `stroke_width_1` 1dp.

## 3. App Shell (single Activity)

- **One Activity** (`MainActivity`) with one shared **App Bar** (Forest Green, white title, Up arrow on screens above the tabs) and a **Bottom Navigation** with three tabs: **Home · Collection · Pet**.
- **Add Card FAB** (Extended FAB, Forest Green) on Home and Collection only.
- **Account icon** in the App Bar (circular profile icon, `contentDescription="Account & Profile"`) opens `LoginFragment` on top of the tabs.
- **Edge-to-edge:** `MainActivity` applies the system bar insets once. While the bottom navigation is hidden (detail screens, login), the navigation bar height is added as bottom padding, so bottom buttons are never covered.
- **App icon:** three trading cards (pink, sky blue, yellow) behind an open dictionary showing "가" and "A", on the `app_background` cream. Adaptive + legacy + round (`mipmap-*`).

## 4. Screen Flow

```
Login (email / Google / guest)
   └→ Home ──tab── Collection ──tab── Pet
        │            │                 ↑
   Add card (FAB)   Card info ── Set as Pet
        │            │  └→ Edit → Review (saved card)
     Reading         └→ Delete (confirm)
        │  (Gemini; OCR fallback; offline → saved for later)
     Review → Save → Collection

Outside entry points: share an image → Add card · Quick Settings tile → Add card ·
favorites widget → Card info · "Card translation completed" notification → Review
```

| Screen | Main content |
| --- | --- |
| **Home** | "My collections" title, search box (opens Collection with the query), Pokémon collection card with the app icon thumbnail and the saved card count |
| **Add card** | Category radio cards **Pokémon / Trainer / Energy** (each lists what is in it, e.g. "Item, Supporter, Stadium, Pokémon Tool"), scan tip strip, Scan / Gallery buttons, photo preview, Recognize This Card / Choose Another Photo |
| **Reading** | Card photo, progress and status text. On failure: OCR fallback text (Korean + English), "Try Gemini again". Offline: "We saved the photo and will read it again" |
| **Review** | Card photo, names, Pokédex info, category, one box per field (tap to edit), Save (chime) or Save changes for a saved card |
| **Collection** | Count, search box, filter chips **All / Favorites / Pokémon / Trainer / Energy**, 3-column card grid (6 in landscape) with a favorite star |
| **Card info** | See §5 |
| **Pet** | Empty state ("No pet chosen yet" + Go to Collection) or: artwork (tap to feed), name, level, XP bar, Happiness and Fullness bars, total steps, bonus chip, step permission card. Level-up shows a Snackbar |
| **Login** | Email + password, Google sign-in, Continue as guest |

## 5. Reusable Components

- **Buttons**: *Primary* — Forest Green fill, white text, 12dp corners (`Widget.CardDogam.PrimaryButton`). *Secondary* — outlined, Forest Green stroke and text (`Widget.CardDogam.SecondaryButton`). Destructive actions (Delete) use the secondary style in `?attr/colorError`. Two related buttons share one row with equal widths (Edit | Delete, Record again | Play).
- **Input fields**: outline box (`Widget.CardDogam.TextInput`), 12dp corners.
- **Boxes**: white surface, 1dp `outline_color` border, 12dp corners (`Widget.CardDogam.SurfaceCard`). Used for Review fields, Card info sections, the Voice note and category radio cards.
- **Selection state**: a selected category card has the `pale_green_container` background and a 2dp Forest Green border.
- **Filter chips**: `Widget.CardDogam.FilterChip` (Manrope).
- **Card info detail chips**: small rounded tag before the box title — **Attack** (pale green / forest green), **Ability** (light red / red), **Rule** (surface variant / secondary text). Attack damage sits on the right of the title; the cost is one grey line under it (`Grass · Lightning · Metal`).

### Card info layout

1. Card image with rounded corners and no background; tilts in 3D with the gyroscope ("Tilt your phone to see the card in 3D").
2. English name (Headline) and Korean name.
3. **Set as Pet** (full width; hidden for cards without a Pokédex number).
4. One box per section: **Card** (label / value rows; Effect and Notes put the label above the text), each **Ability**, **Attack** and **Rule** (chip + title, full-width text).
5. **Voice note** box (status text, Record / Record again | Play).
6. **Edit | Delete** row.
