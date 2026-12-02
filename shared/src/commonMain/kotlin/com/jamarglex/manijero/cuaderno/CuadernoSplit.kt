package com.jamarglex.manijero.cuaderno

/**
 * One land's stored part of a gasto or dinero recibido, in whole céntimos.
 *
 * [trees] is the tree count the split used, kept only for [SplitMode.TREES], so a later edit of the
 * land's tree count never changes a saved record and a re-split after a permanent land deletion
 * stays deterministic.
 */
data class LandShare(val landId: String, val cents: Long, val trees: Int? = null) {
    init {
        require(landId.isNotBlank()) { "A share needs its land" }
        require(cents >= 0) { "A share is out of range" }
        require(trees == null || trees >= 1) { "A share's tree count must be positive" }
    }
}

/** How a record's amount was divided between its lands. */
enum class SplitMode { EQUAL, TREES }

/** A ticked land as a form hands it over: [trees] is the land's tree count at that moment. */
data class LandTarget(val landId: String, val trees: Int? = null)

/**
 * The stored shares of [totalCents] over [targets] (in the given order), or `null` when [mode] is
 * [SplitMode.TREES] and a land has no tree count. The shares always sum exactly to [totalCents].
 *
 * Equal: each share is the floor of the amount over the lands and the leftover céntimos go one each
 * to the first lands. By trees: floored proportional parts, and the leftover céntimos go one each to
 * the largest fractional remainders (ties: the earlier land). One land gets the whole amount.
 */
internal fun splitCents(totalCents: Long, targets: List<LandTarget>, mode: SplitMode): List<LandShare>? {
    require(targets.isNotEmpty()) { "A split needs at least one land" }
    require(totalCents >= 0) { "The amount is out of range" }
    require(targets.map { it.landId }.toSet().size == targets.size) { "A land is listed twice" }
    if (targets.size == 1) {
        val only = targets.single()
        val trees = if (mode == SplitMode.TREES) only.trees?.takeIf { it >= 1 } ?: return null else null
        return listOf(LandShare(only.landId, totalCents, trees))
    }
    return when (mode) {
        SplitMode.EQUAL -> {
            val base = totalCents / targets.size
            val extra = (totalCents % targets.size).toInt()
            targets.mapIndexed { index, target ->
                LandShare(target.landId, base + if (index < extra) 1 else 0)
            }
        }
        SplitMode.TREES -> {
            val trees = targets.map { it.trees?.takeIf { count -> count >= 1 } ?: return null }
            val cents = proportionalCents(totalCents, trees)
            targets.mapIndexed { index, target -> LandShare(target.landId, cents[index], trees[index]) }
        }
    }
}

/**
 * The [shares] left after the lands in [removedIds] go, with the whole former amount divided again
 * among the rest (equal again, or by their stored tree counts), or `null` when no land is left.
 * Unchanged shares are returned as they are, so applying it again never changes anything.
 */
internal fun resplitWithout(shares: List<LandShare>, split: SplitMode, removedIds: Set<String>): List<LandShare>? {
    val kept = shares.filter { it.landId !in removedIds }
    if (kept.isEmpty()) return null
    if (kept.size == shares.size) return shares
    val total = shares.sumOf { it.cents }
    val targets = kept.map { LandTarget(it.landId, it.trees) }
    // Stored tree counts always exist for TREES, so the equal fallback is only a safety net.
    return splitCents(total, targets, split) ?: splitCents(total, targets, SplitMode.EQUAL)
}

/** The floor of `total * trees[i] / sum(trees)`, leftovers one each to the largest remainders. */
private fun proportionalCents(total: Long, trees: List<Int>): List<Long> {
    val sum = trees.sumOf { it.toLong() }
    val quotient = total / sum
    val rest = total % sum
    val floors = LongArray(trees.size)
    val remainders = LongArray(trees.size)
    trees.forEachIndexed { index, count ->
        val (extra, remainder) = mulDivMod(rest, count.toLong(), sum)
        floors[index] = quotient * count + extra
        remainders[index] = remainder
    }
    var leftover = total - floors.sum()
    val order = trees.indices.sortedWith(compareByDescending<Int> { remainders[it] }.thenBy { it })
    for (index in order) {
        if (leftover <= 0) break
        floors[index] += 1
        leftover--
    }
    return floors.toList()
}

