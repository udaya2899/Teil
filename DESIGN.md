---
name: "Teil"
description: "Munich '72 pictogram design system for a calm, shame-free shared household chore app on Android."
colors:
  ink-navy: "#17304D"
  deep-navy: "#102A43"
  sky-band: "#6CB4E4"
  sky-tile: "#2D7DB5"
  sky-soft: "#E2F1FA"
  meadow-tile: "#3B8F46"
  meadow-soft: "#E3F2E5"
  member-orange: "#F29A2E"
  warm-notice: "#FDEFD9"
  member-lilac: "#5C3FA8"
  munich-white: "#FFFFFF"
  slate-navy: "#455E7A"
  silver-band: "#C7CBCE"
  hairline: "#DDE2E6"
  nav-surface: "#EEF3F7"
  nav-indicator: "#B9DDF5"
  surface-container-low: "#F6F9FB"
  surface-container-high: "#E4ECF2"
  surface-container-highest: "#D9E3EC"
  night-navy-ground: "#0F2033"
  night-navy-surface: "#162B42"
  night-navy-surface-low: "#132539"
  night-navy-surface-high: "#1E3752"
  night-navy-surface-highest: "#264463"
  night-sky-band: "#1C4666"
  night-silver-band: "#253E57"
  night-hairline: "#29435E"
  night-nav-surface: "#13263B"
  night-nav-indicator: "#245478"
  night-ice-ink: "#EBF3FA"
  night-muted-ice: "#9FB6CC"
  night-primary: "#88C7EE"
  night-meadow-tile: "#6EC479"
  night-meadow-soft: "#163433"
  night-sky-soft: "#193752"
  night-orange: "#F5AA4C"
  night-lilac: "#C9BAF0"
typography:
  display-small:
    fontFamily: "Rubik, sans-serif"
    fontSize: "36px"
    fontWeight: 700
    lineHeight: "42px"
    letterSpacing: "-0.5px"
  headline-large:
    fontFamily: "Rubik, sans-serif"
    fontSize: "30px"
    fontWeight: 700
    lineHeight: "36px"
    letterSpacing: "-0.25px"
  headline-medium:
    fontFamily: "Rubik, sans-serif"
    fontSize: "24px"
    fontWeight: 700
    lineHeight: "30px"
    letterSpacing: "0px"
  headline-small:
    fontFamily: "Rubik, sans-serif"
    fontSize: "20px"
    fontWeight: 500
    lineHeight: "26px"
    letterSpacing: "0px"
  title-large:
    fontFamily: "Rubik, sans-serif"
    fontSize: "20px"
    fontWeight: 700
    lineHeight: "26px"
    letterSpacing: "0px"
  title-medium:
    fontFamily: "Rubik, sans-serif"
    fontSize: "18px"
    fontWeight: 500
    lineHeight: "24px"
    letterSpacing: "0px"
  title-small:
    fontFamily: "Rubik, sans-serif"
    fontSize: "15px"
    fontWeight: 500
    lineHeight: "21px"
    letterSpacing: "0px"
  body-large:
    fontFamily: "Rubik, sans-serif"
    fontSize: "17px"
    fontWeight: 400
    lineHeight: "24px"
    letterSpacing: "0px"
  body-medium:
    fontFamily: "Rubik, sans-serif"
    fontSize: "15px"
    fontWeight: 400
    lineHeight: "22px"
    letterSpacing: "0px"
  body-small:
    fontFamily: "Rubik, sans-serif"
    fontSize: "13px"
    fontWeight: 400
    lineHeight: "18px"
    letterSpacing: "0px"
  label-large:
    fontFamily: "Rubik, sans-serif"
    fontSize: "16px"
    fontWeight: 500
    lineHeight: "20px"
    letterSpacing: "0px"
  label-medium:
    fontFamily: "Rubik, sans-serif"
    fontSize: "13px"
    fontWeight: 500
    lineHeight: "18px"
    letterSpacing: "0px"
  label-small:
    fontFamily: "Rubik, sans-serif"
    fontSize: "12px"
    fontWeight: 500
    lineHeight: "16px"
    letterSpacing: "0px"
rounded:
  none: "0px"
  pictogram-tile: "4px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "24px"
  pill: "26px"
  pill-lg: "28px"
spacing:
  xs: "4px"
  sm: "8px"
  md: "12px"
  base: "16px"
  gutter: "20px"
  section: "24px"
  hero-y: "26px"
