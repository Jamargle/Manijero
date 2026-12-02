# Design Direction — Olive Grove Assistant

## Scope and authority

Use this guide for shared UI design and Spanish user-facing copy. Feature behavior belongs in its
spec; architecture and source-set boundaries belong in `ARCHITECTURE.md`; implementation and
verification status belong in `PROGRESS.md` and `docs/validations/`.

Stitch mockups reference archive is indexed in [`design-references/README.md`](design-references/README.md). The shared app's palette is the Stitch token palette, with two documented accessibility corrections; the values are recorded below. The launcher icon is an identity asset, not a UI reference.

### Reference designs and adoption rules

- Treat screen PNGs and HTML under `design-references/stitch/` as visual inspiration, not production-ready Compose or a source of truth for product behavior.
- The winning palette is the `colors:` token block in the front matter of `stitch/manijero_design_system/DESIGN.md` (light) and `stitch/manijero_design_system_dark_mode/DESIGN.md` (dark). Those are the values the exported screens were generated from. The prose colour names in the light export — deep olive `#385E39`, earth brown `#8C6239`, sun-baked amber `#D9A036`, limestone cream `#F4F1EA` — contradict that same file's token block and its screenshots; they are retained as provenance, not adopted.
- Two accessibility corrections are the only deviations from Stitch: `outlineVariant` `#C2C8BD` → `#757C71` in light and `#424942` → `#868E86` in dark. Stitch's values measure 1.63:1 and 1.97:1 against the page, and this repository gates non-text boundaries at 3:1. Every other role keeps its Stitch value verbatim. `scrim` `#000000` is the one role neither export defines.
- Stitch PRD/masterplan text is historical design input. Where it proposes behavior outside the current MVP (for example navigation or content not in the accepted contracts), existing product scope and approved feature specs take precedence.
- Screen references map to existing feature contracts rather than creating duplicate feature entries. See the archive index for the mapping and known gaps.

### Shared design system

`shared_design_system` defines paired roles in `shared/src/commonMain`, selected automatically with the common Compose system appearance signal. No appearance setting or platform theme fork exists. The constructors explicitly map every applicable Material 3 role plus the semantic caution, emphasis, and Ecológico chip colours; source values are in `ManijeroColors.kt`. Common previews cover light, dark, and enlarged text. Shape and spacing scales live in `ManijeroTokens.kt`.

**Shapes (Stitch V2, adopted 2026-11-08).** Colours are unchanged; only the shape scale follows the
Stitch V2 screens: `Small` 8 dp, `Medium` 16 dp (nested tiles), `Large` 24 dp (cards, callouts,
choice cards), `ExtraLarge` 32 dp (chat hero, empty state), `Field` 16 dp (Material `extraSmall`, so
every outlined text field and menu), and `Pill` for attribute chips, suggestion chips and the search
field. Chat bubbles are 24 dp with a tight 6 dp top corner on the speaker's side (`BubbleOwn` at the
end, `BubbleAssistant` at the start). Material buttons keep their default pill shape.

**Typography:** the app uses the Material 3 default typography, which resolves to the platform font. Stitch's Source Serif 4 / Source Sans 3 scale is not adopted: no custom family, scale, or bundled font asset is part of the design system.

**Palette status (2026-10-25).** The values below are the implemented palette: `design_token_refresh` applies them in `ManijeroColors.kt` and re-gates the contrast tests in both appearances. Earlier acceptance records keep their original values as history.

## Design intent

Design for people who may use apps only occasionally. Make the interface calm, familiar, practical,
and reassuring. Use everyday Spanish; make the next action obvious and explain agricultural or legal
terms. Never imply that an answer is legally definitive through confident visual treatment.

## Visual foundation

The palette is the Stitch agricultural system: deep olive primary, earth-brown secondary, plum tertiary in light mode and blue tertiary in dark mode, over a limestone-neutral family. Keep the values centralized; do not use raw colour literals in screens. The shared theme is the only implementation location for hex colours and maps them to Material 3 roles or semantic colours.

### Core tokens

The ten accepted token names keep their roles. Seven take the Stitch value; `primaryStrong`, `caution`, and `caution-surface` stay as accepted because Stitch has no emphasis or status roles. `surface` here means card and input surfaces, so it maps to `surfaceContainerLowest` (`#FFFFFF`), because Stitch's own `surface` equals `background`.

| Token | Light | Dark | Material role |
|---|---|---|---|
| `primary` (`olive-800`) | `#214624` | `#85A886` | `primary` |
| `primaryStrong` (`olive-900`) | `#263724` | `#CFE8CF` | no role; semantic emphasis |
| `canvas` | `#F9FAF4` | `#121612` | `background` |
| `surface` | `#FFFFFF` | `#0D100D` | `surfaceContainerLowest` |
| `text-primary` | `#1A1C19` | `#E1E3DF` | `onSurface` / `onBackground` |
| `text-secondary` | `#424940` | `#C2C8BF` | `onSurfaceVariant` |
| `border` | `#72796F` | `#8C948C` | `outline` |
| `caution` | `#704600` | `#FFD18A` | no role; semantic |
| `caution-surface` | `#FFF2D4` | `#4B350D` | no role; semantic |
| `danger` | `#BA1A1A` | `#FFB4AB` | `error` |

`outlineVariant` is a separate gated boundary token rather than one of those ten: light `#757C71`, dark `#868E86` — the corrected values. The shared theme is the only place in the repository allowed to declare a hex colour; screens read Material 3 roles or the `LocalManijeroSemanticColors` values instead. The launcher artwork (owner decision 2026-11-08) is the brand mark's olive branch in `#4E5A1E` on Stitch V2's `#F9D332`→`#9DB21E` gradient. Those three hex values live only in the launcher resources (`androidApp/src/main/res/drawable*/ic_launcher_*.xml` and the Desktop `app_icon.xml`); they are identity artwork, not palette tokens, and no screen may use them.

### Material role map

Stitch exports a complete Material 3 role set in both modes, so no role is left to a derived value. Roles are listed in pairs.

