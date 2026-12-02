package com.jamarglex.manijero.cuaderno

/**
 * How many same-device automatic copies of the cuaderno aggregate are retained.
 *
 * Each copy is one complete encoded aggregate, so the copies cost at most this many times the store
 * the person already has. Three copies keep a recent change, the state before it, and one older
 * state without growing an unbounded history.
 */
const val MAX_AUTOMATIC_CUADERNO_SNAPSHOTS: Int = 3

/**
 * The primary cuaderno aggregate: one encoded `cuaderno-store-v3` value.
 *
 * Implementations are local storage only. A write that the device refuses must throw instead of
 * returning, so no caller can report a save that did not happen.
 */
interface CuadernoStorage {
    fun read(): String?
    fun write(value: String)
}

/**
 * The same-device copies and the durable purge marker that live next to the primary cuaderno store.
 *
 * Every method is local storage only: an implementation MUST NOT use a network, an operating-system
 * cloud backup destination, or any account. Copies are written by [CuadernoRepository] only after the
 * primary write succeeded, and they rotate so the retained count stays bounded.
 *
 * The purge marker is the durable record of a permanent land deletion. It is written before the
 * primary store is rewritten and cleared only after the primary and every retained copy are clean, so
 * a crash cannot let a stale copy bring a deleted land's records back.
 */
interface CuadernoSnapshotStorage {
    /** The retained copies, newest first. Each value is one [CuadernoSnapshotFormat] value. */
    fun readSnapshots(): List<String>

    /**
     * Stores [value] as the newest copy, pushing the previous ones down and dropping anything beyond
     * [MAX_AUTOMATIC_CUADERNO_SNAPSHOTS].
     */
    fun writeSnapshot(value: String)

    /**
     * Replaces every retained copy with `values` (newest first), dropping the ones beyond
     * [MAX_AUTOMATIC_CUADERNO_SNAPSHOTS] and any copy no longer in the list.
     */
    fun replaceSnapshots(values: List<String>)

    /** The encoded purge marker, or `null` when nothing is pending. */
    fun readPurgeMarker(): String?

    /** Stores the encoded purge marker, or clears it when [value] is `null`. */
    fun writePurgeMarker(value: String?)
}

/**
 * What a store read had to do beyond opening the primary aggregate.
 *
 * It is a plain outcome, not an error: the cuaderno was recovered, so the app can say so and
 * continue. Nothing here is ever inferred from a failed or empty read.
 */
enum class CuadernoStoreRecovery {
    /** The primary value could not be read; the newest fully valid same-device copy was restored. */
    RESTORED_FROM_AUTOMATIC_COPY,
}

/**
 * The primary cuaderno and every retained automatic copy are unreadable.
 *
 * It is thrown instead of returning an empty cuaderno, because an unreadable store is not an empty
 * one. The message carries no stored value, land, amount, product, or description.
 */
class CuadernoStoreUnreadableException :
    Exception("The local cuaderno store and its automatic copies are unreadable")

/**
 * One automatic copy: integrity metadata plus one complete `cuaderno-store-v4` aggregate (or an older one a read migrates).
 *
 * ```text
 * manijero-cuaderno-snapshot-1
 * checksum=<FNV-1a 64 of everything after this line>
 * cuaderno-store-v4
 * campaigns
 * …
 * ```
 *
 * The checksum catches a copy damaged in place, and the body is decoded with
 * `requireEveryRecord = true`, so a partially readable copy is never offered as a complete one.
 */
internal object CuadernoSnapshotFormat {
    private const val HEADER = "manijero-cuaderno-snapshot-1"
    private const val CHECKSUM_PREFIX = "checksum="

    fun wrap(store: String): String = buildString {
        append(HEADER)
        append('\n')
        append(CHECKSUM_PREFIX)
        append(checksum(store))
        append('\n')
        append(store)
    }

    /**
     * The fully valid aggregate this copy holds, or `null` when the copy is damaged anywhere. A copy
     * in an older version is migrated with [migrationLands], whose failure is not caught here.
     */
    fun unwrap(
        value: String?,
        migrationLands: () -> List<ShareLand> = { emptyList() },
    ): CuadernoSnapshot? {
        if (value.isNullOrEmpty()) return null
        val lines = value.lineSequence().toList()
        if (lines.size < 3) return null
        if (lines[0] != HEADER) return null
        val declared = lines[1]
        if (!declared.startsWith(CHECKSUM_PREFIX)) return null
        val store = lines.drop(2).joinToString("\n")
        if (declared.removePrefix(CHECKSUM_PREFIX) != checksum(store)) return null
        return CuadernoStoreFormat.decode(store, requireEveryRecord = true, migrationLands = migrationLands)
    }

    private fun checksum(value: String): String = fnv1a64Hex(value)
}

private const val FNV_OFFSET_BASIS = -3750763034362895579L // FNV-1a 64-bit
private const val FNV_PRIME = 1099511628211L

/** FNV-1a 64 over the UTF-16 code units of [value], as lowercase hex. Damage detection only. */
private fun fnv1a64Hex(value: String): String {
    var hash = FNV_OFFSET_BASIS
    value.forEach { character ->
        hash = hash xor character.code.toLong()
        hash *= FNV_PRIME
    }
    return hash.toULong().toString(16)
}

/**
 * The durable set of land ids a permanent deletion selected.
 *
 * Ids are encoded one per line with the store's own token escaping, so an id containing a separator
 * round-trips. An empty value means nothing is pending.
 */
internal object CuadernoPurgeMarkerFormat {
    fun encode(ids: Set<String>): String =
        ids.sorted().joinToString("\n", transform = CuadernoStoreFormat::escapeToken)

    fun decode(value: String?): Set<String> {
        if (value.isNullOrEmpty()) return emptySet()
        return value.lineSequence()
            .filter { line -> line.isNotEmpty() }
            .map(CuadernoStoreFormat::unescapeToken)
            .toSet()
    }
}