/** `(a * b) divided by m` and its remainder without overflow, for `0 <= a < m` and `b >= 0`. */
private fun mulDivMod(a: Long, b: Long, m: Long): Pair<Long, Long> {
    var quotient = 0L
    var remainder = 0L
    for (bit in 62 downTo 0) {
        quotient *= 2
        remainder *= 2
        if ((b shr bit) and 1L == 1L) remainder += a
        quotient += remainder / m
        remainder %= m
    }
    return quotient to remainder
}

private const val MILLIS_PER_DAY = 86_400_000L

/** The calendar day a land's creation instant falls on, in whatever zone the host chooses. */
fun interface LandCalendar {
    fun dayOf(epochMillis: Long): CuadernoDate
}

/**
 * Where "the day a land was created" comes from. Hosts install the device's local calendar at
 * start-up (`DeviceLandCalendar`); the default is UTC, which a host without one (and a test) gets
 * deterministically. Tests replace it with a fixed calendar and restore it afterwards.
 */
object LandCreationDay {
    var calendar: LandCalendar = LandCalendar(::utcDayOf)
}

/** The land's creation day on the device calendar (see [LandCreationDay]). */
internal fun landCreatedOn(epochMillis: Long): CuadernoDate = LandCreationDay.calendar.dayOf(epochMillis)

/** The UTC calendar day of [epochMillis]. */
fun utcDayOf(epochMillis: Long): CuadernoDate {
    val days = epochMillis.floorDiv(MILLIS_PER_DAY)
    // Howard Hinnant's civil-from-days.
    val shifted = days + 719_468
    val era = shifted.floorDiv(146_097L)
    val dayOfEra = shifted - era * 146_097
    val yearOfEra = (dayOfEra - dayOfEra / 1_460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
    val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val monthIndex = (5 * dayOfYear + 2) / 153
    val day = (dayOfYear - (153 * monthIndex + 2) / 5 + 1).toInt()
    val month = (if (monthIndex < 10) monthIndex + 3 else monthIndex - 9).toInt()
    val year = (yearOfEra + era * 400 + if (month <= 2) 1 else 0).toInt()
    val safeYear = year.coerceIn(CuadernoDate.MIN_YEAR, CuadernoDate.MAX_YEAR)
    return CuadernoDate(safeYear, month, day.coerceAtMost(CuadernoDate.daysInMonth(safeYear, month)))
}

/** A land as the date ticks and the general-gasto migration see it. */
internal data class ShareLand(
    val id: String,
    val createdOn: CuadernoDate,
    val trees: Int?,
    val active: Boolean,
)

/** The ids of the active lands created on or before [date], in the given order. */
internal fun landsCreatedOnOrBefore(date: CuadernoDate, lands: List<ShareLand>): List<String> =
    lands.filter { it.active && it.createdOn <= date }.map { it.id }

/**
 * The shares an old general gasto of [totalCents] on [date] becomes, split equally: the active
 * lands created on or before its date, else every active land. With no active land the result is
 * empty: the gasto stays unassigned, never split among removed lands and never dropped.
 */
internal fun migrateGeneralShares(totalCents: Long, date: CuadernoDate, lands: List<ShareLand>): List<LandShare> {
    val chosen = landsCreatedOnOrBefore(date, lands).ifEmpty { lands.filter { it.active }.map { it.id } }
    if (chosen.isEmpty()) return emptyList()
    return requireNotNull(splitCents(totalCents, chosen.map { LandTarget(it) }, SplitMode.EQUAL))
}
