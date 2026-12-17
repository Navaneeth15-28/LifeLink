package com.example.lifelink.utils

import com.example.lifelink.model.BloodRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertUtilsTest {

    @Test
    fun isQuietHours_tenPmToSevenAm_returnsTrue() {
        assertTrue(AlertUtils.isQuietHours(22))
        assertTrue(AlertUtils.isQuietHours(23))
        assertTrue(AlertUtils.isQuietHours(0))
        assertTrue(AlertUtils.isQuietHours(6))
    }

    @Test
    fun isQuietHours_daytime_returnsFalse() {
        assertFalse(AlertUtils.isQuietHours(7))
        assertFalse(AlertUtils.isQuietHours(12))
        assertFalse(AlertUtils.isQuietHours(21))
    }

    @Test
    fun filterNewIds_returnsOnlyUnseenUniqueIds() {
        val candidates = listOf("r1", "r2", "r3", "r2")
        val seen = listOf("r1", "r4")
        assertEquals(listOf("r2", "r3"), AlertUtils.filterNewIds(candidates, seen))
    }

    @Test
    fun mergeNotifiedIds_capsAt200KeepingLatest() {
        val existing = (1..195).map { "id_$it" }
        val newly = (196..210).map { "id_$it" }
        val merged = AlertUtils.mergeNotifiedIds(existing, newly, maxCap = 200)
        assertEquals(200, merged.size)
        assertEquals("id_11", merged.first())
        assertEquals("id_210", merged.last())
    }

    @Test
    fun buildSummaryBody_ordersHighestUrgencyAndExcludesPii() {
        val normal = BloodRequest(requestId = "1", bloodGroup = "B+", urgency = "Normal", patientName = "SecretName")
        val critical = BloodRequest(requestId = "2", bloodGroup = "O-", urgency = "Critical", patientName = "AnotherName")
        val body = AlertUtils.buildSummaryBody(listOf(normal, critical))
        assertTrue(body.contains("Critical"))
        assertTrue(body.contains("O-"))
        assertFalse(body.contains("SecretName"))
        assertFalse(body.contains("AnotherName"))
    }
}
