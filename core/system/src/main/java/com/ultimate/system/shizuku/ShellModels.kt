package com.ultimate.system.shizuku

data class ShellResult(
    val command: String,
    val stdout: String,
    val stderr: String,
    val exitCode: Int,
    val durationMs: Long,
    val verifiedEngine: Boolean = true
) {
    val success: Boolean get() = exitCode == 0
    val output: String
        get() = listOf(stdout, stderr).filter { it.isNotBlank() }.joinToString("\n").trim()
}

data class ShizukuStatus(
    val managerInstalled: Boolean = false,
    val managerVersion: String? = null,
    val binderAvailable: Boolean = false,
    val permissionGranted: Boolean = false,
    val serviceConnected: Boolean = false,
    val version: Int? = null,
    val patchVersion: Int? = null,
    val serverUid: Int? = null,
    val preV11: Boolean = false,
    val lastCheckedAt: Long = 0L,
    val lastConnectedAt: Long? = null,
    val lastError: String? = null
) {
    val ready: Boolean
        get() = binderAvailable && permissionGranted && serviceConnected

    val headline: String
        get() = when {
            !managerInstalled -> "Shizuku not installed"
            !binderAvailable -> "Shizuku service not running"
            !permissionGranted -> "Permission required"
            !serviceConnected -> "Shell service not started"
            else -> "Shizuku connected"
        }
}

data class OperationLog(
    val id: Long,
    val command: String,
    val success: Boolean,
    val exitCode: Int,
    val durationMs: Long,
    val timestamp: Long,
    val message: String? = null
)
