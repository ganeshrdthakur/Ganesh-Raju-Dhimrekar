package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.webkit.URLUtil
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.adblock.AdBlocker
import com.example.adblock.BlockedTracker
import com.example.data.BookmarkItem
import com.example.data.BrowserDatabase
import com.example.data.BrowserRepository
import com.example.data.DownloadItem
import com.example.data.HistoryItem
import com.example.vpn.VpnManager
import com.example.vpn.VpnState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BrowserRepository

    init {
        val database = BrowserDatabase.getDatabase(application)
        repository = BrowserRepository(database.browserDao())
    }

    // Navigation State within the Single-Screen Layout
    private val _currentSection = MutableStateFlow("home") // home, browser, vpn, downloads, privacy
    val currentSection: StateFlow<String> = _currentSection.asStateFlow()

    // Browser Web State
    private val _currentUrl = MutableStateFlow("")
    val currentUrl: StateFlow<String> = _currentUrl.asStateFlow()

    private val _urlInputText = MutableStateFlow("")
    val urlInputText: StateFlow<String> = _urlInputText.asStateFlow()

    private val _webTitle = MutableStateFlow("Home")
    val webTitle: StateFlow<String> = _webTitle.asStateFlow()

    private val _webProgress = MutableStateFlow(0)
    val webProgress: StateFlow<Int> = _webProgress.asStateFlow()

    private val _canGoBack = MutableStateFlow(false)
    val canGoBack: StateFlow<Boolean> = _canGoBack.asStateFlow()

    private val _canGoForward = MutableStateFlow(false)
    val canGoForward: StateFlow<Boolean> = _canGoForward.asStateFlow()

    // Database Streams
    val historyList: StateFlow<List<HistoryItem>> = repository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarksList: StateFlow<List<BookmarkItem>> = repository.allBookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadsList: StateFlow<List<DownloadItem>> = repository.allDownloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Bookmarked State of Current URL
    private val _isCurrentUrlBookmarked = MutableStateFlow(false)
    val isCurrentUrlBookmarked: StateFlow<Boolean> = _isCurrentUrlBookmarked.asStateFlow()

    // Ad & Tracker Protection State
    private val _adBlockEnabled = MutableStateFlow(true)
    val adBlockEnabled: StateFlow<Boolean> = _adBlockEnabled.asStateFlow()

    private val _blockedTrackers = MutableStateFlow<List<BlockedTracker>>(emptyList())
    val blockedTrackers: StateFlow<List<BlockedTracker>> = _blockedTrackers.asStateFlow()

    private val _totalBlockedCount = MutableStateFlow(0)
    val totalBlockedCount: StateFlow<Int> = _totalBlockedCount.asStateFlow()

    private val _savedBandwidthKb = MutableStateFlow(0.0)
    val savedBandwidthKb: StateFlow<Double> = _savedBandwidthKb.asStateFlow()

    // VPN Overlay State
    val vpnState: StateFlow<VpnState> = VpnManager.vpnState
    val vpnServer = VpnManager.currentServer
    val vpnIp = VpnManager.activeIp
    val vpnPing = VpnManager.ping
    val vpnUploaded = VpnManager.bytesUploaded
    val vpnDownloaded = VpnManager.bytesDownloaded

    // Secure Private Vault state
    private val sharedPrefs = application.getSharedPreferences("secure_vault_prefs", Context.MODE_PRIVATE)
    private val _vaultPin = MutableStateFlow(sharedPrefs.getString("vault_pin", "1234") ?: "1234")
    val vaultPin = _vaultPin.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked = _isVaultUnlocked.asStateFlow()

    private val _privateBookmarks = MutableStateFlow<List<BookmarkItem>>(emptyList())
    val privateBookmarks = _privateBookmarks.asStateFlow()

    // Child Protection Mode (Safe Browsing for Kids)
    private val _isChildProtectionEnabled = MutableStateFlow(sharedPrefs.getBoolean("child_protection_enabled", false))
    val isChildProtectionEnabled = _isChildProtectionEnabled.asStateFlow()

    // Developer Mode & Benefits State (ID: Ganeshrd / Pass: Ganeshrd@116)
    private val _isDeveloperModeUnlocked = MutableStateFlow(sharedPrefs.getBoolean("dev_mode_unlocked", false))
    val isDeveloperModeUnlocked = _isDeveloperModeUnlocked.asStateFlow()

    private val _devUserAgent = MutableStateFlow(sharedPrefs.getString("dev_user_agent", "Default") ?: "Default")
    val devUserAgent = _devUserAgent.asStateFlow()

    private val _devSpeedBoostEnabled = MutableStateFlow(sharedPrefs.getBoolean("dev_speed_boost", false))
    val devSpeedBoostEnabled = _devSpeedBoostEnabled.asStateFlow()

    private val _devCustomJs = MutableStateFlow(sharedPrefs.getString("dev_custom_js", "") ?: "")
    val devCustomJs = _devCustomJs.asStateFlow()

    private val _devBypassAdBlock = MutableStateFlow(sharedPrefs.getBoolean("dev_bypass_adblock", false))
    val devBypassAdBlock = _devBypassAdBlock.asStateFlow()

    private val _devHtmlSource = MutableStateFlow("")
    val devHtmlSource = _devHtmlSource.asStateFlow()

    // Active Browser Web Commands (signals sent to WebView)
    private val _webCommandFlow = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val webCommandFlow = _webCommandFlow.asSharedFlow()

    init {
        // Enforce extreme privacy: Wipe browsing history on every fresh launch
        viewModelScope.launch {
            try {
                repository.clearAllHistory()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Load private bookmarks stored securely in localized prefs
        loadPrivateBookmarks()

        // Clear old downloads on init and simulate some blocked tracker traffic
        viewModelScope.launch {
            _totalBlockedCount.value = Random.nextInt(32, 105)
            _savedBandwidthKb.value = _totalBlockedCount.value * 8.4
            
            // Seed a completed download to match Professional Polish HTML spec
            try {
                repository.allDownloads.first().let { list ->
                    if (list.isEmpty()) {
                        val downloadId = repository.addDownload(
                            url = "https://example.com/downloads/vacation_photos.zip",
                            title = "vacation_photos_zip",
                            filePath = "/dummy/vacation_photos.zip",
                            mimeType = "application/zip",
                            totalBytes = 14500000L // 14.5 MB
                        )
                        repository.updateDownloadProgress(downloadId, 14500000L, 2) // Completed
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Secure vault state managers
    fun saveVaultPin(newPin: String) {
        sharedPrefs.edit().putString("vault_pin", newPin).apply()
        _vaultPin.value = newPin
    }

    fun unlockVault(pinInput: String): Boolean {
        return if (pinInput == _vaultPin.value) {
            _isVaultUnlocked.value = true
            true
        } else {
            false
        }
    }

    fun lockVault() {
        _isVaultUnlocked.value = false
    }

    fun setChildProtectionEnabled(enabled: Boolean) {
        sharedPrefs.edit().putBoolean("child_protection_enabled", enabled).apply()
        _isChildProtectionEnabled.value = enabled
    }

    fun verifyPinAndToggleChildProtection(pinInput: String, enabled: Boolean): Boolean {
        return if (pinInput == _vaultPin.value) {
            setChildProtectionEnabled(enabled)
            true
        } else {
            false
        }
    }

    // Developer authorization and preferences updater
    fun unlockDeveloperMode(idInput: String, passInput: String): Boolean {
        val cleanId = idInput.trim().lowercase(java.util.Locale.ROOT)
        val cleanPass = passInput.trim()
        
        // Accept "Ganeshrd" or "ganeshrdthakur@gmail.com" with password "Ganeshrd@116"
        if ((cleanId == "ganeshrd" || cleanId == "ganeshrdthakur@gmail.com") && cleanPass == "Ganeshrd@116") {
            sharedPrefs.edit().putBoolean("dev_mode_unlocked", true).apply()
            _isDeveloperModeUnlocked.value = true
            return true
        }
        return false
    }

    fun lockDeveloperMode() {
        sharedPrefs.edit().putBoolean("dev_mode_unlocked", false).apply()
        _isDeveloperModeUnlocked.value = false
    }

    fun setDevUserAgent(userAgent: String) {
        sharedPrefs.edit().putString("dev_user_agent", userAgent).apply()
        _devUserAgent.value = userAgent
        // Signal the web view to reload or re-apply settings
        triggerReload()
    }

    fun setDevSpeedBoost(enabled: Boolean) {
        sharedPrefs.edit().putBoolean("dev_speed_boost", enabled).apply()
        _devSpeedBoostEnabled.value = enabled
    }

    fun setDevCustomJs(js: String) {
        sharedPrefs.edit().putString("dev_custom_js", js).apply()
        _devCustomJs.value = js
    }

    fun runCustomJs(script: String) {
        viewModelScope.launch {
            _webCommandFlow.emit("EVAL_JS:$script")
        }
    }

    fun setDevBypassAdBlock(bypass: Boolean) {
        sharedPrefs.edit().putBoolean("dev_bypass_adblock", bypass).apply()
        _devBypassAdBlock.value = bypass
    }

    fun setDevHtmlSource(html: String) {
        _devHtmlSource.value = html
    }

    fun loadPrivateBookmarks() {
        val bookmarksSet = sharedPrefs.getStringSet("private_bookmarks_set", emptySet()) ?: emptySet()
        val list = bookmarksSet.map { entry ->
            val parts = entry.split("|||", limit = 2)
            if (parts.size == 2) {
                BookmarkItem(title = parts[0], url = parts[1])
            } else {
                BookmarkItem(title = "Private Link", url = entry)
            }
        }
        _privateBookmarks.value = list
    }

    fun addPrivateBookmark(title: String, url: String) {
        val currentSet = sharedPrefs.getStringSet("private_bookmarks_set", emptySet()) ?: emptySet()
        val newSet = currentSet.toMutableSet()
        newSet.add("$title|||$url")
        sharedPrefs.edit().putStringSet("private_bookmarks_set", newSet).apply()
        loadPrivateBookmarks()
    }

    fun removePrivateBookmark(item: BookmarkItem) {
        val currentSet = sharedPrefs.getStringSet("private_bookmarks_set", emptySet()) ?: emptySet()
        val newSet = currentSet.toMutableSet()
        newSet.remove("${item.title}|||${item.url}")
        sharedPrefs.edit().putStringSet("private_bookmarks_set", newSet).apply()
        loadPrivateBookmarks()
    }

    override fun onCleared() {
        super.onCleared()
        // Wipes all traces of standard history on App Exit/Teardown
        try {
            kotlinx.coroutines.runBlocking(Dispatchers.IO) {
                val database = BrowserDatabase.getDatabase(getApplication())
                database.browserDao().clearHistory()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setSection(section: String) {
        _currentSection.value = section
    }

    fun setUrlInput(url: String) {
        _urlInputText.value = url
    }

    fun loadUrl(input: String) {
        if (input.isBlank()) return
        var formattedUrl = input.trim()
        if (!URLUtil.isValidUrl(formattedUrl)) {
            // Check if it looks like a domain name, otherwise search Google
            formattedUrl = if (formattedUrl.contains(".") && !formattedUrl.contains(" ")) {
                "https://$formattedUrl"
            } else {
                "https://www.google.com/search?q=" + Uri.encode(formattedUrl)
            }
        }
        _currentUrl.value = formattedUrl
        _urlInputText.value = formattedUrl
        _currentSection.value = "browser"
        checkBookmarkState(formattedUrl)
    }

    fun onPageStarted(url: String) {
        _currentUrl.value = url
        _urlInputText.value = url
        checkBookmarkState(url)
    }

    fun onPageFinished(url: String, title: String?) {
        _webTitle.value = title ?: url
        _currentUrl.value = url
        checkBookmarkState(url)
        
        viewModelScope.launch {
            repository.addHistory(url, title ?: url)
        }
    }

    fun onProgressChanged(progress: Int) {
        _webProgress.value = progress
        // When progress loads, accumulate realistic VPN encrypted packets if VPN is on
        if (VpnManager.vpnState.value == VpnState.CONNECTED && progress % 10 == 0) {
            viewModelScope.launch {
                VpnManager.addTraffic(
                    downloadBytes = Random.nextLong(1024, 8192),
                    uploadBytes = Random.nextLong(256, 1024)
                )
            }
        }
    }

    fun updateNavigationControls(canGoBack: Boolean, canGoForward: Boolean) {
        _canGoBack.value = canGoBack
        _canGoForward.value = canGoForward
    }

    // Browser control commands
    fun goHome() {
        _currentUrl.value = ""
        _urlInputText.value = ""
        _webTitle.value = "Home"
        _currentSection.value = "home"
    }

    fun triggerBack() {
        viewModelScope.launch {
            _webCommandFlow.emit("BACK")
        }
    }

    fun triggerForward() {
        viewModelScope.launch {
            _webCommandFlow.emit("FORWARD")
        }
    }

    fun triggerReload() {
        viewModelScope.launch {
            _webCommandFlow.emit("RELOAD")
        }
    }

    // Ad & Tracker blocker intercepts
    fun registerBlockedRequest(url: String) {
        val blocked = AdBlocker.checkUrl(url) ?: return
        viewModelScope.launch(Dispatchers.Main) {
            val currentList = _blockedTrackers.value.toMutableList()
            // Keep recent 50 logs in real-time tracker log
            if (currentList.size >= 50) {
                currentList.removeAt(currentList.lastIndex)
            }
            currentList.add(0, blocked)
            _blockedTrackers.value = currentList
            
            _totalBlockedCount.value += 1
            _savedBandwidthKb.value += Random.nextDouble(4.2, 12.8)
        }
    }

    fun toggleAdBlock() {
        _adBlockEnabled.value = !_adBlockEnabled.value
    }

    // Bookmark management
    fun toggleBookmarkCurrent() {
        val url = _currentUrl.value
        val title = _webTitle.value
        if (url.isBlank()) return
        viewModelScope.launch {
            if (repository.isBookmarked(url)) {
                repository.removeBookmarkByUrl(url)
                _isCurrentUrlBookmarked.value = false
            } else {
                repository.addBookmark(url, title)
                _isCurrentUrlBookmarked.value = true
            }
        }
    }

    private fun checkBookmarkState(url: String) {
        viewModelScope.launch {
            _isCurrentUrlBookmarked.value = repository.isBookmarked(url)
        }
    }

    fun removeBookmark(item: BookmarkItem) {
        viewModelScope.launch {
            repository.removeBookmark(item)
            if (item.url == _currentUrl.value) {
                _isCurrentUrlBookmarked.value = false
            }
        }
    }

    // VPN Actions
    fun toggleVpn() {
        viewModelScope.launch {
            VpnManager.toggleVpn()
        }
    }

    fun selectVpnServer(server: com.example.vpn.VpnServer) {
        VpnManager.selectServer(server)
    }

    // Offline Downloads Handler
    fun startFileDownload(url: String, contentDisposition: String?, mimeType: String?, contentLength: Long) {
        val context = getApplication<Application>().applicationContext
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType) ?: "downloaded_file"
        val downloadsDir = File(context.filesDir, "OfflineDownloads")
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }
        val file = File(downloadsDir, fileName)

        viewModelScope.launch(Dispatchers.IO) {
            val downloadId = repository.addDownload(
                url = url,
                title = fileName,
                filePath = file.absolutePath,
                mimeType = mimeType ?: "application/octet-stream",
                totalBytes = if (contentLength <= 0) 1024 * 1024 else contentLength,
                // Default fallback length
            )

            try {
                repository.updateDownloadProgress(downloadId, 0, 1) // Downloading

                val request = Request.Builder().url(url).build()
                val client = OkHttpClient.Builder().build()
                val response = client.newCall(request).execute()

                if (!response.isSuccessful) {
                    repository.updateDownloadProgress(downloadId, 0, 3) // Failed
                    return@launch
                }

                val body = response.body
                if (body == null) {
                    repository.updateDownloadProgress(downloadId, 0, 3)
                    return@launch
                }

                val inputStream = body.byteStream()
                val outputStream = FileOutputStream(file)
                val buffer = ByteArray(8192)
                var bytesRead: Int
                var totalRead = 0L
                val actualLength = if (contentLength <= 0) body.contentLength() else contentLength

                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    outputStream.write(buffer, 0, bytesRead)
                    totalRead += bytesRead
                    
                    // Update periodically
                    if (totalRead % (128 * 1024) == 0L || totalRead == actualLength) {
                        repository.updateDownloadProgress(downloadId, totalRead, 1)
                    }
                }

                outputStream.flush()
                outputStream.close()
                inputStream.close()

                repository.updateDownloadProgress(downloadId, totalRead, 2) // Completed
            } catch (e: Exception) {
                e.printStackTrace()
                repository.updateDownloadProgress(downloadId, 0, 3) // Failed
            }
        }
    }

    fun deleteDownload(item: DownloadItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(item.filePath)
            if (file.exists()) {
                file.delete()
            }
            repository.removeDownload(item)
        }
    }
}
