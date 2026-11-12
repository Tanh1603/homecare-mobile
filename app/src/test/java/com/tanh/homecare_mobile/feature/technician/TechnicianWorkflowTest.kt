package com.tanh.homecare_mobile.feature.technician

import com.tanh.homecare_mobile.feature.customer.service_booking.BookingDto
import com.tanh.homecare_mobile.feature.customer.service_booking.WorkUpdateDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TechnicianWorkflowTest {

    @Test
    fun canStartWorkOnlyFromAssignedOrRequested() {
        assertTrue(TechnicianWorkflowValidator.canStartWork("ASSIGNED"))
        assertTrue(TechnicianWorkflowValidator.canStartWork("REQUESTED"))
        assertFalse(TechnicianWorkflowValidator.canStartWork("COMPLETED"))
        assertFalse(TechnicianWorkflowValidator.canStartWork("CANCELLED"))
        assertFalse(TechnicianWorkflowValidator.canStartWork("IN_PROGRESS"))
    }

    @Test
    fun canAddNoteOnlyWhenAssignedOrInProgress() {
        assertTrue(TechnicianWorkflowValidator.canAddNote("ASSIGNED"))
        assertTrue(TechnicianWorkflowValidator.canAddNote("IN_PROGRESS"))
        assertFalse(TechnicianWorkflowValidator.canAddNote("COMPLETED"))
        assertFalse(TechnicianWorkflowValidator.canAddNote("CANCELLED"))
    }

    @Test
    fun resolvesFourStepFieldProgressionCorrectly() {
        val baseJob = BookingDto(
            id = "bk-1",
            serviceId = "srv-1",
            address = "123 Lê Lợi",
            status = "ASSIGNED"
        )
        // Step 0: ASSIGNED -> next is ARRIVED
        assertEquals(0, TechnicianWorkflowValidator.resolveCompletedStepCount(baseJob))
        assertEquals("ARRIVED", TechnicianWorkflowValidator.resolveNextActionKind(baseJob))

        // Step 1: ARRIVED recorded -> next is DIAGNOSED
        val arrivedJob = baseJob.copy(
            status = "IN_PROGRESS",
            workUpdates = listOf(WorkUpdateDto(id = "u1", bookingId = "bk-1", kind = "ARRIVED"))
        )
        assertEquals(1, TechnicianWorkflowValidator.resolveCompletedStepCount(arrivedJob))
        assertEquals("DIAGNOSED", TechnicianWorkflowValidator.resolveNextActionKind(arrivedJob))

        // Step 2: DIAGNOSED recorded -> next is IN_PROGRESS
        val diagnosedJob = arrivedJob.copy(
            workUpdates = arrivedJob.workUpdates + WorkUpdateDto(id = "u2", bookingId = "bk-1", kind = "DIAGNOSED")
        )
        assertEquals(2, TechnicianWorkflowValidator.resolveCompletedStepCount(diagnosedJob))
        assertEquals("IN_PROGRESS", TechnicianWorkflowValidator.resolveNextActionKind(diagnosedJob))

        // Step 3: IN_PROGRESS recorded -> next is COMPLETED
        val inProgressJob = diagnosedJob.copy(
            workUpdates = diagnosedJob.workUpdates + WorkUpdateDto(id = "u3", bookingId = "bk-1", kind = "IN_PROGRESS")
        )
        assertEquals(3, TechnicianWorkflowValidator.resolveCompletedStepCount(inProgressJob))
        assertEquals("COMPLETED", TechnicianWorkflowValidator.resolveNextActionKind(inProgressJob))

        // Step 4: COMPLETED
        val completedJob = inProgressJob.copy(status = "COMPLETED")
        assertEquals(4, TechnicianWorkflowValidator.resolveCompletedStepCount(completedJob))
    }

    @Test
    fun completeWorkRequiresValidStatusAndNonEmptyNote() {
        val validResult = TechnicianWorkflowValidator.validateCompleteWork("IN_PROGRESS", "Đã thay tụ quạt và vệ sinh máy lạnh, khách đã nghiệm thu.")
        assertTrue(validResult.isValid)

        val blankNoteResult = TechnicianWorkflowValidator.validateCompleteWork("IN_PROGRESS", "   ")
        assertFalse(blankNoteResult.isValid)
        assertEquals("Vui lòng nhập nội dung biên bản nghiệm thu trước khi hoàn tất.", blankNoteResult.errorMessage)

        val invalidStatusResult = TechnicianWorkflowValidator.validateCompleteWork("CANCELLED", "Đã xong.")
        assertFalse(invalidStatusResult.isValid)
    }

    @Test
    fun detectsOverlappingScheduleWindowsCorrectly() {
        val nonOverlapping = listOf(
            ScheduleWindowDto(startAt = "08:00", endAt = "12:00"),
            ScheduleWindowDto(startAt = "13:30", endAt = "17:30")
        )
        assertFalse(TechnicianWorkflowValidator.hasScheduleOverlap(nonOverlapping))

        val overlapping = listOf(
            ScheduleWindowDto(startAt = "08:00", endAt = "12:00"),
            ScheduleWindowDto(startAt = "11:00", endAt = "15:00")
        )
        assertTrue(TechnicianWorkflowValidator.hasScheduleOverlap(overlapping))
    }
}
