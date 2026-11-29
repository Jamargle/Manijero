package com.jamarglex.manijero.cuaderno

/**
 * The campaña a screen is working in: a stored one, or the one that would be created when a record
 * is saved. [New] is never persisted by this type; nothing here writes.
 */
sealed interface CampaignChoice {
    /** A stored campaña. */
    data class Stored(val campaign: Campaña) : CampaignChoice

    /** A campaña that does not exist yet; only a record's save may create it. */
    data class New(
        val label: String,
        val start: CuadernoDate,
        val end: CuadernoDate,
    ) : CampaignChoice
}

/** Where a campaña sits relative to today, for its plain state line. */
enum class CampaignState {
    /** Today is inside the stored dates. */
    RUNNING,

    /** Today is after the stored end. A terminada campaña stays readable and selectable. */
    ENDED,

    /** Today is before the stored start. A future-dated or adjusted campaña is not an error. */
    UPCOMING,
}

/** Whether a campaña's dates can be stored next to the others without colliding. */
sealed interface CampaignFit {
    /** No other campaña shares the label or overlaps the range. */
    data object Fits : CampaignFit

    /** Another stored campaña already carries this label. */
    data object LabelTaken : CampaignFit

    /** The range shares at least one day with the campaña named [label]. */
    data class Overlaps(val label: String) : CampaignFit
}

/**
 * The choice a screen starts with for [today]: the campaña whose dates contain today, else the one
 * carrying today's March label, else today's March draft (not created here).
 */
fun advisedChoice(campaigns: List<Campaña>, today: CuadernoDate): CampaignChoice =
    when (val advice = adviseCampaign(campaigns, today)) {
        is CampaignAdvice.Containing -> CampaignChoice.Stored(advice.campaign)
        is CampaignAdvice.SameLabel -> CampaignChoice.Stored(advice.campaign)
        is CampaignAdvice.Suggested -> CampaignChoice.New(
            label = advice.label,
            start = advice.start,
            end = advice.end,
        )
    }

/**
 * Every stored campaña as a choice, newest first. The label is the identity a person reads, so the
 * order follows it; adjusted dates never reorder the list.
 */
fun storedChoicesNewestFirst(campaigns: List<Campaña>): List<CampaignChoice.Stored> =
    campaigns.sortedByDescending { it.label }.map { CampaignChoice.Stored(it) }

/** Where [campaign] sits relative to [today]; [today] is passed in, never read here. */
fun campaignState(campaign: Campaña, today: CuadernoDate): CampaignState = when {
    today > campaign.end -> CampaignState.ENDED
    today < campaign.start -> CampaignState.UPCOMING
    else -> CampaignState.RUNNING
}

/**
 * The choice a selector shows when its caller has none yet.
 *
 * The advised choice normally wins. When it is a [CampaignChoice.New], it is offered only where
 * [includeNew] is given (a surface that can save a record); a read-only surface falls back to the
 * newest stored campaña, and with none stored there is no choice to show. A [includeNew] whose label
 * an existing campaña already carries is ignored, so no option can be duplicated.
 */
fun selectorChoice(
    campaigns: List<Campaña>,
    today: CuadernoDate,
    includeNew: CampaignChoice.New? = null,
): CampaignChoice? {
    val advised = advisedChoice(campaigns, today)
    if (advised is CampaignChoice.Stored) return advised
    val creation = includeNew?.takeIf { candidate -> campaigns.none { it.label == candidate.label } }
    return creation ?: storedChoicesNewestFirst(campaigns).firstOrNull()
}

/**
 * Whether [start]–[end] can be stored as the campaña labelled [label], ignoring the campaña
 * [excludeId] when dates are being changed.
 *
 * It mirrors `CuadernoRepository.requireCampaignFits` exactly: another campaña with the same label
 * makes it impossible, and ranges that share a day overlap. Callers must check this before
 * `createCampaign` or `updateCampaign`, because those throw instead of returning a result.
 */
fun campaignFit(
    campaigns: List<Campaña>,
    label: String,
    start: CuadernoDate,
    end: CuadernoDate,
    excludeId: String? = null,
): CampaignFit {
    for (existing in campaigns) {
        if (existing.id == excludeId) continue
        if (existing.label == label) return CampaignFit.LabelTaken
        if (existing.start <= end && existing.end >= start) return CampaignFit.Overlaps(existing.label)
    }
    return CampaignFit.Fits
}
