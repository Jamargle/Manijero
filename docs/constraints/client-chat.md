# Constraints: Client chat and land context

Durable MUST/MUST NOT rules for client requests, response states, source cards, land context sent with questions, clarification, disclosure, and chat accessibility. Part of the index in [`CONSTRAINTS.md`](../../CONSTRAINTS.md); paths in backticks are relative to the repository root.

## Client request failure

- **MUST**: a request that failed or never reached the answer service MUST NOT be rendered as an
  answer, and recovery MUST keep the exact original wording. The failure lives in
  `ChatHomeState.failure` and is shown as a separate notice — never a transcript entry, never an
  `Asistente` label — while `RetryClicked` re-sends `ChatHomeState.failedQuestion` verbatim and
  appends no second user message (`ChatConversation` classifies the thrown failure; the transport
  signals are the payload-free `AnswerServiceUnavailableException`/`AnswerServiceErrorException`).
  Reason: `network_error_recovery` established that a person must never believe an unanswered
  question was answered, and `response_states`/`answer_source_cards` will render this transcript
  next, so a retryable failure must keep the question recoverable and out of the answer stream.

## Client response states

- **MUST**: a supported answer and an abstention MUST stay distinguishable in the transcript, and
  no answer MUST receive a confident legal-certainty treatment (no badge, checkmark, success green,
  or "verificado" wording). Every assistant entry MUST carry the `answerStatus` it arrived with
  (copied from the decoded `AskResponse.status`, never inferred from `lastResponseStatus`); an
  abstention MUST render its code-owned message verbatim in the transcript with the non-confident
  caution treatment plus an explicit text state label, and MUST NOT add a source, citation marker,
  figure, date, client-authored next step, or any land name except the scope line described under
  "Client land scope", nor branch on an abstention reason (the
  wire payload carries none). Reason: `response_states` established that a person must never read a
  "no lo sé" as a rule or mistake a real answer for legal certainty; `answer_source_cards` and
  `chat_accessibility` render this transcript next.

## Client source cards

- **MUST**: every assistant entry MUST render only the `sources` its own decoded response carried
  (copied at the single creation site `ChatHomeState.ResponseReceived`, never from
  `lastResponseStatus`); the client MUST NOT invent a source, excerpt, date, or link, MUST open only
  an https URL, MUST NOT render a source, reference, figure, or date on an abstention, and MUST NOT
  alter the answer's claim text — only a `[n]` token may become a reference numeral, and only when
  the reply's distinct markers line up exactly with `sources` (a non-conforming payload rewrites
  nothing). Reason: `answer_source_cards` established that marker `[n]` means `sources[n-1]` only
  for a conforming cited set, so a mismatched or non-https payload must fail closed rather than point
  at the wrong document; `chat_accessibility` and `answer_land_scope` render this transcript next.

## Client land context

- **MUST**: the `land_context` sent with a question MUST carry every active stored land whenever at
  least one exists — `mode: all_active`, repository order, opaque local ids verbatim — unless the
  person chose one land in the chat's land context bar, then `mode: selected` over that land only,
  and a chosen land missing from the read at send time MUST send all lands (never a removed land).
  The choice is in-memory conversation state, never persisted. Per land,
  only the optional attributes the question actually needs (`municipality`, `water_regime`,
  `production_method`); it MUST NOT carry a land name, free-text note, area, timestamp, or any
  contract-unknown key, MUST send a needed but unknown stored value as `unknown` (never a guess),
  MUST omit a value it does not have (an unset `municipality`) rather than a placeholder or an empty
  string, MUST use `mode: general` with `lands: []` only when no active land is stored, and MUST NOT
  rewrite the person's exact wording or change the attribute decision silently (a vocabulary change
  is a spec and test change). Removed-list lands MUST NOT enter `land_context`, a clarification, or
  an answer request even when they are the only stored records; that case is `general` with
  `lands: []`. Reason: `minimal_land_context` established that the device's private labels and
  details never leave it with a question, that omission in the payload means "not needed" and never
  "invented", and that the current active lands must be re-read at submit and retry time so an added,
  edited, or removed land is reflected without exposing anything new.

## Land clarification

