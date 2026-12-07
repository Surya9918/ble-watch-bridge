package com.example.wearosbridge.data.model

enum class EventId {
    ADDED,
    MODIFIED,
    REMOVED
}

enum class CategoryId {
    OTHER,
    INCOMING_CALL,
    MISSED_CALL,
    VOICEMAIL,
    SOCIAL,
    SCHEDULE,
    EMAIL,
    NEWS,
    HEALTH_AND_FITNESS,
    LOCATION,
    ENTERTAINMENT,
    UNKNOWN
}

data class EventFlags(
    val silent: Boolean = false,
    val important: Boolean = false,
    val preExisting: Boolean = false,
    val positiveAction: Boolean = false,
    val negativeAction: Boolean = false
)

data class AncsNotification(
    val uid: Int,
    val eventId: EventId,
    val eventFlags: EventFlags,
    val categoryId: CategoryId,
    val categoryCount: Int,
    var appIdentifier: String = "",
    var title: String = "",
    var subtitle: String = "",
    var message: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
