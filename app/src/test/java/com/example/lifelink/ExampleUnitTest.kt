package com.example.lifelink

import com.example.lifelink.utils.BadgeUtils
import com.example.lifelink.utils.BloodCompatibility
import com.example.lifelink.utils.Constants
import com.example.lifelink.utils.CooldownUtils
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testBloodCompatibility_donorSearch() {
        val donorsForAPositive = BloodCompatibility.compatibleDonorGroups("A+")
        assertEquals(listOf("A+", "A-", "O+", "O-"), donorsForAPositive)

        val donorsForONegative = BloodCompatibility.compatibleDonorGroups("O-")
        assertEquals(listOf("O-"), donorsForONegative)

        val donorsForABPositive = BloodCompatibility.compatibleDonorGroups("AB+")
        assertEquals(Constants.BLOOD_GROUPS, donorsForABPositive)
    }

    @Test
    fun testBloodCompatibility_allRequestsDirection() {
        val recipientsForONegative = BloodCompatibility.compatibleRecipientGroups("O-")
        assertEquals(8, recipientsForONegative.size)
        assertTrue(recipientsForONegative.containsAll(Constants.BLOOD_GROUPS))

        val recipientsForABPositive = BloodCompatibility.compatibleRecipientGroups("AB+")
        assertEquals(listOf("AB+"), recipientsForABPositive)
    }

    @Test
    fun testCooldownUtils_eligibilityAndDaysRemaining() {
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60 * 60 * 1000

        assertTrue(CooldownUtils.isEligible(0L, "Male", now))
        assertTrue(CooldownUtils.isEligible(0L, "Female", now))
        assertTrue(CooldownUtils.isEligible(0L, "Other", now))
        assertEquals(0, CooldownUtils.daysRemaining(0L, "Male", now))
        assertEquals(0, CooldownUtils.daysRemaining(0L, "Female", now))

        val male89DaysAgo = now - 89 * dayMs
        assertFalse(CooldownUtils.isEligible(male89DaysAgo, "Male", now))
        assertEquals(2, CooldownUtils.daysRemaining(male89DaysAgo, "Male", now))

        val male90DaysAgo = now - 90 * dayMs
        assertTrue(CooldownUtils.isEligible(male90DaysAgo, "Male", now))
        assertEquals(0, CooldownUtils.daysRemaining(male90DaysAgo, "Male", now))

        val female119DaysAgo = now - 119 * dayMs
        assertFalse(CooldownUtils.isEligible(female119DaysAgo, "Female", now))
        assertEquals(2, CooldownUtils.daysRemaining(female119DaysAgo, "Female", now))

        val female120DaysAgo = now - 120 * dayMs
        assertTrue(CooldownUtils.isEligible(female120DaysAgo, "Female", now))
        assertEquals(0, CooldownUtils.daysRemaining(female120DaysAgo, "Female", now))

        assertEquals(120, CooldownUtils.getCooldownDays("Other"))
        assertFalse(CooldownUtils.isEligible(female119DaysAgo, "Other", now))
        assertTrue(CooldownUtils.isEligible(female120DaysAgo, "Other", now))
    }

    @Test
    fun testBadgeUtils_milestones() {
        // 0 donations -> none earned, next is First Drop, 1 to next
        assertTrue(BadgeUtils.earnedBadges(0).isEmpty())
        assertNull(BadgeUtils.highestBadge(0))
        assertEquals("First Drop", BadgeUtils.nextBadge(0)?.title)
        assertEquals(1, BadgeUtils.donationsToNext(0))

        // 1 donation -> First Drop
        assertEquals(listOf("First Drop"), BadgeUtils.earnedBadges(1).map { it.title })
        assertEquals("First Drop", BadgeUtils.highestBadge(1)?.title)

        // 2 donations -> First Drop only, 1 to next (Life Saver)
        assertEquals(listOf("First Drop"), BadgeUtils.earnedBadges(2).map { it.title })
        assertEquals("Life Saver", BadgeUtils.nextBadge(2)?.title)
        assertEquals(1, BadgeUtils.donationsToNext(2))

        // 3 donations -> Life Saver
        assertEquals("Life Saver", BadgeUtils.highestBadge(3)?.title)
        assertEquals(2, BadgeUtils.earnedBadges(3).size)

        // 5 donations -> Hero Donor
        assertEquals("Hero Donor", BadgeUtils.highestBadge(5)?.title)
        assertEquals(3, BadgeUtils.earnedBadges(5).size)

        // 10 donations -> all four, nextBadge null
        assertEquals(4, BadgeUtils.earnedBadges(10).size)
        assertEquals("Champion", BadgeUtils.highestBadge(10)?.title)
        assertNull(BadgeUtils.nextBadge(10))
        assertEquals(0, BadgeUtils.donationsToNext(10))
    }
}
