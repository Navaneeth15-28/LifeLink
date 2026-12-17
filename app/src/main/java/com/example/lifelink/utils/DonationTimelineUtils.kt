package com.example.lifelink.utils

import com.example.lifelink.model.BloodRequest

enum class TimelineStepState {
    COMPLETED,
    CURRENT,
    FUTURE,
    CANCELLED
}

data class TimelineStep(
    val title: String,
    val timestamp: Long,
    val state: TimelineStepState,
    val note: String = ""
)

/**
 * Pure Kotlin helpers for two-sided donation confirmation (72-hour window)
 * and building the vertical request timeline steps.
 */
object DonationTimelineUtils {

    fun canSelfConfirm(
        donatedAt: Long,
        nowMillis: Long = System.currentTimeMillis(),
        windowMillis: Long = Constants.SELF_CONFIRM_WINDOW_MILLIS
    ): Boolean {
        if (donatedAt <= 0L) return false
        return nowMillis > donatedAt + windowMillis
    }

    fun hoursUntilSelfConfirm(
        donatedAt: Long,
        nowMillis: Long = System.currentTimeMillis(),
        windowMillis: Long = Constants.SELF_CONFIRM_WINDOW_MILLIS
    ): Long {
        if (donatedAt <= 0L) return windowMillis / (60L * 60L * 1000L)
        val remaining = (donatedAt + windowMillis) - nowMillis
        if (remaining <= 0L) return 0L
        val hourMillis = 60L * 60L * 1000L
        return (remaining + hourMillis - 1L) / hourMillis
    }

    fun buildTimelineSteps(request: BloodRequest): List<TimelineStep> {
        val status = request.status.ifEmpty { Constants.STATUS_PENDING }
        val acceptedLabel = if (request.acceptedByName.isNotEmpty()) {
            "Accepted by ${request.acceptedByName}"
        } else {
            "Accepted by donor"
        }

        if (status == Constants.STATUS_CANCELLED) {
            val steps = mutableListOf<TimelineStep>()
            steps.add(TimelineStep("Posted", request.createdAt, TimelineStepState.COMPLETED))
            if (request.acceptedAt > 0L) {
                steps.add(TimelineStep(acceptedLabel, request.acceptedAt, TimelineStepState.COMPLETED))
            }
            steps.add(TimelineStep("Cancelled", request.cancelledAt, TimelineStepState.CANCELLED))
            return steps
        }

        val acceptedState = when (status) {
            Constants.STATUS_PENDING -> TimelineStepState.FUTURE
            Constants.STATUS_ACCEPTED -> TimelineStepState.CURRENT
            else -> TimelineStepState.COMPLETED
        }

        val donatedState = when (status) {
            Constants.STATUS_PENDING, Constants.STATUS_ACCEPTED -> TimelineStepState.FUTURE
            Constants.STATUS_DONATED -> TimelineStepState.CURRENT
            else -> TimelineStepState.COMPLETED
        }

        val confirmedState = when (status) {
            Constants.STATUS_FULFILLED -> TimelineStepState.COMPLETED
            else -> TimelineStepState.FUTURE
        }
        val confirmedNote = if (status == Constants.STATUS_FULFILLED && request.selfConfirmed) {
            "Self-confirmed"
        } else {
            ""
        }

        return listOf(
            TimelineStep("Posted", request.createdAt, TimelineStepState.COMPLETED),
            TimelineStep(acceptedLabel, request.acceptedAt, acceptedState),
            TimelineStep("Donated", request.donatedAt, donatedState),
            TimelineStep("Confirmed", request.fulfilledAt, confirmedState, confirmedNote)
        )
    }
}