components:
  button-primary:
    backgroundColor: "{colors.ink-navy}"
    textColor: "{colors.munich-white}"
    typography: "{typography.label-large}"
    rounded: "{rounded.pill}"
    padding: "14px 28px"
    height: "52px"
  button-outlined:
    backgroundColor: "{colors.munich-white}"
    textColor: "{colors.ink-navy}"
    typography: "{typography.label-large}"
    rounded: "{rounded.pill}"
    padding: "14px 24px"
    height: "52px"
  fab-log:
    backgroundColor: "{colors.member-orange}"
    textColor: "{colors.deep-navy}"
    rounded: "{rounded.lg}"
    size: "56px"
  chip-capacity:
    backgroundColor: "{colors.munich-white}"
    textColor: "{colors.ink-navy}"
    typography: "{typography.label-large}"
    rounded: "{rounded.xl}"
    padding: "10px 16px"
    height: "48px"
  chip-filter:
    backgroundColor: "{colors.munich-white}"
    textColor: "{colors.ink-navy}"
    typography: "{typography.label-medium}"
    rounded: "{rounded.sm}"
    padding: "8px 16px"
    height: "48px"
  chip-filter-selected:
    backgroundColor: "{colors.nav-indicator}"
    textColor: "{colors.deep-navy}"
    typography: "{typography.label-medium}"
    rounded: "{rounded.sm}"
    padding: "8px 16px"
    height: "48px"
  input-outlined:
    backgroundColor: "{colors.munich-white}"
    textColor: "{colors.ink-navy}"
    typography: "{typography.body-large}"
    rounded: "{rounded.sm}"
    padding: "16px"
  nav-bar:
    backgroundColor: "{colors.nav-surface}"
    textColor: "{colors.slate-navy}"
    typography: "{typography.label-medium}"
  tilt-band:
    backgroundColor: "{colors.sky-band}"
    textColor: "{colors.deep-navy}"
    typography: "{typography.label-large}"
    rounded: "{rounded.none}"
    padding: "14px 20px"
  flat-pictogram-row:
    backgroundColor: "{colors.munich-white}"
    textColor: "{colors.ink-navy}"
    typography: "{typography.title-medium}"
    rounded: "{rounded.none}"
    padding: "14px 20px"
    height: "72px"
  pictogram-tile-hero:
    backgroundColor: "{colors.meadow-tile}"
    textColor: "{colors.munich-white}"
    rounded: "{rounded.pictogram-tile}"
    size: "120px"
  pictogram-tile-row:
    backgroundColor: "{colors.meadow-tile}"
    textColor: "{colors.munich-white}"
    rounded: "{rounded.pictogram-tile}"
    size: "44px"
---

# Design System: Teil

## Overview

**Creative North Star: "Munich '72 Pictogram Signage"**

Teil borrows Otl Aicher's 1972 Munich visual discipline—removing red and pure black so a crowded space feels calm and welcoming—and applies it to a neurodivergent household. Instead of a productivity checklist of identical rows and checkboxes, every household round reads first as a crisp, kind-coded geometric pictogram plaque on an uncluttered white or Olympic Night Navy field.

The interface is built for passing glances under low executive function: one sky-blue header band announces where you are and how close to level the household sits, one hero round dominates the viewport with thumb-height Claim and Pass actions, and an architectural silver band separates secondary rows below. Every surface is flat. There are no drop shadows, no gradients, no scoreboards, no streaks, and no red urgency states anywhere in the app.

Because Teil runs natively on Android (Jetpack Compose + Glance widgets), the Munich '72 visual world sits comfortably inside Material 3 navigation, bottom sheets, snackbars, and Material You home-screen widget shells—marrying disciplined Swiss-German signage with tactile Android ergonomics.

**Key Characteristics:**
- **Zero red, zero pure black:** Ink Navy (`#17304D`) anchors light typography and actions; Olympic Night Navy (`#0F2033`) anchors dark mode; warm Olympic Orange (`#F29A2E`) handles notices and M3 error slots without alarm.
- **Pictogram-first recognition:** Authored 48×48 geometric glyphs inside crisp `4dp` Meadow Green (physical) and Sky Blue (cognitive) plaques make chores readable before a single word is parsed.
- **Flat architectural bands:** Full-bleed color bands (`SkyBand`, `SilverDividerBand`, `physicalTint`, `cognitiveTint`, `warmNotice`) and `1dp` hairlines organize screens with zero cards, zero shadows, and zero gradients.
- **Non-numeric fairness:** Household balance is expressed as two adjoining member color bands (`TiltBand`) with an external equilibrium notch, and chore weight appears as three geometric dots (`WeightDots`)—never points, percentages, or totals.
- **Sensory-adaptive motion:** Flat horizontal slides and completion color sweeps use standard decelerate easing (`FastOutSlowInEasing`, zero bounce) and snap or crossfade cleanly when Calm profile or Android's Remove Animations setting is active.

## Colors

An optimistic, daylight-first geometric palette rooted in Otl Aicher's Munich '72 color fields, paired with an Olympic Night Navy dark theme that preserves full legibility without ever dropping to pure black. *(Values in frontmatter are normative; Android uses the same hex values in `Color.kt` and `Theme.kt`. Compared to the initial direction contract, Ink Navy, Meadow Tile, and Sky Tile were deepened in the build so white pictograms and primary text meet contrast cleanly.)*

