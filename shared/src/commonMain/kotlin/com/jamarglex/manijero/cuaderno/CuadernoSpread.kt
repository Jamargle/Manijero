package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.LandAbsence
import com.jamarglex.manijero.lands.LandSnapshot

/** The fewest campañas a gasto can be spread over. */
internal const val MIN_SPREAD_COUNT: Int = 2

/** The most campañas a gasto can be spread over. */
internal const val MAX_SPREAD_COUNT: Int = 30

/**
 * How one gasto is spread over [count] campañas, starting at the gasto's own campaña.
 *
 * [endedCampaign] is the label of the campaña `Terminar` moved every remaining part into (it may be
 * the last one): later campañas carry nothing. It is tied to that campaña, not to a part number, so
 * changing the count or the first campaña keeps it; [endedPart] says which part it is for a given
 * first campaña, or `null` when it falls outside the series. Stored with the gasto.
 */
data class SpreadPlan(val count: Int, val endedCampaign: String? = null) {
    init {
        require(count in MIN_SPREAD_COUNT..MAX_SPREAD_COUNT) { "A spread covers 2 to 30 campañas" }
        require(endedCampaign == null || CampaignLabel.parse(endedCampaign) != null) { "The ending is not a campaña label" }
    }

    /** The part number of the ending campaña in the series starting at [first], or `null` when there is none or it is outside. */
    fun endedPart(first: CampaignLabel): Int? {
        val ended = endedCampaign?.let { CampaignLabel.parse(it) } ?: return null
        val number = ended.firstYear - first.firstYear + 1
        return number.takeIf { it in 1..count }
    }
}

/**
 * Which part of a spread gasto a derived record is. Only ever built by [expandSpread]; never stored
 * or encoded. A gasto carrying a part has the part's céntimos as its [Gasto.totalCents].
 */
data class SpreadPart(
    val number: Int,
    val count: Int,
    val wholeCents: Long,
    val partCents: Long,
    /** `true` when `Terminar` ended the gasto here: this part holds the ones moved into it (possibly none, in the last campaña). */
    val includesRemaining: Boolean,
) {
    init {
        require(count in MIN_SPREAD_COUNT..MAX_SPREAD_COUNT && number in 1..count) { "The part is out of range" }
        require(partCents in 0..wholeCents) { "The part is out of range" }
    }
}

/** `true` when [totalCents] is too small for every one of [count] parts to hold a whole céntimo. */
internal fun spreadTooSmall(totalCents: Long, count: Int): Boolean = totalCents < count

/**
 * The céntimos each carrying campaña takes, in order: the floor of [totalCents] over [count],
 * leftover céntimos one each to the first campañas. With an ending part, that part also takes every
 * later one, and the list stops there. The parts always sum to [totalCents].
 */
internal fun spreadParts(totalCents: Long, count: Int, endedPart: Int? = null): List<Long> {
    require(totalCents >= 0) { "The amount is out of range" }
    val base = totalCents / count
    val extra = (totalCents % count).toInt()
    val all = List(count) { index -> base + if (index < extra) 1 else 0 }
    val ended = endedPart ?: return all
    return all.take(ended - 1) + all.drop(ended - 1).sum()
}

/** The campaña label [offset] years after [first], or `null` past the last representable year. */
internal fun CampaignLabel.plusYears(offset: Int): CampaignLabel? =
    if (firstYear + offset > CampaignLabel.MAX_FIRST_YEAR) null else CampaignLabel(firstYear + offset)

/** A land's days in the app: from creation or recovery up to removal; `to == null` is still present. */
internal data class PresencePeriod(val from: CuadernoDate, val to: CuadernoDate?)

/**
 * Which lands were in the app at any time during a campaña, from the land store's creation,
 * removal and recovery days. Edge days count (a land created on the last day, or removed on the
 * first day, was there). A land the store knows nothing about is never present.
 */
internal class LandPresence(lands: LandSnapshot) {
    private val periods: Map<String, List<PresencePeriod>> = buildMap {
        val absences = lands.absences.groupBy { it.landId }
        lands.active.forEach { land -> put(land.id, periodsOf(land.createdAtEpochMillis, absences[land.id], null)) }
        lands.removed.forEach { removed ->
            val removedOn = landCreatedOn(removed.removedAtEpochMillis)
            put(removed.land.id, periodsOf(removed.land.createdAtEpochMillis, absences[removed.land.id], removedOn))
        }
    }

