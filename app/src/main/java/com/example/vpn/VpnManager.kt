package com.example.vpn

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

enum class VpnState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

data class VpnServer(
    val name: String,
    val countryCode: String,
    val flagEmoji: String,
    val ipAddress: String,
    val defaultPing: Int
)

object VpnManager {
    val servers = listOf(
        VpnServer("USA - New York", "US", "🇺🇸", "104.244.42.1", 45),
        VpnServer("United Kingdom - London", "UK", "🇬🇧", "185.220.101.4", 95),
        VpnServer("Japan - Tokyo", "JP", "🇯🇵", "210.140.10.45", 140),
        VpnServer("Germany - Frankfurt", "DE", "🇩🇪", "46.165.230.5", 80),
        VpnServer("Singapore - Core Node", "SG", "🇸🇬", "128.199.112.98", 165)
    )

    private val _vpnState = MutableStateFlow(VpnState.DISCONNECTED)
    val vpnState: StateFlow<VpnState> = _vpnState.asStateFlow()

    private val _currentServer = MutableStateFlow(servers[0])
    val currentServer: StateFlow<VpnServer> = _currentServer.asStateFlow()

    private val _activeIp = MutableStateFlow("84.22.103.49") // Default mock public ISP IP
    val activeIp: StateFlow<String> = _activeIp.asStateFlow()

    private val _ping = MutableStateFlow(0)
    val ping: StateFlow<Int> = _ping.asStateFlow()

    private val _bytesUploaded = MutableStateFlow(0L)
    val bytesUploaded: StateFlow<Long> = _bytesUploaded.asStateFlow()

    private val _bytesDownloaded = MutableStateFlow(0L)
    val bytesDownloaded: StateFlow<Long> = _bytesDownloaded.asStateFlow()

    fun selectServer(server: VpnServer) {
        _currentServer.value = server
        if (_vpnState.value == VpnState.CONNECTED) {
            _activeIp.value = server.ipAddress
            _ping.value = server.defaultPing + Random.nextInt(-5, 6)
        }
    }

    suspend fun toggleVpn(): Boolean {
        if (_vpnState.value == VpnState.CONNECTED) {
            _vpnState.value = VpnState.DISCONNECTED
            _activeIp.value = "84.22.103.49"
            _ping.value = 0
            return false
        } else {
            _vpnState.value = VpnState.CONNECTING
            delay(1200) // Realistic secure key exchange / tunnel setup delay
            _vpnState.value = VpnState.CONNECTED
            _activeIp.value = _currentServer.value.ipAddress
            _ping.value = _currentServer.value.defaultPing + Random.nextInt(-5, 6)
            return true
        }
    }

    fun addTraffic(downloadBytes: Long, uploadBytes: Long) {
        if (_vpnState.value == VpnState.CONNECTED) {
            _bytesUploaded.value += uploadBytes
            _bytesDownloaded.value += downloadBytes
        }
    }

    fun clearStats() {
        _bytesUploaded.value = 0L
        _bytesDownloaded.value = 0L
    }
}