| Material roles | Light | Dark |
|---|---|---|
| primary / onPrimary | `#214624` / `#FFFFFF` | `#85A886` / `#0D1B0E` |
| primaryContainer / onPrimaryContainer | `#385E39` / `#ABD6A7` | `#283C29` / `#CFE8CF` |
| secondary / onSecondary / secondaryContainer / onSecondaryContainer | `#7E562E` / `#FFFFFF` / `#FDC796` / `#79512A` | `#D4C5A9` / `#382E1C` / `#4F422E` / `#F1E5CC` |
| tertiary / onTertiary / tertiaryContainer / onTertiaryContainer | `#602E40` / `#FFFFFF` / `#7B4557` / `#FEB7CC` | `#B8C5D6` / `#222D3B` / `#93A0B0` / `#2B3745` |
| background / onBackground; surface / onSurface | `#F9FAF4` / `#1A1C19`; `#F9FAF4` / `#1A1C19` | `#121612` / `#E1E3DF`; `#121612` / `#E1E3DF` |
| surfaceVariant / onSurfaceVariant / surfaceTint | `#E2E3DD` / `#424940` / `#416741` | `#333532` / `#C2C8BF` / `#ABD0AC` |
| inverseSurface / inverseOnSurface / inversePrimary | `#2F312D` / `#F1F1EB` / `#A7D2A3` | `#E3E3DE` / `#2F312E` / `#456648` |
| error / onError / errorContainer / onErrorContainer | `#BA1A1A` / `#FFFFFF` / `#FFDAD6` / `#93000A` | `#FFB4AB` / `#690005` / `#93000A` / `#FFDAD6` |
| outline / outlineVariant (corrected) / scrim | `#72796F` / `#757C71` / `#000000` | `#8C948C` / `#868E86` / `#000000` |
| surfaceBright / surfaceDim | `#F9FAF4` / `#DADAD5` | `#242C24` / `#1A201B` |
| surfaceContainerLowest / Low / Container / High / Highest | `#FFFFFF` / `#F3F4EE` / `#EEEEE9` / `#E8E9E3` / `#E2E3DD` | `#0D100D` / `#181E18` / `#202820` / `#2C362C` / `#384438` |

Light `background`, `surface`, and `surfaceBright` are the same `#F9FAF4`. Cards, inputs, and app bars that must read as raised therefore use `surfaceContainerLowest` (`#FFFFFF`) or the low/container family, never `surface`.

`outlineVariant` is the one documented deviation: `#757C71` and `#868E86` are the softest in-family values that still clear 3:1 on every light and dark surface. They sit close to `outline` (`#72796F` / `#8C948C`); that reduced separation is the deliberate cost of the accessibility gate.

Stitch also exports expressive `*Fixed` roles, which this Material version does not expose; they are not claimed as mapped. The Ecológico chip pair is exposed as the semantic `ecoContainer` / `onEcoContainer` values below because `primaryFixed` / `onPrimaryFixed` cannot be roles here.

### Manijero-only semantic colours

Stitch has no status or warning roles, so these four stay as accepted and are the only non-Stitch values in the system besides the two `outlineVariant` corrections: `caution`, `cautionSurface`, `onCaution`, and `primaryStrong`. They have no Material 3 role and are provided through `LocalManijeroSemanticColors`. `danger` is `colorScheme.error` and `border` is `colorScheme.outline`, so each value keeps a single source.

| Token | Light | Dark | Use |
|---|---|---|---|
| `caution` | `#704600` | `#FFD18A` | Uncertainty and limitations, always with text/icon |
| `cautionSurface` | `#FFF2D4` | `#4B350D` | Caution callout background |
| `onCaution` | `#FFFFFF` | `#3A2600` | Text/icon on filled caution |
| `primaryStrong` | `#263724` | `#CFE8CF` | Pressed state and strong emphasis (`olive-900`) |

There are no separate `earth`, `earthContainer`, `sun`, or `sunContainer` tokens. Stitch `secondary` (earth brown) and `tertiary` (plum in light, blue in dark) carry decorative and sectional accents; they must never be the only cue for caution, error, eligibility, or verification. `caution` and `danger` remain the only status hues.

### Land-attribute chips

Chip colours reuse Stitch role pairs rather than introducing new hues; every pair clears 4.5:1 with text.

| Chip | Light container / ink | Dark container / ink | Anchor pair |
|---|---|---|---|
| Secano | `#FDC796` / `#79512A` | `#4F422E` / `#F1E5CC` | `secondaryContainer` / `onSecondaryContainer` |
| Regadío | `#385E39` / `#ABD6A7` | `#283C29` / `#CFE8CF` | `primaryContainer` / `onPrimaryContainer` |
| Ecológico | `#C2EEBE` / `#002106` | `#C7ECC6` / `#02210A` | semantic `ecoContainer` / `onEcoContainer` |
| Neutral / `No lo sé` | `#E2E3DD` / `#1A1C19` | `#384438` / `#E1E3DF` | `surfaceContainerHighest` / `onSurface` |

Chips always carry text, never colour alone.

### Contrast contract

Common tests enumerate the intended readable text pairs (on-colour for primary, secondary,
tertiary, background, surface, surface-variant, tonal containers, inverse surface, error and error
container) at >=4.5:1, and non-text boundaries/icons (error against background, outline against
surface/background/surface-variant, outline-variant against background, surface, and every container
from lowest through highest plus `surfaceDim`, primary against surface) at >=3:1. Semantic tests also
check `caution` on `background` in light and on `surfaceContainerLowest` in dark, `caution` on
`cautionSurface` in both, `onCaution` on its filled caution colour, and every land-attribute chip
pair.

The ratios below are WCAG 2.x relative-luminance results calculated from the values above. The shared
theme tests assert them, so the test helper remains the gate, and any later value change must
recompute them.

Light:

- Text: `onSurface` on background/surface 16.35, on `surfaceContainerLowest` 17.16, on the container
  family 15.51 / 14.74 / 14.05 / 13.29, on `surfaceDim` 12.23. `onSurfaceVariant` on
  background 8.86, on `surfaceContainerLowest` 9.30, on the container family 8.41 / 7.99 / 7.61 /
  7.20, on `surfaceDim` 6.63.
- Brand: `onPrimary`/`primary` 10.68; `onPrimaryContainer`/`primaryContainer` 4.56;
  `secondary`/background 6.14; `onSecondary`/`secondary` 6.45;
  `onSecondaryContainer`/`secondaryContainer` 4.56; `tertiary`/background 10.20;
  `onTertiary`/`tertiary` 10.70; `onTertiaryContainer`/`tertiaryContainer` 4.54;
  `primaryStrong`/background 12.09.
- Status: `caution`/`cautionSurface` 7.37, /background 7.80, /`surfaceContainerLowest` 8.19;
  `onCaution`/`caution` 8.19; `error`/background 6.16, /`surfaceContainerLowest` 6.46,
  /`surfaceVariant` 5.00; `onError`/`error` 6.46; `error`/`errorContainer` 5.00;
  `onErrorContainer`/`errorContainer` 7.24.
- Tonal and inverse: `inverseOnSurface`/`inverseSurface` 11.59;
  `inversePrimary`/`inverseSurface` 7.75.
