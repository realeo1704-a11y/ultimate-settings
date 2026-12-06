package com.ultimate.data.automation

object AutomationServiceLocator {
    @Volatile var engine: AutomationEngine? = null
        private set
    @Volatile var initialized: Boolean = false
        private set

    fun install(engine: AutomationEngine) {
        this.engine = engine
        initialized = true
    }
}
