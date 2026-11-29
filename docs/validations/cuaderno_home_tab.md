# Validation — cuaderno_home_tab

- **Verdict:** accept
- **Date:** 2026-11-29
- **Spec:** [`cuaderno_home_tab.md`](../specs/cuaderno_home_tab.md)
- **Evidence:** [`Feature evidence`](../specs/cuaderno_home_tab.appendix.md#feature-evidence)

## Review

The new `Cuaderno` tab owns the all-lands summary and per-land entry buttons. The app opens there when the cuaderno store is present; land management remains under `Mis terrenos`, with one link per land. Route ownership, Back behavior (including the no-cuaderno fallback), focus scrolling, large text, and independent store read failures match the contract. Android and Desktop inject the clock with the repository; test compositions that exercise cuaderno-enabled flows now inject a fixed clock. The deliberate missing-clock test still pins the `Campañas` settings-row gate.

The feature stays within `commonMain` and adds no dependency, persistence, or platform-specific UI. Updated shell, architecture, design and screenshot documentation matches the implementation. No feature-scoped security or privacy issues were found.

## Verification

- `./scripts/init.sh --feature cuaderno_home_tab` — passed after the repair; JVM tests, both host compiles, and Desktop/Android screenshot verification.
- `./scripts/init.sh --fast` — passed; all 10 offline checks, including 3,526 backend tests.
- `./scripts/init.sh --verify` — passed; reviewed quality gate, Android host tests, Android debug assembly, and Desktop build.
- Repair-specific JVM tests — 14 passed, 0 failed.
- `git diff --check` — passed.
- Desktop/Android goldens — 60 / 52 total; every changed or new image was opened and reviewed. No unrelated cuaderno detail or record golden changed.