- Non-text: `outline`/background 4.28, /`surfaceContainerLowest` 4.49, /`surfaceVariant` 3.48;
  `outlineVariant`/background 4.10, /`surfaceContainerLowest` 4.31, /`surfaceContainerLow` 3.89,
  /`surfaceContainer` 3.70, /`surfaceContainerHigh` 3.53, /`surfaceContainerHighest` 3.33,
  /`surfaceDim` 3.07; `primary`/background 10.18; `primary`/`surfaceContainerLowest` 10.68 (chart bars); `error`/background 6.16.
- Land chips: 4.56 (Secano), 4.56 (Regadío), 13.33 (Ecológico), 13.29 (Neutral).

Dark:

- Text: `onSurface` on background/surface 14.14, on `surfaceContainerLowest` 14.82, on the container
  family 13.13 / 11.73 / 9.73 / 7.92, on `surfaceDim` 12.84. `onSurfaceVariant` on
  background 10.71, on `surfaceVariant` 7.26, on `surfaceContainerHighest` 6.00.
- Brand: `onPrimary`/`primary` 6.73; `primary`/background 6.91;
  `onPrimaryContainer`/`primaryContainer` 9.10; `secondary`/background 10.75;
  `onSecondary`/`secondary` 7.84; `onSecondaryContainer`/`secondaryContainer` 7.82;
  `tertiary`/background 10.44; `onTertiary`/`tertiary` 7.96;
  `onTertiaryContainer`/`tertiaryContainer` 4.55; `primaryStrong`/background 14.01.
- Status: `error`/background 10.76; `onError`/`error` 7.72; `error`/`errorContainer` 5.51;
  `onErrorContainer`/`errorContainer` 7.24; `caution`/`cautionSurface` 8.12;
  `caution`/`surfaceContainerLowest` 13.44; `onCaution`/`caution` 10.12.
- Tonal and inverse: `inverseOnSurface`/`inverseSurface` 10.20;
  `inversePrimary`/`inverseSurface` 5.02.
- Non-text: `outline`/background 5.86, /`surfaceContainerLowest` 6.13, /`surfaceVariant` 3.97; `outlineVariant`/background 5.42,
  /`surfaceContainerLowest` 5.68, /`surfaceContainerLow` 5.03, /`surfaceContainer` 4.49,
  /`surfaceContainerHigh` 3.73, /`surfaceContainerHighest` 3.03, /`surfaceDim` 4.92; `primary`/`surfaceContainerLowest` 7.24 (chart bars).
- Land chips: 7.82 (Secano), 9.10 (Regadío), 13.26 (Ecológico), 7.92 (Neutral).

Checks test the full listed pair set, not every mathematically possible combination of roles.

## Brand vectors and iconography

The identity layer is hand-authored vector XML under
`shared/src/commonMain/composeResources/drawable/`, drawn by thin wrappers in
`com.jamarglex.manijero.design`. Every vector is a single-colour mask, so one asset serves both
appearances. Names and geometry are fixed by
[`docs/specs/brand_vectors.md`](docs/specs/brand_vectors.md). The app shell uses the brand mark and
the empty-land state uses the decorative branch; any other screen adoption belongs to its feature
contract.

### Icon set

- Eighteen outline glyphs (`ic_arrow_up` and `ic_arrow_down`, decorative arrows for the campaña comparison sentence, added 2026-12-01, and the open/closed mark of a Cuaderno section header; `ic_settings`, a gear for the `Ajustes` tab, and `ic_more`, three dots
  for the top bar menu, both added 2026-11-08). `ic_edit`, `ic_delete` and `ic_chevron_down` were removed as unused (no screen draws them; add one back with the feature that needs it). A screen needing another glyph extends the inventory in its own feature
  instead of drawing a path inline.
- Geometry: 24 dp on a 24×24 viewport, 2 dp stroke, round caps and joins, no fill, content inside the
  2–22 dp safe area. Sizes: 24 dp default, 20 dp inline (`ManijeroIconSize.Default` / `Inline`); never
  stretched.
- `ManijeroIcon(resource, contentDescription, …)` is the only supported way to draw one. The
  description has no default, so each call site states whether the glyph carries meaning (`null` =
  decorative). Pair unclear icons with text; the wrapper adds no padding, touch target, or click
  handling — interactive icons go inside the consuming feature's `IconButton`.
- Tint: `LocalContentColor` by default. Do not hardcode a colour to express status; `caution` and
  `danger` stay the only status hues, and no icon alone conveys caution, error, eligibility, or
  verification.

### Brand mark and empty-state illustration

- `ManijeroBrandMark(modifier, size)`: line olive branch with two leaves and three olives (after the
  Stitch V2 line logo, owner decision 2026-11-08), `primary`, 32 dp default (28 and
  48 dp valid), no blur, no description or colour parameter. Identity only — never a check, seal,
  badge, or "verified" cue, and never applied to an answer, source, or land.
- `ManijeroOliveBranch(modifier, size)`: olive sprig on a circular `primaryContainer` halo painted in
  Compose, sprig `onPrimaryContainer`, 160–200 dp (180 dp default), decorative with no semantics node.
  The surface shows the text that explains the empty state.
- The gated pairs (`primary`/`background`; `onPrimaryContainer`/`primaryContainer`) cover the tints.

### Asset and tint policy

- Vectors carry no appearance colour: only `#000000` and `#00000000` literals, no `android:tint`,
  gradient, `aapt:attr`, clip path, or external reference, and only the XML subset Compose
  Multiplatform decodes on Android, Desktop, and iOS.
- No generated imagery, raster asset, icon font, `material-icons-*` dependency, or new token.
- Material Symbols conventions (Apache 2.0) inform the geometry; path data is original to the
  repository. The licence record is in the feature appendix.

## Shared component layer

`ui_component_library` defines the presentational blocks used by the shell and refreshed screens:
`ManijeroScreen`, `ManijeroCard`, `ManijeroSectionHeader`, `ManijeroCallout`, `ManijeroStatCard`,
`ManijeroBarRow` (a label, amount and decorative bar row for the Cuaderno charts, with an optional thinner `outline` bar and `antes …` line for a comparison),
`ManijeroEmptyState`, `ManijeroAttributeChip`, `ManijeroChoiceCard`, `ManijeroSearchField`,
`ManijeroDropdownField`, `ManijeroMeasureField`, and the navigation components
`ManijeroTopAppBar`, `ManijeroBottomNavigation` and `ManijeroNavigationRail`. They live under
`shared/src/commonMain/kotlin/com/jamarglex/manijero/design/` (navigation in `design/navigation/`),
are `internal`, preview-backed, and take every visible string, value, icon, selection and callback
as a parameter. The layer owns no copy, domain type, store, request or business rule and never reads
`Res.string`. The shell and refreshed chat, lands, and help surfaces use the components relevant to
them; feature specs own screen-specific behavior.

