package com.tanh.homecare_mobile.feature.customer.service_booking

internal const val MAX_BOOKING_ISSUE_MEDIA = 5

internal fun remainingBookingIssueMediaSlots(selectedCount: Int): Int =
    (MAX_BOOKING_ISSUE_MEDIA - selectedCount).coerceIn(0, MAX_BOOKING_ISSUE_MEDIA)

internal fun addBookingIssueMedia(currentIds: List<String>, mediaId: String): List<String> =
    if (mediaId in currentIds || remainingBookingIssueMediaSlots(currentIds.size) == 0) {
        currentIds
    } else {
        currentIds + mediaId
    }
