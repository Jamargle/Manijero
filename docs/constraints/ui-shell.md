# Constraints: UI components and app shell

Durable MUST/MUST NOT rules for brand vectors, the shared component layer, and app navigation. Part of the index in [`CONSTRAINTS.md`](../../CONSTRAINTS.md); paths in backticks are relative to the repository root.

## Brand vectors

- **MUST**: shipped brand vectors (the mark, fifteen `ic_*` glyphs, the olive-branch illustration)
  stay single-colour Android-XML masks under
  `shared/src/commonMain/composeResources/drawable/` with only `#000000` / `#00000000` literals — no
  `android:tint`, gradient, `aapt:attr`, clip path, or `@android:` — and take every rendered colour
  from the theme. A new glyph follows the 24 dp outline grid (2 dp round stroke, no fill, 2–22 dp safe
  area) and ships with its board entry and the owning spec's gates. Reason: `brand_vectors`; a baked
  colour or a second dark-mode asset would break the palette and the contrast pairs
  `design_token_refresh` guarantees.
- **MUST**: the mark and illustration stay decorative — no `contentDescription` or colour parameter,
  no semantics node, halo painted in Compose — and MUST NOT read as a check, seal, badge, or
  "verified"/"official" cue, or qualify an answer, source, or land. Reason: `brand_vectors`; a status
  reading would reintroduce the legal-certainty failure `response_states` forbids.
- **MUST NOT**: add an icon font (`material-icons-*`), raster/binary icon asset, or generated image
  for these glyphs. Reason: repository-owned vectors keep the tint policy and the pinned inventory.

## Shared component layer

- **MUST**: everything under `shared/src/commonMain/kotlin/com/jamarglex/manijero/design/` stays
  presentational: every visible string, value, icon, selection and callback is a parameter, and the
  package MUST NOT read `Res.string`, import a `lands`/`chat`/`privacy`/`coverage`/`platform` type,
  read a store, send a request, log, or own filtering, validation, parsing, formatting, totals or
  selection persistence. Reason: `ui_component_library` established the layer so later screens share
  one vocabulary; a component that owns copy or a business rule would duplicate the screen's
  authority and make a Spanish-copy or domain review miss the real source.
- **MUST**: every colour, shape and spacing value comes from `MaterialTheme.colorScheme`,
  `LocalManijeroSemanticColors`, `LocalContentColor`, `ManijeroShapes`, `ManijeroSpacing` or
  `ManijeroLayout` — never a hex/`Color(0x…)` literal or a new token — and no state is colour-only
  (callouts keep an icon plus text, chips keep a label, selection keeps the indicator plus label
  weight). Reason: `design_token_refresh` and `brand_vectors` gate contrast from those sources; a
  literal or a colour-only cue would bypass the gates and the non-colour status rule.
- **MUST**: every interactive control in the layer keeps a text or caller-supplied accessible name,
  a 48 dp minimum target, and Material's focus indication and minimum interactive size; the search
  clear action and the top-bar privacy action are never rendered unnamed (an action with no name is
  omitted), navigation labels stay visible on both bars, and the bars MUST NOT own window insets.
  Reason: `ui_component_library` set the accessibility baseline and `app_chrome_navigation` owns
  insets; a later screen can silently drop a name, a target, or the single-inset-owner rule without
  any test failing.

## App shell and navigation

- **MUST**: `AppShell` stays the single owner of the status bar, navigation bar, horizontal
  system-bar and ime window insets; the top app bar, navigation bar, rail and every hosted screen
  MUST NOT add their own window-inset padding. Reason: `app_chrome_navigation` made the shell the one
  frame, and a second inset owner double-pads or draws under a system bar.
- **MUST**: the shell tabs (`Mis terrenos`, `Cuaderno`, `Asistente`, `Ajustes`, in that order) are
  the only top-level navigation; a screen MUST NOT re-add a top-level `Volver` or `Mis terrenos`
  affordance. `Mis terrenos` MUST be omitted without a local `LandRepository`; `Cuaderno` MUST be
  omitted without a local `CuadernoRepository`; and a selected index MUST never point at an omitted
  destination. Reason: `app_chrome_navigation` and [`cuaderno_home_tab`](../specs/cuaderno_home_tab.md)
  keep navigation tied to available stores.
- **MUST**: add/edit/remove land forms hide the navigation bars and keep their own `Cancelar`;
  privacy stays a detail route with its own `Volver`. Android system back MUST follow
  `AppNavigation.backTarget` (Mis terrenos → Cuaderno when available; land form → Mis terrenos;
  cuaderno list/detail → Cuaderno; help → the tab it was entered from; privacy → the section it was
  opened from) and MUST be absent when that target is null. Reason: `app_chrome_navigation` and
  [`cuaderno_home_tab`](../specs/cuaderno_home_tab.md) keep drafts and section ownership consistent.
- **MUST**: test-build tools (`Conexión`) are reachable only when a host injects them; the Android
  release source set and every Desktop packaging or release task MUST NOT inject them, and
  `TestBuildGatingGuardTest` guards this. See [`local_service_connection`](../specs/local_service_connection.md). The development-only answer inspector follows the same gating: only a test-tools host passes
  `acceptInspection = true`, the fixed-URL `KtorAnswerService` constructor cannot accept it, and the
  extended `TestBuildGatingGuardTest` checks both ([`rag_inspector_view`](../specs/rag_inspector_view.md)).

## Official external links

- **MUST**: a screen that offers an official page outside the app opens it only through
  `LocalUriHandler`, with the address pinned in shared code (never a host, settings, or typed value),
  one best-effort `runCatching { openUri(...) }`, and `contentDescription = null` on a decorative
  external-link icon. A failed open MUST NOT crash: it MUST say so in plain Spanish, keep the control
  usable, and clear the line on a later successful open. The shared DAT shortcut MUST appear only in
  the `Mis terrenos` and `Cuaderno` top bars, retain its long accessible name and 48 dp target, and
  keep its label at 4.5:1 contrast and its pill boundary at 3:1 against the top-bar surface in both
  themes. A refusal notice belongs directly below that bar as a polite callout. See
  [`dat_topbar_access`](../specs/dat_topbar_access.md).
- **MUST NOT**: the app create, sign, store, validate, prefill, or claim to file the document an
  external link leads to, and MUST NOT offer a second destination for the same procedure.
  Reason: [`dat_link`](../specs/dat_link.md) — the Junta's DAT tool is opened, never issued.