### Primary
- **Ink Navy** (`#17304D`, `colors.ink-navy`): Light-mode Material 3 `primary`, primary body/heading text (`onBackground`, `onSurface`), filled pill button background, and outlined button stroke (`outline`). In dark mode, primary shifts to **Night Primary** (`#88C7EE`, `colors.night-primary`) with **Night Navy Ground** (`#0F2033`) foreground ink.
- **Deep Navy** (`#102A43`, `colors.deep-navy`): High-contrast ink placed over saturated light bands—header title and tilt labels on `SkyBand`, active nav/chip labels on `NavIndicator`, plus icon/text on `MemberOrange` and `WarmNotice`.
- **Munich Sky Band** (`#6CB4E4`, `colors.sky-band`): Edge-to-edge top app bar band (`TeilHeaderBand`) across all four destinations. Dark mode deepens to **Night Sky Band** (`#1C4666`, `colors.night-sky-band`) with **Night Ice Ink** (`#EBF3FA`).
- **Munich Sky Tile** (`#2D7DB5`, `colors.sky-tile`): Solid plaque fill for cognitive chores (appointments, admin, noticing, keeping Teil current) paired with pure white glyphs. Dark mode lightens to `#6CB4E4` (`NightSkyTile`) with `#0F2033` glyphs.
- **Munich Sky Soft** (`#E2F1FA`, `colors.sky-soft`): Light-mode `cognitiveTint` and `primaryContainer`. Used for `CostReactionBanner`, the fortnightly Check-in band, selected `CapacityOptionRow` background, sustained-capacity notice, and cognitive completion sweeps. Dark mode uses **Night Sky Soft** (`#193752`, `colors.night-sky-soft`).

### Secondary
- **Munich Meadow Tile** (`#3B8F46`, `colors.meadow-tile`): Solid plaque fill for physical chores (dishes, kettle, plants, laundry, floor, bins) and Material 3 `secondary`, paired with pure white glyphs. Dark mode lightens to **Night Meadow Tile** (`#6EC479`, `colors.night-meadow-tile`) with `#0F2033` glyphs.
- **Munich Meadow Soft** (`#E3F2E5`, `colors.meadow-soft`): Light-mode `physicalTint` and `secondaryContainer`. Used for the Ledger Weekly Recap band and physical completion sweeps. Dark mode uses **Night Meadow Soft** (`#163433`, `colors.night-meadow-soft`).

### Tertiary
- **Munich Orange** (`#F29A2E`, `colors.member-orange`): Member slot 1 color in `TiltBand` and Household member squares; also the Log `FloatingActionButton` container, Quick Log widget "Other" pill, and Material 3 `tertiary` / `error` slot (replacing red). Paired with **Deep Navy** (`#102A43`) ink. Dark mode shifts to **Night Orange** (`#F5AA4C`, `colors.night-orange`) with `#0F2033` ink.
- **Munich Warm Notice** (`#FDEFD9`, `colors.warm-notice`): Light-mode `warmNotice`, `tertiaryContainer`, and `errorContainer`. Used for the body-doubling `RoundsInvitationBand` on the Rounds screen.
- **Munich Lilac** (`#5C3FA8`, `colors.member-lilac`): Member slot 2 color in `TiltBand` and Household member squares, paired with pure white ink in light mode. Dark mode lightens to **Night Lilac** (`#C9BAF0`, `colors.night-lilac`) with `#0F2033` ink.

### Neutral
- **Munich White** (`#FFFFFF`, `colors.munich-white`): Primary light-mode ground (`background`, `surface`, `surfaceContainerLowest`), `CapacityChip` pill surface, `ReactionButton` surface, `TiltBand` frame stroke, and glyph ink on saturated light tiles.
- **Slate Navy** (`#455E7A`, `colors.slate-navy`): Light-mode `onSurfaceVariant` for metadata, estimated minutes, secondary descriptions, `WeightDots`, and unselected navigation icons. Dark mode uses **Night Muted Ice** (`#9FB6CC`, `colors.night-muted-ice`).
- **Munich Silver Band** (`#C7CBCE`, `colors.silver-band`): Full-bleed `8dp` horizontal zone separator (`SilverDividerBand`) dividing hero content from secondary rows and distinct screen sections. Dark mode uses **Night Silver Band** (`#253E57`, `colors.night-silver-band`).
- **Munich Hairline** (`#DDE2E6`, `colors.hairline`): `1dp` horizontal divider (`outlineVariant`) separating sibling `FlatPictogramRow` items, proposals, and unselected option borders. Dark mode uses **Night Hairline** (`#29435E`, `colors.night-hairline`).
- **Munich Nav Surface** (`#EEF3F7`, `colors.nav-surface`): Flat container fill for the bottom `NavigationBar` and tablet `NavigationRail` (`surfaceVariant`, `surfaceContainer`). Dark mode uses **Night Nav Surface** (`#13263B`, `colors.night-nav-surface`).
- **Munich Nav Indicator** (`#B9DDF5`, `colors.nav-indicator`): Active pill fill for navigation items, selected `FilterChip` items on Rounds and Household, and active `SegmentedButton` tabs in `QuickLogSheet`. Dark mode uses **Night Nav Indicator** (`#245478`, `colors.night-nav-indicator`).
- **Surface Container Steps (Light / Dark):** Subtle blue-tinted neutrals for quiet embedded blocks like `CheckInBlock`—Light: `#F6F9FB` (`low`), `#E4ECF2` (`high`), `#D9E3EC` (`highest`); Dark: `#132539` (`low`), `#162B42` (`default`), `#1E3752` (`high`), `#264463` (`highest`).
- **Olympic Night Navy Ground** (`#0F2033`, `colors.night-navy-ground`): Dark-mode `background`, `surface`, and dark ink placed onto lightened dark-mode tiles and buttons. **Night Ice Ink** (`#EBF3FA`, `colors.night-ice-ink`) serves as primary dark-mode text.

