package com.ultimate.system.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.AudioEffect as AudioEffectApi
import com.ultimate.model.AudioStreamState

class AudioInfoProvider(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun streams(): List<AudioStreamState> {
        val streams = listOf(
            AudioManager.STREAM_MUSIC to "Media",
            AudioManager.STREAM_RING to "Ringtone",
            AudioManager.STREAM_ALARM to "Alarm",
            AudioManager.STREAM_NOTIFICATION to "Notification",
            AudioManager.STREAM_VOICE_CALL to "Calls",
            AudioManager.STREAM_SYSTEM to "System",
            AudioManager.STREAM_DTMF to "Touch tones"
        )
        return streams.mapNotNull { (stream, label) ->
            try {
                AudioStreamState(
                    streamType = stream,
                    label = label,
                    current = audioManager.getStreamVolume(stream),
                    min = audioManager.getStreamMinVolume(stream),
                    max = audioManager.getStreamMaxVolume(stream),
                    muted = audioManager.isStreamMute(stream)
                )
            } catch (_: Throwable) {
                null
            }
        }
    }

    fun setVolume(stream: Int, index: Int): Boolean = try {
        audioManager.setStreamVolume(stream, index.coerceIn(0, audioManager.getStreamMaxVolume(stream)), 0)
        audioManager.getStreamVolume(stream) == index.coerceIn(0, audioManager.getStreamMaxVolume(stream))
    } catch (_: Throwable) {
        false
    }

    fun outputDevices(): List<String> = try {
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { device ->
            device.productName?.toString()?.takeIf { it.isNotBlank() } ?: deviceTypeLabel(device.type)
        }.distinct()
    } catch (_: Throwable) {
        emptyList()
    }

    fun effects(): List<String> = try {
        AudioEffectApi.queryEffects().mapNotNull { descriptor ->
            descriptor.name?.takeIf { it.isNotBlank() }
        }.distinct()
    } catch (_: Throwable) {
        emptyList()
    }

    fun dndFilterLabel(): String = try {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        when (notificationManager.currentInterruptionFilter) {
            android.app.NotificationManager.INTERRUPTION_FILTER_ALL -> "All interruptions"
            android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "Priority only"
            android.app.NotificationManager.INTERRUPTION_FILTER_NONE -> "None"
            android.app.NotificationManager.INTERRUPTION_FILTER_ALARMS -> "Alarms only"
            else -> "Unknown"
        }
    } catch (_: Throwable) {
        "Not readable"
    }

    private fun deviceTypeLabel(type: Int): String = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Speaker"
        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired headphones"
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired headset"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth audio"
        AudioDeviceInfo.TYPE_USB_HEADSET -> "USB headset"
        AudioDeviceInfo.TYPE_BLE_HEADSET -> "Bluetooth LE headset"
        else -> "Audio device ($type)"
    }
}
