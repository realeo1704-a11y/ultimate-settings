package com.ultimate.settings

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.ultimate.data.automation.AutomationCheckWorker
import com.ultimate.data.automation.AutomationServiceLocator
import java.util.concurrent.TimeUnit

class UltimateApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AutomationServiceLocator.install(container.automationEngine)
        scheduleAutomationChecks()
    }

    private fun scheduleAutomationChecks() {
        val request = PeriodicWorkRequestBuilder<AutomationCheckWorker>(15, TimeUnit.MINUTES).build()
        try {
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                AutomationCheckWorker.UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } catch (_: Throwable) {
        }
    }
}