### Named Rules
**The Zero-Red, Zero-Black Rule.** Red (`#FF0000` family) and pure black (`#000000`) are absent from every token, including Material 3 `error` and dark mode. Warnings or attention states use warm Olympic Orange (`#F29A2E`) and Navy ink; dark surfaces rest on Olympic Night Navy (`#0F2033`).

**The Kind-Coded Tile Rule.** Physical chores always live on Meadow Green (`#3B8F46` light / `#6EC479` dark) and cognitive chores always live on Sky Blue (`#2D7DB5` light / `#6CB4E4` dark). Never swap tile hues for urgency, priority, or status.

**The Widget Material You Rule.** Glance home-screen widgets (`NextUpWidget`, `QuickLogWidget`) adopt the user's Android wallpaper palette via `GlanceTheme.colors` for outer shells and secondary surfaces, while keeping Munich '72 Meadow/Sky `4dp` pictogram plaques and the Orange Quick Log pill recognizable inside.

## Typography

**Display Font:** Rubik Bold (`R.font.rubik_bold`, fallback `sans-serif`)
**Body Font:** Rubik Regular & Medium (`R.font.rubik_regular`, `R.font.rubik_medium`, fallback `sans-serif`)
**Label Font:** Rubik Medium (`R.font.rubik_medium`, fallback `sans-serif`)

**Character:** A single geometric-humanist sans family in three bundled weights (`400`, `500`, `700`). Slightly rounded stroke terminals keep the voice warm and approachable while generous line heights (`1.17–1.47×`) and clear size steps reduce reading load for ADHD and dyslexia, holding cleanly up to `1.3×` system font scale.

### Hierarchy
- **Display Small** (`700`, `36sp`, line-height `42sp`, tracking `-0.5sp`): The single hero chore name in `NextUpHero` on the Now screen.
- **Headline Large** (`700`, `30sp`, line-height `36sp`, tracking `-0.25sp`): Focus Mode single-step prompt and calm empty/paused state titles (`CalmStateBlock`).
- **Headline Medium** (`700`, `24sp`, line-height `30sp`): Top app bar screen titles inside `TeilHeaderBand` ("Teil", "Rounds", "Ledger", "Household") and modal bottom sheet titles (`RoundDetailSheet`, `QuickLogSheet`, `CapacitySheet`, `CheckInSheet`).
- **Headline Small** (`500`, `20sp`, line-height `26sp`): Own contribution title inside the Ledger confirmation sheet.
- **Title Large** (`700`, `20sp`, line-height `26sp`): Major section headings on Rounds, Ledger, and Household (e.g., "Claimed", "Ready when you are", "Weekly recap", "Members", "Proposals").
- **Title Medium** (`500`, `18sp`, line-height `24sp`): Primary row titles in `FlatPictogramRow`, `RoundsInvitationBand`, `CapacityOptionRow`, `CheckInBlock`, and Household member/proposal titles.
- **Title Small** (`500`, `15sp`, line-height `21sp`): Secondary sub-headers inside banners and sheets (`CostReactionBanner` prompt, `FocusModeContent` step counter, `QuickLogSheet` field labels, `TogetherSwitchRow`).
- **Body Large** (`400`, `17sp`, line-height `24sp`): Hero metadata line (`5 min · Ready since morning`), Weekly Recap copy, Round step labels, empty states, and Check-in guidance.
- **Body Medium** (`400`, `15sp`, line-height `22sp`): Row subtitles, capacity option descriptions, proposal summaries, and sheet helper text.
- **Body Small** (`400`, `13sp`, line-height `18sp`): Low-emphasis helper hints (proposal expiry countdown, step-change agreement note, shared-work split hint).
- **Label Large** (`500`, `16sp`, line-height `20sp`): Primary/outlined button text, `CapacityChip` text, `TiltBand` member names and equilibrium status, `ReactionButton` labels, and "See all rounds" link.
- **Label Medium** (`500`, `13sp`, line-height `18sp`): Bottom `NavigationBar` labels, `RoundsScreen` `FilterChip` labels, and Household member capacity status.
- **Label Small** (`500`, `12sp`, line-height `16sp`): Compact metadata floor; never go smaller than `12sp`.

*(Glance widgets use Android system sans-serif via Glance `TextStyle` at `18sp` Bold for round title, `16sp` Bold for widget header, `14sp` Bold for the Orange pill, and `13sp` Regular/Medium for metadata and quick-log tile labels.)*

