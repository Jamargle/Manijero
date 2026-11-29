package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class CampaignChoicesTest {
    private val today = CuadernoDate(2026, 11, 29)

    private fun campaign(id: String, label: String) = Campaña(
        id = id,
        label = label,
        start = CampaignLabel.parse(label)!!.defaultStart,
        end = CampaignLabel.parse(label)!!.defaultEnd,
    )

    private fun marchChoice(label: String = "2026/2027"): CampaignChoice.New {
        val default = CampaignLabel.parse(label)!!
        return CampaignChoice.New(
            label = label,
            start = CampaignLabel(default.firstYear).defaultStart,
            end = CampaignLabel(default.firstYear).defaultEnd,
        )
    }

    @Test
    fun an_empty_cuaderno_advises_todays_march_campaign_without_creating_it() {
        val advised = assertIs<CampaignChoice.New>(advisedChoice(emptyList(), today))
        assertEquals("2026/2027", advised.label)
        assertEquals(CuadernoDate(2026, 3, 1), advised.start)
        assertEquals(CuadernoDate(2027, 2, 28), advised.end)
    }

    @Test
    fun a_campaign_whose_dates_contain_today_wins() {
        val adjusted = Campaña(
            id = "a",
            label = "2026/2027",
            start = CuadernoDate(2026, 7, 1),
            end = CuadernoDate(2027, 6, 30),
        )
        assertEquals(
            CampaignChoice.Stored(adjusted),
            advisedChoice(listOf(campaign("old", "2025/2026"), adjusted), today),
        )
    }

    @Test
    fun a_stored_campaign_wins_over_a_new_one() {
        val stored = campaign("a", "2026/2027")
        assertEquals(CampaignChoice.Stored(stored), advisedChoice(listOf(stored), today))
    }

    @Test
    fun the_newest_label_wins_when_none_contains_today_whatever_the_insertion_order() {
        val older = campaign("a", "2025/2026")
        val newer = campaign("b", "2027/2028")
        assertEquals(CampaignChoice.Stored(newer), advisedChoice(listOf(older, newer), today))
        assertEquals(CampaignChoice.Stored(newer), advisedChoice(listOf(newer, older), today))
        assertEquals(CampaignChoice.Stored(newer), selectorChoice(listOf(newer, older), today))
    }

    @Test
    fun a_campaign_containing_today_wins_over_a_newer_label() {
        val running = campaign("a", "2026/2027")
        val next = campaign("b", "2027/2028")
        assertEquals(CampaignChoice.Stored(running), advisedChoice(listOf(next, running), today))
        assertEquals(CampaignChoice.Stored(running), selectorChoice(listOf(next, running), today))
    }

    @Test
    fun the_list_is_newest_first_by_label() {
        val oldest = campaign("a", "2024/2025")
        val running = campaign("b", "2026/2027")
        val newest = campaign("c", "2027/2028")
        assertEquals(
            listOf(
                CampaignChoice.Stored(newest),
                CampaignChoice.Stored(running),
                CampaignChoice.Stored(oldest),
            ),
            storedChoicesNewestFirst(listOf(oldest, running, newest)),
        )
    }

    @Test
    fun the_state_uses_the_stored_dates_and_both_edges_are_running() {
        val stored = campaign("a", "2026/2027")
        assertEquals(CampaignState.UPCOMING, campaignState(stored, CuadernoDate(2026, 2, 28)))
        assertEquals(CampaignState.RUNNING, campaignState(stored, stored.start))
        assertEquals(CampaignState.RUNNING, campaignState(stored, stored.end))
        assertEquals(CampaignState.ENDED, campaignState(stored, CuadernoDate(2027, 3, 1)))
    }

    @Test
    fun a_selector_offers_a_creation_only_when_its_caller_allows_it() {
        assertEquals(
            marchChoice(),
            selectorChoice(emptyList(), today, includeNew = marchChoice()),
        )
        assertNull(selectorChoice(emptyList(), today))
    }

    @Test
    fun a_read_only_selector_falls_back_to_the_newest_stored_campaign() {
        val running = campaign("b", "2026/2027")
        val newest = campaign("c", "2027/2028")
        assertEquals(
            CampaignChoice.Stored(newest),
            selectorChoice(listOf(running, newest), CuadernoDate(2028, 6, 1)),
        )
    }

    @Test
    fun a_creation_with_a_stored_label_is_never_offered_twice() {
        val stored = campaign("a", "2026/2027")
        assertEquals(
            CampaignChoice.Stored(stored),
            selectorChoice(listOf(stored), CuadernoDate(2028, 6, 1), includeNew = marchChoice("2026/2027")),
        )
    }

    @Test
    fun saving_the_advised_choice_creates_exactly_one_march_campaign() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        val advised = assertIs<CampaignChoice.New>(advisedChoice(repository.snapshot().campaigns, today))

        assertEquals(
            CuadernoWriteResult.Done,
            repository.createCampaign(CampaignDraft(advised.label, advised.start, advised.end)),
        )

        val created = repository.snapshot().campaigns
        assertEquals(1, created.size)
        assertEquals("2026/2027", created.single().label)
        assertEquals(CuadernoDate(2026, 3, 1), created.single().start)
        assertEquals(CuadernoDate(2027, 2, 28), created.single().end)
        assertEquals(false, created.single().datesAdjusted)
    }
}
