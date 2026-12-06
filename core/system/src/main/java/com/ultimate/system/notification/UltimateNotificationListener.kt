package com.ultimate.system.notification

import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.ultimate.model.NotificationSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Read-only notification inspection surface. Notification contents never leave the
 * process and are not persisted by this class beyond a short in-memory history.
 */
class UltimateNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        NotificationFeed.attach(this)
        NotificationFeed.update(activeNotifications.toList())
    }

    override fun onListenerDisconnected() {
        NotificationFeed.detach()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        NotificationFeed.update(NotificationFeed.snapshot() + sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        NotificationFeed.update(
            NotificationFeed.snapshot().filterNot { it.key == sbn.key }
        )
    }
}

object NotificationFeed {

    private var service: UltimateNotificationListener? = null
    private val raw = LinkedHashMap<String, StatusBarNotification>()
    private var lastContext: Context? = null

    private val _active = MutableStateFlow<List<NotificationSummary>>(emptyList())
    val active: StateFlow<List<NotificationSummary>> = _active.asStateFlow()

    private val _history = MutableStateFlow<List<NotificationSummary>>(emptyList())
    val history: StateFlow<List<NotificationSummary>> = _history.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    fun attach(listener: UltimateNotificationListener) {
        service = listener
        lastContext = listener.applicationContext
        _connected.value = true
    }

    fun detach() {
        service = null
        _connected.value = false
    }

    fun snapshot(): List<StatusBarNotification> = synchronized(raw) { raw.values.toList() }

    fun update(notifications: List<StatusBarNotification>) {
        synchronized(raw) {
            raw.clear()
            notifications.forEach { raw[it.key] = it }
        }
        val mapped = notifications
            .sortedByDescending { it.postTime }
            .take(60)
            .mapNotNull { it.toSummary() }
        _active.value = mapped
        if (mapped.isNotEmpty()) {
            val merged = (mapped.filterNot { it.ongoing } + _history.value)
                .distinctBy { it.key }
                .sortedByDescending { it.postedAt }
                .take(50)
            _history.value = merged
        }
    }

    fun cancel(key: String) {
        try {
            service?.cancelNotification(key)
        } catch (_: Throwable) {
        }
    }

    fun clearHistory() {
        _history.value = emptyList()
    }

    private fun StatusBarNotification.toSummary(): NotificationSummary? {
        val context = lastContext ?: return null
        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.take(160)
        val text = (extras.getCharSequence(Notification.EXTRA_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT))?.toString()?.take(280)
        val label = try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        }
        return NotificationSummary(
            packageName = packageName,
            appLabel = label,
            channelId = notification.channelId,
            channelName = null,
            title = title,
            text = text,
            ongoing = isOngoing,
            clearable = isClearable,
            postedAt = postTime,
            priority = notification.priority,
            key = key
        )
    }
}