### Named Rules
**The Direct Heading Rule.** Every section and hero heading speaks directly in plain sentence case—never place an uppercase eyebrow, category kicker, or decorative pre-label above a headline.

**The Zero-Scoreboard Copy Rule.** Typography never displays point totals, streak counts, overdue stamps, or partner sum comparisons. Metadata stays to short, calm fragments (`5 min · Ready since morning`, `Nearly level`, `Leaning Alex`).

## Layout

Screens use a single-column vertical flow composed of full-bleed architectural bands rather than nested cards. The canonical horizontal screen gutter is `20dp` (`16dp` on horizontally scrolling filter chip rows and embedded sheet blocks). Vertical spacing follows a `4dp` base grid: `2dp–6dp` inside tightly coupled label pairs, `10dp–14dp` between sibling controls or header sub-rows, `18dp–22dp` between logical groups, and `26dp` vertical padding around `NextUpHero`.

- **Viewport discipline (Now screen):** `TeilHeaderBand` sits flush at the top with `statusBarsPadding()` and `20dp × 14dp` padding. `NextUpHero` immediately follows with a `120dp` pictogram tile, hero headline, metadata line, and thumb-height Claim/Pass buttons. A full-bleed `8dp` `SilverDividerBand` separates at most two secondary `FlatPictogramRow` items (`alsoReadyRounds`), plus a "See all N rounds" `TextButton` when more than three rounds are open.
- **FAB clearance:** Scrollable screens that show the Log FAB (`NowScreen`, `RoundsScreen`) and `HouseholdScreen` reserve `96dp–104dp` of bottom `Spacer` height so the lowest row or link never sits trapped beneath the FAB; `LedgerScreen` reserves `48dp`.
- **Adaptive navigation (`600dp` breakpoint):** `TeilAppContent` inspects `BoxWithConstraints`. Below `600dp`, navigation renders as a bottom `NavigationBar`. At `600dp` and wider (tablets/foldables), navigation switches to a left-hand `NavigationRail` (`fillMaxHeight`) beside the `Scaffold`.
- **Accessible touch targets:** Every interactive control enforces a minimum `48dp` touch height (`heightIn(min = 48.dp)`), stepping up to `52dp` for primary hero/sheet actions and `ReactionButton`s, `56dp` for Focus Mode's full-width primary action, and `72dp` minimum height for `FlatPictogramRow`.
- **Glance widgets:** `NextUpWidget` uses `16dp` padding inside a `24dp` rounded shell with a `52dp` pictogram tile and a two-button bottom row (`10dp` gap). `QuickLogWidget` uses `14dp` padding, a top bar pairing status text with a `48dp`-tall Orange pill, and three equal-width `QuickLogTile` columns (`8dp` gap, `36dp` pictogram tiles).

## Elevation & Depth

Teil is strictly flat. There are **no drop shadows, no ambient glows, no gradients, and no Material tonal elevation tints** on persistent chrome (`FloatingActionButtonDefaults.elevation(0.dp)`, `NavigationBar(tonalElevation = 0.dp)`).