- **Page frame.** `ManijeroScreen` paints `background`, owns one vertical scroll, applies 24 dp
  horizontal padding below 840 dp and 40 dp from it, 32 dp vertical padding, and centres a 720 dp
  content column. It owns no window insets and no bars; `AppShell` is the single inset owner. An
  optional `topBar` slot mirrors `bottomBar` (same column and padding, 1 dp divider below, not
  scrolled).
- **Containers.** `ManijeroCard` has `Surface`, `Tonal`, `Outlined` and `Danger` tones (24 dp
  radius by default, a caller-chosen shape such as the 32 dp chat hero; 1 dp `outlineVariant` or `error` border where the tone defines one) and is never
  clickable: a caller puts its own button, link or choice row inside. `ManijeroSectionHeader` emits
  a real `heading()` only when asked. `ManijeroStatCard` is a borderless `Tonal` card and requires the caption that states what the
  value counts. `ManijeroEmptyState` pairs the decorative olive branch with a real heading, a plain
  explanation and one caller-supplied action.
- **Messages and attributes.** `ManijeroCallout` has `Info`, `Caution`, `Danger` and `Confirmation`
  tones, always an icon plus the caller's text, only its title-and-text block a polite live region,
  and an optional action slot that stays its own focusable node. `ManijeroAttributeChip` carries the
  four accepted chip pairs, always its own label, and no click or target.
- **Choices and fields.** One `ManijeroChoiceCard` is one radio option (`Role.RadioButton`,
  description merged into the announced name, error border, optional visible `supportingText` line);
  the consuming form owns the `selectableGroup`. `ManijeroSearchField` has a named 48 dp clear action and filters nothing;
  `ManijeroDropdownField` renders an exposed menu; `ManijeroMeasureField` is a decimal field with no
  parser. Validation, formatting and totals stay in the owning feature.
- **Navigation.** `ManijeroTopAppBar` is a flat `surfaceContainerLowest` bar with a 1 dp
  `outlineVariant` divider and no shadow: the 32 dp brand mark (identity, never status), the title,
  and an optional privacy action. From 840 dp the action is a `TextButton` with `ic_info` plus the
  visible label; below it an `IconButton` named by the caller's description. The fixed inventory has
  no shield, so the accessible name carries the meaning; a shield stays a later, visually reviewed
  asset change. `ManijeroBottomNavigation` and `ManijeroNavigationRail` keep every label visible,
  mark the selection with Material's indicator plus a heavier label (never colour alone), keep 48 dp
  targets, omit window insets, and resolve an out-of-range index to "nothing selected".
- **App shell (adopted 2026-10-25).** `AppShell` is the one frame around every destination: a
  `ManijeroTopAppBar` with the brand mark and the visible `Manijero` title; its only right-side
  control is a `⋮` menu button (`ic_more`, 48 dp, named `Más opciones`) shown on the `Asistente`
  screen only, whose menu holds `Privacidad y ayuda` and `Qué cubre la app` (owner decision
  2026-11-08; they are no longer chat footer links), the selected screen, and `ManijeroBottomNavigation` below 840 dp or
  `ManijeroNavigationRail` from 840 dp. With a cuaderno store injected the app opens on
  `Cuaderno` when its store is injected; otherwise it opens on `Mis terrenos` when available and on
  `Asistente` when neither store exists. Tabs run left to right as `Mis terrenos`, `Cuaderno`,
  `Asistente` and `Ajustes` (top to bottom on the rail; `Ajustes` replaced the
  `Ayuda` tab on 2026-11-08 and borrows `ic_help` until its own icon is chosen with the owner); the
  lands tab is omitted without a local land repository and the cuaderno tab without a local cuaderno
  store. Tabs are the only top-level navigation: top-level screens
  must not add another `Volver` or `Mis terrenos` route. **Top bar and tab bar follow the screen
  level.** On the four tab screens the top bar keeps the brand mark and
  `Manijero`, the tab bar (or rail) stays, and the screen adds no large title of its own where the
  selected tab already says where the person is (`Ajustes` has none). On every detail route (the
  land forms, `Quitar terreno`, `Borrar para siempre`, `Terrenos eliminados`, `Copia en un archivo`,
  `Campañas`, privacy, `Ayuda`, `Conexión` and the inspector) the tab bar and rail are hidden, the top bar shows
  an up arrow (`ic_back`, named `Volver`, 48 dp; it goes exactly where system back goes) and the
  screen's title as its one heading in place of the brand mark, and the screen does not repeat the
  title as a large heading in its content. The forms keep their own `Cancelar`, and the info screens
  keep their closing `Volver`. `Ajustes` (tab icon `ic_settings`) opens with the
  `Ayúdanos a mejorar` section (an
  outlined card with a real heading, one labelled switch row announced as a switch, and four plain
  lines: starts off, what is and is never kept, stays on until turned off, 30-day deletion), followed
  by whole-card buttons: `Copia en un archivo` (only with a local store and a file picker; it is no longer offered on
  `Mis terrenos`), `Campañas` (only with a local cuaderno store and a host clock), then `Ayuda`
  (always). `Ayuda`, `Copia en un archivo` and `Campañas` sit under the `Ajustes` tab; `Ayuda` can also be
  opened from the chat footer and the privacy notice. `Conexión` is a test-build-only detail route
  from `Ayuda`, has its own `Volver`, and back returns to `Ayuda`.
  Android system back returns `Mis terrenos` → `Cuaderno` when its store exists (otherwise
  `Asistente`), a land form → `Mis terrenos`,
  `Terrenos eliminados` → `Mis terrenos`, cuaderno lists and details → `Cuaderno`,
  `Copia en un archivo` → `Ajustes`, `Campañas` → `Ajustes`, a gasto form → `Gastos`,
  the `Borrar para siempre` confirmation → `Terrenos eliminados`,
  `Ajustes` → the tab it was opened from, `Ayuda` → where it was opened from (`Ajustes`, the chat or
  privacy), and privacy → the section it was opened from; it is not installed on the assistant tab, so the
  platform default applies. The shell is the **single** owner of the status bar, navigation bar,
  horizontal system-bar and ime insets; the bars and screens add none.
  Privacy remains reachable from the assistant's `⋮` menu and the help screen.
  `Mis terrenos` and `Cuaderno` add one `DAT` pill after the app title and before search/menu. It has
  a 48 dp minimum target, the long accessible name from `dat_link_open_description`, white-on-primary
  text (at least 4.5:1), and a primary-on-surface boundary (at least 3:1). With the pill present, the
  app title stays on one line and truncates before the pill. If the browser refuses the URL, a
  polite caution callout appears immediately under the top bar and clears after a successful retry.
  Detail routes have no pill; `Ayuda` keeps its explanatory DAT card, while `Aceituna entregada`
  ends at its own `Apuntar una entrega` action. See the [DAT access contract](docs/specs/dat_topbar_access.md).
