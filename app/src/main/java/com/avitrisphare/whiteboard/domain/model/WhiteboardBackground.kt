package com.avitrisphare.whiteboard.domain.model

data class WhiteboardBackgroundPlan(
    val id: String,
    val name: String
)

data class WhiteboardBackground(
    val id: String,
    val title: String,
    val category: String,
    val accessType: String,
    val plans: List<WhiteboardBackgroundPlan>,
    val imageUrl: String,
    val thumbnailUrl: String,
    val checksumSha256: String,
    val localImagePath: String? = null,
    val localThumbnailPath: String? = null
) {
    val isFree: Boolean get() = accessType.equals("FREE", ignoreCase = true)

    fun isUnlockedFor(planId: String?): Boolean {
        if (isFree) return true
        if (planId.isNullOrBlank()) return false
        return plans.any { it.id.equals(planId, ignoreCase = true) }
    }

    fun lockLabel(): String {
        if (isFree) return "Free"
        val names = plans.joinToString(", ") { it.name }
        return if (names.isBlank()) "Plan" else names
    }
}