Visual hierarchy and separation come entirely from four flat architectural mechanisms:
1. **Solid color bands:** `skyBand` anchors the top header; `navSurface` anchors the navigation bar/rail; `physicalTint`, `cognitiveTint`, and `warmNotice` highlight recap, reaction, check-in, and invitation zones edge-to-edge.
2. **Architectural silver bands:** Full-width `8dp` `SilverDividerBand` bars separate major vertical regions without boxing content into cards.
3. **Hairline rules & structural strokes:** `1dp` `hairline` dividers (inset `20dp` horizontally) separate list rows; `1.5dp` `surface` frames lift `TiltBand` cleanly off `skyBand`; `1.5dp` `outline` strokes define secondary pill buttons; `2dp` `primary` strokes mark the active `CapacityOptionRow`.
4. **Native modal scrims:** Material 3 `ModalBottomSheet` (`RoundDetailSheet`, `QuickLogSheet`, `CapacitySheet`, `CheckInSheet`, and Ledger's own-entry confirmation sheet) is the sole layered elevation surface, opening straight to expanded state (`skipPartiallyExpanded = true`) on `MaterialTheme.colorScheme.surface`.

### Named Rules
**The Flat Field Rule.** Never add drop shadows, gradients, or card elevation to lists, heroes, headers, or the FAB. When two regions need separation, use a `SilverDividerBand` (`8dp`), a `1dp` hairline, or a soft tint band (`physicalTint` / `cognitiveTint` / `warmNotice`).

## Shapes

Form language contrasts razor-crisp architectural squares for signage with soft, thumb-friendly pills for human actions (`Shape.kt`):

- **Zero radius (`0dp`):** Edge-to-edge bands (`TeilHeaderBand`, `SilverDividerBand`, `FlatPictogramRow`, `TiltBand` frame and color segments, Household `28dp`/`12dp` member swatches).
- **Crisp plaque corners (`4dp`, `extraSmall` / `PictogramTileShape`):** Reserved exclusively for `PictogramTile` across all sizes (`120dp` hero, `72dp` focus mode, `64dp` detail sheet, `52dp` ledger sheet & Next Up widget, `44dp` flat rows, `36dp` Quick Log widget).
- **Small corners (`8dp`, `small`):** Material 3 `FilterChip` and `OutlinedTextField` geometry.
- **Medium corners (`12dp`, `medium`):** Embedded interactive or callout blocks (`ReactionButton`, `CapacityOptionRow`, `CheckInBlock`, sustained-capacity notice, `QuickLogTile` in Glance widget).
- **Large corners (`16dp`, `large`):** Square-rounded Log `FloatingActionButton` (`56dp`).
- **Extra-large corners (`24dp`, `extraLarge`):** `CapacityChip`, secondary `48dp` pill buttons (`Join`, `Agree`, `Start check-in`, `Invite`), and Glance widget outer containers (`24dp`).
- **Full action pills (`26dp–28dp`):** Primary `52dp` (`26dp` radius) and Focus Mode `56dp` (`28dp` radius) filled and outlined action buttons.

### Authored Pictogram Geometry (`TeilPictograms.kt`)
All iconography is custom-drawn via Compose `Canvas` and single-source Munich '72 vector drawables (`picto_*`, `teil_logo.xml`) shared between Compose and Glance—never raw system emoji or mixed third-party icon packs:
- **Brand mark (`teil_logo.xml`, `TeilLogoPlaque`, adaptive `ic_launcher`):** A Munich '72 geometric `≈` ("approximately equal") mark constructed strictly from `0°` horizontal flats and `45°` diagonals (`butt` caps, `miter` joins, zero curves or shadows), expressing approximate, forgiving balance. On the Android adaptive launcher icon (`108×108` viewport, centered cleanly inside the `66dp` safe zone), Deep Navy (`#102A43`, `6.48:1` contrast) sits on a flat Munich Sky Band (`#6CB4E4`) field with a dedicated single-colour `ic_launcher_monochrome.xml` layer for Material You themed icons. In-app, `TeilLogoPlaque` frames `teil_logo.xml` (`78%` glyph scale) inside a `4dp`-cornered plaque (`30dp` in `Now`'s `TeilHeaderBand`, `36dp` at the top of the tablet `NavigationRail`).
- **Chore pictograms (`ChorePictogramGlyph`):** Drawn on a `48×48` unit grid scaled to `72%` of the enclosing `PictogramTile` (`size * 0.72f`). Geometry uses horizontal, vertical, and `45°` lines (`StrokeCap.Square`, `StrokeJoin.Miter`), rectangles, and pure circles. Covers 10 household chores (`KETTLE`, `DENTIST`, `PLANTS`, `DISHES`, `LAUNDRY`, `KEEP_TIDY`, `MAIL`, `GROCERIES`, `FLOOR`, `BIN`) plus two modular fallbacks (`PHYSICAL_DEFAULT` 4-cell grid, `COGNITIVE_DEFAULT` sun/idea circle).
- **Capacity glyphs (`CapacityGlyph`):** Drawn on a `16×16` grid using distinct silhouettes so color is never the sole indicator: solid circle (`Full`), half-filled circle (`Low`), twin vertical bars (`Paused`).
- **Navigation & utility glyphs:** `NavDestinationGlyph`, `PlusGlyph`, and `CheckGlyph` sit on a `24×24` grid with square caps and miter joins (`2.1u–2.8u` stroke); `NavDestinationGlyph` toggles between stroked outline (unselected) and solid fill (selected).
- **Cost reaction glyphs (`CostReactionGlyph`):** Drawn on a `24×24` grid as minimal circular faces (smile, flat line, downturned curve) replacing raw emoji in `CostReactionBanner`.
- **Weight dots (`WeightDots`):** `34dp × 10dp` horizontal trio of `3.5dp`-radius circles (`12dp` center-to-center); filled circles equal chore weight (`1`, `2`, or `3`), remaining circles render with a `1.5dp` stroke.

### Named Rules
**The 4dp Plaque Rule.** Every chore pictogram sits inside a `4dp`-cornered solid square tile (`PictogramTileShape`) at `72%` glyph scale, whether it is `120dp` in the hero or `36dp` on the home screen. Never render chore pictograms bare without their kind-coded plaque.

**The Dual-Coded Glyph Rule.** Status indicators (Capacity, Weight, Navigation state) always pair distinct geometry with text or color so every state remains unambiguous under color vision deficiency.

## Components

Tactile, low-friction controls that pair generous Android touch targets with flat Munich '72 color fields.

