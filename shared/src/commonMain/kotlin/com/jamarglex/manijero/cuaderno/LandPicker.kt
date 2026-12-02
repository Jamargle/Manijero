package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.Land

/**
 * One checklist row of the land picker. [name] is `null` for a land that is no longer active, which
 * the screen words as `Terreno quitado`; [trees] is the land's tree count (for a removed land, the
 * count its stored share used); [createdOn] drives the date ticks and is `null` for a removed land.
 */
internal data class PickerLand(
    val id: String,
    val name: String?,
    val trees: Int?,
    val createdOn: CuadernoDate?,
)

/** Why the ticked lands cannot be saved yet; both refusals keep every typed value. */
internal sealed interface LandPickerProblem {
    /** No box is ticked. */
    data object NoLand : LandPickerProblem

    /** `Según el número de olivos` is chosen and these ticked lands have no tree count. */
    data class MissingTrees(val lands: List<PickerLand>) : LandPickerProblem
}

/** One preview line of a split: the land and the part of the amount it would carry. */
internal data class SharePreview(val land: PickerLand, val cents: Long)

/**
 * The land checklist and split choice of a gasto or dinero recibido form, pure over typed state.
 *
 * Ticks come from the entry point: one land's screen ticks that land; the all-lands entry ticks the
 * lands created on or before the record's date, and keeps doing so when the date changes until a
 * box is touched. [options] are the active lands in their order, then any removed land the record
 * being edited still names.
 */
internal data class LandPickerState(
    val options: List<PickerLand>,
    val ticked: Set<String>,
    val touched: Boolean = false,
    val byDate: Boolean = false,
    val split: SplitMode = SplitMode.EQUAL,
    /** An unassigned gasto edited while no active land exists may be saved with no land ticked. */
    val allowNone: Boolean = false,
) {
    /** The split choice only exists with two or more lands ticked. */
    val offersSplit: Boolean get() = ticked.size >= 2

    /** The split a save uses: one land is always whole. */
    val effectiveSplit: SplitMode get() = if (offersSplit) split else SplitMode.EQUAL

    val tickedLands: List<PickerLand> get() = options.filter { it.id in ticked }

    fun isTicked(id: String): Boolean = id in ticked

    fun toggle(id: String): LandPickerState =
        if (options.none { it.id == id }) this else copy(ticked = ticked.symmetricDifference(id), touched = true)

    fun withSplit(mode: SplitMode): LandPickerState = copy(split = mode)

    /** Re-applies the date ticks while the person has not touched a box; a bad date changes nothing. */
    fun withDate(date: CuadernoDate?): LandPickerState =
        if (date == null || !byDate || touched) this else copy(ticked = datedTicks(options, date))

    /** The checklist-ordered targets for the ticked lands. */
    fun targets(): List<LandTarget> = tickedLands.map { LandTarget(it.id, it.trees) }

    /** The refusal a save must show, or `null` when the ticks and split can be stored. */
    fun problem(): LandPickerProblem? = when {
        ticked.isEmpty() -> if (allowNone) null else LandPickerProblem.NoLand
        effectiveSplit == SplitMode.TREES ->
            tickedLands.filter { (it.trees ?: 0) < 1 }.takeIf { it.isNotEmpty() }
                ?.let(LandPickerProblem::MissingTrees)
        else -> null
    }

    /** The stored shares of [totalCents], or `null` while a refusal stands. */
    fun shares(totalCents: Long): List<LandShare>? =
        if (problem() != null) null else if (ticked.isEmpty()) emptyList() else splitCents(totalCents, targets(), effectiveSplit)

    /** One preview line per land once two or more are ticked and the amount is valid. */
    fun preview(totalCents: Long?): List<SharePreview>? {
        if (totalCents == null || !offersSplit) return null
        val shares = shares(totalCents) ?: return null
        val byId = options.associateBy { it.id }
        return shares.map { SharePreview(byId.getValue(it.landId), it.cents) }
    }

    companion object {
        /** The form opened from one land's screen: that land is ticked. */
        fun forLand(options: List<PickerLand>, landId: String): LandPickerState =
            LandPickerState(options, ticked = setOf(landId).filterTo(mutableSetOf()) { id -> options.any { it.id == id } })

        /** The form opened from the all-lands entry: lands created on or before [date] are ticked. */
        fun forAllLands(options: List<PickerLand>, date: CuadernoDate?): LandPickerState =
            LandPickerState(
                options,
                ticked = if (date == null) emptySet() else datedTicks(options, date),
                byDate = true,
            )

        /** A stored record opened for edit: its lands ticked, its split chosen, nothing re-applied. */
        fun forRecord(options: List<PickerLand>, shares: List<LandShare>, split: SplitMode): LandPickerState =
            LandPickerState(
                options,
                ticked = shares.mapTo(mutableSetOf()) { it.landId },
                split = split,
                allowNone = shares.isEmpty() && options.none { it.name != null },
            )
    }
}

private fun Set<String>.symmetricDifference(id: String): Set<String> = if (id in this) this - id else this + id

private fun datedTicks(options: List<PickerLand>, date: CuadernoDate): Set<String> =
    options.filter { option -> option.createdOn?.let { it <= date } == true }.mapTo(mutableSetOf()) { it.id }

/**
 * The checklist options for [lands] (the active ones, in order) plus every land [shares] names that
 * is not among them, listed as a removed land with the tree count its share stored.
 */
internal fun pickerOptions(lands: List<Land>, shares: List<LandShare> = emptyList()): List<PickerLand> {
    val active = lands.map { PickerLand(it.id, it.name, it.treeCount, landCreatedOn(it.createdAtEpochMillis)) }
    val activeIds = active.mapTo(mutableSetOf()) { it.id }
    val removed = shares.filter { it.landId !in activeIds }.map { PickerLand(it.landId, null, it.trees, null) }
    return active + removed
}

/** The date-tick and migration view of [lands]: [active] lands and optionally removed ones. */
internal fun List<Land>.toShareLands(active: Boolean): List<ShareLand> =
    map { ShareLand(it.id, landCreatedOn(it.createdAtEpochMillis), it.treeCount, active) }
