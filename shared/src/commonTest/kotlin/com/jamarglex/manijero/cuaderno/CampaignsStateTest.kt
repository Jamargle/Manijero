package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CampaignsStateTest {
    private val today = CuadernoDate(2026, 11, 29)

    private fun campaign(id: String, label: String) = Campaña(
        id = id,
        label = label,
        start = CampaignLabel.parse(label)!!.defaultStart,
        end = CampaignLabel.parse(label)!!.defaultEnd,
    )

    private fun readyState(): CampaignsState {
        val running = campaign("c1", "2026/2027")
        val upcoming = campaign("c2", "2027/2028")
        return CampaignsState(
            today = today,
            campaigns = listOf(running, upcoming),
            notice = CampaignsNotice.SAVED,
        )
    }

    @Test
    fun opening_the_editor_prefills_the_stored_dates_and_clears_the_message() {
        val edited = readyState().reduce(CampaignsAction.StartEdit("c1"))

        assertEquals("c1", edited.editingId)
        assertEquals("1", edited.startDay)
        assertEquals("3", edited.startMonth)
        assertEquals("2026", edited.startYear)
        assertEquals("28", edited.endDay)
        assertEquals("2", edited.endMonth)
        assertEquals("2027", edited.endYear)
        assertNull(edited.notice)
        assertEquals("2026/2027", edited.editingCampaign?.label)
    }

    @Test
    fun an_unknown_campaign_opens_no_editor() {
        assertEquals(readyState(), readyState().reduce(CampaignsAction.StartEdit("missing")))
    }

    @Test
    fun changing_a_field_clears_the_errors_that_no_longer_describe_the_screen() {
        val failed = readyState().copy(
            editingId = "c1",
            startProblem = CampaignDateProblem.IMPOSSIBLE,
            endProblem = CampaignDateProblem.INCOMPLETE,
            rangeError = CampaignRangeError.Overlap("2027/2028"),
            notice = CampaignsNotice.SAVE_FAILED,
        )

        val startTyped = failed.reduce(CampaignsAction.StartDayChanged("2"))
        assertEquals("2", startTyped.startDay)
        assertNull(startTyped.startProblem)
        assertNull(startTyped.rangeError)
        assertNull(startTyped.notice, "a new attempt clears the previous failure")
        assertEquals(CampaignDateProblem.INCOMPLETE, startTyped.endProblem, "the other date keeps its own problem")

        assertNull(failed.reduce(CampaignsAction.EndYearChanged("2028")).endProblem)
        assertNull(failed.reduce(CampaignsAction.StartMonthChanged("4")).rangeError)
    }

    @Test
    fun cancelling_closes_the_editor_and_keeps_every_campaign() {
        val cancelled = readyState()
            .reduce(CampaignsAction.StartEdit("c2"))
            .reduce(CampaignsAction.EndDayChanged("15"))
            .reduce(CampaignsAction.CancelEdit)

        assertNull(cancelled.editingId)
        assertNull(cancelled.notice)
        assertEquals(readyState().campaigns, cancelled.campaigns)
        assertEquals("", cancelled.endDay)
    }

    @Test
    fun the_store_actions_leave_the_pure_state_untouched() {
        val state = readyState()
        assertEquals(state, state.reduce(CampaignsAction.Retry))
        assertEquals(state, state.reduce(CampaignsAction.Save))
    }

    @Test
    fun outside_records_are_counted_per_campaign_and_never_moved() {
        val running = campaign("c1", "2026/2027")
        val later = campaign("c2", "2027/2028")
        val snapshot = CuadernoSnapshot(
            campaigns = listOf(running, later),
            gastos = listOf(
                Gasto("g1", "c1", "land-1", CuadernoDate(2026, 4, 2), "abonos", null, 1_000, emptyList(), null),
                Gasto("g2", "c1", "land-1", CuadernoDate(2025, 12, 1), "abonos", null, 1_000, emptyList(), null),
                Gasto("g3", "c2", "land-1", CuadernoDate(2026, 1, 1), "abonos", null, 1_000, emptyList(), null),
            ),
            entregas = listOf(
                Entrega("e1", "c1", "land-1", CuadernoDate(2025, 11, 1), 1_000, null, EntregaOrigin.VUELO),
                Entrega("e2", "c1", "land-1", CuadernoDate(2027, 2, 28), 1_000, null, EntregaOrigin.SUELO),
            ),
            ingresos = listOf(
                Ingreso("i1", "c1", "land-1", CuadernoDate(2027, 3, 1), "venta_aceituna", 1_000),
            ),
        )
        val before = snapshot

        assertEquals(3, recordsOutsideRange(snapshot, running))
        assertEquals(1, recordsOutsideRange(snapshot, later))
        assertEquals(before, snapshot, "counting reads only")
    }

    private fun addReady(vararg campaigns: Campaña) = CampaignsState(today = today, campaigns = campaigns.toList())

    @Test
    fun start_add_prefills_the_suggested_year_with_non_leap_and_leap_ends() {
        val added = readyState().reduce(CampaignsAction.StartAdd)

        assertEquals(true, added.adding)
        assertEquals("2028", added.newYear)
        assertEquals("1", added.startDay)
        assertEquals("2028", added.startYear)
        assertEquals("28", added.endDay)
        assertEquals("2029", added.endYear)
        assertNull(added.notice)

        val leap = addReady(campaign("c1", "2026/2027")).reduce(CampaignsAction.StartAdd)
        assertEquals("2027", leap.newYear)
        assertEquals("29", leap.endDay)
        assertEquals("2028", leap.endYear)
    }

    @Test
    fun start_add_is_ignored_when_unreadable_editing_or_adding() {
        val unreadable = CampaignsState(today = today, apiState = CampaignsApiState.UNREADABLE)
        assertEquals(unreadable, unreadable.reduce(CampaignsAction.StartAdd))
        val editing = readyState().reduce(CampaignsAction.StartEdit("c1"))
        assertEquals(editing, editing.reduce(CampaignsAction.StartAdd))
        val adding = readyState().reduce(CampaignsAction.StartAdd).reduce(CampaignsAction.StartDayChanged("5"))
        assertEquals(adding, adding.reduce(CampaignsAction.StartAdd))
        assertEquals(adding, adding.reduce(CampaignsAction.StartEdit("c1")))
    }

    @Test
    fun a_valid_new_year_reprefills_and_an_invalid_one_keeps_the_dates() {
        val adding = addReady().reduce(CampaignsAction.StartAdd)
        val changed = adding.reduce(CampaignsAction.NewYearChanged("2024"))
        assertEquals("2024", changed.newYear)
        assertEquals("2024", changed.startYear)
        assertEquals("2025", changed.endYear)
        assertEquals("28", changed.endDay)

        val typed = changed.reduce(CampaignsAction.EndDayChanged("15")).reduce(CampaignsAction.NewYearChanged("20"))
        assertEquals("20", typed.newYear)
        assertEquals("15", typed.endDay)
        assertEquals("2024", typed.startYear)

        val leap = changed.reduce(CampaignsAction.NewYearChanged("2023"))
        assertEquals("29", leap.endDay)
    }

    @Test
    fun cancel_clears_the_add_form() {
        val cancelled = readyState().reduce(CampaignsAction.StartAdd).reduce(CampaignsAction.CancelEdit)
        assertEquals(false, cancelled.adding)
        assertEquals("", cancelled.newYear)
        assertEquals("", cancelled.startDay)
        assertNull(cancelled.labelProblem)
    }
}
