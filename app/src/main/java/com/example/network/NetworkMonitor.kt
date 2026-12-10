package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.model.NetworkStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NetworkMonitor(context: Context) {
  private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

  private val _status = MutableStateFlow(readCurrentStatus())
  val status: StateFlow<NetworkStatus> = _status.asStateFlow()

  private val callback = object : ConnectivityManager.NetworkCallback() {
    override fun onAvailable(network: Network) {
      _status.value = readCurrentStatus()
    }

    override fun onLost(network: Network) {
      _status.value = readCurrentStatus()
    }

    override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
      _status.value = readCurrentStatus()
    }
  }

  init {
    runCatching { cm.registerDefaultNetworkCallback(callback) }
  }

  fun isCurrentlyOnline(): Boolean = readCurrentStatus().isOnline

  private fun readCurrentStatus(): NetworkStatus {
    val active = cm.activeNetwork ?: return NetworkStatus(isOnline = false, transportLabel = "Offline")
    val caps = cm.getNetworkCapabilities(active)
      ?: return NetworkStatus(isOnline = false, transportLabel = "Offline")
    val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    if (!hasInternet) return NetworkStatus(isOnline = false, transportLabel = "Offline")

    val label = when {
      caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Online (Wi-Fi)"
      caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Online (Mobile)"
      caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Online (Ethernet)"
      else -> "Online"
    }
    return NetworkStatus(isOnline = true, transportLabel = label)
  }
}
