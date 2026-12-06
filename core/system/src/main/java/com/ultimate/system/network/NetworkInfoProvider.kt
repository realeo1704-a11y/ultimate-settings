package com.ultimate.system.network

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Build
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.ultimate.model.NetworkSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NetworkInfoProvider(private val context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    @SuppressLint("MissingPermission")
    suspend fun read(): NetworkSummary = withContext(Dispatchers.IO) {
        val active = connectivityManager.activeNetwork
        val capabilities = active?.let { connectivityManager.getNetworkCapabilities(it) }
        val linkProperties = active?.let { connectivityManager.getLinkProperties(it) }
        val pm = context.packageManager
        val hasLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val hasBluetoothPermission = Build.VERSION.SDK_INT < 31 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

        val wifiInfo = try {
            wifiManager?.connectionInfo
        } catch (_: Throwable) {
            null
        }

        val wifiEnabled = wifiManager?.isWifiEnabled == true
        val ssid = wifiInfo?.ssid?.takeIf { hasLocation && it != WifiManager.UNKNOWN_SSID && it.isNotBlank() }
            ?.removeSurrounding("\"")
        val frequency = wifiInfo?.frequency?.takeIf { it > 0 }
        val linkSpeed = wifiInfo?.linkSpeed?.takeIf { it > 0 && it != -1 }

        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter? = bluetoothManager?.adapter
        val bluetoothEnabled = if (hasBluetoothPermission) {
            try { adapter?.isEnabled == true } catch (_: Throwable) { false }
        } else false
        val bluetoothName = if (hasBluetoothPermission) {
            try { adapter?.name } catch (_: Throwable) { null }
        } else null

        val nfcAdapter = if (pm.hasSystemFeature(PackageManager.FEATURE_NFC)) {
            NfcAdapter.getDefaultAdapter(context)
        } else null
        val nfcEnabled = try { nfcAdapter?.isEnabled == true } catch (_: Throwable) { false }

        val uwbSupported = Build.VERSION.SDK_INT >= 31 && pm.hasSystemFeature(PackageManager.FEATURE_UWB)

        val airplane = try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        } catch (_: Throwable) { false }

        val gps = try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
        } catch (_: Throwable) { false }

        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val mobileType = try {
            if (pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY) &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
                PackageManager.PERMISSION_GRANTED
            ) networkTypeLabel(telephony?.dataNetworkType ?: 0) else null
        } catch (_: Throwable) {
            null
        }

        NetworkSummary(
            connected = capabilities != null,
            transport = when {
                capabilities == null -> "Offline"
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
                else -> "Connected"
            },
            wifiEnabled = wifiEnabled,
            wifiSsid = ssid,
            wifiFrequencyMhz = frequency,
            wifiLinkSpeedMbps = linkSpeed,
            mobileDataType = mobileType,
            mobileNetworkOperator = try { telephony?.networkOperatorName } catch (_: Throwable) { null },
            privateDnsActive = try { linkProperties?.isPrivateDnsActive == true } catch (_: Throwable) { false },
            privateDnsHost = try { linkProperties?.privateDnsServerName } catch (_: Throwable) { null },
            vpnActive = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true,
            airplaneMode = airplane,
            nfcEnabled = nfcEnabled,
            uwbSupported = uwbSupported,
            hotspotActive = null,
            gpsEnabled = gps,
            bluetoothEnabled = bluetoothEnabled,
            bluetoothName = bluetoothName,
            rxBytes = TrafficStats.getTotalRxBytes().coerceAtLeast(0),
            txBytes = TrafficStats.getTotalTxBytes().coerceAtLeast(0)
        )
    }

    fun availableDnsInformation(): String? = try {
        val active = connectivityManager.activeNetwork
        val props = connectivityManager.getLinkProperties(active)
        props?.dnsServers?.joinToString(", ") { it.hostAddress.orEmpty() }?.ifBlank { null }
    } catch (_: Throwable) {
        null
    }

    private fun networkTypeLabel(type: Int): String = when (type) {
        TelephonyManager.NETWORK_TYPE_NR -> "5G"
        TelephonyManager.NETWORK_TYPE_LTE -> "LTE"
        TelephonyManager.NETWORK_TYPE_HSPAP, TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSDPA, TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
        TelephonyManager.NETWORK_TYPE_EDGE, TelephonyManager.NETWORK_TYPE_GPRS -> "2G"
        TelephonyManager.NETWORK_TYPE_UNKNOWN, 0 -> "Unknown"
        else -> "Mobile"
    }
}