### Buttons
- **Shape:** Full pill (`26dp` radius at `52dp` height; `24dp` radius at `48dp` height; `28dp` radius at `56dp` height in Focus Mode).
- **Primary (`Button`):** `Ink Navy` (`#17304D`) container with `Munich White` (`#FFFFFF`) `labelLarge` text (`Night Primary` `#88C7EE` / `Night Navy Ground` `#0F2033` in dark mode). Hero padding is `28dp` horizontal, `14dp` vertical. Used for Claim, Done, Agree, Start check-in, and sheet submit actions.
- **Outlined (`OutlinedButton`):** Transparent/surface background, `1.5dp` `outline` border (`1.2dp` at `55%` alpha for tertiary sheet actions like Invite Together / Skip), `24dp` horizontal × `14dp` vertical padding. Used for Pass, Steps, Release, Keep, and non-binding alternatives.
- **Text (`TextButton`):** Minimum `48dp` height, zero container fill. Used for progressive disclosure ("See all N rounds", "Focus mode", "Propose a change to steps", "Someone outside did it").
- **Log FAB (`FloatingActionButton`):** `56dp` square-rounded (`16dp` radius), `Member Orange` (`#F29A2E`) container, `Deep Navy` (`#102A43`) `24dp` `PlusGlyph`, `0dp` elevation across all states. Visible only on Now and Rounds.
- **Segmented control (`SingleChoiceSegmentedButtonRow`):** Used in `QuickLogSheet` (`Chore` / `Ad-hoc` / `Notice`). Active segment fills with `navIndicator` (`#B9DDF5`) and `onNavIndicator` (`#102A43`).

### Chips
- **CapacityChip:** `48dp`-tall pill (`24dp` radius) on `surface` (`#FFFFFF` light / `#0F2033` dark) inside `TeilHeaderBand`, with `16dp × 10dp` padding, `16dp` `CapacityGlyph`, `8dp` gap, and `labelLarge` text ("Full", "Low", "Paused").
- **FilterChip:** `48dp` minimum height, `8dp` radius, `labelMedium` text. Selected state fills with `navIndicator` (`#B9DDF5`) and `onNavIndicator` (`#102A43`) on Rounds filters (`All`, `Quick`, `Physical`, `Cognitive`) and Household sensory profile (`Calm`, `Balanced`, `Lively`).

### Cards / Containers
Teil intentionally avoids elevated cards for lists and feeds. Content lives in flat full-width bands or hairline-separated rows:
- **FlatPictogramRow:** Full-width flat row (`>= 72dp` height, `20dp × 14dp` padding, `16dp` gap) pairing a `44dp` `PictogramTile`, `titleMedium` name + `bodyMedium` subtitle, optional `WeightDots` trailing slot, and an inset `1dp` `hairline` divider (`20dp` horizontal margin) between siblings.
- **SilverDividerBand:** Full-width `8dp` solid `silverBand` (`#C7CBCE` light / `#253E57` dark) separating major screen zones.
- **Tinted notice bands:** Full-bleed edge-to-edge bands with `20dp` horizontal padding and `16dp–20dp` vertical padding: `CostReactionBanner` (`cognitiveTint`), `RoundsInvitationBand` (`warmNotice`), Ledger Weekly Recap (`physicalTint`), and Household Check-in (`cognitiveTint`).
- **Embedded option/info blocks:** `12dp` radius containers used inside sheets—`CapacityOptionRow` (`16dp` padding, `cognitiveTint` + `2dp` `primary` border + `CheckGlyph` when selected; `surface` + `1dp` `hairline` when unselected), `ReactionButton` (`52dp` tall, `surface` + `1dp` `hairline`), and `CheckInBlock` (`surfaceContainerLow`, `16dp` padding).
- **ModalBottomSheet:** Full-expanded (`skipPartiallyExpanded = true`), `surface` container, `20dp` horizontal padding, `navigationBarsPadding()`, `24dp` bottom padding.

### Inputs / Fields
- **OutlinedTextField:** Material 3 outlined style (`8dp` radius, `fillMaxWidth()`, `singleLine = true`) with floating label and plain placeholder, paired with `imePadding()` inside `QuickLogSheet` for Ad-hoc and Notice entry.
- **Switch:** Standard Material 3 `Switch` aligned right inside `TogetherSwitchRow` ("We did this together") and Household Pause toggle.
- **Checkbox:** Standard Material 3 `Checkbox` inside `48dp`-tall clickable step rows in `RoundDetailSheet` (`Role.Checkbox`).

### Navigation
- **TeilHeaderBand:** Full-bleed `skyBand` (`#6CB4E4` light / `#1C4666` dark) with `statusBarsPadding()` and `20dp × 14dp` padding. Top row holds `headlineMedium` title (prefixed on `Now` by the `30dp` `TeilLogoPlaque` with `10dp` gap) + `CapacityChip`; Now and Ledger append `TiltBand` `14dp` below.
- **Bottom NavigationBar (`< 600dp`):** Flat `navSurface` (`#EEF3F7`), `0dp` tonal elevation, four destinations (`Now`, `Rounds`, `Ledger`, `Household`) with `NavDestinationGlyph` (filled when active, stroked when inactive), `navIndicator` (`#B9DDF5`) active pill, and `labelMedium` labels.
- **NavigationRail (`>= 600dp`):** Left-docked `fillMaxHeight()` rail sharing identical `navSurface`, `navIndicator`, and glyph tokens.
- **Tab Transitions & Back Behavior:** Switching tabs slides `1/8` width along the horizontal shared axis (`220ms` in / `180ms` out, `FastOutSlowInEasing`) combined with fade (`180ms` / `140ms`). In `SensoryProfile.CALM` or when Android's `ANIMATOR_DURATION_SCALE == 0f`, transitions snap (`EnterTransition.None`). Pressing system Back from any non-Now tab returns to Now.
- **SnackbarHost:** Short-duration Material 3 snackbars anchored above the bottom bar; reversible actions (Claim, Pass, Done, Skip, Outside Help, Log, Remove Own Contribution) always include an `Undo` action.

