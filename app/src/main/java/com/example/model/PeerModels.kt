package com.example.model

enum class P2pConnectionStatus {
    UNPAIRED_LOCKED,
    PAIRING_HANDSHAKE,
    PAIRED_UNLOCKED,
    ERROR
}

enum class CallType {
    NONE,
    AUDIO,
    VIDEO
}

enum class CallStatus {
    IDLE,
    RINGING_OUTGOING,
    RINGING_INCOMING,
    CONNECTED,
    ENDED
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: String, // "me" or peer username
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isMedia: Boolean = false,
    val mediaType: String? = null, // "image/*" or "video/*"
    val mediaName: String? = null,
    val mediaSize: Long = 0L,
    val mediaUri: String? = null,
    val transferProgress: Float = 1.0f // 0.0 to 1.0
)

data class CallRecordingItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val peerName: String,
    val durationSeconds: Long,
    val timestamp: Long,
    val filePath: String
)

enum class DetectionTriggerType {
    MOBILE_DROP,
    ANGRY_TONE,
    POWER_BUTTON_PRESS
}

data class DetectionLog(
    val type: DetectionTriggerType,
    val timestamp: Long = System.currentTimeMillis(),
    val description: String,
    val value: String
)