- **Evidence.** The review-only `commonTest` gallery is captured at 1200×3000 dp and at 360 dp with
  2× text on both hosts; see `docs/screenshot-regression.md`.

## Layout and interaction

- Give each screen one primary action, with plain labels such as “Añadir terreno” and “Preguntar”.
  On `Mis terrenos` it is an extended floating action (`ic_add` plus the visible label, named
  `Añadir terreno`) in the bottom end corner above the tab bar, with clearance after the last row so
  it never covers a land; the empty state carries no second button. The land search is a magnifier
  button (`ic_search`, 48 dp, named `Buscar terreno`) at the end of the `Mis terrenos` top bar,
  always visible and never inside the `⋮` menu, shown only while lands are listed. Opening it turns
  the whole top bar into a close arrow (`Cerrar la búsqueda`) and the shared search field
  (`Buscar terreno`, with its clear action); closing it, by the arrow, system back or leaving the
  screen, clears the filter so the list is never filtered out of sight.
- Use a clear heading, short explanation, and predictable back/home navigation and action placement.
- Provide large mobile touch targets, comfortable Desktop pointer targets, keyboard operation, and
  visible focus. Essential instructions must not depend on hover.
- Pair unclear icons with text. Use progressive disclosure: ask for the land name and zone first,
  then collect only details that help answer a real question or tell similar lands apart.
- Confirm moving a land to `Terrenos eliminados` in plain language and identify the land. Permanent
  deletion from that list needs a separate confirmation; a restore action must be easy to distinguish.
- Preserve entered data after validation or recoverable network failures. Show response waiting
  state and a simple retry where appropriate.
- Do not communicate status through color alone.

## Assistant surface (adopted 2026-10-25)

`chat_screen_refresh` moved the assistant surface out of `App.kt` into `chat/` and adopted the shared
component layer. These rules are durable:

- **Frame and hero.** One `ManijeroScreen` (one scroll, 24/40 dp padding, 32 dp vertical padding,
  centred 720 dp column) and exactly one `heading()`: `¿En qué puedo ayudarte?` in
  `headlineMedium`. The hero is one `ManijeroCard(Tonal)` with the 32 dp decorative brand mark above
  the heading and the unchanged description in `bodyLarge`/`onSurfaceVariant`. The mark is identity,
  never a badge, date, status, greeting or answer cue. The hero shows only while the conversation is
  empty; afterwards a non-visual 1 dp heading node with the same text keeps the one heading.
- **Speakers.** Every transcript entry renders `Tú` or `Asistente` as visible text and stays one
  merged semantics node. A `Tú` entry is `primary`/`onPrimary`, end-aligned, at most 85 % of the
  column, and is never announced as a reply. An answered `Asistente` entry is an outlined neutral
  card on `surfaceContainerLowest`; citation numerals stay superscript and are not links.
- **Abstention and states.** A `Sin respuesta segura` entry keeps the `cautionSurface` container, the
  1 dp `caution` boundary, the `Asistente` label, the scope caption and the caution state label all
  inside one politely announced node; it adds no confident colour, check or "verified" cue. The
  working state is a neutral `surfaceContainerLow` notice, text only. A failure is a
  `ManijeroCallout(Danger)` whose `Reintentar` is its own sibling control, never a transcript entry.
- **Suggestions.** The three accepted example questions (and their title) show only while the
  conversation is empty, as full-width outlined cards (at least 64 dp, `ManijeroCard(Outlined)` look)
  with a decorative `ic_chat` (omitted from 1.5× text up, so words stay whole). They never truncate a question and only fill the composer; they never
  submit.
- **Composer (pinned, adopted 2026-11-08).** The composer is attached to the bottom of the screen
  through `ManijeroScreen`'s `bottomBar` slot: a 1 dp `outlineVariant` divider, the same centred
  column, and at most half the screen height with its own scroll, so 2× text never hides the
  transcript. The field keeps `Escribe tu pregunta`, the example placeholder, 1–5 lines, the 24 dp
  rounded shape and the over-limit message. Beside it on every width sits a round 56 dp filled
  send button (messaging-app style, owner decision 2026-11-08): `ic_send` with the accessible name
  `Preguntar`, disabled while blank, over the limit or submitting. It is the one icon-only primary
  action in the app; its name is still the plain verb.
- **Retention (`Ayúdanos a mejorar`, owner decision 2026-11-08).** Below the field, inside the
  pinned bar, sits one short row: the underlined label `Ayúdanos a mejorar` on the left, a separate
  link that opens `Ajustes`, and a switch on the right (its own 48 dp control, named `Ayúdanos a
  mejorar: guardar tus preguntas y respuestas`). The full explanation lives only in `Ajustes`. It is
  the same standing, off-by-default value as the `Ajustes` switch; turning it on never sends and
  sending keeps it. The row shows only while the choice is off: once on it is replaced by one
  centred `labelSmall`/`onSurfaceVariant` line, `Tus preguntas se guardan temporalmente` (plain
  text, not interactive), and the choice can only be turned off with the `Ajustes` switch.
- **Footer.** The privacy summary is always present at the end of the scrolling content. The
  `Privacidad y ayuda` and `Qué cubre la app` actions live in the top bar's `⋮` menu on this
  screen.
- **Land chooser.** The clarification chooser is an outlined card with the accepted title,
  explanation, one checkbox row per offered land (the box aligned with the land name inside a 48 dp
  target, the unchanged plain `LandDetails` below), and `Continuar`, enabled only after a selection.
  It shows nothing while the guarded local read is unresolved and the accepted fallback if no land
  matches; it never fabricates a land.
- **Welcome card.** Until dismissed, an outlined `ManijeroCard` sits above the hero (above the transcript once the hero is gone): a
  `titleMedium` title without heading semantics, four `bodyLarge` lines, and one `OutlinedButton`
  `Entendido`. It blocks nothing and pushes the hero down on compact screens.
- **Compact layout.** At 360×800 dp with both shell bars, the pinned field, send button and
  `Ayúdanos a mejorar` row (or, while on, its one-line reminder) are always on screen; the privacy summary needs a scroll below the
  suggestions (below the transcript once a question exists). With one answered question, the `Tú`
  entry, the answer's label, scope line and first lines are visible above the composer. At 2× text the pinned bar may reach its half-screen cap and scroll on its own.
