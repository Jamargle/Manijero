package com.jamarglex.manijero.cuaderno

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Android storage check for the cuaderno: it lives in its own private preferences file, its bounded
 * copies rotate in separate keys, the purge marker is durable, and a damaged primary value is
 * recovered from the newest copy. Robolectric supplies the preferences implementation on the host
 * JVM; no device is involved.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidCuadernoStorageTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @BeforeTest
    fun clearPrivateStore() {
        context.getSharedPreferences("manijero_cuaderno", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun the_cuaderno_stays_out_of_the_land_preferences_file() {
        val storage = SharedPreferencesCuadernoStorage(context)
        storage.write("cuaderno-store-v1")
        storage.writeSnapshot("copia")
        storage.writePurgeMarker("land-1")

        assertEquals("cuaderno-store-v1", storage.read())
        assertTrue(
            context.getSharedPreferences("manijero_lands", Context.MODE_PRIVATE).all.isEmpty(),
            "the cuaderno never writes into the land store's file",
        )
    }

    @Test
    fun automatic_copies_rotate_in_separate_private_keys() {
        val storage = SharedPreferencesCuadernoStorage(context)
        repeat(5) { index -> storage.writeSnapshot("copia-$index") }

        assertEquals(
            listOf("copia-4", "copia-3", "copia-2"),
            storage.readSnapshots(),
            "the newest copy is first and the retained count stays bounded",
        )

        storage.replaceSnapshots(listOf("limpia"))
        assertEquals(listOf("limpia"), storage.readSnapshots())

        storage.writePurgeMarker("land-1")
        assertEquals("land-1", SharedPreferencesCuadernoStorage(context).readPurgeMarker())
        storage.writePurgeMarker(null)
        assertNull(SharedPreferencesCuadernoStorage(context).readPurgeMarker())
    }

    @Test
    fun a_damaged_primary_value_is_recovered_from_the_private_copy() {
        val storage = SharedPreferencesCuadernoStorage(context)
        val writer = testCuadernoRepository(storage)
        writer.createCampaign(marchDraft())
        writer.createGasto(gastoDraft(writer.campaignId()))
        val saved = writer.snapshot()
        storage.write("no es un cuaderno")

        val reopened = testCuadernoRepository(SharedPreferencesCuadernoStorage(context))

        assertEquals(saved, reopened.snapshot())
        assertEquals(CuadernoStoreRecovery.RESTORED_FROM_AUTOMATIC_COPY, reopened.consumeRecovery())
        assertEquals(
            CuadernoStoreFormat.encode(saved),
            storage.read(),
            "the recovered aggregate is written back to the primary key",
        )
    }
}
