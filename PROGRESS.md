# Project Progress

## Current state

Routine entry point. Exact feature status lives in [`feature_list.json`](feature_list.json); use
[`./scripts/select-feature.sh --status`](scripts/select-feature.sh) to read the board. Feature
contracts, raw evidence, and acceptance records remain in their owning files. Last updated:
2026-12-02.

**Feature status** — 140 of 141 features are accepted; `cuaderno_amortized_expenses` (spread a large gasto over several campañas, brief in `docs/design/cuaderno-refinements/`) is `not_started`. Accepted ones include the Cuaderno refinements (owner decisions 2026-12-02; briefs in [`docs/design/cuaderno-refinements/`](docs/design/cuaderno-refinements/)): `cuaderno_screens_tidy`, `cuaderno_add_campaign` and `cuaderno_shared_records`. Accepted ones include design direction B (owner decision 2026-12-01; briefs in [`docs/design/direction-b/`](docs/design/direction-b/), rules in [DESIGN.md](DESIGN.md) "Direction B"): `cuaderno_category_charts`, `cuaderno_campaign_comparison`, `chat_land_context_bar`, `chat_conversation_layout` and `lands_list_lands_first`. Earlier accepted ones include `qa_knowledge_deployment` (approved knowledge on `origin/main` reaches QA only through the owner's one named command `--qa-knowledge-deploy`, after the quality gate and release gates; QA is checked after every switch and goes back to the previous knowledge on its own if a check fails, with `--qa-knowledge-rollback` by hand; real Docker, Tailscale and GitHub paths exercised only by fakes; validator accept final, no owner walkthrough), `nightly_evaluation` (launchd runs the reviewed, golden, and trap evaluation every night at 00:00 with a cached-answer check; scores on the dashboard and one Telegram alert when a score drops versus the previous run; report-only, never a gate; validator accept final, no owner walkthrough), `knowledge_ops_orchestrator` (daily 10:20 launchd run on the owner's Mac through discover, classify, ingest, impact, validity, and a review-ready folder; one-hour hard stop, 2 retries per step then a reported error, plain summary and a dashboard row; never publishes; validator accept final, no owner walkthrough), `reranker_evaluation` (optional local reranker `BAAI/bge-reranker-v2-m3`, pinned and off by default; owner measurement with `--reranker-measure`: +1 right source, 1 golden question broken, 0 traps worse, slowest 2.0 s extra; verdict OFF, so it stays off as a recorded experiment), `adversarial_trap_set` (26 owner-approved trap questions in five categories in `knowledge/trap_set.json`, listed and decided with `--trap-review` / `--trap-decide`, scored only through the evaluator's `--traps` flag; 3 cooperative-practice traps are answered today, left for `retrieval_threshold_calibration`; owner walkthrough passed), `question_rewriting` (`/ask` appends owner-approved official terms to the retrieval query and keeps the grower's words; 14 pairs approved, 1 rejected; `check` guards reviewed cases; owner walkthrough passed), `semantic_grounding_judge` (offline evaluation command: a pinned local judge, `qwen2.5:7b-instruct-q4_K_M`, different family from the generator, labels each cited draft sentence supported / not supported / unclear over the golden set; report-only, no `/ask` change; scores unchecked against human review; owner walkthrough passed), `usability_session` (Spanish session kit plus --usability-record for anonymous results; owner ran the session on the Desktop QA app; findings not yet reported), `validity_regression_cases` (three reviewed `/ask` regression cases: repealed RD 1077/2014 and the digital notebook abstain because no reviewed source covers them, gaps recorded; the 2026 deadline is flagged expired at an injected as-of date), `local_notice_pipeline` (one offline developer command screens invented/anonymized cooperative notices for personal data and instruction-like text before any call to the local model, then writes a vocabulary list and candidate questions to `build/notice-review/` for human review; nothing reaches `knowledge/`, releases, indexes, evals, or `/ask`; validator accept final, no owner walkthrough), `relevance_classifier` (developer-only offline command that labels discovered candidates relevant / not relevant / unsure plus one procedure-map topic with the local model, treating candidate text as data and failing closed to unsure; writes a deterministic review list outside `knowledge/`, nothing auto-dropped or sent to the corpus, releases, indexes, or `/ask`; validator accept final, no owner walkthrough), `qa_real_device_check` (one --qa-check command verifies the live QA service and the QA Desktop app end to end: reachable, an answer with sources, and an Útil rating; Android out of scope; QA key stays on the Mac; owner walkthrough passed), `qa_service_alerts` (Telegram alerts from a 5-minute launchd job on the owner's Mac when QA is down, not ready, erroring, or unreachable, with one back-to-normal message; a sleeping or off Mac is not detected; owner walkthrough passed), `question_scope_guard` (deliberate pre-retrieval abstention for questions matching a declared coverage omission), `seed_corpus_expansion` (6 sources / 7 passages after a reviewed hold-back), `rag_demo_rehearsal` (one
`./scripts/init.sh --demo-rehearsal` command for the service-level demo steps plus the Spanish
`docs/demo-script.md`; owner walkthrough passed 2026-11-07, land clarification not demoable on the
approved corpus), `qa_server_deployment` (QA on the owner's Mac from the container image over Tailscale Funnel, one named command each for deploy/update/rollback/status/stop, QA-only test-data privacy gate; owner walkthrough passed, update/rollback not exercised live), `answer_cache` (per-process in-memory cache of verified answers and abstentions keyed by normalized question, land context, knowledge identity and as-of day, and model identity; every hit re-verified, at most 24 hours, `MANIJERO_ANSWER_CACHE=off` disables it; validator accept final), `answer_deadline_notices` (code-owned cooperative and expired-deadline notices from reviewed deadline metadata; validator accept final), `monitoring_dashboard` (free Grafana health dashboard on Docker Desktop with plain-language OK/warning/problem boxes; owner walkthrough passed, QA row not exercised), `input_guardrails` (`/ask` screens each question before retrieval with deterministic rules: personal data, prompt injection, and out-of-domain topics get one fixed code-owned Spanish abstention; personal data is never retained, traced, logged, or put in metrics; SIGPAC and land data pass; validator accept final, no owner walkthrough), `validity_checker` (offline, digest-bound check of the reviewed catalog and accepted change-impact signals: explicit expiry versus an injected UTC as-of date, machine-evident repeal/expiry only as a review-required retirement proposal, publication additions as review leads, ambiguous/negated signals never retire; writes one derived `validity-review-v1` artifact outside `knowledge/` and leaves the corpus, releases, indexes, and `/ask` untouched; validator accept final, no owner walkthrough), `official_page_change_monitor`
(developer-only offline-in-tests command that compares approved FEGA, MAPA, and Junta PAC page
snapshots by exact-byte/text hash and a bounded normalized diff, writes a deterministic report and
last-good state outside `knowledge/`, and never fetches in tests or changes catalog/releases/indexes
or `/ask`; validator accept is final, no owner walkthrough), `feedback_endpoint` (privacy-minimal
`POST /feedback` rating, only `useful`/`not_useful`, per-process counts with no stored content,
identifiers, or idempotency; validator accept, no owner walkthrough), `answer_feedback_ui` (`Útil` /
`No útil` under each finished answer in the shared chat; sends only that rating through the pilot-token
transport, thanks line locks the answer, failure keeps both enabled; in-memory, no identifiers;
validator accept, no owner walkthrough) and `contract_fuzz_tests` (developer-only seeded conformance suite generated from `contracts/openapi.yaml`: contract-valid requests get schema-valid `/ask` responses, invalid ones get generic 4xx, and a guard fails on FastAPI-vs-contract drift; offline and fixture-corpus only), `domain_procedure_map`
(git-tracked, reviewed-taxonomy index of 16 olive-grove topics in `knowledge/procedure_map.json` with
an offline validator; every topic stays `proposed`, 15 of 16 `uncovered`; validator accept, no owner
walkthrough by owner decision), `legal_document_parser` (quarantined
official PDFs → deterministic Markdown plus a provenance manifest, outside `knowledge/` and never
answerable; tables and Spanish OCR only through an optional pinned runtime, fake/fixture-verified),
`legal_structure_chunker` (offline developer command that splits that Markdown into
article/chapter/annex chunks with contextual prefixes and catalog-only validity, outside `knowledge/`
and never answerable; validator accept, no owner walkthrough by owner decision), `structured_chunk_index`
(developer command indexing only reviewed chunk sets for BM25/vectors,
read by `/ask` only with a flag in local development or QA; source-level review, no quality claim;
validator accept, no owner walkthrough),
`corpus_security_rules` (offline scan
that rejects prompt-injection or nominal-listing documents at ingestion without keeping their bytes
or text, plus a canonical release gate that refuses a single identifier shape; heuristic, precision
unmeasured), `rag_inspector_view` (developer
`Inspeccionar` view of retrieved passages, scores, and verification steps; local test builds on a
loopback service only, data sent only in the `development` profile; validator accept, no owner
walkthrough by owner decision), `backend_health_metrics`
(privacy-safe `GET /metrics` in Prometheus text format, open locally and pilot-token gated in QA;
validator accept, no owner walkthrough by owner decision), `client_environment_builds` (one
`manijeroEnvironment` setting builds local or `Manijero QA` test apps side by side; QA address is a
git-ignored file or placeholder until `qa_server_deployment`), `welcome_first_use` (dismissible
first-use welcome card in the chat, reopened from `Ayuda` with `Ver bienvenida`; validator accept,
no owner walkthrough by owner decision), `answer_pipeline_trace` (off-by-default
local answer trace; question and answer text only in the `development` profile; 7-day purge),
`environment_profiles` (explicit local and QA settings with locally generated, git-ignored access
keys and separate knowledge-release folders; QA is a placeholder template, prod unconfigured),
`backend_container_image` (build,
start, status, and stop commands for the answer service in Docker Desktop; owner walkthrough on the
owner's Mac), `client_pilot_credentials` (build-time
pilot token in test builds only, sent on `/ask` over https or loopback; debug-only revision re-accepted 2026-11-01; owner walkthrough passed), `local_end_to_end_smoke` (one command
that checks Desktop and the Android emulator against the running local service; owner walkthrough on the
owner's Mac), `local_full_rag_stack` (start, stop,
and status commands for the full local service; owner walkthrough on the owner's Mac), `numeric_grounding_check`
(lexical numeric/date/deadline check on drafts; fixtures only), `local_generation_provider` (off by
default; measured on the owner's Mac, host decision pending), `knowledge_reindex_release`
(rehearsed locally only; no host step executed), `local_rag_bootstrap` (one guided setup
command and a status check, walked through on the owner's Mac), `mock_answer_server` (Desktop and
emulator walkthroughs not yet run), and `local_service_connection` (test builds only);
`private_pilot_distribution` was removed from the feature list by owner decision (2026-11-11): no distribution is planned for now; its spec is archived in `docs/archive/specs/`. `local_load_test`,
`rag_demo_rehearsal`, `seed_corpus_expansion`, `ci_quality_gates`, `qa_knowledge_deployment`, and `nightly_evaluation` are `accepted`. No `not_started`
features remain; the MasterPlanV3 work was ordered
local environment first, then the QA environment for remote real-device testing; prod is not planned yet. `feature_list.json` and the selector remain the status authority;
this page does not duplicate the feature-id list.

**Batch 2 (2026-11-11)** — five evaluation/operations features accepted without an owner walkthrough, on the
owner's 2026-11-10 decisions: `hosted_review_pull_requests` (ready reviews become GitHub pull requests to
`main` from `knowledge-review/<package>`, carrying before/after evaluation counts; the tool never merges;
the `protected-main` ruleset is committed and applied by one owner command; live GitHub path unexercised),
`retrieval_threshold_calibration` (report-only sweep recommending a 1.5 retrieval threshold; the `/ask`
default and knowledge are unchanged), `evaluation_metrics_report` (hit@1/3/5, MRR, abstention, and
calendar accuracy per version, faithfulness only with the pinned local judge, report-only under
`build/eval-reports/`), `colloquial_ab_evaluation` (three-arm report over owner-approved variants; 0 of 49
variants are approved today, so no owner measurement exists), and `ci_quality_gates` (deterministic fixture
plus 17-case baseline, owner-reviewed 2026-11-11, checked once inside `./scripts/init.sh --verify`; no new
workflow or branch protection).

**Cuaderno de campaña (2026-11-29)** — eight features accepted on the owner's 2026-11-28 decisions, all
device-local and in `shared/src/commonMain`, delivered in one branch for one pull request:
`cuaderno_local_store` (a `cuaderno-store-v1` aggregate per device, records tied to land ids, cascade on
permanent land deletion), `cuaderno_campaign` (March→March campaña by default, advised for today,
adjustable in `Ajustes`; the viewed campaña is screen state, never stored), `land_expenses` (gastos with a
built-in or custom category plus an amount, product lines and/or jornales), `land_entregas_income`
(entregas in kilos and vuelo/suelo with an optional prueba that yields litres, and separate dated
income records never derived from entregas), `land_profitability` (rentabilidad estimada = income −
expenses, always shown beside both totals, `Sin datos` when one side is absent), `all_lands_summary` (the
all-lands card and breakdown on `Terrenos`, with `Gastos generales (sin terreno)`), `cuaderno_backup` (the
whole cuaderno travels in the portable land file; a `version: 1` file restores lands only and never
touches the cuaderno) and `dat_link` (each surface only opens the Junta de Andalucía's official DAT tool
in the browser; Manijero never creates, signs, stores, validates, or files a DAT). No owner walkthrough or
real-device run was done; acceptance rests on automated tests and reviewed screenshots.

**Product shape** — shared Compose chat, lands, the per-land cuaderno de campaña, and help surfaces in
`shared/src/commonMain`, hosted by Android and Desktop. Land records stay on-device in the `land-store-v2` aggregate (active and
removed sections), migrated once from `land-store-v1`; removed lands remain local until the user
permanently deletes them.
The local FastAPI service exposes liveness-only `/health`, campaign-plus-corpus readiness at
`/ready`, and `/ask`; the separate `pilot` profile adds per-client bearer authentication,
per-worker rate limiting, a bounded request body, and metadata-only logging. Android and
Desktop use overridable local development URLs; their test builds (never release builds) add a
`Conexión` screen under `Ayuda` to set, remember, and check (`/health`, `/ready`) the service
address. Test builds (Android debug, Desktop `run`; never release or packaged) send a pilot bearer token on `/ask` once the owner saves one
(`client_pilot_credentials`).
The reviewed corpus contains four official sources and four literal passages for three topics
in the Andalusian PAC single application for 2026. Ingestion now runs an offline corpus-security
scan (`corpus_security_rules`): a nominal listing or model-directed document is rejected with a fixed
category and its quarantined bytes and text are deleted, and the canonical release gate refuses a
single identifier shape in metadata, passage text, or location. `/ready` and `/ask` require an explicit
`MANIJERO_ACTIVE_CAMPAIGN`; no hosted model or public deployment is implemented. Scheduled
source scans exist only as a manual-dispatch runner plus disabled, unrehearsed systemd templates
(`knowledge_update_scheduler`); no host runs them and no freshness is claimed. A pinned local `BAAI/bge-m3` artifact and a derived
passage-embedding index now exist, but stay off the default answer path: `/ask` uses the reviewed
BM25 retrieval unless the accepted opt-in Chroma/RRF hybrid mode is configured
(`chroma_hybrid_retrieval`; no answer-level improvement measured). Gated Gemini drafting code exists
(`gemini_generation_provider`) but ships no transport and an all-`null` limits record, so generation
stays extractive; no model has been called. By owner decision (2026-10-31) Gemini is postponed: no
spending for now, and local open-weight generation (`local_generation_provider`) is tried first:
an opt-in, off-by-default `local` provider drafts through loopback Ollama with a pinned
Apache-2.0 model and the same verify-then-extractive fallback; it was measured only on the
owner's Mac in development (numbers in its appendix evidence, no quality claim or host
recommendation), and the pending pilot review keeps it out of the pilot profile.
Reviewed knowledge can now be packaged into immutable, hash-addressed releases that pass structure,
BM25-fingerprint, citation, and no-regression gates before an atomic publish with rollback
(`knowledge_reindex_release`); the service reads them only when the opt-in
`MANIJERO_KNOWLEDGE_RELEASE_ROOT` is set. It was rehearsed only in a local temporary root. `./scripts/init.sh --local-rag-setup`
(`local_rag_bootstrap`) has since built every local artifact and a Chroma-packaged release in
`~/manijero/local` on the owner's Mac only; no release root exists on any host. `./scripts/init.sh
--local-rag-start` / `--local-rag-service-status` / `--local-rag-stop` (`local_full_rag_stack`) run that
full hybrid-plus-local-drafting service on loopback. `./scripts/init.sh --container-build` /
`--container-start` / `--container-status` / `--container-stop` (`backend_container_image`) build and
run the same service as an arm64 Docker Desktop image with the published release and `bge-m3`,
drafting through Ollama on the host via a fixed relay.

**Known limitations (do not over-claim)** — one line each; the exact wording, numbers, and links
are in [`docs/progress/known-limitations.md`](docs/progress/known-limitations.md). Read the full item
before making any claim in its area.

- Answers need the local service and an explicit campaign; legal scope is only the narrow reviewed
  corpus in [`knowledge/pac_coverage.md`](knowledge/pac_coverage.md).
- The metrics report stays report-only; the reviewed baseline gate inside `./scripts/init.sh --verify`
  blocks only hit@1/3/5, abstention, and MRR drops over the synthetic fixtures and the 17-case
  author-reviewed sample with visible gaps (17/17 states, 9/12 expected source and passage). It proves
  "these agreed numbers did not get worse"; no general-accuracy or legal-review claim.
- The question-scope guard is lexical: questions on declared omissions (aid amounts, individual cases,
  reclamaciones) abstain before retrieval, but an unlisted paraphrase can still reach retrieval.
- The 149 screenshot baselines (79 Desktop, 70 Android) are host-rendered pixel checks, not device, accessibility, usability, or iOS
  evidence; known 2× text wrapping on compact layouts, including grouped money, and single-line dropdown values cut short at 360 dp.
- Land-field, search, and summary decisions have no target-user or real-device upgrade evidence.
- Usability: the session kit and `--usability-record` are ready (`usability_session`, `passing`); no real session has run, and the recorder's personal-data screen is lexical.
- Land data is device-local: removal is recoverable, up to three same-device automatic copies, and one plaintext
  export file; losing the device without an export still loses records. Android backup exclusion is
  verified by inspection only; picker, file dialog, and screen-reader flows have no device evidence.
- The cuaderno de campaña (`cuaderno_local_store` and its seven siblings) is device-local and separate from
  the chat: no sync, no telemetry, no answers built from its figures, and no owner walkthrough or
  real-device evidence. Its only path off the device is the portable file (`cuaderno_backup`), whose
  restore replaces both stores without a transaction; a `version: 1` file restores lands only. Totals are
  only as good as manual entry, and the DAT card (`dat_link`) only opens the Junta's page.
- Pilot privacy gates are closed (review `pending`); retention and redaction are tested locally only.
- Answer feedback (`POST /feedback`) is an anonymous fixed rating with no storage or answer linkage; counts are per process, there is no export or idempotency (a retry counts again), and the pending review does not name feedback yet. The shared chat's `Útil`/`No útil` rating (`answer_feedback_ui`) is in memory only, unlinked, lost on restart, and unavailable against the mock service.
- The answer cache is in memory, per process, lost on restart, with no container or QA setting; a hit has no
  `inspection`; no owner walkthrough, not measured on the owner's Mac.
- Source monitoring, document ingestion, change-impact analysis, and reviewed update packages are local,
  manual, synthetic-fixture-backed, and guarantee neither completeness nor currency.
- The procedure map is an unreviewed taxonomy: 16 `proposed` topics, 15 `uncovered`, no owner or
  target-user review; an index, not evidence or a coverage gate.
- Parsed legal-document Markdown is derived review input outside `knowledge/` and never answerable;
  tables and Spanish OCR are verified with in-process fakes and small fixtures only (no measured accuracy).
- Legal chunk sets are derived review input outside `knowledge/`, split only on explicit
  article/chapter/annex lines (títulos, secciones, and disposiciones stay inside their chunk), with
  validity only from the reviewed catalog; never answerable, no accuracy claimed.
- The cooperative-notice screen (`local_notice_pipeline`) is a lexical Spanish heuristic tested only on
  invented notices; output is unreviewed and no extraction quality is measured.
- Corpus security exclusion (nominal listings, personal identifiers, model-directed text) is a
  conservative Spanish-first heuristic with no override; it can miss a reworded listing or instruction,
  and a false positive removes that document from automation.
- The test-build `Conexión` screen has unit, guard, compile, and screenshot evidence only; no GUI run.
- The full local service (start/stop/status) is walked through on the owner's Mac only, with no app question sent; status shows configuration, not per-answer use.
- The answer service container is walked through on the owner's Apple-silicon Mac only (no app question sent); arm64 only, about 5.6 GB per image, never pruned.
- The local smoke test (`--local-smoke`) passed once on the owner's Mac (offscreen Desktop, API 37 emulator); it proves reach and rendering, not answer quality, and lands kept could not be observed (no lands existed on the emulator).
- Environment profiles: QA has only a placeholder template and empty release folder, prod is unconfigured, and the local service does not enforce local access keys; tested in temporary homes only.
- Hosted review PRs (`hosted_review_pull_requests`) never merge and were verified only with a fake `gh` and a
  local bare remote: the live push/PR and the `protected-main` ruleset are unexercised, zero required
  approvals means no enforced second reviewer, and a push followed by a failed create leaves a branch the
  owner must delete.
- The threshold recommendation (`retrieval_threshold_calibration`, 1.5) rests on 75 author-reviewed items and
  BM25 only: trap abstentions rise 16→18 with no golden right-source loss, but trap-013 stays answered until
  2.5, where golden right sources fall 29→21; it is advisory, `/ask` is unchanged, and the hybrid vector
  floor stays uncalibrated.
- Evaluation metrics (`evaluation_metrics_report`) are report-only over 49 approved golden, 26 approved traps,
  and the reviewed 17-case sample (12 answered, 5 abstained, no clarification case today), with BM25 and
  extractive answers; faithfulness is `judged` only when the local judge runs; no quality claim.
- The CI quality gate (`ci_quality_gates`) compares deterministic fixtures and the 17-case reviewed sample
  to a committed baseline reviewed on 2026-11-11; it detects drops in those numbers only and says nothing
  about live answers, and the reviewer entry is an attestation rather than proof of review.
- The colloquial A/B (`colloquial_ab_evaluation`) is report-only and only owner-approved variants are scored;
  all 49 committed variants are still drafts, so no owner-approved measurement or adoption exists.
- The question glossary (`question_rewriting`) is exact-token only, can pull unrelated passages with a broad
  pair, and is not applied by release gates (full text in known limitations).
- The daily knowledge update run (`knowledge_ops_orchestrator`) runs only while the Mac is awake, shows on the dashboard only while the local service runs, uses unconfirmed FEGA/MAPA/Junta page addresses, and was verified offline only (full text in known limitations).
- The nightly evaluation (`nightly_evaluation`) runs only while the Mac is on at 00:00, shows on the dashboard only while the local service runs, needs Ollama for faithfulness, alerts only on a score drop, and was verified offline only (full text in known limitations).
- Hosted operations are prepared but not deployed; no host, domain, tunnel, or release artifacts exist.
- QA test builds exist (`--android-qa`, `--desktop-qa`) but point at a placeholder address until `qa_server_deployment`; no QA build has run on a device. `./scripts/init.sh --qa-check` (`qa_real_device_check`) checks the QA Desktop app offscreen against live QA; no Android device or emulator check is planned (owner has no device, 2026-11-07; see known limitations).
- The health dashboard runs only on the owner's Mac, is not alerting, shows QA as "Not set up yet", uses initial thresholds, and its image pins have no digests yet; the local row was checked in the owner walkthrough, the QA scrape is unverified.
- Only test builds carry the pilot token (release and packaged apps cannot reach a pilot service); it is extractable from a test build; token auth is tested against an in-process fake only, with no live pilot-profile answer observed.
- The mock answer service serves fixed contract examples only (not real or legal answers), on loopback for Desktop and the Android emulator.
- Local `bge-m3` embeddings and Chroma hybrid retrieval are off the default answer path; measured
  on the development Mac only, with no answer-level improvement over BM25.
- The numeric-fact draft check is lexical and Spanish-only, rejects some correct paraphrases (ranges,
  an added year), and its effect on live local drafts is not measured.
- The answer trace is off by default and local-only tested; old traces are purged only while the service runs.
- The answer inspector shows only in test builds talking to a loopback service in the `development` profile; a real device on a LAN address never shows it, and no GUI run was done.
- Health metrics (`GET /metrics`) are per-process counts that reset on restart; source-update recency shows only when its state folder is set; in-process tests only.
- The `/ask` input screen (personal data, prompt injection, off-topic) is lexical, Spanish and English only, and fires only on listed topics; names and addresses are not screened.

**Detail on demand**

- [`docs/progress/current-state.md`](docs/progress/current-state.md) — short product narrative and evidence boundaries.
- [`docs/progress/known-limitations.md`](docs/progress/known-limitations.md) — full text of every known limitation.
- [`docs/progress/session-log.md`](docs/progress/session-log.md) — chronological pointer index; one line per event, never repeated verification.
- [`docs/specs/<feature-id>.md`](docs/specs/) — behavior and focused verification; the sibling appendix holds planning and implementation evidence.
- [`docs/validations/<feature-id>.md`](docs/validations/) — acceptance evidence and limits.
- [`docs/risks-and-open-questions.md`](docs/risks-and-open-questions.md) — unresolved risks and decisions.

## Start and verify

Tiers, cheapest first; `./scripts/init.sh` holds the exact commands.

- Toolchain check: `./scripts/init.sh` (default; prints the same commands).
- Run a feature: `./scripts/feature-session.sh [--agent claude|codex|opencode] [feature-id]` opens a new agent session that runs `feature-flow` for that one feature (default: Claude Code and the next feature). One session per feature.
- Next feature: `./scripts/select-feature.sh --next` — the next dependency-ready feature id and its next role; `./scripts/select-feature.sh --status` prints the board and unfinished-feature readiness. Use these instead of reading `feature_list.json` by hand.
- Focused feature check: `./scripts/init.sh --feature <feature-id>` — runs the command block the feature spec publishes between its `<!-- verify:start -->` and `<!-- verify:end -->` markers.
- No-device tier: `./scripts/init.sh --fast` — `:shared:jvmTest`, `contracts/validate_examples.py`, the backend pytest suite, the `source-catalog-v1` validation of `knowledge/source_catalog.json`, and the five offline evaluators over `backend/tests/fixtures/`.
- Full gate: `./scripts/init.sh --verify` (`--full`) — `--fast` plus `:shared:testAndroidHostTest`, `:androidApp:assembleDebug`, and `:desktopApp:build`.
- Backend unit tests alone: `./scripts/init.sh --backend-tests [targets]` — needs pytest; with none available, `--fast` prints the virtualenv recipe, skips the suite locally, and fails under `CI`.
- Backend Python (3.10+): `./scripts/init.sh --setup-python` builds the shared environment once per requirements change and links it as `backend/.venv` in every checkout and worktree. Start the local API: `./scripts/init.sh --backend` (links that environment if needed and launches Uvicorn). Android build: `./scripts/init.sh --android`; build, boot an emulator if needed, install, and launch: `./scripts/init.sh --android-run` (uses the first configured AVD when none is running). Launch Desktop: `./scripts/init.sh --desktop`.
- Local smoke test (owner, needs `--local-rag-start` and a booted emulator): `./scripts/init.sh --local-smoke` prints one `PASS`/`FAIL` line for Desktop and the Android emulator, then a `Result:` line; steps in [`docs/owner-guide/local-checks.md`](docs/owner-guide/local-checks.md).
- Mock answer service (no Python): `./scripts/init.sh --mock` starts it in the background on the apps' default address and prints it, `--mock-status` reports it, `--mock-stop` stops it; owner steps in [`docs/owner-guide/mock-service.md`](docs/owner-guide/mock-service.md).
- Output is compact: one line per passing check and the tail of a failing log; full logs stay in `build/verify-logs/` (`MANIJERO_VERBOSE=1` prints them inline, `MANIJERO_FAIL_TAIL=<n>` sets the tail length).
- The offline checks pin `--as-of 2026-10-13` so runs are deterministic; override with `MANIJERO_AS_OF=YYYY-MM-DD`.

Evaluator flags, report-only caveats, and a feature's own commands live in its spec; the reviewed-baseline metric gate in `--verify` is the only regression gate, and every other metric stays report-only (see the limitations above).
