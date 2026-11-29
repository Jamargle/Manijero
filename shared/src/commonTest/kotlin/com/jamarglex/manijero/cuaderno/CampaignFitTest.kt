package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals

class CampaignFitTest {
    private fun campaign(id: String, label: String) = Campaña(
        id = id,
        label = label,
        start = CampaignLabel.parse(label)!!.defaultStart,
        end = CampaignLabel.parse(label)!!.defaultEnd,
    )

    @Test
    fun a_range_fits_when_no_other_campaign_shares_its_label_or_days() {
        assertEquals(
            CampaignFit.Fits,
            campaignFit(emptyList(), "2026/2027", CuadernoDate(2026, 3, 1), CuadernoDate(2027, 2, 28)),
        )
        assertEquals(
            CampaignFit.Fits,
            campaignFit(
                listOf(campaign("a", "2025/2026"), campaign("c", "2027/2028")),
                "2026/2027",
                CuadernoDate(2026, 3, 1),
                CuadernoDate(2027, 2, 28),
            ),
        )
    }

    @Test
    fun a_label_can_be_taken_even_without_an_overlap() {
        assertEquals(
            CampaignFit.LabelTaken,
            campaignFit(
                listOf(campaign("a", "2026/2027")),
                "2026/2027",
                CuadernoDate(2028, 3, 1),
                CuadernoDate(2029, 2, 28),
            ),
        )
    }

    @Test
    fun one_shared_day_is_an_overlap_and_names_the_other_campaign() {
        val stored = campaign("a", "2027/2028")
        assertEquals(
            CampaignFit.Overlaps("2027/2028"),
            campaignFit(
                listOf(stored),
                "2026/2027",
                CuadernoDate(2026, 3, 1),
                CuadernoDate(2027, 3, 1),
            ),
        )
        assertEquals(
            CampaignFit.Overlaps("2027/2028"),
            campaignFit(
                listOf(stored),
                "2026/2027",
                CuadernoDate(2027, 2, 28),
                CuadernoDate(2027, 6, 30),
            ),
        )
        assertEquals(
            CampaignFit.Overlaps("2027/2028"),
            campaignFit(
                listOf(stored),
                "2026/2027",
                CuadernoDate(2026, 9, 1),
                CuadernoDate(2027, 9, 1),
            ),
            "a contained range also overlaps",
        )
    }

    @Test
    fun day_adjacent_ranges_do_not_overlap() {
        assertEquals(
            CampaignFit.Fits,
            campaignFit(
                listOf(campaign("b", "2027/2028")),
                "2026/2027",
                CampaignLabel(2026).defaultStart,
                CuadernoDate(2027, 2, 28),
            ),
        )
    }

    @Test
    fun changing_the_same_campaign_does_not_collide_with_itself() {
        val stored = campaign("a", "2026/2027")
        assertEquals(
            CampaignFit.Fits,
            campaignFit(
                campaigns = listOf(stored),
                label = stored.label,
                start = CuadernoDate(2026, 4, 1),
                end = CuadernoDate(2026, 12, 31),
                excludeId = stored.id,
            ),
        )
        assertEquals(
            CampaignFit.Overlaps("2025/2026"),
            campaignFit(
                campaigns = listOf(campaign("b", "2025/2026"), stored),
                label = stored.label,
                start = CuadernoDate(2026, 1, 1),
                end = CuadernoDate(2026, 12, 31),
                excludeId = stored.id,
            ),
        )
    }
}