- **Answer feedback row.** Every finished answer (`answered` or `abstained`) carries one quiet row
  directly below the card and its source cards and above `Inspeccionar`: two neutral outlined
  buttons, `Útil` and `No útil` (never filled, never the screen's primary action), each with its own
  accessible name (`Marcar esta respuesta como útil` / `… como no útil`), a 48 dp target and
  wrapping rather than clipping at 2× text. The row adds no icon, badge, checkmark or success/eco
  colour. The controls are disabled while the send is in flight; on success they are replaced by the
  single `bodyMedium`/`onSurfaceVariant` confirmation line `Gracias, tu respuesta nos ayuda a
  mejorar.` with nothing left to tap; on failure both stay enabled above the plain retry line
  `No se ha podido enviar tu valoración. Inténtalo otra vez.` The state is always stated in text or
  semantics, never colour alone. At 360×800 dp each answer's row pushes the composer one short row
  further down, a recorded compact limit of the accepted order rather than a hidden control.
- **Answer inspector (local test builds only).** An `Inspeccionar` `TextButton` sits below an
  answered or abstained entry (after its source cards) as its own focusable node, and opens the
  `Inspección de la respuesta` detail screen: one `heading()` title, a local-testing note, outlined
  cards for `Búsqueda`, each passage, `Redacción`, `Comprobación`, and `Resultado`, and `Volver`.
  State is plain text (`Comprobación superada: sí`); it adds no success colour, check, or icon.

## Help and privacy surfaces (adopted 2026-10-25)

`help_privacy_refresh` uses `ManijeroScreen` as the single scroll/frame owner for both informational
screens. Coverage topics and human help are neutral outlined cards; the existing limits are grouped
in a neutral informational callout, without adding warning or certainty meaning. Privacy sections use
the same outlined-card and semantic-heading treatment. Keep their resource copy and navigation
callbacks unchanged; the privacy shared-attribute list remains derived from its exhaustive mapping.
The visual grouping must not alter the distinction between device-local land records and attributes
that may accompany a question. See [the feature contract](docs/specs/help_privacy_refresh.md).
`Ayuda` also offers one full-width `TextButton` `Ver bienvenida` after the help card, which shows
the chat welcome card again, and ends with a `Volver` that returns to where it was opened from.

`Ayuda` closes its card stack with the `El DAT de la aceituna` card — outlined, one heading, two
short sentences in one paragraph, and one full-width 48 dp `Abrir la herramienta de la Junta` button —
between `Dónde pedir ayuda` and `Ver bienvenida`. It says what the DAT is and states that Manijero
does not fill it, sign it, or send it; the button only opens the Junta de Andalucía's official tool in
the browser, and a browser that cannot open shows one `Caution` line with the manual way in. The card
is not a coverage section and adds no destination. See the [DAT contract](docs/specs/dat_link.md).

## Direction B: conversation first, Cuaderno charts (owner decision 2026-12-01)

The owner chose direction B ("Conversación") from three explored directions. Audience note: mostly
20–50 years old plus some over 50, on Android and Desktop, all daily WhatsApp users, so the chat
follows messaging-app habits. The mockups are a private design canvas the owner reviewed
(`https://claude.ai/artifact/15B9NSjEEs9SDnC98N4A94`); they illustrate these rules and never
override a feature contract. What stays as it is: the palette, shapes, icon set and component layer;
the four tabs and their order; `Cuaderno` as the launch tab when its store exists; the round,
icon-only send button named `Preguntar`; the `Ayúdanos a mejorar` row under the chat field and in
`Ajustes`; and the fixed abstention wording that sends the person to their oficina comarcal agraria
or cooperativa. No "talk to a person" card is ever added. Each of the five features below has a
design brief in [`docs/design/direction-b/`](docs/design/direction-b/) (`<feature-id>.brief.md`).
The planner writes the feature's contract from its brief: the user-visible behavior, the owner
decisions and the acceptance scenarios.

- **Land context bar (chat, adopted 2026-12-01).** Directly under the top bar of `Asistente`, one full-width tonal
  button: a small `Pregunto sobre` label, then the current choice (`Todos mis terrenos (N)` by
  default, or one land's name), then `Cambiar`. It opens a bottom sheet (a 360 dp modal side panel
  from 840 dp) titled `¿Sobre qué terrenos preguntas?` with `ManijeroChoiceCard` rows: `Todos mis
  terrenos (N)`, then each active land in `Mis terrenos` order (name, plus `Zona` and `Municipio`
  when set), plus `Añadir terreno`, `Editar terrenos` and `Cerrar`. The choice only selects which minimal land
  context a question sends, and the existing land clarification still applies when the choice is
  all lands. Every answer starts with one line naming its scope (`Sobre Los Olivos`, `Sobre tus N
  terrenos`, or `Sobre N de tus terrenos` after a clarification choice). The bar is absent when
  there are no lands.
- **Conversation layout (adopted by `chat_conversation_layout`).** The `¿En qué puedo ayudarte?` hero
  and the example questions (title and cards) show only before the first question of a conversation;
  once one exists, the transcript starts at the top. The example questions are
  full-width outlined cards with the chat icon (at least 64 dp tall), not small pills, and they still
  only fill the field.
- **Mis terrenos.** The lands come first. The three summary stat cards become one line of text above
  the list that keeps the "counted only where noted" meaning. Each land card offers `Preguntar sobre
  este terreno`, which opens `Asistente` with that land chosen in the context bar. Adopted by
  `lands_list_lands_first`: the line reads `2 terrenos · 1,5 ha anotadas (en 1 de 2) · 85 olivos
  anotados (en 1 de 2)` and wraps at large text; the ask is a full-width, 48 dp text button with the
  chat icon after the land's details and before `Editar`, named `Preguntar sobre <nombre>`, and sends
  nothing. The floating action's end clearance is measured, so it holds at 2× text. Adopted by
  `cuaderno_screens_tidy`: no `Mis terrenos` heading is drawn (the tab names the screen), the first line
  is the description, and `Terrenos eliminados` is a full-width 48 dp text button after the last land
  card, never filtered by the search.
- **Cuaderno charts.** These charts appear only on the existing read-only `Resumen` of a land and on
  the all-lands detail, under the figures card, in this order: `Gastos e ingresos`, `Gastos por
  categoría`, `Ingresos por categoría`. Every chart is a list of horizontal bars, never a pie or donut:
  each row shows the label and the amount as text, with the bar under it, scaled to the largest row
  of that chart, anchored at the start with a 4 dp rounded end. Rows run largest first. A category
  chart shows the top five rows plus `Otras categorías (N)`, followed by `Ver todas las categorías`, which expands in place and reads `Ver menos categorías` to collapse. On `Resumen` the charts follow the nudge callout. Adopted by `cuaderno_category_charts` through `ManijeroBarRow`.
  Each chart has a real heading, every value stays readable as text without the bars, and the bars
  are decorative for screen readers. A side or category with no records is left out, and an empty
  chart shows the existing `Sin datos` wording; nothing ever reads `0 €`. Bars are drawn in Compose
  with no chart library. A land's charts count its shares of shared records; the all-lands detail counts each record once in full.
- **Campaign comparison.** Below the shared campaña selector sits one outlined `Comparar con
  <label>` selector with `Hasta la misma fecha` (the default), `Campaña entera` and `No comparar`.
  `Hasta la misma fecha` is offered only while the viewed campaña is `En curso`; for any other
  campaña it is replaced by `Campaña entera`. When the person compares, each bar row gains a
  second, thinner bar for the earlier campaña directly below it, and each figure gains `· antes
  <amount>`. A legend sits above the bars: `primary` for the viewed campaña and `outline` (4.49:1 on
  `surfaceContainerLowest`) for the earlier one. The estimate gains one line with an arrow icon and
  text, for example `500,00 € más que en 2025/2026 a estas alturas`; the arrow is never the only cue
  and no success or danger colour is used. When the earlier campaña has no records for that scope,
  the selector, legend, second bars and `antes` text are all omitted. The choice is screen state,
  never stored. Adopted by `cuaderno_campaign_comparison` (2026-12-01): `Hasta la misma fecha` carries
  the supporting line `Cuenta los apuntes hasta el <fecha>.`; an absent earlier side reads `antes Sin
  datos` with no bar; equal estimates read `Lo mismo que en <label> a estas alturas` with no arrow;
  the legend reads `<label> (barra gruesa)` and `<label> (barra fina)`; the choice returns to the
  campaña's default when the viewed campaña changes.

## MVP surface intent

- **Cuaderno:** the `Cuaderno` launch tab shows the all-lands summary and one non-clickable card per
  active land in `Mis terrenos` order, with its four named record buttons. A land row in `Mis terrenos`
  has one `Cuaderno` link that opens that tab with the land in view. The tab is absent without a
  cuaderno store. Order (`cuaderno_screens_tidy`, no `Cuaderno de campaña` heading): description, campaña
  selector with its `Campaña …` scope line, the all-lands section, the per-land section. Below
  `WideWindowBreakpoint` each section header is a full-width 48 dp button (title, `ic_arrow_up` open /
  `ic_arrow_down` closed, heading semantics, state `Abierta` / `Cerrada`); both sections start
  open, the choice lives in memory for the session only, and the `Cuaderno`
  link from a land opens the per-land section if it was folded. Wide windows never fold and draw plain headings. `Ajustes` → `Campañas` lists each campaña by its label with `En curso` / `Terminada` /
  `Todavía no ha empezado`, the `Del 1/3/2026 al 28/2/2027` line, `Fechas cambiadas` when its dates
  differ from the March default, and a counted line for its records dated outside the range; only the
  dates are editable and the label is read-only. `Añadir una campaña` (full width, 48 dp, absent while an editor is open or the store could not be read) opens a `Nueva campaña` card with a numeric `Primer año de la campaña`, the derived `Campaña 2027/2028` line and the March-to-February dates prefilled and editable; a campaña also comes from this explicit `Guardar`, and a stored label or an overlapping range is refused with its field message and the typed values kept. The shared campaña selector preselects the campaña
  advised for today (the one containing today, else the newest stored by label, else today's March
  draft), lists every stored campaña newest first with the same label, state and date line,
  shows `Se creará al guardar` only where a record can create it, and keeps the choice in screen
  state, never on the device. A new `Aceituna entregada` form opens on today's date and `Vuelo`, and
  a new `Gastos` or `Dinero recibido` form opens on today's date; an edit shows only stored values.
  The `Gastos` form ends with the checkbox `Repartir en varias campañas` (off by default; 48 dp row): on, it asks
  `¿En cuántas campañas?` (2 to 30) and relabels the campaña selector `¿Desde qué campaña?`; changing a spread gasto adds
  `Terminar` with an end date, each refusal beside its field. A part row reads `Camión · parte 3 de 10 · 3 000 € (total
  30 000 €)`, dated and sorted by its campaña's first day, plus `Incluye las partes que faltaban.` after `Terminar`, and the form says `Terminado en la campaña …` above its date; `Quitar`
  says `Se quitará de todas sus campañas.` (`… y de todos sus terrenos.` when also shared) ([`cuaderno_amortized_expenses`](docs/specs/cuaderno_amortized_expenses.md)).
  In the date editor the six fields and `Cancelar`/`Guardar` take one
  full-width row each from 1.5× text, so a four-digit year never clips. See the [campaña contract](docs/specs/cuaderno_campaign.md).
  Each Cuaderno card ends with `Cuaderno de este terreno` and its plain entry buttons in a
  `FlowRow` — `Resumen` first, then `Aceituna entregada`, `Dinero recibido`, `Gastos`, each named
  after its land (`Resumen de El Llano`) — never tabs or a hub. `Resumen` is read-only: one sentence
  naming its land (`Aquí ves lo que has gastado y lo que has ingresado en El Llano.`), the same
  selector, then one card whose three lines read `Gastos` → `Ingresos` → `Rentabilidad estimada` as
  one sentence, the quiet line `Es una estimación: el dinero que has ingresado menos el que has
  gastado.`, and the standing line that a record of several lands counts here only this land's part. An
  absent side or figure reads `Sin datos`, never `0 €`, one `Info` callout names the missing side,
  and no kilos or litres figure appears. See the [resumen contract](docs/specs/land_profitability.md).
  On the Cuaderno tab, `Cuaderno de todos tus terrenos` carries the same shared selector and the three all-lands
  figures — `Gastos` → `Ingresos` → `Rentabilidad estimada` — with the estimate sentence and its own
  48 dp `Ver el desglose por terreno` `TextButton`; the card is never clickable, is not filtered by
  the land search, and is absent when the land store failed or no cuaderno exists. The detail opens
  with the same selector and figures, then `Por terreno` and the note that what is shared between
  lands is split among them and adds up to the total of all: one row per active land in list order (or `Sin apuntes en esta campaña.`),
  removed lands with records marked `Terreno quitado`, any unknown land id as `Otros terrenos` and, only while old unassigned gastos exist, `Gastos generales (sin terreno)`; the
  rows always equal the all-lands figures. Then `Gastos de varios terrenos` and `Dinero recibido de
  varios terrenos` list the records of two or more lands, each with its total and an honest empty
  line; `Gastos sin terreno` follows, only while old unassigned gastos exist (rows with `Cambiar`/`Quitar`
  and a total; with no active land they can be changed and stay unassigned, otherwise saving needs a
  ticked land); the two add actions (`Añadir gasto`, `Añadir ingreso`) sit in the top bar's `⋮` menu,
  and the Cuaderno all-lands section carries the same two 48 dp buttons beside `Ver el desglose por
  terreno`; with no active land they explain that a land must be added or recovered first and open no form. Both forms open with `¿A qué terrenos corresponde?`, a
  48 dp checkbox per land (the land's own screen ticks that land; the all-lands entry ticks the lands
  created by the record's date), `¿Cómo se reparte?` with `A partes iguales` or `Según el número de
  olivos` once two lands are ticked, and one `Nombre: importe` preview line per land. A shared row
  carries the `General` mark, the land's share as its amount and a line with the total and land
  count. An absent side reads `Sin datos`, never `0 €`. The
  permanent-deletion confirmation states how many gastos, entregas and ingresos go with the land
  across every campaña, and ordinary removal says the records stay. See the
  [all-lands contract](docs/specs/all_lands_summary.md).
  `Gastos` reads list first: the shared campaña selector, then `Total de gastos` with its
  `N apuntes`, then one outlined card per record newest first (date and category, the description, `N productos · M
  jornales`, the amount, and `Cambiar`/`Quitar`), then the one `Añadir un gasto` action; an empty
  campaña shows its empty sentence and no total. The form reads date, category, `Para qué fue`,
  optional `Importe`, repeatable product rows and a `Jornales` checkbox, and its `Importe total`
  line always equals what a save would store. A refusal names each field under one `Revisa los datos
  marcados.` (`Falta la fecha.`, `Escribe solo números, con coma para los decimales.`, `Ese número es
  demasiado grande.`), a field with a length limit shows it before typing (`Máximo 120 caracteres.`)
  and names the limit when it refuses, a product or jornales total below one céntimo says which
  number to raise, the fixed write failures stay separate from field problems, and money reads
  `formatCents` style (`1 234,56 €`, plain-space groups, decimal comma, two decimals). See the
  [gastos contract](docs/specs/land_expenses.md). `Aceituna entregada` reads kilos first: the same
  selector, `Has entregado 1 240 kg.` with `N entregas`, then `De aceite: 260,0 l.` or its partial
  wording naming how many pruebas are missing, then one card per entrega newest first (date and
  `Vuelo`/`Suelo`, kilos, litres or `Prueba pendiente` with `Sin datos`, a 0–100 prueba, and
  `Cambiar`/`Quitar`, plus `Poner la prueba` / `Completar la prueba` when it is missing), then
  `Apuntar una entrega`; a missing prueba never reads `0` and the total never shows a partial figure
  without that sentence. The screen ends with `Apuntar una entrega`; the one-tap DAT pill is in the
  top bar shared with `Mis terrenos` and `Cuaderno`. See the [DAT access contract](docs/specs/dat_topbar_access.md).
  `Dinero recibido` carries a `Categoría` dropdown (the seven built-in income categories, `Venta de aceituna` preselected, no `Otra…`) and its rows read `date · category` above the amount; it enters each amount on its own and states on screen that it is not calculated
  from the entregas, with the same selector, money format, delete confirmation and refusal rules.
  Both keep the viewed campaña in screen state. See the
  [entregas and ingresos contract](docs/specs/land_entregas_income.md).
- **Chat:** distinguish the person from the assistant and keep sources, scope, uncertainty, and
  recovery actions easy to find. The [chat](docs/specs/chat_screen_refresh.md),
  [response-state](docs/specs/response_states.md), and [source-card](docs/specs/answer_source_cards.md)
  contracts own the exact states and copy.
- **Lands:** use a named list and short add/edit forms, with unknown values left unknown and optional
  details visibly optional. The [field](docs/specs/land_measurement_fields.md),
  [search and summary](docs/specs/land_search_and_summary.md), and
  [removal](docs/specs/remove_land.md), [recovery](docs/specs/recover_removed_lands.md),
  [automatic backup](docs/specs/local_land_auto_backup.md), and
  [portable backup](docs/specs/portable_land_backup.md) contracts own field order, filtering,
  summary rules, lifecycle actions, and backup/restore confirmations.
- **Clarification:** let a person choose among the lands when the answer materially differs; see the
  [land clarification contract](docs/specs/land_clarification.md).
- **Help and privacy:** explain the reviewed coverage and the difference between local records and
  the minimal context a question may send; see [coverage and help](docs/specs/coverage_and_help.md)
  and [land data disclosure](docs/specs/land_data_disclosure.md).

Keep cards and forms legible, actions named, status cues independent of colour, and layouts usable at
large text. Feature-specific content and states belong to the owning contracts.

## Accessibility and validation

Build for text resizing, named controls, understandable screen-reader output, predictable focus and
keyboard access, sufficiently large targets, and non-color status cues. Validate contrast, text
scaling, screen-reader behavior, focus order, and keyboard operation on Android and Desktop. Test
the main journey with people with low digital confidence: add two lands, ask a land-dependent
question, identify its land scope, and find a source without coaching. Do not claim overall
accessibility until the relevant checks have been performed.

Feature-specific evidence and remaining limitations are recorded in the authoritative validation
records: [`chat_accessibility`](docs/validations/chat_accessibility.md) and
[`land_form_accessibility`](docs/validations/land_form_accessibility.md). The low-digital-confidence
manual check remains outstanding; see `PROGRESS.md`. The 2026-10-25 UI refresh audit was accepted by
the repository owner, who reports personally checking the refreshed UI in person. The focused
host tests/screenshots, fast and full build gates, and iOS common-source compile are separate
automated evidence; host screenshots do not establish live-device or screen-reader behavior. The
owner's review has no per-screen artifacts in the repository, and low-digital-confidence participant
review remains outstanding. See the [`ui_refresh_accessibility_audit`](docs/archive/specs/ui_refresh_accessibility_audit.appendix.md)
record and [acceptance](docs/validations/ui_refresh_accessibility_audit.md).

## Platform consistency

Adapt the shared experience to phone and Desktop rather than forcing a narrow phone layout onto
large screens. Keep product behavior and Compose UI shared for later platform reuse; implementation
boundaries are defined in `ARCHITECTURE.md` and `AGENTS.md`.