### Signature Components
- **TiltBand:** Two adjoining horizontal member color bands (`13dp` tall inside a `16dp` container with a `1.5dp` `surface` border and `1.5dp` inset padding; each side clamped to `>= 0.15f` weight). Beneath sits a centered `2dp × 5dp` equilibrium tick (`70%` ink alpha) and a three-part label row: left `MemberTag` (`12dp` framed color swatch + name), centered plain status (`Nearly level` or `Leaning [Name]`), right `MemberTag`. Animates via `280ms` `FastOutSlowInEasing` (`0ms` when reduced motion is active). Merged accessibility semantics announce tilt state in plain language.
- **NextUpHero & Completion Sweep:** Full-width clickable hero (`20dp × 26dp` padding) featuring a `120dp` `PictogramTile`, `displaySmall` chore name, `WeightDots` + `bodyLarge` readiness line, optional `bodyMedium` suggestion hint, and two thumb-height `52dp` pill buttons (`Claim` + `Pass`, or `Done` + `Steps`/`Release` once claimed). Tapping `Done` triggers the signature completion sweep: a full-bleed `physicalTint` or `cognitiveTint` band wipes left-to-right across the hero (`300ms` `FastOutSlowInEasing`, `320ms` settle) before committing; in Calm profile or when system animations are disabled, it crossfades over `100ms` (`120ms` settle) with zero lateral sweep.
- **Glance Home-Screen Widgets:** `NextUpWidget` (one-tap `Done` / `Pass` cycling via Glance `FilledButton` and `OutlineButton` alongside a `52dp` `4dp`-radius pictogram tile) and `QuickLogWidget` (three one-tap `QuickLogTile` shortcuts with `36dp` `4dp`-radius plaques plus a `48dp` Orange "Other" pill deep-linking directly into `QuickLogSheet`).

## Do's and Don'ts

### Do:
- **Do** code every chore pictogram tile by kind: Meadow Green (`#3B8F46` light / `#6EC479` dark) for physical work and Sky Blue (`#2D7DB5` light / `#6CB4E4` dark) for cognitive work, inside a `4dp`-cornered square at `72%` glyph scale.
- **Do** separate major vertical zones with full-bleed `8dp` `SilverDividerBand` bars or soft tint bands (`#E3F2E5`, `#E2F1FA`, `#FDEFD9`), and separate sibling rows with `1dp` inset `hairline` rules (`#DDE2E6`).
- **Do** use Ink Navy (`#17304D`) on white in light mode and Ice Ink (`#EBF3FA`) on Olympic Night Navy (`#0F2033`) in dark mode—never pure black (`#000000`).
- **Do** pair shape with color on every status glyph (`CapacityGlyph`, `WeightDots`, `NavDestinationGlyph`) and keep interactive controls at `>= 48dp` height (`52dp` on primary hero/sheet actions).
- **Do** gate all lateral motion (tab shared-axis slide, `TiltBand` adjustment, completion color sweep) behind `rememberReduceMotion(sensoryProfile)` so both `SensoryProfile.CALM` and Android's `ANIMATOR_DURATION_SCALE == 0f` get instant snaps or gentle crossfades with zero bounce.
- **Do** use Teil's fixed non-shaming vocabulary (`chore`, `step`, `round`, `ready when you are`, `weight`, `cost`, `claim`, `pass`, `skip`, `tilt`, `contribution`, `ledger`) and attach an `Undo` snackbar to reversible actions.
- **Do** keep Material You (`GlanceTheme.colors`) shells on Glance home-screen widgets while retaining `4dp` Munich '72 pictogram plaques inside them.

### Don't:
- **Don't** introduce red anywhere in the palette, including Material 3 `error` states, destructive confirmations, or due-window indicators—use Olympic Orange (`#F29A2E`) or neutral Ink Navy instead.
- **Don't** add drop shadows, gradients, blur glass, or card wrappers around list rows, hero sections, headers, or the FAB.
- **Don't** place uppercase eyebrows, category kickers, or badge counters above headings or on navigation tabs.
- **Don't** display numeric point totals, percentages, debt balances, streaks, or "overdue" labels on `TiltBand`, `LedgerScreen`, or widgets.
- **Don't** render raw system emoji for cost reactions or chore icons; use the authored Compose `Canvas` geometric glyphs (`TeilPictograms.kt`) and matching vector drawables.
- **Don't** show a wall of chores on `NowScreen`; cap the viewport to one hero round plus at most two secondary rows below the silver band.
- **Don't** use spring or bounce animations anywhere; motion stays strictly linear-axis with `FastOutSlowInEasing`.
