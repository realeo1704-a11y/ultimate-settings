package com.ultimate.system.shizuku

object ShellCommand {

    private val safeKey = Regex("[A-Za-z0-9_.\\-]+")

    fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    fun settingsGet(namespace: String, key: String): String {
        require(key.matches(safeKey)) { "Unsafe settings key" }
        return "settings get $namespace $key"
    }

    fun settingsPut(namespace: String, key: String, value: String): String {
        require(namespace in setOf("system", "global", "secure")) { "Unsafe namespace" }
        require(key.matches(safeKey)) { "Unsafe settings key" }
        return "settings put $namespace $key ${quote(value)}"
    }

    fun settingsDelete(namespace: String, key: String): String {
        require(namespace in setOf("system", "global", "secure")) { "Unsafe namespace" }
        require(key.matches(safeKey)) { "Unsafe settings key" }
        return "settings delete $namespace $key"
    }

    fun sanitizedForDisplay(command: String): String =
        command.replace(Regex("(?i)(token|password|secret)=\\S+"), "$1=•••")
}