- **MUST**: a land clarification (`needs_land_clarification`) MUST be decided by the service — never by
  the client — and offered only when the request is `mode: all_active` with two or more lands whose
  known attributes disagree with a retrieved candidate's `applicability`; `general`, a single land, and
  a `selected` request MUST delegate to the accepted answer/abstention path and MUST never be asked to
  clarify again (a `selected` request is a person who has already chosen). A clarification payload MUST
  be exactly the accepted `AskResponse` keys with `answer: ""`, `sources: []`, and a non-empty unique
  list of the request's own opaque land ids; it MUST NOT carry a passage, excerpt, figure, date, or a
  `crop`-based distinction (the request has no crop field), and an omitted/`unknown` land attribute
  MUST never exclude a candidate or be given an invented value. The client MUST resolve `land_ids_to_choose`
  against the local list, show the lands' **saved names and known attributes** (never invent, rename, or
  reorder a land; ignore a returned id it does not store) and, on the person's choice, resubmit the
  **exact original wording** as `mode: selected` over only the chosen local ids with only the needed
  attributes (a chosen land no longer stored degrades to the accepted `general` request) while appending
  **no second user message**. Reason: `land_clarification` established that the service alone knows the
  retrieved source applicability (so the trigger cannot live in the client), that a person must never be
  asked to choose when only one land exists or after they already chose, and that the whole point of the
  feature — the assistant asking instead of guessing one land — is lost if the client fabricates a land,
  loses the person's wording, or dresses the question up as a new one.

## Client land scope

- **MUST**: every assistant entry MUST render only the `land_scope` its own decoded response carried,
  copied at the single creation site `ChatHomeState.ResponseReceived` (never from
  `lastResponseStatus`), and that caption MUST state in plain Spanish which lands were taken into
  account (`general` / all lands / the chosen lands) while MUST NOT naming an id, implying that land
  details prove eligibility, adding a confident or success affordance, or appearing on a failed
  request or a clarification. A land is named only by the scope line `Sobre <nombre>` that
  `chat_land_context_bar` computes from the request sent, read from the local store at send time and
  kept with its entry; it replaces the mode caption only when its mode equals the response's
  `land_scope`, and it is never sent. Reason: `answer_land_scope` established that a person must be
  able to tell at a glance whether an answer used none, all, or the chosen lands without ever being
  told their land's details prove they qualify; `chat_accessibility` renders this transcript next.

## Land data disclosure

- **MUST**: the on-screen data-handling notice MUST describe only the current behaviour — the lands
  are saved device-locally in bounded automatic copies on the same device, and a question sends the
  question as written plus, for a land-aware answer, each land's opaque id and only the needed
  `municipality`/`water_regime`/`production_method` (an unknown value sent as `unknown`; name, zone,
  variety, custom variety, surface, tree count, notes and timestamps never sent). It MUST NOT promise
  recovery after device loss, an uninstall, a cloud copy, or confidentiality beyond what the answer
  service's own terms offer, and MUST NOT name a land, an id, or make any eligibility or legal claim.
  Its sendable-attribute list MUST stay pinned (`privacy/LandDataDisclosure.kt`) and tied to the real
  encoded payload by a test, so adding a sendable dimension fails until the notice is updated.
  Reason: `land_data_disclosure` established that a person must be able to trust the plain-Spanish
  notice to match what the app actually does, so over-promising a backup or under-describing the
  payload is the failure to avoid; `chat_accessibility` audits the surface next, and
  `local_land_auto_backup` made same-device copies real.

## Welcome notice

- **MUST**: the first-use welcome card MUST stay dismissible and non-blocking (composer, suggestions
  and tabs keep working), MUST add no `heading()` and no fact beyond its traced copy
  (`WELCOME_COPY_SOURCES`), and MUST be updated when a source string's facts change. Its dismissed
  flag MUST stay device-local and never be sent or logged; an unreadable store shows the card and a
  refused write still hides it for the session. Reason: `welcome_first_use` summarizes accepted
  coverage, limits, and privacy copy, so drift would make the first screen contradict `Ayuda`.

## Chat accessibility

