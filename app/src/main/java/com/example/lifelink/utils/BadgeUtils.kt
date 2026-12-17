package com.example.lifelink.utils

import androidx.annotation.DrawableRes
import com.example.lifelink.R

data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val requiredDonations: Int,
    @param:DrawableRes val iconRes: Int
)

/**
 * Computes donor milestone badges dynamically from users/{uid}.totalDonations.
 * Nothing extra needs to be stored in Firestore.
 */
object BadgeUtils {

    val ALL_BADGES: List<Badge> = listOf(
        Badge(
            id = "first_drop",
            title = "First Drop",
            description = "Completed your very first blood donation.",
            requiredDonations = 1,
            iconRes = R.drawable.ic_badge_drop
        ),
        Badge(
            id = "life_saver",
            title = "Life Saver",
            description = "Completed 3 blood donations and helped save multiple lives.",
            requiredDonations = 3,
            iconRes = R.drawable.ic_badge_heart
        ),
        Badge(
            id = "hero_donor",
            title = "Hero Donor",
            description = "Completed 5 blood donations with consistent dedication.",
            requiredDonations = 5,
            iconRes = R.drawable.ic_badge_medal
        ),
        Badge(
            id = "champion",
            title = "Champion",
            description = "Completed 10 blood donations — a true community champion.",
            requiredDonations = 10,
            iconRes = R.drawable.ic_badge_trophy
        )
    )

    fun earnedBadges(totalDonations: Int): List<Badge> =
        ALL_BADGES.filter { totalDonations >= it.requiredDonations }

    fun highestBadge(totalDonations: Int): Badge? =
        earnedBadges(totalDonations).lastOrNull()

    fun nextBadge(totalDonations: Int): Badge? =
        ALL_BADGES.firstOrNull { totalDonations < it.requiredDonations }

    fun donationsToNext(totalDonations: Int): Int {
        val next = nextBadge(totalDonations) ?: return 0
        return (next.requiredDonations - totalDonations).coerceAtLeast(0)
    }
}