    private fun periodsOf(createdAt: Long, closed: List<LandAbsence>?, openRemoval: CuadernoDate?): List<PresencePeriod> {
        var from = landCreatedOn(createdAt)
        val result = mutableListOf<PresencePeriod>()
        closed.orEmpty().sortedBy { it.removedAtEpochMillis }.forEach { absence ->
            result += PresencePeriod(from, landCreatedOn(absence.removedAtEpochMillis))
            from = landCreatedOn(absence.recoveredAtEpochMillis)
        }
        result += PresencePeriod(from, openRemoval)
        return result
    }

    /** Whether [landId] was in the app on at least one day of [campaign]. */
    fun isPresent(landId: String, campaign: Campaña): Boolean {
        val own = periods[landId] ?: return false
        return own.any { it.from <= campaign.end && (it.to == null || it.to >= campaign.start) }
    }
}

/**
 * [snapshot] with each spread gasto replaced by one derived gasto per existing campaña of its
 * series: the campaña [number] years after its own, by label. A derived gasto carries that part's
 * céntimos, split among only the ticked lands present in that campaña (an empty list when none
 * was), and is dated on the campaña's first day. The result is for reading figures and lists only:
 * it is never written, so a derived part can never become a stored gasto.
 */
internal fun expandSpread(snapshot: CuadernoSnapshot, lands: LandSnapshot): CuadernoSnapshot {
    if (snapshot.gastos.none { it.spread != null }) return snapshot
    val presence = LandPresence(lands)
    val byLabel = snapshot.campaigns.associateBy { it.label }
    val ownLabels = snapshot.campaigns.associate { it.id to CampaignLabel.parse(it.label) }
    val gastos = snapshot.gastos.flatMap { gasto ->
        val plan = gasto.spread ?: return@flatMap listOf(gasto)
        val first = ownLabels[gasto.campaignId] ?: return@flatMap emptyList()
        val whole = gastoTotal(gasto.amountCents, gasto.productLines, gasto.jornales)
        val endedPart = plan.endedPart(first)
        val parts = spreadParts(whole, plan.count, endedPart)
        parts.mapIndexedNotNull { index, cents ->
            val campaign = first.plusYears(index)?.let { byLabel[it.text] } ?: return@mapIndexedNotNull null
            gasto.partIn(campaign, SpreadPart(index + 1, plan.count, whole, cents, endedPart == index + 1), presence)
        }
    }
    return snapshot.copy(gastos = gastos)
}

private fun Gasto.partIn(campaign: Campaña, part: SpreadPart, presence: LandPresence): Gasto {
    val here = shares.filter { presence.isPresent(it.landId, campaign) }
    val targets = here.map { LandTarget(it.landId, it.trees) }
    // One present land among several is whole and equal; stored tree counts are used only while two
    // or more share the part, or the gasto itself had a single land by trees.
    val wantTrees = split == SplitMode.TREES && (here.size >= 2 || here.size == shares.size)
    val byTrees = if (wantTrees && targets.isNotEmpty()) splitCents(part.partCents, targets, SplitMode.TREES) else null
    val partSplit = if (byTrees != null) SplitMode.TREES else SplitMode.EQUAL
    val partShares = byTrees ?: if (targets.isEmpty()) emptyList() else requireNotNull(splitCents(part.partCents, targets, SplitMode.EQUAL))
    return copy(campaignId = campaign.id, date = campaign.start, shares = partShares, split = partSplit, part = part)
}

/** Why the typed number of campañas cannot be used; each is refused beside its field. */
internal enum class SpreadCountProblem {
    /** Blank, not a whole number, or outside 2 to 30. */
    INVALID,

    /** The gasto total has fewer céntimos than campañas, so a part would be 0,00 €. */
    TOO_SMALL,
}

/** The number of campañas in [text] (digits only, 2 to 30), or `null` when it is not one. */
internal fun parseSpreadCount(text: String): Int? {
    val trimmed = text.trim()
    if (trimmed.isEmpty() || trimmed.length > 2 || trimmed.any { it !in '0'..'9' }) return null
    return trimmed.toInt().takeIf { it in MIN_SPREAD_COUNT..MAX_SPREAD_COUNT }
}

/**
 * The number of the part whose campaña contains [date], among the [count] campañas of a series that
 * starts at [first], or `null` when that campaña is not stored or [date] falls in a gap. Campañas
 * are found by label, as everywhere else in the series.
 */
internal fun partContaining(date: CuadernoDate, first: CampaignLabel, count: Int, campaigns: List<Campaña>): Int? {
    val byLabel = campaigns.associateBy { it.label }
    return (1..count).firstOrNull { number ->
        val campaign = first.plusYears(number - 1)?.let { byLabel[it.text] }
        campaign != null && date >= campaign.start && date <= campaign.end
    }
}
