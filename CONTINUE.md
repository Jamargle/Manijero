# CONTINUE: Cuaderno + DAT — Planning and Next Steps

**Branch**: `feature/cuaderno-home-dat` (worktree: `../Manijero-worktrees/cuaderno-home`)
**Last commit**: `45c3da5` — planning of the four features with specs and appendices
**Feature list**: 132 features (128 accepted + 4 not_started planned)

---

## WHAT HAS BEEN DONE (planning phase)

Four feature specs and appendices were created, one per feature, following the
project's `feature-spec` skill conventions. All specs reference each other by
feature id where they are siblings in the same delivery.

### `cuaderno_home_tab` (`docs/specs/cuaderno_home_tab.md` + appendix)
- Adds `AppSection.Cuaderno` and `AppDestination.CuadernoHome`
- Tab order: `Mis Terrenos · Cuaderno · Asistente · Ajustes`
- The cuaderno block moves *out* of `Mis Terrenos` into a new top-level screen
- Each land row in `Mis Terrenos` keeps one `Cuaderno` link that opens the tab
  and scrolls that land's card into view (no detail route, no focus steal)
- Launch falls back to `Asistente` when no cuaderno store is injected
- **Screens changed**: `AppNavigation.kt`, `AppShell.kt`, `App.kt`,
  `cuaderno/ui/CuadernoHomeScreen.kt` (new), `lands/LandListScreen.kt`
- **Goldens affected**: 5 `app_shell_*` frames per host, 8 `land_list_*` per host,
  2 `brand_vector_board_*` per host, 2 new per host; many frames stay identical

### `dat_topbar_access` (`docs/specs/dat_topbar_access.md` + appendix)
- Compact `DAT` badge in the top bar of `Mis Terrenos` and `Cuaderno`; one tap
  opens `DAT_TOOL_URL` in the browser; nothing is stored/sent/signed
- Failure notice under the bar: `No se ha podido abrir el navegador. Abre tu
  navegador y busca «DAT Junta de Andalucía».`; stays usable; clears on later
  success
- Card removed from `Aceituna entregada`; stays unchanged on `Ayuda`
- **Supersedes** two clauses of the accepted `dat_link` contract: card placement
  on the entregas screen and the "no new destination" clause; a dated note is
  added to `dat_link.md` without rewriting its acceptance record
- **Screens changed**: `ManijeroTopAppBar.kt`, `AppShell.kt`, `App.kt`,
  `cuaderno/ui/CuadernoScaffold.kt` (remove `footer`), `cuaderno/ui/EntregasScreen.kt`
- **Goldens affected**: `entregas_*` lose the card; `land_list_*`/`cuaderno_*` gain
  the badge; every `coverage_*` frame must stay byte-identical

### `cuaderno_form_defaults` (`docs/specs/cuaderno_form_defaults.md` + appendix)
- **Fecha**: hoy en los tres campos de cada form nueva (`Aceituna entregada`,
  `Gastos`, `Dinero recibido`)
- **Origen**: `Vuelo` preseleccionado en la entrega nueva
- **Campaña**: **una sola regla** para todos los selectores:
  1. Si una campaña almacenada contiene hoy → esa
  2. Si no, la más reciente por etiqueta (`2027/2028` antes que `2025/2026`)
  3. Si no hay nada, la borrador de marzo (solo al guardar)
- **Edición**: nunca aplica defaults; mantiene los valores almacenados tal cual
- **Una sola regla**: todas las nueve superficies empiezan en la misma campaña
- **KDoc**: se reemplaza "an origin is never assumed" por la regla confirmada
- **Screens changed**: `CuadernoModel.kt`, `CuadernoCampaigns.kt`,
  `EntregasState.kt`, `GastosState.kt`, `IngresosState.kt`
- **Goldens affected**: only frames whose visible default changes
  (`entregas_*`, `gastos_*`, `ingresos_*`, `campaigns_*`); others stay identical

### `cuaderno_income_categories` (`docs/specs/cuaderno_income_categories.md` + appendix)
- **18 categorías de gasto** (fijas, code constants), en el orden aprobado
- **7 categorías de ingreso** (fijas), nuevo ingreso comienza en `Venta de aceituna`
- **`Ingreso.categoryId`**: obligatorio, non-blank, uno de los 7 ids; default
  `venta_aceituna`
- **Migración de almacén**: `cuaderno-store-v2` con ingreso de 6 campos; `decode`
  acepte v1 (por defecto `venta_aceituna`) y v2 (estricto); nuevos writes son v2
- **Migración de backup**: `version: 3` con `categoryId` en `ingresos[]`; lectura
  retrocompatible v1→v2→v3; ambos checksums conservados; conteos de preview sin cambios
- **Sin cambios**: regla de importe de gasto, sin categorías personalizadas de
  ingreso, sin backend/chat/sync
- **Notas dated**: `cuaderno_local_store.md` y `cuaderno_backup.md` carry dated
  superseded notes only; acceptance records untouched
