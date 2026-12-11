package com.example.chevywear.domain.model

enum class VehicleCommand(
    val displayName: String,
    val inProgressLabel: String,
    val successLabel: String,
    val requiresConfirmation: Boolean = false,
) {
    REMOTE_START(
        displayName = "Remote Start",
        inProgressLabel = "Starting…",
        successLabel = "Engine Started",
        requiresConfirmation = true,
    ),
    CANCEL_START(
        displayName = "Cancel Start",
        inProgressLabel = "Canceling…",
        successLabel = "Start Canceled",
    ),
    LOCK(
        displayName = "Lock",
        inProgressLabel = "Locking…",
        successLabel = "Doors Locked",
    ),
    UNLOCK(
        displayName = "Unlock",
        inProgressLabel = "Unlocking…",
        successLabel = "Doors Unlocked",
        requiresConfirmation = true,
    ),
    HORN_LIGHTS(
        displayName = "Horn + Lights",
        inProgressLabel = "Alerting…",
        successLabel = "Alert Sent",
    ),
    CANCEL_ALERT(
        displayName = "Stop Alert",
        inProgressLabel = "Stopping…",
        successLabel = "Alert Stopped",
    ),
}
