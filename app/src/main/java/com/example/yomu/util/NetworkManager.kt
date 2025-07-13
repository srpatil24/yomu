package com.example.yomu.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    
    private val _isWiFiConnected = MutableStateFlow(false)
    val isWiFiConnected: StateFlow<Boolean> = _isWiFiConnected.asStateFlow()
    
    private val _isMobileConnected = MutableStateFlow(false)
    val isMobileConnected: StateFlow<Boolean> = _isMobileConnected.asStateFlow()
    
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            super.onAvailable(network)
            updateNetworkState()
        }
        
        override fun onLost(network: Network) {
            super.onLost(network)
            updateNetworkState()
        }
        
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            super.onCapabilitiesChanged(network, networkCapabilities)
            updateNetworkState()
        }
    }
    
    init {
        registerNetworkCallback()
        updateNetworkState()
    }
    
    private fun registerNetworkCallback() {
        try {
            val networkRequest = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                .build()
            
            connectivityManager.registerNetworkCallback(networkRequest, networkCallback)
        } catch (e: Exception) {
            Log.e("NetworkManager", "Failed to register network callback", e)
        }
    }
    
    private fun updateNetworkState() {
        try {
            val activeNetwork = connectivityManager.activeNetwork
            val networkCapabilities = activeNetwork?.let { 
                connectivityManager.getNetworkCapabilities(it) 
            }
            
            val isConnected = networkCapabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                             networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            
            val isWiFi = networkCapabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            val isMobile = networkCapabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
            
            _isConnected.value = isConnected
            _isWiFiConnected.value = isConnected && isWiFi
            _isMobileConnected.value = isConnected && isMobile
            
            Log.d("NetworkManager", "Network state updated - Connected: $isConnected, WiFi: $isWiFi, Mobile: $isMobile")
        } catch (e: Exception) {
            Log.e("NetworkManager", "Error updating network state", e)
            _isConnected.value = false
            _isWiFiConnected.value = false
            _isMobileConnected.value = false
        }
    }
    
    /**
     * Check if currently connected to WiFi
     */
    fun isWiFiConnected(): Boolean = _isWiFiConnected.value
    
    /**
     * Check if currently connected to mobile data
     */
    fun isMobileConnected(): Boolean = _isMobileConnected.value
    
    /**
     * Check if any internet connection is available
     */
    fun isConnected(): Boolean = _isConnected.value
    
    fun unregisterCallback() {
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (e: Exception) {
            Log.e("NetworkManager", "Failed to unregister network callback", e)
        }
    }
}
