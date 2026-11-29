# Validation — dat_topbar_access

- **Verdict:** accept
- **Date:** 2026-11-29
- **Spec:** [`dat_topbar_access.md`](../specs/dat_topbar_access.md)
- **Evidence:** [`Feature evidence`](../specs/dat_topbar_access.appendix.md#feature-evidence)

## Review

The `DAT` action appears on `Mis terrenos` and `Cuaderno` only and opens exactly the official URL through `LocalUriHandler`. Failures leave the badge usable and show a polite message; a later successful open clears it. The Entregas screen no longer carries the card, while `Ayuda` retains its existing card. The dated `dat_link` supersession note amends placement and clarifies that this adds an entry point, not an in-app destination; the acceptance record and archived appendix remain untouched.

The label and its surface meet the contrast checks, the target is 48 dp, and the 2× shell screenshots show the title yielding to the badge. Coverage screenshots are unchanged. No feature-scoped security or privacy issues were found.

## Verification

- `./scripts/init.sh --feature dat_topbar_access` — passed after the implementation and recordkeeping repairs.
- `./scripts/init.sh --fast` — passed; all 10 offline checks.
- `./scripts/init.sh --verify` — passed; quality gate, Android host tests, Android debug assembly and Desktop build.
- `:shared:verifyScreenshots` — passed on Desktop and Android.
- Coverage golden diff — empty; 62 Desktop and 54 Android captures, every changed or new image reviewed.
- `git diff --check` — passed after removing a trailing blank line.
