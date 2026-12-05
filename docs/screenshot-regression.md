# Screenshot regression (Desktop and Android)

Two screenshot suites cover the shared Compose UI in `shared/src/commonMain`:

| Platform | Renderer | Goldens | Captures |
|---|---|---|---|
| Desktop | Compose Desktop on the JVM target | `shared/src/jvmTest/screenshots/` | 12 chat captures (idle light and at 360×800, saving-on at 360×800, answered dark and at 360×800, abstention dark, feedback sent dark, answered and abstention inspect links, clarification light, welcome light and at 360×800 with 2× text) + 2 inspector captures + 10 lands states (list light and empty dark, each at 900×1200 and 360×800, plus search no results and one match at 900×1000, plus the recovered-store callout light and dark at 900×1200 and 360×800) + 2 campañas captures (list at 900×1000; add form at 360 dp with 2× text) + 2 gastos captures (list at 900×1000 dp; form at 360 dp with 2× text and a tall viewport) + 2 entregas captures (list with one pending prueba at 900×1000 dp; form at 360 dp with 2× text and a tall viewport) + 4 resumen captures (populated at 900×1000 dp; 360 dp with 2× text; tall charts frames at 900×2000 and 360×4800 dp) + 2 board appearances + 4 gallery configurations + 8 app-shell configurations (including `app_shell_cuaderno_compact_light` and `app_shell_cuaderno_compact_large_text`) + 7 coverage frames (including the welcome link) + 6 privacy frames + 4 all-lands detail captures (at 900×1000 dp; 360 dp with 2× text; tall charts frames at 900×2000 and 360×4800 dp) + 2 cuaderno home captures (900×1000 dp; 360 dp with 2× text) + 3 shared-record captures (gasto form and dinero recibido form at 360 dp with 2× text on a tall viewport; a land's gastos list with a `General` row at 360 dp with 2× text) + 3 spread-gasto captures (form with the option on and `Terminar` refused at 360 dp with 2× text; a land's list with part rows) = 88 (PNG files) |
| Android | Compose UI rendered by Robolectric on the JVM (no emulator/device) | `shared/src/androidHostTest/screenshots/` | 8 chat captures at 360×800 dp (idle light, answered dark, abstention dark, feedback sent dark, answered and abstention inspect links, clarification light, welcome light) + 1 inspector capture + 8 lands states (list light and empty dark at 360×800, search no results and one match at 900×1000, plus the recovered-store callout light and dark at 900×1200 and at 360×800) + 2 campañas captures (list at 900×1000; add form at 360 dp with 2× text) + 2 gastos captures (list at 900×1000 dp; form at 360 dp with 2× text and a tall viewport) + 2 entregas captures (list with one pending prueba at 900×1000 dp; form at 360 dp with 2× text and a tall viewport) + 4 resumen captures (populated at 900×1000 dp; 360 dp with 2× text; tall charts frames at 900×2000 and 360×4800 dp) + board at 900×1200 dp in 2 appearances + 4 gallery configurations + 8 app-shell configurations (including `app_shell_cuaderno_compact_light` and `app_shell_cuaderno_compact_large_text`) + 6 coverage frames + 6 privacy frames + 4 all-lands detail captures (at 900×1000 dp; 360 dp with 2× text; tall charts frames at 900×2000 and 360×4800 dp) + 2 cuaderno home captures (900×1000 dp; 360×800 dp with 2× text) + 3 shared-record captures (gasto form and dinero recibido form at 360 dp with 2× text on a tall viewport; a land's gastos list with a `General` row at 360 dp with 2× text) + 3 spread-gasto captures (same three) = 79 (PNG files) |

The land-screen refresh changes the populated-list row treatment; if its list or filtered-list
captures differ, only those land captures may be recorded after visual inspection. Shell and chat
captures are not part of this feature and must remain untouched, even if their host baselines fail.

`welcome_first_use` adds the chat welcome card (Desktop `chat_home_welcome_light` and
`chat_home_welcome_phone_large_text_dark`, Android `chat_home_welcome_light`) and the `Ayuda` link
(Desktop `coverage_welcome_link_light`); no existing golden changed.

`answer_feedback_ui` adds the `Útil`/`No útil` row under every finished chat answer plus the
confirmed-rating capture `chat_feedback_sent_dark` on both hosts. Four Desktop chat goldens changed
by intent — `chat_answered_source_dark`, `chat_abstention_dark`, `chat_answered_inspect_link_light`
and `chat_abstention_inspect_link_dark` — and two Android ones —
`chat_abstention_dark` and `chat_abstention_inspect_link_dark`; each was opened after recording and
shows the new row in its accepted place. The phone-width answered frames (Desktop and Android) end
above the row, and the Android `chat_feedback_sent_dark` frame ends above the confirmation line, so
those captures stay as they were; the Desktop sent capture shows the confirmation. No other golden
changed.

`cuaderno_campaign` adds one `campaigns_light` capture per host at 900×1000 dp: the three plain states
(`En curso`, `Terminada`, `Todavía no ha empezado`), the `Fechas cambiadas` marker and the counted
out-of-range line in one frame. The selector and the screen's empty, unreadable, editor, refused-range
and saved states stay preview-covered. No existing golden changed.

`cuaderno_add_campaign` re-records `campaigns_light` per host (the `Añadir una campaña` button now sits above the cards; nothing else moved) and adds `campaigns_add_form_large_text` per host at 360 dp, 2× text and a tall viewport: the open form with a refused first year, the stacked date fields and 48 dp `Cancelar` / `Guardar`. Both were opened after recording. Totals are now 82 Desktop / 73 Android.

`land_expenses` adds `gastos_list_light` at 900×1000 dp and `gastos_form_large_text` at 360 dp with 2×
text on both hosts; the form viewport is taller than a phone on purpose so every field and the stacked
`Cancelar`/`Guardar` pair fit in one frame. The populated land-list captures changed by intent —
Desktop `land_list_light`, `land_list_search_filtered`, `land_list_recovery_light` and
`land_list_recovery_dark`, Android `land_list_search_filtered`, `land_list_recovery_light` and
`land_list_recovery_dark` — because each saved card gained `Cuaderno de este terreno` and its
`Gastos` button; each was opened after recording. The Android `land_list_light` phone frame ends above
the block, so it did not change. No other golden changed.

The `land_expenses` repair re-recorded four captures, each opened after recording. Desktop and Android
`gastos_list_light` changed only because the fixture is now newest-first, the order the controller
renders: the pixel diff touches only the two swapped rows (y 257–602), so the total card above and the
primary action below are identical. Desktop and Android `gastos_form_large_text` changed because the
description field now shows its `Máximo 120 caracteres.` hint, which reflows everything below it
(y ≥ 1078 Desktop, y ≥ 940 Android); nothing above the description field moved. No land, chat, or
other golden changed.

`land_entregas_income` adds `entregas_list_light` at 900×1000 dp — kilos, the partial litres clause
and the one-tap `Completar la prueba` with a known-prueba and a pending row — and
`entregas_form_large_text` at 360 dp with 2× text on both hosts; the form viewport is taller than a
phone so the stacked origin cards and the `Cancelar`/`Guardar` pair fit in one frame. The populated
land-list captures changed by intent — Desktop `land_list_light`, `land_list_search_filtered`,
`land_list_recovery_light` and `land_list_recovery_dark`, Android `land_list_search_filtered`,
`land_list_recovery_light` and `land_list_recovery_dark` — because each saved card's cuaderno block
now also offers `Aceituna entregada` and `Dinero recibido`; each was opened after recording, and the
phone-width frames still end above the block. The money screen and the empty, dark and refused states
stay preview-covered. No other golden changed.

`land_profitability` adds `resumen_light` at 900×1000 dp and `resumen_large_text` at 360 dp with 2×
text on both hosts: one card with `Gastos` → `Ingresos` → `Rentabilidad estimada`, the estimate
sentence and the standing general-gastos line, at the wide and at the reflowing frame. The populated
land-list captures changed by intent — Desktop `land_list_light`, `land_list_search_filtered`,
`land_list_recovery_light` and `land_list_recovery_dark`, Android `land_list_search_filtered`,
`land_list_recovery_light` and `land_list_recovery_dark` — because each saved card's cuaderno block
now also offers `Resumen` first; each was opened after recording, and the only changed pixels on each
are that one 48 dp button row (Desktop y 644/632/832–879 depending on the capture, Android y
632/832–879), so nothing above or below it moved. The phone-width frames still end above the block,
and the empty, negative, only-one-side and unreadable states stay preview-covered. No other golden
changed.

Repair 2026-11-29: the two resumen captures on each host were re-recorded alone because the screen's
first line now names its land (`Aquí ves lo que has gastado y lo que has ingresado en El Llano.`).
At 900×1000 dp the selector and card are identical and only move down 40 px; at 360 dp with 2× text
the intro takes four lines on Desktop and three on Android, and the card's own wrapping is unchanged
(`Ingresos: 1` / `450,00 €` on Desktop, the orphaned `€` after `550,00` on Android), with the shorter
visible part ending inside the card or the general-gastos line because the screen scrolls. No
land-list capture moved and the totals stay 56 Desktop / 48 Android.

`all_lands_summary` adds `all_lands_detail_light` at 900×1000 dp and `all_lands_detail_large_text` at 360×800 dp with 2× text on both hosts, and both show the shared selector, the three all-lands figures and the estimate sentence. The 900×1000 pair also carries `Por terreno` with its note and the breakdown rows (a saved land, a second saved land, a `Terreno quitado` land and `Otros terrenos`). In the 360×800 2× pair the rows stay below the fold on both hosts, and only the Android frame reaches the `Por terreno` heading and the first lines of its note at the bottom edge. The general section is below the fold of both frames. The empty, general-only and unreadable states stay preview-covered, and the general section is covered by the interaction tests. The land-list captures changed by intent — Desktop `land_list_light`, `land_list_empty_dark`, `land_list_light_phone`, `land_list_empty_dark_phone`, `land_list_recovery_light`, `land_list_recovery_dark`, `land_list_recovery_light_phone`, `land_list_recovery_dark_phone`, `land_list_search_filtered`, `land_list_search_no_results`; Android `land_list_light`, `land_list_empty_dark`, `land_list_recovery_light`, `land_list_recovery_dark`, `land_list_recovery_light_phone`, `land_list_recovery_dark_phone`, `land_list_search_filtered`, `land_list_search_no_results` — because the `Cuaderno de todos tus terrenos` card (heading, selector, three figures, estimate sentence and its own 48 dp `Ver el desglose por terreno` button) is now inserted between the description and the rest of the screen. Each was opened after recording: the card and its button row are the only new content, and every element below it renders exactly as before, only shifted down by the card's height. The `app_shell_*` captures did not change. Totals were 58 Desktop / 50 Android at that feature.

`cuaderno_home_tab` moves the all-lands summary and four per-land entries from `Mis terrenos` into the new default `Cuaderno` tab. It adds `cuaderno_home_light` at 900×1000 dp and `cuaderno_home_large_text` at a 360 dp viewport with 2× text on both hosts. The full-size captures show the title, summary and both land cards; the large-text captures show the beginning of the scrollable page and naturally end before the lower totals and land cards. The land-list captures changed by intent — Desktop `land_list_light`, `land_list_empty_dark`, both phone-width frames, both recovery appearances at both widths, and both search frames; Android `land_list_light`, `land_list_empty_dark`, both recovery phone frames, both recovery wide frames, and both search frames — because the summary and per-land buttons have moved to `Cuaderno`, leaving land management with one `Cuaderno` link per saved land. All changed land-list captures, app-shell captures, brand board captures, and new home captures were opened after recording; the separate shell changes reflect the fourth tab and its icon. No `all_lands_detail_*`, `entregas_*`, `ingresos_*`, `gastos_*` or `resumen_*` image changed. Totals are now 60 Desktop / 52 Android.

`dat_link` adds the `El DAT de la aceituna` card to `Aceituna entregada` and `Ayuda`, so seven
goldens changed by intent: Desktop `entregas_list_light`, `coverage_light`, `coverage_dark` and
`coverage_welcome_link_light`, and Android `entregas_list_light`, `coverage_light` and
`coverage_dark`. Each was opened after recording, and the changed pixels stay inside the card's band
— Desktop entregas y 684–907, Desktop coverage y 932–1155 (`coverage_welcome_link_light` reaches
y 1202 because its `Ver bienvenida` link moves down with the card), Android entregas y 684–907,
Android coverage y 908–1131 — so nothing above the card changed. The 360×800 coverage frames and
`app_shell_help_compact_up_light` on both hosts end above the card and did not change. Totals stay 58
Desktop / 50 Android.

`dat_topbar_access` moves the one-tap action to the `Mis terrenos` and `Cuaderno` top bars, removes
the card from `entregas_list_light`, and leaves all `coverage_*` captures byte-identical. The changed
frames are Desktop and Android `app_shell_lands_rail_dark` and `entregas_list_light`; two new
`app_shell_cuaderno_compact_light` and `app_shell_cuaderno_compact_large_text` frames were added on
each host. Every changed or new frame was opened after recording. The large-text Cuaderno frames
show the badge intact; the Desktop title truncates to one line first, while the Android title still
fits. Totals are 62 Desktop / 54 Android.

`cuaderno_category_charts` adds `resumen_charts_light`, `resumen_charts_large_text`, `all_lands_charts_light` and `all_lands_charts_large_text` per host (tall viewports so the three charts show) and re-records `resumen_light`, `all_lands_detail_light`, `all_lands_detail_large_text` and the four `component_gallery_*` frames (new bar-row entry, and the charts under the figures); `resumen_large_text` stayed byte-identical on both hosts. Every changed or new frame was opened after recording. Totals are 66 Desktop / 58 Android.

`cuaderno_campaign_comparison` adds `resumen_compare_light` (900×2600 dp), `resumen_compare_large_text` (360 dp, 2× text, 6400 dp tall), `all_lands_compare_light` and `all_lands_compare_large_text` per host, each with the same-date comparison on (earlier-only rows, `antes Sin datos`, legend, arrow sentence), and re-records the four `component_gallery_*` frames (comparison bar-row entry) and both `brand_vector_board_*` frames (two arrow glyphs). Every other golden stayed byte-identical; each changed or new frame was opened after recording. Totals are 70 Desktop / 62 Android.

`chat_land_context_bar` adds `chat_land_bar_answered_light` (900×1200 dp; one land chosen, `Sobre Los Olivos` entry), `chat_land_bar_phone_large_text_dark` (360 dp, 2× text) and `chat_land_chooser_phone_large_text_light` (the sheet's content in a phone frame, 2× text) on both hosts, plus Desktop-only `chat_land_chooser_wide_light` (the 360 dp side panel at 900 dp; the Android harness is fixed at 360 dp, and a `ModalBottomSheet` popup is not captured by either host). No existing golden changed; each new frame was opened after recording. Image files on disk are now 74 Desktop / 65 Android.

The app scenes are the same on both platforms and use the shared, code-owned fixtures in
`shared/src/commonTest/kotlin/com/jamarglex/manijero/screenshots/ScreenshotFixtures.kt`: chat idle
(light), chat answered with a source card (dark), chat abstention with its state label (dark), chat
clarification chooser over two lands (light), land list with two lands (light), and land empty
(dark). Two saved-lands search states are captured once per platform at
900×1000 dp instead of the phone width: no results, and one match of two saved lands (both light). The
wide viewport is used because a phone frame would push the no-results panel below the fold, and because
the filtered frame must show the scope caption, the three `x de y` captions and the single matching row
together. A fifth subject is the review-only `BrandVectorBoard`, a `commonTest`
composable owned by `brand_vectors` and captured light/dark so all seventeen vectors are rendered by the
theme; it is not a product screen. A sixth subject is the review-only `ComponentGallery`, a
`commonTest` composable owned by `ui_component_library` that renders every shared component and tone:
light/dark at 1200×3000 dp (font scale 1) and light/dark at 360×5400 dp with font scale 2. The
height was raised from the planned 4000 dp because the measured 2× content reached about 5190 px on
Desktop and 4530 px on Android; 5400 dp leaves headroom so no section clips. It is a review viewport,
not a screen size. Neither review board is a product screen. The goldens are separate per
platform because Desktop and Android rasterise text, fonts, and controls differently.

## Verify before committing or pushing

```sh
./gradlew :shared:verifyScreenshots
```

This runs both suites in read-only mode. It never rewrites a golden. The equivalent through the
repository harness is `./scripts/init.sh --feature screenshot_regression_tests`.

To run one platform only:

```sh
./gradlew :shared:verifyDesktopScreenshots   # no Android SDK needed
./gradlew :shared:verifyAndroidScreenshots   # Robolectric; needs an Android SDK to build, not a device
```

For a feature whose suite shares the aggregate tasks with unrelated screens, a filtered verification
can isolate that feature without weakening the normal gate, for example:

```sh
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.LandListScreenshotsTest' \
  :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.LandListAndroidScreenshotsTest'
```

On a failure, inspect the artifacts:

- `shared/build/reports/screenshot-regression/` — Desktop `_actual.png`, `_compare.png`, results.
- `shared/build/reports/screenshot-regression-android/` — Android `_actual.png`, `_compare.png`, results.
- `shared/build/reports/tests/<task>/index.html` — the JUnit report with the assertion.

A `_compare.png` shows baseline, diff heat map, and current render side by side. A failure means the
UI changed beyond the documented threshold. **Do not re-record to make a red test green.** First
decide from the compare image whether the change was intended.

## Record after an intentional, reviewed change

Recording is a separate, explicit action; normal verification can never record.

```sh
./gradlew :shared:recordScreenshots            # both platforms
./gradlew :shared:recordDesktopScreenshots     # Desktop only
./gradlew :shared:recordAndroidScreenshots     # Android only
```

Then, before committing:

1. Run `git status` / `git diff --stat` and confirm only the captures you expected changed.
2. Open **each** changed PNG at full size and confirm the new render is the intended design: right
   screen, right appearance, right Spanish copy, no clipped or overlapping controls, no blank or
   half-painted frame.
3. Where a capture also failed verification, compare `_compare.png` with the new PNG and confirm the
   difference is the intended one.
4. Commit the PNGs together with the code change that caused them, and say in the commit message
   that the images were reviewed by a human.
5. Re-run `./gradlew :shared:verifyScreenshots` from a clean state and confirm it passes.

If the render is unexpected, fix the code instead of recording; a baseline refresh is never a way to
hide a regression.

## Fixed render conditions and threshold

Desktop:

- density 1, font scale 1, layout direction LTR, JVM locale pinned to `es-ES` for each test; the
  gallery's two large-text captures nest `Density(1f, fontScale = 2f)` around the gallery only, and
  the shell large-text capture uses the same 2× density for its frame only;
- appearance is the `darkTheme` argument on `ManijeroTheme`, never the host setting;
- fixtures are code-owned: no clock, network, disk, backend, or land store;
- comparison: Roborazzi `SimpleImageComparator(maxDistance = 0.007)` with
  `changeThreshold = 0.001F` (0.1% of the frame).

Android:

- Robolectric SDK 35; app scenes use `es-rES-w360dp-h800dp-mdpi` (360×800 dp), the board class pins
  `es-rES-w900dp-h1200dp-mdpi` (900×1200 dp), and the component-gallery class sets
  `es-rES-w1200dp-h3000dp-mdpi` for the wide pair and `es-rES-w360dp-h5400dp-mdpi` for the 2× pair,
  so both hosts show the same compositions. The shell class uses the same 360×800 dp compact
  viewport and overrides the two rail captures per method with `es-rES-w900dp-h1000dp-mdpi`, which is
  also the per-method qualifier of the lands class's `land_list_search_no_results` and
  `land_list_search_filtered` captures; that class's `land_list_recovery_light` and
  `land_list_recovery_dark` captures override it with `es-rES-w900dp-h1200dp-mdpi`, while its
  `land_list_recovery_light_phone` and `land_list_recovery_dark_phone` captures use the class
  viewport; its
  large-text capture nests `Density(1f, fontScale = 2f)` around the shell frame;
- the same explicit `ManijeroTheme(darkTheme = ...)`, density 1, and font scale 1, with the gallery's
  large-text captures nesting `Density(1f, fontScale = 2f)` around the gallery only;
- the same fixtures and the same explicit `changeThreshold = 0.001F`.

A real regression (moved control, changed colour, wrapped line) covers far more than the threshold;
it exists only for sub-visible antialiasing noise between same-host renders. Do not widen it to hide
a meaningful change.

## Adding a capture

1. Add a test to the platform's test class next to the existing captures. Keep chat states in the
   chat class and lands states in the lands class, and reuse `ScreenshotFixtures`. A review-only
   board that is neither a chat nor a lands scene gets its own dedicated class on each platform;
   the shell's four frames live in `AppShellScreenshotsTest` on each host.
2. Record with the explicit task, inspect the new image, and commit it with the test.
3. Update this document's capture table and the feature appendix evidence.

## Limitations

- **Desktop goldens are host-font-pinned.** Compose Desktop resolves fonts from the operating
  system; the committed Desktop images were recorded on macOS. A different OS must record and review
  its own Desktop baselines.
- **Android goldens are host-rendered by Robolectric**, pinned to SDK 35 and Robolectric 4.17. They
  prove Compose/Android rendering on the host JVM, not behavior on a real device, emulator, or a
  different Android API level.
- **Robolectric needs one online download** of its `android-all` SDK jar the first time it runs for a
  pinned SDK (cached afterwards by Gradle/Robolectric).
- **No CI enforcement.** The existing CI gate runs on Linux and does not run these suites. These are
  local, developer-invoked gates.
- **No accessibility, usability, legal, or product-behavior proof.** A pass only means the selected
  Desktop and Android frames match the committed images within the threshold.
- **The component gallery is not a product screen.** Its pass proves the shared layer renders on both
  hosts in two appearances and at one enlarged text size; it does not prove any screen, interaction,
  screen-reader output, device rendering, or usability.
- **Only the listed frames are gated.** The gallery covers one 2× text size in one locale; other
  screens, states, intermediate text sizes, locales, window sizes, and Android API levels are not
  covered.

`chat_conversation_layout` adds `chat_home_examples_phone_large_text_light` (360 dp, 2400 dp tall so the three example cards show whole at 2× text; at 1.5× text and up the cards omit the decorative icon), `chat_answered_phone_large_text_dark` (360×800 dp, 2× text, answered, no hero) and `app_shell_assistant_answered_compact_light` (360×800 dp, both shell bars, land bar, answered one-land chat: `Tú`, `Asistente`, `Sobre Los Olivos`, the first answer lines and the composer visible; Scenario 3) on both hosts. Re-recorded by intent (example cards replace pills, or hero and examples gone once a question exists), each opened after recording: Desktop `chat_home_idle_light`, `chat_home_idle_light_phone`, `chat_home_saving_on_light_phone`, `chat_home_welcome_light`, `chat_clarification_light`, `app_shell_assistant_compact_light`, `chat_answered_source_dark`, `chat_answered_source_dark_phone`, `chat_feedback_sent_dark`, `chat_abstention_dark`, `chat_answered_inspect_link_light`, `chat_abstention_inspect_link_dark`, `chat_land_bar_answered_light`, `chat_land_chooser_wide_light`; Android `chat_home_idle_light`, `app_shell_assistant_compact_light`, `chat_answered_source_dark`, `chat_feedback_sent_dark`, `chat_abstention_dark`, `chat_answered_inspect_link_light`, `chat_abstention_inspect_link_dark`, `chat_land_bar_answered_light`. The inspector, chooser-content, large-text shell and welcome/land-bar large-text frames did not change (their 360×800 viewport shows only the hero). Image files on disk are now 77 Desktop / 68 Android.

`lands_list_lands_first` replaces the three summary cards with one text line and adds a `Preguntar sobre este terreno` row to every land card. It adds `app_shell_lands_compact_light` (360×800 dp, 1× text) and `app_shell_lands_compact_large_text` (360×800 dp, 2× text) on both hosts: at 1× the line, the first card's name and `Zona: …` and the ask row sit above the fold; at 2× the line wraps over four to five lines and the first card starts below it, nothing clipped. Re-recorded by intent, each opened after recording (the line and the ask row are the only new content, everything else shifted): Desktop `land_list_light`, `land_list_light_phone`, `land_list_recovery_light`, `land_list_recovery_dark`, `land_list_recovery_light_phone`, `land_list_recovery_dark_phone`, `land_list_search_filtered`, `app_shell_lands_rail_dark`, `app_shell_lands_search_open_light`; Android `land_list_light`, `land_list_recovery_light`, `land_list_recovery_dark`, `land_list_recovery_light_phone`, `land_list_recovery_dark_phone`, `land_list_search_filtered`, `app_shell_lands_rail_dark`, `app_shell_lands_search_open_light`. The empty and no-results land-list goldens are byte-identical. Image files on disk are now 79 Desktop / 70 Android.

`cuaderno_screens_tidy` removes the `Mis terrenos` and `Cuaderno de campaña` content headings, moves `Terrenos eliminados` after the last land card and folds the two Cuaderno sections on phones. It adds `land_list_large_text` (360 dp, 2× text, tall viewport, one land, link after the card) and `cuaderno_home_both_open_large_text` (360 dp, 2× text, both sections open) on both hosts; the home captures now carry a stored campaña so the selector and scope line show. Re-recorded by intent, each opened after recording: Desktop every `land_list_*` frame (heading gone), `cuaderno_home_light`, `cuaderno_home_large_text` (folded per-land section), `app_shell_lands_compact_light`, `app_shell_lands_compact_large_text`, `app_shell_lands_rail_dark`, `app_shell_lands_search_open_light`; Android the same except the frames that did not change. Image files on disk are now 82 Desktop / 73 Android.

`cuaderno_amortized_expenses` adds `spread_form_large_text`, `spread_terminate_form_large_text` and `spread_list_large_text` per host (360 dp, 2× text) and re-records `gastos_form_large_text` and `shared_gasto_form_large_text` per host (the form now ends with `Repartir en varias campañas`; nothing else moved). All were opened after recording.
