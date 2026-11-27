package com.tanh.homecare_mobile.feature.technician.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleDateHelperTest {

    @Test
    fun mondayOfWeekComputesMondayForFridayAndSunday() {
        // 2026-11-27 is Friday -> Monday is 2026-11-23
        assertEquals("2026-11-23", ScheduleDateHelper.mondayOfWeek("2026-11-27"))
        // 2026-12-27 is Sunday -> Monday is 2026-12-21
        assertEquals("2026-12-21", ScheduleDateHelper.mondayOfWeek("2026-12-27"))
        // 2026-12-28 is Monday -> Monday is 2026-12-28
        assertEquals("2026-12-28", ScheduleDateHelper.mondayOfWeek("2026-12-28"))
    }

    @Test
    fun weekDatesAndHeadersFormatAccurately() {
        val week = ScheduleDateHelper.weekDates("2026-12-28")
        assertEquals(7, week.size)
        assertEquals("2026-12-28", week.first())
        assertEquals("2027-01-03", week.last())
        assertEquals("28/12 – 03/01", ScheduleDateHelper.formatWeekRangeHeader("2026-12-28"))
        assertEquals("Thứ 2, 28/12/2026", ScheduleDateHelper.fullVietnameseDate("2026-12-28"))
        assertEquals("Chủ nhật, 27/12/2026", ScheduleDateHelper.fullVietnameseDate("2026-12-27"))
    }

    @Test
    fun defaultUiStateSelectsTodayNotHardcodedMonday() {
        val state = TechScheduleUiState()
        assertEquals(ScheduleDateHelper.todayIso(), state.selectedDate)
        assertTrue(state.weekDates.contains(state.selectedDate))
    }
}
