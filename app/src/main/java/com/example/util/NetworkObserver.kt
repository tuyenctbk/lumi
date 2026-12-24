package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * NetworkObserver
 *
 * Real-time connectivity monitor using ConnectivityManager NetworkCallback.
 * Exposes an asynchronous Flow<Boolean> representing device online/offline state.
 */
class NetworkObserver(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    val isOnline: Flow<Boolean> = callbackFlow {
        val activeNetworks = java.util.Collections.synchronizedSet(mutableSetOf<Network>())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                activeNetworks.add(network)
                trySend(true)
            }

            override fun onLost(network: Network) {
                activeNetworks.remove(network)
                trySend(activeNetworks.isNotEmpty() || checkCurrentConnectivity())
            }

            override fun onUnavailable() {
                trySend(activeNetworks.isNotEmpty() || checkCurrentConnectivity())
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        // Send initial state
        trySend(checkCurrentConnectivity())

        connectivityManager.registerNetworkCallback(request, callback)

        awaitClose {
            try {
                connectivityManager.unregisterNetworkCallback(callback)
            } catch (e: Exception) {
                // Connection callback already unregistered
            }
        }
    }.distinctUntilChanged()

    fun checkCurrentConnectivity(): Boolean {
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    companion object {
        @Volatile
        private var instance: NetworkObserver? = null

        fun getInstance(context: Context): NetworkObserver {
            return instance ?: synchronized(this) {
                instance ?: NetworkObserver(context.applicationContext).also { instance = it }
            }
        }
    }
}
