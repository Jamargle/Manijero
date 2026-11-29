package com.jamarglex.manijero.cuaderno

import android.content.Context

/**
 * The Android cuaderno store: the whole aggregate is one `SharedPreferences` value written with a
 * synchronous `commit`, so a saved record is never half persisted and a failed commit throws instead
 * of reporting a save that did not happen.
 *
 * It has its own private preferences file, `manijero_cuaderno`, separate from the land store, so a
 * land migration or a land backup can never touch it. The bounded automatic copies live beside it in
 * `cuaderno_store_snapshot_1` to `cuaderno_store_snapshot_3`, and the durable purge marker in
 * `cuaderno_store_purge`. Everything stays in this app's private storage: no network call, no
 * account, and no operating-system cloud-backup destination is involved; the Android backup rules
 * exclude `manijero_cuaderno.xml` from cloud backup and device transfer.
 */
class SharedPreferencesCuadernoStorage(context: Context) :
    CuadernoStorage,
    CuadernoSnapshotStorage {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_FILE,
        Context.MODE_PRIVATE,
    )

    override fun read(): String? = preferences.getString(KEY, null)

    override fun write(value: String) {
        check(preferences.edit().putString(KEY, value).commit()) {
            "Could not persist the local cuaderno"
        }
    }

    override fun readSnapshots(): List<String> =
        (1..MAX_AUTOMATIC_CUADERNO_SNAPSHOTS).mapNotNull { slot ->
            preferences.getString(snapshotKey(slot), null)
        }

    override fun writeSnapshot(value: String) {
        val editor = preferences.edit()
        for (slot in MAX_AUTOMATIC_CUADERNO_SNAPSHOTS downTo 2) {
            val previous = preferences.getString(snapshotKey(slot - 1), null)
            if (previous == null) {
                editor.remove(snapshotKey(slot))
            } else {
                editor.putString(snapshotKey(slot), previous)
            }
        }
        editor.putString(snapshotKey(1), value)
        check(editor.commit()) { "Could not persist the automatic cuaderno copy" }
    }

    override fun replaceSnapshots(values: List<String>) {
        val retained = values.take(MAX_AUTOMATIC_CUADERNO_SNAPSHOTS)
        val editor = preferences.edit()
        retained.forEachIndexed { index, value ->
            editor.putString(snapshotKey(index + 1), value)
        }
        for (slot in retained.size + 1..MAX_AUTOMATIC_CUADERNO_SNAPSHOTS) {
            editor.remove(snapshotKey(slot))
        }
        check(editor.commit()) { "Could not rewrite the automatic cuaderno copies" }
    }

    override fun readPurgeMarker(): String? = preferences.getString(KEY_PURGE, null)

    override fun writePurgeMarker(value: String?) {
        val editor = preferences.edit()
        if (value == null) editor.remove(KEY_PURGE) else editor.putString(KEY_PURGE, value)
        check(editor.commit()) { "Could not persist the cuaderno purge marker" }
    }

    private fun snapshotKey(slot: Int): String = "cuaderno_store_snapshot_$slot"

    private companion object {
        const val PREFERENCES_FILE = "manijero_cuaderno"
        const val KEY = "cuaderno_store"
        const val KEY_PURGE = "cuaderno_store_purge"
    }
}