- **Screens changed**: `CuadernoModel.kt`, `CuadernoDrafts.kt`, `IngresosState.kt`,
  `IngresosController.kt`, `CuadernoRepository.kt`, `CuadernoStoreFormat.kt`,
  `CuadernoBackup.kt`, `lands/LandBackupFormat.kt`, `lands/LandBackupController.kt`,
  `cuaderno/ui/IngresosScreen.kt`
- **Goldens affected**: `ingresos_*` (nuevo picker y fila más rica), `gastos_*` form
  frames con el picker; otras pantallas deben mantenerse byte-identicas

---

## WHAT REMAINS TO IMPLEMENT (development phase)

Each feature must be implemented in a separate session on the same branch.
Do **not** merge or push until all four are done and the integration PR is ready.

1. **`cuaderno_home_tab`** — navigation refactor, new screen, route tables,
   land-list link, scroll-to-land, previews/tests updates
2. **`dat_topbar_access`** — DAT badge in top bar, failure notice, card removal
   from entregas, test updates
3. **`cuaderno_form_defaults`** — fecha/origen/campaña defaults in all selectors,
   form interaction tests, KDoc changes
4. **`cuaderno_income_categories`** — 18+7 categories, store v1→v2→v3 migration,
   backup version 3, ingreso picker, form row changes

### Commands to run (one at a time, in order)

```sh
# Start feature 1 (example)
./scripts/feature-session.sh --headless cuaderno_home_tab

# When all four are done, integrate:
.agents/skills/github-flow/scripts/batch.sh integrate

# Or run the full screenshot verification:
./gradlew :shared:verifyScreenshots
```

### Integration via github-flow skill

The batch script supports a linear workflow:

```sh
# Next feature (will stop if the previous one is not accepted/finished)
.agents/skills/github-flow/scripts/batch.sh next --note "owner decisions"

# After all four, integrate (push + PR)
.agents/skills/github-flow/scripts/batch.sh integrate
```

The `publish` mode requires each feature's status to be `accepted` in
`feature_list.json`; `passing` does not qualify.

---

## DECISIONS RECORDED (owner decisions, 2026-11-29)

- **Cuaderno tab** becomes the app's main/launch tab; tab order fixed.
- **DAT badge** appears on both `Mis Terrenos` and `Cuaderno` top bars; card
  removed from `Aceituna entregada` and kept in `Ayuda`.
- **Campaign rule**: if any stored campaign contains today, that one; otherwise
  the newest by label; otherwise March draft. One rule for every selector so a
  list and its form never disagree.
- **Expense amount rule**: stays "at least one source" (direct, product line,
  jornales); never required on its own.
- **Income categories**: 7 built-in only; new ingreso starts on `Venta de aceituna`;
  custom categories stay expense-only for now.
- **Store/backup migration**: `cuaderno-store-v2` + `backup version: 3`; both
  backward-compatible; no silent loss of stored records.
- **`dat_link` contract**: superseded clauses get a dated note; acceptance record
  and archived appendix stay untouched; `dat_link` stays `accepted`.

---

## FILES CREATED (planning)

```
docs/specs/cuaderno_home_tab.md              (116 lines)
docs/specs/cuaderno_home_tab.appendix.md     (90 lines)

docs/specs/dat_topbar_access.md              (98 lines)
docs/specs/dat_topbar_access.appendix.md     (98 lines)

docs/specs/cuaderno_form_defaults.md         (91 lines)
docs/specs/cuaderno_form_defaults.appendix.md (88 lines)

docs/specs/cuaderno_income_categories.md     (96 lines)
docs/specs/cuaderno_income_categories.appendix.md (86 lines)
```

All 8 files are under version control in the worktree branch.

---

## GIT STATE (for reference)

```sh
# Current branch
git branch  # -> feature/cuaderno-home-dat

# Recent commits
git log --oneline -5
# 45c3da5 docs(specs): plan the cuaderno home tab, DAT badge, form defaults and income categories
# 86cd472 chore(cuaderno): seed the four planned features
# ed28075 Merge pull request #224 from Jamargle/feature/cuaderno-campana

# Feature list
git diff feature_list.json  # shows the 4 new entries, status not_started
```

---

## NEXT ACTIONABLE STEP

Run the implementation one feature at a time. Example:

```sh
# Feature 1: cuaderno_home_tab
./scripts/feature-session.sh --headless cuaderno_home_tab
# ... implement, test, re-record goldens ...
# Then move to feature 2:
.agents/skills/github-flow/scripts/batch.sh next --note "continue with dat_topbar_access"
# ... etc ...
# Finally integrate:
.agents/skills/github-flow/scripts/batch.sh integrate
```

If you need to pause and resume, each feature's appendix contains a `## Feature
evidence` section and a `## Validator checklist`; resume from the appendix's
`## Handoff` section.

---

## ASK THE USER (if anything is unclear)

- Should the launch fallback (no cuaderno store → `Asistente`) be made explicit
  in the app's `initialDestination` logic, or is the existing behaviour
  sufficient for all shipped hosts?
- For the `cuaderno_income_categories` migration: should the `CuadernoRepository.accepts`
  check reject an ingreso without a known category id, or should it default to
  `venta_aceituna` for safety?
- Any other owner decision that should be recorded before implementation starts?
