package com.jamarglex.manijero.cuaderno

/**
 * Newest date first; on the same date the most recently entered first. Records are stored in
 * creation order (creating appends, editing keeps the slot), so the reverse of the stored order is
 * most-recently-created first, and the stable sort keeps that order inside a date.
 */
internal fun <T> List<T>.newestFirst(date: (T) -> CuadernoDate): List<T> =
    asReversed().sortedByDescending(date)
