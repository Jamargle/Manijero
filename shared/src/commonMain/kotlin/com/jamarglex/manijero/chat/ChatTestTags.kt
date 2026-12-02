package com.jamarglex.manijero.chat

/**
 * Invisible test tags on the assistant surface, read only by test drivers (the local smoke test in
 * `local_end_to_end_smoke`) so they never depend on Spanish copy.
 *
 * A tag is applied with `Modifier.testTag` and nothing else: it never changes semantics, copy, or
 * layout, and no product logic reads it. `LocalSmokeGuardTest` keeps it that way.
 */
object ChatTestTags {
    const val QUESTION_FIELD = "chat.questionField"
    const val ASK_BUTTON = "chat.askButton"
    const val ANSWERED = "chat.answered"
    const val ABSTAINED = "chat.abstained"
    const val SOURCE_CARD = "chat.sourceCard"
    const val LAND_CLARIFICATION = "chat.landClarification"
    const val FAILURE_UNREACHABLE = "chat.failureUnreachable"
    const val FAILURE_SERVICE = "chat.failureService"
    const val RETRY = "chat.retry"
    const val INSPECT = "chat.inspect"
    const val FEEDBACK_USEFUL = "chat.feedbackUseful"
    const val FEEDBACK_NOT_USEFUL = "chat.feedbackNotUseful"
    const val FEEDBACK_SENT = "chat.feedbackSent"
    const val FEEDBACK_FAILED = "chat.feedbackFailed"
    const val LAND_CONTEXT_BAR = "chat.landContextBar"
    const val LAND_CONTEXT_CHOOSER = "chat.landContextChooser"
}