- **MUST**: the chat surface MUST keep plain-Spanish text on every control and transcript entry (never
  an unnamed button), one `mergeDescendants` node per transcript entry reading its `Tú`/`Asistente`
  label, scope caption, optional state label, and body, and every newly appended assistant reply —
  `answered` as well as `abstained` — a `LiveRegionMode.Polite` node (a `Tú` entry is never
  announced as a reply, and the failure notice MUST stay a polite live region that does not merge its
  retry control, so `Reintentar` remains its own focusable node). It MUST NOT convey any state by
  colour alone, MUST keep a visible focus indication on its controls (Material's default indication,
  or a shared outline that keeps it — never remove it), MUST NOT override Material's minimum
  interactive size (no `LocalMinimumInteractiveComponentSize`), MUST bring the newest transcript
  element (entry, working notice, failure notice, or chooser) into view once per appended element
  without moving the composer's text or focus and without jumping to the page bottom, MUST keep the
  capped content column centred instead of stretched, and MUST NOT render the clarification chooser's
  "no puedo mostrar tus terrenos" fallback before the guarded local read resolves (an unresolved read
  shows only the title and explanation). Reason: `chat_accessibility` established the first
  accessibility baseline for this surface, and a later feature can silently regress a control's name,
  an entry's merged node, an announcement, a target size, or the scroll timing without any test
  failing.
- **MUST**: the surface MUST expose exactly one heading, `¿En qué puedo ayudarte?`, in every state
  (the hero while the conversation is empty, a non-visual 1 dp node at the top of the transcript
  afterwards), and a newly appended assistant entry taller than the visible area MUST be brought into
  view from its top. Reason: [`chat_conversation_layout`](../specs/chat_conversation_layout.md)
  removed the hero after the first question, and a long answer scrolled to its end hid its label and
  scope line.

## Chat surface presentation

- **MUST**: the assistant surface MUST keep one send action: a round 56 dp
  icon-only button beside the question field whose accessible name is `Preguntar` (never unlabeled
  or renamed; owner decision 2026-11-08, reconfirmed 2026-12-01, see
  `DESIGN.md`), MUST keep the `Tú`
  and `Asistente` speaker labels visible inside every transcript entry even when the user entry is
  end-aligned at 85 % of the column, MUST keep the abstention's `Asistente` label, scope caption and
  `Sin respuesta segura` state label together inside its single merged caution node, MUST keep the
  three suggested questions as controls that only fill the composer and never submit, and MUST keep
  the recoverable failure a `ManijeroCallout(Danger)` whose `Reintentar` remains a sibling focusable
  node. Reason: `chat_screen_refresh` restyled this surface; each of these carries meaning that
  colour, alignment or position alone cannot, and a later "cleaner" card could drop a label or merge
  the retry without any test failing.
- **MUST**: the hero and the example questions MUST show only while the conversation has no entry, and
  the example questions MUST be full-width cards (at least 64 dp, never truncated) that only fill the
  field. Reason: `chat_conversation_layout` gives the conversation the screen on a phone.
- **MUST NOT**: a `ChatTestTags` tag MUST NOT change semantics, copy, or layout (it is applied only
  through `Modifier.testTag`), and no product logic reads one; `LocalSmokeGuardTest` checks this.
  Reason: [`local_end_to_end_smoke`](../specs/local_end_to_end_smoke.md) drivers find screen states
  by tag so copy edits never break the smoke test.

## Answer feedback

- **MUST**: an answer rating MUST be offered only under a finished assistant answer (`answered` or
  `abstained`) as two plain-Spanish controls, `Útil` and `No útil`, outside the entry's merged live
  region, after its card and source cards and before `Inspeccionar`; the request body MUST be exactly
  `{"rating":"useful"|"not_useful"}` to `POST /feedback` with no question, answer, land, source,
  index, device, client or free-text value, and the rating MUST stay in memory with the transcript
  (never persisted, logged, or linked to an answer id). Both controls MUST be disabled while that
  send is in flight (one tap, one request — the endpoint has no idempotency), a success MUST replace
  them with the confirmation line so the answer cannot be rated twice, and a failure MUST keep both
  enabled with the plain retry line and no transcript entry, failure notice, or composer change. The
  controls MUST keep their own accessible names, a 48 dp target, wrapping at large text, and a state
  readable from text or semantics rather than colour alone. Reason:
  [`answer_feedback_ui`](../specs/answer_feedback_ui.md) and owner decision 2026-11-06 established
  that a one-tap signal must never carry the person's content or identity, and that a failed send
  must never look counted while an accepted one cannot be counted twice.

## Answer inspector

- **MUST**: the `Inspeccionar` link and the `Inspección de la respuesta` screen MUST exist only for an
  assistant entry whose `inspection` was kept under the local-build rule (the service was built with
  test-build tools **and** the question went to a loopback address), MUST keep it in memory only
  (never persisted, logged, exported, or shared), and MUST show no success colour, check, or other
  certainty treatment. Reason: owner decision 1 in
  [`docs/specs/rag_inspector_view.md`](../specs/rag_inspector_view.md).
