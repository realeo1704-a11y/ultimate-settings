package com.ultimate.system.shizuku

import java.util.concurrent.TimeUnit

/**
 * UserService executed by Shizuku with the ADB shell UID.
 *
 * Shizuku requires the user service class itself to implement [android.os.IBinder],
 * not to extend android.app.Service. The generated AIDL Stub is the binder.
 *
 * The service is only reachable through Shizuku. It deliberately exposes a single
 * command primitive and never obtains root. All calls stay inside the permissions
 * of the Shizuku ADB shell.
 */
class ShizukuShellService : IShizukuShellService.Stub() {

    override fun execute(command: String): String = runCommand(command)

    private fun runCommand(command: String): String {
        return try {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val completed = process.waitFor(20, TimeUnit.SECONDS)
            if (!completed) {
                process.destroyForcibly()
                return "EXIT:124\nCommand timed out after 20 seconds"
            }
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val exit = process.exitValue()
            "EXIT:$exit\n$output"
        } catch (t: Throwable) {
            "EXIT:1\n${t.javaClass.simpleName}: ${t.message.orEmpty()}"
        }
    }
}