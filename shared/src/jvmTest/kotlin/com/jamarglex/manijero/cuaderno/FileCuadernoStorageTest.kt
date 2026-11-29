package com.jamarglex.manijero.cuaderno

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Desktop storage check: the whole cuaderno lives in one readable file beside the land store, its
 * bounded copies rotate in sibling files, the purge marker is a file too, and a restart reads exactly
 * what was saved. Synthetic fixtures only.
 */
class FileCuadernoStorageTest {
    @Test
    fun saves_survive_a_reopen_through_the_file() {
        val directory = Files.createTempDirectory("manijero-cuaderno")
        val path = directory.resolve("cuaderno-v1.txt")
        try {
            val writer = testCuadernoRepository(FileCuadernoStorage(path))
            writer.createCampaign(marchDraft())
            val campaignId = writer.campaignId()
            writer.createCategory(CategoryDraft("Vivero"))
            writer.createGasto(gastoDraft(campaignId))
            writer.createEntrega(entregaDraft(campaignId))
            writer.createIngreso(ingresoDraft(campaignId))
            val saved = writer.snapshot()

            val reopened = testCuadernoRepository(FileCuadernoStorage(path))

            assertEquals(saved, reopened.snapshot())
            assertNull(reopened.consumeRecovery())
            assertTrue(Files.readString(path).startsWith("cuaderno-store-v1\ncampaigns\n"))
            val fileNames = directory.toFile().listFiles()?.map { it.name }.orEmpty()
            assertTrue(fileNames.all { it == "cuaderno-v1.txt" || it.startsWith("cuaderno-v1.txt.") })
            assertTrue(fileNames.none { it.endsWith(".tmp") }, "no temporary file survives a completed write")
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun copies_rotate_in_sibling_files_and_the_marker_is_a_file() {
        val directory = Files.createTempDirectory("manijero-cuaderno-copies")
        val path = directory.resolve("cuaderno-v1.txt")
        try {
            val storage = FileCuadernoStorage(path)
            repeat(4) { index -> storage.writeSnapshot("copia-$index") }

            assertEquals(
                listOf("copia-3", "copia-2", "copia-1"),
                storage.readSnapshots(),
                "the newest copy is first and the retained count stays bounded",
            )

            storage.writePurgeMarker("land-1")
            assertEquals("land-1", FileCuadernoStorage(path).readPurgeMarker())
            storage.writePurgeMarker(null)
            assertNull(FileCuadernoStorage(path).readPurgeMarker())
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun a_damaged_primary_file_is_recovered_from_its_newest_copy() {
        val directory = Files.createTempDirectory("manijero-cuaderno-recovery")
        val path = directory.resolve("cuaderno-v1.txt")
        try {
            val writer = testCuadernoRepository(FileCuadernoStorage(path))
            writer.createCampaign(marchDraft())
            writer.createGasto(gastoDraft(writer.campaignId()))
            val saved = writer.snapshot()
            Files.writeString(path, "no es un cuaderno")

            val reopened = testCuadernoRepository(FileCuadernoStorage(path))

            assertEquals(saved, reopened.snapshot())
            assertEquals(CuadernoStoreRecovery.RESTORED_FROM_AUTOMATIC_COPY, reopened.consumeRecovery())
            assertEquals(
                CuadernoStoreFormat.encode(saved),
                Files.readString(path),
                "the recovered aggregate is written back as the primary file",
            )
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun the_desktop_store_sits_beside_the_land_store() {
        val path = cuadernoStorePath(".manijero")

        assertEquals("cuaderno-v1.txt", path.fileName.toString())
        assertEquals(".manijero", path.parent.fileName.toString())
        assertTrue(path.isAbsolute, "the Desktop app cannot accidentally write a relative file")
    }
}
