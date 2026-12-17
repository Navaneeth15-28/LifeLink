package com.example.lifelink.utils

import com.example.lifelink.model.BloodRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DonationTimelineUtilsTest {

    private val hourMs = 60L * 60L * 1000L
    private val window72h = 72L * hourMs

    @Test
    fun canSelfConfirm_before72Hours_returnsFalse() {
        val donatedAt = 1_000_000L
        assertFalse(DonationTimelineUtils.canSelfConfirm(donatedAt, donatedAt + 71L * hourMs, window72h))
        assertFalse(DonationTimelineUtils.canSelfConfirm(donatedAt, donatedAt + 72L * hourMs, window72h))
    }

    @Test
    fun canSelfConfirm_after72Hours_returnsTrue() {
        val donatedAt = 1_000_000L
        assertTrue(DonationTimelineUtils.canSelfConfirm(donatedAt, donatedAt + 72L * hourMs + 1L, window72h))
    }

    @Test
    fun canSelfConfirm_zeroTimestamp_returnsFalse() {
        assertFalse(DonationTimelineUtils.canSelfConfirm(0L, 10_000_000L, window72h))
    }

    @Test
    fun hoursUntilSelfConfirm_calculatesRemainingHours() {
        val donatedAt = 1_000_000L
        assertEquals(72L, DonationTimelineUtils.hoursUntilSelfConfirm(donatedAt, donatedAt, window72h))
        assertEquals(2L, DonationTimelineUtils.hoursUntilSelfConfirm(donatedAt, donatedAt + 70L * hourMs, window72h))
        assertEquals(0L, DonationTimelineUtils.hoursUntilSelfConfirm(donatedAt, donatedAt + 73L * hourMs, window72h))
    }

    @Test
    fun buildTimelineSteps_pendingRequest_marksFutureSteps() {
        val req = BloodRequest(status = Constants.STATUS_PENDING, createdAt = 100L)
        val steps = DonationTimelineUtils.buildTimelineSteps(req)
        assertEquals(4, steps.size)
        assertEquals(TimelineStepState.COMPLETED, steps[0].state)
        assertEquals(TimelineStepState.FUTURE, steps[1].state)
        assertEquals(TimelineStepState.FUTURE, steps[2].state)
        assertEquals(TimelineStepState.FUTURE, steps[3].state)
    }

    @Test
    fun buildTimelineSteps_donatedRequest_marksDonatedAsCurrent() {
        val req = BloodRequest(
            status = Constants.STATUS_DONATED,
            acceptedByName = "Arjun",
            createdAt = 100L,
            acceptedAt = 200L,
            donatedAt = 300L
        )
        val steps = DonationTimelineUtils.buildTimelineSteps(req)
        assertEquals("Accepted by Arjun", steps[1].title)
        assertEquals(TimelineStepState.COMPLETED, steps[1].state)
        assertEquals(TimelineStepState.CURRENT, steps[2].state)
        assertEquals(TimelineStepState.FUTURE, steps[3].state)
    }

    @Test
    fun buildTimelineSteps_selfConfirmedFulfilled_addsSelfConfirmedNote() {
        val req = BloodRequest(
            status = Constants.STATUS_FULFILLED,
            acceptedByName = "Arjun",
            createdAt = 100L,
            acceptedAt = 200L,
            donatedAt = 300L,
            fulfilledAt = 400L,
            selfConfirmed = true
        )
        val steps = DonationTimelineUtils.buildTimelineSteps(req)
        assertEquals(TimelineStepState.COMPLETED, steps[3].state)
        assertEquals("Self-confirmed", steps[3].note)
    }

    @Test
    fun buildTimelineSteps_cancelledRequest_showsCancelledEndState() {
        val req = BloodRequest(
            status = Constants.STATUS_CANCELLED,
            createdAt = 100L,
            cancelledAt = 500L
        )
        val steps = DonationTimelineUtils.buildTimelineSteps(req)
        assertEquals(2, steps.size)
        assertEquals("Cancelled", steps[1].title)
        assertEquals(TimelineStepState.CANCELLED, steps[1].state)
    }
}
