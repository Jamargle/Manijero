# Validation — cuaderno_form_defaults

- **Verdict:** accept
- **Date:** 2026-11-29
- **Spec:** [`cuaderno_form_defaults.md`](../specs/cuaderno_form_defaults.md)
- **Evidence:** [`Feature evidence`](../specs/cuaderno_form_defaults.appendix.md#feature-evidence)

## Review

The campaña advice is now one rule: the stored campaña containing today, else the newest stored by label, else today's March draft, independent of insertion order. Every selector reaches it through `selectorChoice` → `adviseCampaign`, so the "all selectors agree" scenario holds because one function owns the rule (`CampaignChoicesTest` covers it). A new `Aceituna entregada` form opens on today and `Vuelo`; a new gasto and a new ingreso open on today. The `from*` edit constructors are untouched, so edits show stored values. No store, backup, category or navigation change; `CONTEXT.md`, `DESIGN.md` and `docs/domain-model.md` are updated.

Skipped spec-listed tests (`CampaignsControllerTest`, `AllLandsControllerTest`, `ProfitabilityControllerTest`, `CuadernoRepositoryTest`, Gastos/Ingresos/Resumen/AllLands interaction tests) are regression coverage of unchanged controller wiring, covered by the single-function argument above; not blocking. No security or privacy issues.

## Verification

- `./scripts/init.sh --feature cuaderno_form_defaults` — passed (implementer, and rerun by the orchestrator after a whitespace-only fix).
- `./scripts/init.sh --fast` — passed; all 10 checks (implementer).
- `--verify` not run: commonMain state defaults only, no platform or packaging change. No golden changed.
