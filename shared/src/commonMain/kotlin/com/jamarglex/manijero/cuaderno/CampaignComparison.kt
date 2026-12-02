package com.jamarglex.manijero.cuaderno

/** How the viewed campaña is compared with the previous one; screen state, never stored. */
enum class ComparisonMode {
    /** Only the earlier campaña's records up to the same point in the year. */
    SAME_DATE,

    /** Every record of the earlier campaña. */
    WHOLE,

    /** No comparison. */
    OFF,
}

/**
 * The previous campaña's figures for the screen's scope, derived on every read and never stored.
 *
 * [totals] and [categories] are empty when [mode] is [ComparisonMode.OFF]. [cutoff] is set only for
 * [ComparisonMode.SAME_DATE]. Invariant: [categories] add up exactly to [totals], because both come
 * from the unchanged total helpers over the same (cut) snapshot.
 */
data class CampaignComparison(
    val earlierLabel: String,
    val mode: ComparisonMode,
    val offered: List<ComparisonMode>,
    val cutoff: CuadernoDate?,
    val totals: CuadernoTotals,
    val categories: CategoryTotals,
)

/** The stored campaña labelled one year before [viewed], or `null` when there is none. */
fun previousCampaign(campaigns: List<Campaña>, viewed: Campaña): Campaña? {
    val first = CampaignLabel.parse(viewed.label)?.firstYear ?: return null
    if (first - 1 < CuadernoDate.MIN_YEAR) return null
    val wanted = CampaignLabel(first - 1).text
    return campaigns.firstOrNull { it.label == wanted }
}

/** The modes a person may choose for [viewed]: the same-date one only while it is running. */
fun offeredModes(viewed: Campaña, today: CuadernoDate): List<ComparisonMode> =
    if (campaignState(viewed, today) == CampaignState.RUNNING) {
        listOf(ComparisonMode.SAME_DATE, ComparisonMode.WHOLE, ComparisonMode.OFF)
    } else {
        listOf(ComparisonMode.WHOLE, ComparisonMode.OFF)
    }

/** The mode a campaña starts with: same date while it runs, otherwise the whole earlier one. */
fun defaultMode(viewed: Campaña, today: CuadernoDate): ComparisonMode =
    offeredModes(viewed, today).first()

/**
 * Today's day and month one year back (29 February maps to 28 February), never later than the
 * earlier campaña's own end date.
 */
fun sameDateCutoff(earlier: Campaña, today: CuadernoDate): CuadernoDate {
    val year = (today.year - 1).coerceAtLeast(CuadernoDate.MIN_YEAR)
    val day = today.day.coerceAtMost(CuadernoDate.daysInMonth(year, today.month))
    val oneYearBack = CuadernoDate(year, today.month, day)
    return if (oneYearBack < earlier.end) oneYearBack else earlier.end
}

/** One land's comparison, or `null` when the earlier campaña has no gasto or ingreso for it. */
fun landComparison(
    snapshot: CuadernoSnapshot,
    viewed: Campaña,
    landId: String,
    today: CuadernoDate,
    requested: ComparisonMode?,
): CampaignComparison? = comparison(
    snapshot = snapshot,
    viewed = viewed,
    today = today,
    requested = requested,
    inScope = { it.includes(landId) },
    totalsOf = { cut, id -> landTotals(cut, id, landId) },
    categoriesOf = { cut, id -> landCategoryTotals(cut, id, landId) },
)

/** The all-lands comparison (every record once, at its full amount), or `null` when nothing earlier exists. */
fun campaignComparison(
    snapshot: CuadernoSnapshot,
    viewed: Campaña,
    today: CuadernoDate,
    requested: ComparisonMode?,
): CampaignComparison? = comparison(
    snapshot = snapshot,
    viewed = viewed,
    today = today,
    requested = requested,
    inScope = { true },
    totalsOf = { cut, id -> campaignTotals(cut, id) },
    categoriesOf = { cut, id -> campaignCategoryTotals(cut, id) },
)

private fun comparison(
    snapshot: CuadernoSnapshot,
    viewed: Campaña,
    today: CuadernoDate,
    requested: ComparisonMode?,
    inScope: (SharedRecord) -> Boolean,
    totalsOf: (CuadernoSnapshot, String) -> CuadernoTotals,
    categoriesOf: (CuadernoSnapshot, String) -> CategoryTotals,
): CampaignComparison? {
    val earlier = previousCampaign(snapshot.campaigns, viewed) ?: return null
    val hasRecords = snapshot.gastos.any { it.campaignId == earlier.id && inScope(it) } ||
        snapshot.ingresos.any { it.campaignId == earlier.id && inScope(it) }
    if (!hasRecords) return null
    val offered = offeredModes(viewed, today)
    val mode = requested?.takeIf { it in offered } ?: defaultMode(viewed, today)
    return when (mode) {
        ComparisonMode.OFF -> CampaignComparison(
            earlierLabel = earlier.label,
            mode = mode,
            offered = offered,
            cutoff = null,
            totals = CuadernoTotals(),
            categories = CategoryTotals(),
        )

        ComparisonMode.WHOLE -> CampaignComparison(
            earlierLabel = earlier.label,
            mode = mode,
            offered = offered,
            cutoff = null,
            totals = totalsOf(snapshot, earlier.id),
            categories = categoriesOf(snapshot, earlier.id),
        )

        ComparisonMode.SAME_DATE -> {
            val cutoff = sameDateCutoff(earlier, today)
            val cut = snapshot.copy(
                gastos = snapshot.gastos.filter { it.date <= cutoff },
                ingresos = snapshot.ingresos.filter { it.date <= cutoff },
            )
            CampaignComparison(
                earlierLabel = earlier.label,
                mode = mode,
                offered = offered,
                cutoff = cutoff,
                totals = totalsOf(cut, earlier.id),
                categories = categoriesOf(cut, earlier.id),
            )
        }
    }
}

/** Current estimate minus earlier estimate, or `null` unless both campañas have an estimate. */
fun estimateDifference(current: CuadernoTotals, earlier: CuadernoTotals): Long? {
    val now = current.rentabilidadCents ?: return null
    val before = earlier.rentabilidadCents ?: return null
    return now - before
}
