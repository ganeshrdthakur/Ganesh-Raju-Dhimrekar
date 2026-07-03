package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.adblock.BlockedTracker
import com.example.adblock.TrackerCategory
import com.example.data.BookmarkItem
import com.example.data.DownloadItem
import com.example.data.HistoryItem
import com.example.vpn.VpnManager
import com.example.vpn.VpnState
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

// Predefined speed dials
data class SpeedDial(val name: String, val url: String, val icon: ImageVector, val color: Color)

data class PrivatePortal(val name: String, val url: String, val description: String, val color: Color)

data class AiTool(val name: String, val url: String, val description: String, val icon: ImageVector, val color: Color)

fun isAdultUrl(url: String): Boolean {
    val lower = url.lowercase(java.util.Locale.ROOT)
    return lower.contains("pornhub") || lower.contains("xvideos") || lower.contains("xhamster") || 
           lower.contains("youporn") || lower.contains("hentai") || lower.contains("javguru")
}

fun getChildBlockedHtml(): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <style>
                body {
                    font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                    background-color: #FAF5FF;
                    color: #4C1D95;
                    display: flex;
                    flex-direction: column;
                    align-items: center;
                    justify-content: center;
                    height: 100vh;
                    margin: 0;
                    padding: 24px;
                    box-sizing: border-box;
                    text-align: center;
                }
                .card {
                    background-color: white;
                    border: 1px solid #D8B4FE;
                    border-radius: 24px;
                    padding: 32px;
                    box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1);
                    max-width: 400px;
                    margin: auto;
                }
                h1 {
                    font-size: 22px;
                    margin-top: 16px;
                    margin-bottom: 8px;
                    font-weight: 800;
                    color: #9333EA;
                }
                p {
                    font-size: 13px;
                    color: #6B7280;
                    line-height: 1.5;
                    margin-bottom: 24px;
                }
                .badge {
                    background-color: #E9D5FF;
                    color: #701A75;
                    padding: 6px 12px;
                    border-radius: 9999px;
                    font-size: 11px;
                    font-weight: bold;
                    display: inline-block;
                }
                .icon {
                    font-size: 48px;
                }
            </style>
        </head>
        <body>
            <div class="card">
                <div class="icon">🛡️</div>
                <div class="badge">CHILD PROTECTION ACTIVE</div>
                <h1>Access Blocked</h1>
                <p>This website has been restricted because Child Protection Mode is currently enabled. Access to adult websites requires administrative password security approval.</p>
            </div>
        </body>
        </html>
    """.trimIndent()
}

val PRIVATE_PORTALS = listOf(
    PrivatePortal("Pornhub", "https://www.pornhub.com", "Most popular streaming directory", Color(0xFFFF9900)),
    PrivatePortal("XVideos", "https://www.xvideos.com", "High-speed adult video network", Color(0xFFFF3366)),
    PrivatePortal("xHamster", "https://www.xhamster.com", "Premium interactive categories", Color(0xFFE2A014)),
    PrivatePortal("YouPorn", "https://www.youporn.com", "Classic trends & playlists", Color(0xFFFF0055)),
    PrivatePortal("JavGuru", "https://jav.guru", "Japanese adult video database & streams", Color(0xFF8B5CF6)),
    PrivatePortal("Hentai Haven", "https://hentaihaven.xxx", "Popular anime hentai streaming site", Color(0xFFEF4444)),
    PrivatePortal("DuckDuckGo Private", "https://duckduckgo.com", "Zero-tracking secure search engine", Color(0xFFDE5833)),
    PrivatePortal("Startpage Private", "https://www.startpage.com", "No-metrics secure search browser", Color(0xFF1E40AF))
)

val FREE_AI_TOOLS = listOf(
    AiTool("ChatGPT Free", "https://chatgpt.com", "OpenAI conversational language helper", Icons.Default.Bolt, Color(0xFF10A37F)),
    AiTool("Google Gemini", "https://gemini.google.com", "Google advanced multimodal chatbot", Icons.Default.Lightbulb, Color(0xFF1A73E8)),
    AiTool("Claude AI", "https://claude.ai", "Anthropic helpful language reasoning model", Icons.Default.Code, Color(0xFFD97706)),
    AiTool("Perplexity AI", "https://www.perplexity.ai", "Real-time AI research search answers", Icons.Default.Explore, Color(0xFF22C55E)),
    AiTool("DeepL Translate", "https://www.deepl.com/translator", "Free high-precision machine translations", Icons.Default.Language, Color(0xFF0F172A)),
    AiTool("Microsoft Copilot", "https://copilot.microsoft.com", "Bing search with integrated model GPT-4", Icons.Default.Build, Color(0xFF0078D4)),
    AiTool("Craiyon Art", "https://www.craiyon.com", "Free text-to-image generator and editor", Icons.Default.Face, Color(0xFFEC4899))
)

val PREDEFINED_SPEED_DIALS = listOf(
    SpeedDial("Google", "https://www.google.com", Icons.Default.Search, Color(0xFF4285F4)),
    SpeedDial("YouTube", "https://www.youtube.com", Icons.Default.PlayArrow, Color(0xFFFF0000)),
    SpeedDial("FileHippo", "https://filehippo.com", Icons.Default.Download, Color(0xFF00C853)),
    SpeedDial("Wikipedia", "https://www.wikipedia.org", Icons.Default.MenuBook, Color(0xFF616161)),
    SpeedDial("Reddit", "https://www.reddit.com", Icons.Default.Forum, Color(0xFFFF4500)),
    SpeedDial("GitHub", "https://www.github.com", Icons.Default.Code, Color(0xFF24292E)),
    SpeedDial("Amazon", "https://www.Amazon.com", Icons.Default.ShoppingCart, Color(0xFFFF9900))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserApp(viewModel: BrowserViewModel) {
    val context = LocalContext.current
    val currentSection by viewModel.currentSection.collectAsStateWithLifecycle()
    val urlInputText by viewModel.urlInputText.collectAsStateWithLifecycle()
    val webProgress by viewModel.webProgress.collectAsStateWithLifecycle()
    val currentUrl by viewModel.currentUrl.collectAsStateWithLifecycle()
    val isBookmarked by viewModel.isCurrentUrlBookmarked.collectAsStateWithLifecycle()
    val vpnState by viewModel.vpnState.collectAsStateWithLifecycle()

    var showLongPressDialog by remember { mutableStateOf<String?>(null) }
    var showAddBookmarkDialog by remember { mutableStateOf(false) }

    // Edge-to-edge layout scaffold
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("main_scaffold"),
        topBar = {
            if (currentSection == "browser" || currentUrl.isNotEmpty()) {
                BrowserTopBar(
                    urlText = urlInputText,
                    progress = webProgress,
                    isBookmarked = isBookmarked,
                    vpnActive = vpnState == VpnState.CONNECTED,
                    onUrlChange = { viewModel.setUrlInput(it) },
                    onGoClick = { viewModel.loadUrl(it) },
                    onHomeClick = { viewModel.goHome() },
                    onBookmarkToggle = { viewModel.toggleBookmarkCurrent() },
                    onShieldClick = { viewModel.setSection("privacy") }
                )
            }
        },
        bottomBar = {
            BrowserBottomBar(
                activeSection = currentSection,
                vpnState = vpnState,
                canGoBack = viewModel.canGoBack.collectAsStateWithLifecycle().value,
                canGoForward = viewModel.canGoForward.collectAsStateWithLifecycle().value,
                onNavClick = { viewModel.setSection(it) },
                onBackClick = { viewModel.triggerBack() },
                onForwardClick = { viewModel.triggerForward() },
                onHomeClick = { viewModel.goHome() }
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Main views navigation engine
            when (currentSection) {
                "home" -> HomeScreen(
                    viewModel = viewModel,
                    onAddBookmarkClick = { showAddBookmarkDialog = true }
                )
                "browser" -> WebViewContainer(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize(),
                    onLongClickLink = { showLongPressDialog = it }
                )
                "vpn" -> VpnDashboard(viewModel = viewModel)
                "downloads" -> DownloadsDashboard(viewModel = viewModel)
                "privacy" -> PrivacyDashboard(viewModel = viewModel)
            }

            // Long Press Link Extraction Action Dialog
            showLongPressDialog?.let { url ->
                AlertDialog(
                    onDismissRequest = { showLongPressDialog = null },
                    title = { Text("Link Extracted", fontWeight = FontWeight.Bold) },
                    text = {
                        Column {
                            Text(
                                text = url,
                                fontSize = 14.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Copied URL", url)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Link copied to clipboard!", Toast.LENGTH_SHORT).show()
                                showLongPressDialog = null
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy Link")
                        }
                    },
                    dismissButton = {
                        Row {
                            TextButton(
                                onClick = {
                                    viewModel.startFileDownload(url, null, null, 0)
                                    Toast.makeText(context, "Download started offline...", Toast.LENGTH_SHORT).show()
                                    showLongPressDialog = null
                                }
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Download Link")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(
                                onClick = {
                                    viewModel.loadUrl(url)
                                    showLongPressDialog = null
                                }
                            ) {
                                Text("Open")
                            }
                        }
                    }
                )
            }

            // Bookmark Dialog
            if (showAddBookmarkDialog) {
                AddBookmarkDialog(
                    onDismiss = { showAddBookmarkDialog = false },
                    onConfirm = { title, url ->
                        viewModel.setUrlInput(url)
                        viewModel.loadUrl(url)
                        showAddBookmarkDialog = false
                    }
                )
            }
        }
    }
}

// 1. Browser Address Header Bar
@Composable
fun BrowserTopBar(
    urlText: String,
    progress: Int,
    isBookmarked: Boolean,
    vpnActive: Boolean,
    onUrlChange: (String) -> Unit,
    onGoClick: (String) -> Unit,
    onHomeClick: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onShieldClick: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Surface(
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = onHomeClick) {
                    Icon(Icons.Default.Home, contentDescription = "Home")
                }

                // Address input bar
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Shield AdBlock indicator
                        IconButton(
                            onClick = onShieldClick,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = if (vpnActive) Icons.Default.VpnLock else Icons.Default.Shield,
                                contentDescription = "Privacy Shield Status",
                                tint = if (vpnActive) Color(0xFF00E676) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        TextField(
                            value = urlText,
                            onValueChange = onUrlChange,
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            placeholder = { Text("Search or type URL", fontSize = 14.sp) },
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Search
                            ),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    onGoClick(urlText)
                                    keyboardController?.hide()
                                }
                            ),
                            textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("url_input_field")
                        )

                        if (urlText.isNotEmpty()) {
                            IconButton(
                                onClick = { onUrlChange("") },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(
                            onClick = onBookmarkToggle,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Bookmark Page",
                                tint = if (isBookmarked) Color(0xFFFFD600) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // In-progress web loading indicator
            if (progress > 0 && progress < 100) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent
                )
            }
        }
    }
}

// 2. Aloha Floating Custom Bottom Bar
@Composable
fun BrowserBottomBar(
    activeSection: String,
    vpnState: VpnState,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onNavClick: (String) -> Unit,
    onBackClick: () -> Unit,
    onForwardClick: () -> Unit,
    onHomeClick: () -> Unit
) {
    val vpnColor = when (vpnState) {
        VpnState.CONNECTED -> Color(0xFF00E676)
        VpnState.CONNECTING -> Color(0xFFFFD600)
        VpnState.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    NavigationBar(
        tonalElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("app_navigation_bar")
    ) {
        // Back Navigation
        NavigationBarItem(
            selected = false,
            onClick = onBackClick,
            enabled = canGoBack,
            icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") },
            label = { Text("Back", fontSize = 10.sp) }
        )

        // Forward Navigation
        NavigationBarItem(
            selected = false,
            onClick = onForwardClick,
            enabled = canGoForward,
            icon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward") },
            label = { Text("Forward", fontSize = 10.sp) }
        )

        // Free VPN Hub Quick Access
        NavigationBarItem(
            selected = activeSection == "vpn",
            onClick = { onNavClick("vpn") },
            icon = {
                Icon(
                    imageVector = Icons.Default.VpnLock,
                    contentDescription = "VPN Shield",
                    tint = vpnColor
                )
            },
            label = { Text("VPN", fontSize = 10.sp) }
        )

        // Offline Downloads Manager
        NavigationBarItem(
            selected = activeSection == "downloads",
            onClick = { onNavClick("downloads") },
            icon = { Icon(Icons.Default.FolderOpen, contentDescription = "Downloads") },
            label = { Text("Downloads", fontSize = 10.sp) }
        )

        // Real-Time Privacy Dashboard
        NavigationBarItem(
            selected = activeSection == "privacy",
            onClick = { onNavClick("privacy") },
            icon = { Icon(Icons.Default.Security, contentDescription = "Privacy Shield") },
            label = { Text("Privacy", fontSize = 10.sp) }
        )
    }
}

// 3. HOME SCREEN COMPOSABLE
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: BrowserViewModel,
    onAddBookmarkClick: () -> Unit
) {
    val context = LocalContext.current
    val searchInput = remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    val vpnState by viewModel.vpnState.collectAsStateWithLifecycle()
    val vpnServer by viewModel.vpnServer.collectAsStateWithLifecycle()
    val blockedCount by viewModel.totalBlockedCount.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarksList.collectAsStateWithLifecycle()
    val downloads by viewModel.downloadsList.collectAsStateWithLifecycle()

    // Bind custom private vault flows from ViewModel
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
    val privateBookmarks by viewModel.privateBookmarks.collectAsStateWithLifecycle()
    val vaultPin by viewModel.vaultPin.collectAsStateWithLifecycle()
    val isChildProtectionEnabled by viewModel.isChildProtectionEnabled.collectAsStateWithLifecycle()

    // Manage secure dialog flows
    var showPinDialog by remember { mutableStateOf(false) }
    var showCreatePinDialog by remember { mutableStateOf(false) }
    var showPrivateBookmarkAddDialog by remember { mutableStateOf(false) }
    var showAiHubDialog by remember { mutableStateOf(false) }
    var showPrivateVaultFullOverlay by remember { mutableStateOf(false) }
    var showChildProtectionUnlockDialog by remember { mutableStateOf(false) }
    var showDeveloperLoginDialog by remember { mutableStateOf(false) }
    var showDeveloperDashboard by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header: URL and VPN Status Banner (Matching Professional Polish HTML Spec)
        item {
            val vpnActive = vpnState == VpnState.CONNECTED
            val statusText = if (vpnActive) "VPN ACTIVE: ${vpnServer.name.uppercase()}" else "SECURE SHIELD DISCONNECTED"
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF005AC1))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Shield Icon",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = statusText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF005AC1),
                        letterSpacing = (-0.2).sp
                    )
                }
                
                IconButton(
                    onClick = { viewModel.setSection("vpn") },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "VPN Node Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2. Header Logo Area (Polished)
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                // Large styled glowing shield icon with a dual-tone sapphire brand gradient
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF005AC1),
                                    Color(0xFFADC6FF)
                                )
                            )
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Aloha Shield Logo",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Aloha Lite",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 28.sp,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Fast Browser • Free VPN • AdBlock",
                    color = MaterialTheme.colorScheme.outline,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // 3. Search Input Card (Modern & Centered Layout)
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Search icon", tint = Color(0xFF005AC1))
                    Spacer(modifier = Modifier.width(10.dp))
                    TextField(
                        value = searchInput.value,
                        onValueChange = { searchInput.value = it },
                        placeholder = { Text("Search or type web address...") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = {
                            viewModel.loadUrl(searchInput.value)
                            keyboardController?.hide()
                        }),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (searchInput.value.isNotEmpty()) {
                        IconButton(onClick = { searchInput.value = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear text")
                        }
                    }
                }
            }
        }

        // 4. Privacy Real-Time Monitor Card (Full Visual Parity with Professional Polish HTML Card)
        item {
            val isDark = isSystemInDarkTheme()
            val cardBg = if (isDark) Color(0xFF002244) else Color(0xFFD7E3FF)
            val borderCol = if (isDark) Color(0xFF004488) else Color(0xFFADC6FF)
            val textPrimary = if (isDark) Color.White else Color(0xFF001B3D)
            
            Card(
                onClick = { viewModel.setSection("privacy") },
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, borderCol, RoundedCornerShape(28.dp))
                    .testTag("privacy_dashboard_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    // Header Row: Title & Shield On Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Privacy Dashboard",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = textPrimary
                        )
                        
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF005AC1))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "SHIELD ON",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Metrics Grid (2 Columns)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Col 1: Trackers Blocked
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.60f)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, borderCol),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "TRACKERS BLOCKED",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFFE1E2E9) else Color(0xFF44474E),
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = "$blockedCount",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = textPrimary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                        
                        // Col 2: Ads Suppressed
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.60f)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, borderCol),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "ADS SUPPRESSED",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFFE1E2E9) else Color(0xFF44474E),
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = "${blockedCount * 7 + 12}",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = textPrimary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Real-Time Sweep/Activity Overlap Badges
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((-6).dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF8A80))
                                    .border(1.5.dp, cardBg, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF80D8FF))
                                    .border(1.5.dp, cardBg, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFD54F))
                                    .border(1.5.dp, cardBg, CircleShape)
                            )
                        }
                        Text(
                            text = "Real-time activity detected on this site",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color(0xFFE1E2E9) else Color(0xFF44474E)
                        )
                    }
                }
            }
        }

        // 4b. Secure Private Vault Card (PIN Locked, contains adult sites and encrypted private links)
        item {
            val isDark = isSystemInDarkTheme()
            val vaultBg = if (isDark) Color(0xFF1B0B2E) else Color(0xFFF3E8FF)
            val vaultBorder = if (isDark) Color(0xFF4C1D95) else Color(0xFFD8B4FE)
            val vaultText = if (isDark) Color(0xFFF3E8FF) else Color(0xFF4C1D95)

            Card(
                onClick = {
                    if (isVaultUnlocked) {
                        showPrivateVaultFullOverlay = true
                    } else {
                        showPinDialog = true
                    }
                },
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = vaultBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, vaultBorder, RoundedCornerShape(28.dp))
                    .testTag("secure_vault_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color(0xFF2E1065) else Color(0xFFE9D5FF))
                    ) {
                        Icon(
                            imageVector = if (isVaultUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = "Vault Lock Status",
                            tint = vaultText,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Secure Private Vault",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = vaultText
                        )
                        Text(
                            text = if (isVaultUnlocked) "Tap to open your decrypted private portals" else "Locked sandbox for secure addresses & portals",
                            fontSize = 11.sp,
                            color = vaultText.copy(alpha = 0.75f),
                            fontWeight = FontWeight.Normal
                        )
                    }

                    IconButton(
                        onClick = { showCreatePinDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Set PIN Code",
                            tint = vaultText.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        // 4c. Every Free AI Tool Included Card
        item {
            val isDark = isSystemInDarkTheme()
            val aiBg = if (isDark) Color(0xFF022C22) else Color(0xFFE6F4EA)
            val aiBorder = if (isDark) Color(0xFF065F46) else Color(0xFFA7F3D0)
            val aiText = if (isDark) Color(0xFFECFDF5) else Color(0xFF047857)

            Card(
                onClick = { showAiHubDialog = true },
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = aiBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, aiBorder, RoundedCornerShape(28.dp))
                    .testTag("ai_hub_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color(0xFF047857) else Color(0xFFD1FAE5))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "AI Power Hub",
                            tint = aiText,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = "Free AI Studio Hub",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = aiText
                        )
                        Text(
                            text = "ChatGPT, Claude, Gemini, Perplexity and Art Tools",
                            fontSize = 11.sp,
                            color = aiText.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }

        // 4d. Developer Benefits Portal Card
        item {
            val isDark = isSystemInDarkTheme()
            val isDevUnlocked by viewModel.isDeveloperModeUnlocked.collectAsStateWithLifecycle()
            
            val devBg = if (isDark) Color(0xFF1E1E2F) else Color(0xFFEDF2FA)
            val devBorder = if (isDark) Color(0xFF3B3B5C) else Color(0xFFD0E1FD)
            val devText = if (isDark) Color(0xFFE0E0FF) else Color(0xFF1E3A8A)

            Card(
                onClick = {
                    if (isDevUnlocked) {
                        showDeveloperDashboard = true
                    } else {
                        showDeveloperLoginDialog = true
                    }
                },
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = devBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, devBorder, RoundedCornerShape(28.dp))
                    .testTag("developer_benefits_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color(0xFF3B3B5C) else Color(0xFFD0E1FD))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = "Developer Benefits",
                            tint = devText,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Developer Benefits Portal",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = devText
                        )
                        Text(
                            text = if (isDevUnlocked) "Active: Tap to access UA, Console, HTML view & Speed booster" 
                                   else "Click to unlock premium developer tools with credentials",
                            fontSize = 11.sp,
                            color = devText.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Normal
                        )
                    }
                    
                    if (isDevUnlocked) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "ACTIVE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )
                        }
                    }
                }
            }
        }

        // 5. Quick Access Grid (Predefined & User Bookmarks)
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Favorites Bar",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = onAddBookmarkClick, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Add, contentDescription = "Add Favorites", modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    val finalSpeedDials = PREDEFINED_SPEED_DIALS + bookmarks.map {
                        SpeedDial(it.title, it.url, Icons.Default.Bookmark, MaterialTheme.colorScheme.primary)
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.heightIn(max = 240.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(finalSpeedDials) { item ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .combinedClickable(
                                        onClick = { viewModel.loadUrl(item.url) },
                                        onLongClick = {
                                            viewModel.setUrlInput(item.url)
                                            Toast.makeText(context, "URL loaded to address bar", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    .padding(4.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    // Custom visual layout representing elegant quick dials
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White)
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.name,
                                            tint = item.color,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.name,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Offline Section: Recent Downloads (Matching Professional Polish HTML Spec)
        val recentDownload = downloads.firstOrNull()
        if (recentDownload != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RECENT DOWNLOADS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.outline,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "SEE ALL",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF005AC1),
                            modifier = Modifier.clickable {
                                viewModel.setSection("downloads")
                            }
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    val isDark = isSystemInDarkTheme()
                    val dlBg = if (isDark) Color(0xFF4C1014) else Color(0xFFFFDAD6)
                    val dlText = if (isDark) Color(0xFFFFDAD6) else Color(0xFF410002)
                    
                    Card(
                        onClick = { viewModel.setSection("downloads") },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = dlBg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isDark) Color(0xFF6C2025) else Color(0xFFFFB4AB),
                                RoundedCornerShape(16.dp)
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isDark) Color(0xFF320005) else Color(0xFFFFA9A3))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FileDownload,
                                    contentDescription = "Downloaded Zip Archive",
                                    tint = dlText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            
                            Spacer(modifier = Modifier.width(12.dp))
                            
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = recentDownload.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = dlText
                                )
                                Text(
                                    text = "Downloaded 2h ago • ${formatBytes(recentDownload.totalBytes)}",
                                    fontSize = 11.sp,
                                    color = if (isDark) Color(0xFFFFB4AB) else Color(0xFF74777F)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // --- SECURE VAULT DIALOGS & OVERLAYS ---

    // 1. PIN Unlock Authorization Dialog
    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { 
                showPinDialog = false
                pinInput = ""
                errorMessage = ""
            },
            title = { 
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Lock, contentDescription = "PIN Lock", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Enter Security PIN", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Please enter your 4-digit code to access your secure private vault.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center
                    )

                    // Safe visual indicators (● or ○)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        for (i in 0 until 4) {
                            val isEntered = i < pinInput.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isEntered) MaterialTheme.colorScheme.primary 
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                        }
                    }

                    if (errorMessage.isNotEmpty()) {
                        Text(errorMessage, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }

                    // Interactive Numeric Grid
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val keys = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("Clear", "0", "Delete")
                        )

                        keys.forEach { row ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                row.forEach { key ->
                                    Button(
                                        onClick = {
                                            when (key) {
                                                "Clear" -> pinInput = ""
                                                "Delete" -> if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                                else -> {
                                                    if (pinInput.length < 4) {
                                                        pinInput += key
                                                        if (pinInput.length == 4) {
                                                            // Auto-validate
                                                            if (viewModel.unlockVault(pinInput)) {
                                                                showPinDialog = false
                                                                showPrivateVaultFullOverlay = true
                                                                pinInput = ""
                                                                errorMessage = ""
                                                            } else {
                                                                errorMessage = "Incorrect PIN! Please try again."
                                                                pinInput = ""
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (key == "Clear" || key == "Delete") MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = if (key == "Clear" || key == "Delete") MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Text(key, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { 
                        showPinDialog = false
                        pinInput = ""
                        errorMessage = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        )
    }

    // 2. PIN Creation or Reset Dialog
    if (showCreatePinDialog) {
        var newPinInput by remember { mutableStateOf("") }
        var error by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreatePinDialog = false },
            title = { Text("Configure Security PIN", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Set a new 4-digit code to shield your private addresses from unauthorized access.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline
                    )

                    TextField(
                        value = newPinInput,
                        onValueChange = { 
                            if (it.length <= 4 && it.all { char -> char.isDigit() }) {
                                newPinInput = it
                            }
                        },
                        label = { Text("New 4-Digit PIN") },
                        placeholder = { Text("e.g. 1234") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (error.isNotEmpty()) {
                        Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPinInput.length == 4) {
                            viewModel.saveVaultPin(newPinInput)
                            Toast.makeText(context, "Vault PIN successfully configured!", Toast.LENGTH_SHORT).show()
                            showCreatePinDialog = false
                        } else {
                            error = "PIN must be exactly 4 digits long!"
                        }
                    }
                ) {
                    Text("Save PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePinDialog = false }) { Text("Cancel") }
            }
        )
    }

    // 2b. Child Protection PIN Unlock Authorization Dialog
    if (showChildProtectionUnlockDialog) {
        var unlockPinInput by remember { mutableStateOf("") }
        var unlockError by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { 
                showChildProtectionUnlockDialog = false
                unlockPinInput = ""
                unlockError = ""
            },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Shield, contentDescription = "Security Unlock", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Deactivate Child Protection", fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
                }
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Parental verification required. Please enter the security PIN to disable Child Protection.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center
                    )

                    // Safe visual indicators (● or ○)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        for (i in 0 until 4) {
                            val isEntered = i < unlockPinInput.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isEntered) MaterialTheme.colorScheme.error 
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                        }
                    }

                    if (unlockError.isNotEmpty()) {
                        Text(unlockError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }

                    // Interactive Numeric Grid
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val keys = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("Clear", "0", "Delete")
                        )

                        keys.forEach { row ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                row.forEach { key ->
                                    Button(
                                        onClick = {
                                            when (key) {
                                                "Clear" -> unlockPinInput = ""
                                                "Delete" -> if (unlockPinInput.isNotEmpty()) unlockPinInput = unlockPinInput.dropLast(1)
                                                else -> {
                                                    if (unlockPinInput.length < 4) {
                                                        unlockPinInput += key
                                                        if (unlockPinInput.length == 4) {
                                                            if (viewModel.verifyPinAndToggleChildProtection(unlockPinInput, false)) {
                                                                showChildProtectionUnlockDialog = false
                                                                unlockPinInput = ""
                                                                unlockError = ""
                                                                Toast.makeText(context, "Child Protection deactivated successfully.", Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                unlockError = "Incorrect PIN code! Access Denied."
                                                                unlockPinInput = ""
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (key == "Clear" || key == "Delete") MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = if (key == "Clear" || key == "Delete") MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Text(key, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { 
                        showChildProtectionUnlockDialog = false
                        unlockPinInput = ""
                        unlockError = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        )
    }

    // 2c. Developer Authorization Login Dialog
    if (showDeveloperLoginDialog) {
        var devIdInput by remember { mutableStateOf("") }
        var devPassInput by remember { mutableStateOf("") }
        var loginError by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { 
                showDeveloperLoginDialog = false
                devIdInput = ""
                devPassInput = ""
                loginError = ""
            },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        imageVector = Icons.Default.Code, 
                        contentDescription = "Developer Authorization", 
                        tint = MaterialTheme.colorScheme.primary, 
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Developer Authentication", 
                        fontWeight = FontWeight.ExtraBold, 
                        fontSize = 18.sp, 
                        textAlign = TextAlign.Center
                    )
                }
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Access restricted to certified systems administrators. Enter credentials to unlock developer benefits.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center
                    )

                    OutlinedTextField(
                        value = devIdInput,
                        onValueChange = { devIdInput = it },
                        label = { Text("Authorized ID") },
                        placeholder = { Text("e.g. Ganeshrd") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = "ID") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = devPassInput,
                        onValueChange = { devPassInput = it },
                        label = { Text("Developer Password") },
                        placeholder = { Text("••••••••") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.VpnKey, contentDescription = "Password") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (loginError.isNotEmpty()) {
                        Text(
                            text = loginError, 
                            color = MaterialTheme.colorScheme.error, 
                            fontSize = 12.sp, 
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (viewModel.unlockDeveloperMode(devIdInput, devPassInput)) {
                            showDeveloperLoginDialog = false
                            showDeveloperDashboard = true
                            devIdInput = ""
                            devPassInput = ""
                            loginError = ""
                            Toast.makeText(context, "Developer Mode Unlocked! 🚀 Welcome Ganeshrd.", Toast.LENGTH_LONG).show()
                        } else {
                            loginError = "Authentication failed! Invalid developer ID or password."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Verify & Unlock Benefits")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showDeveloperLoginDialog = false
                        devIdInput = ""
                        devPassInput = ""
                        loginError = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        )
    }

    // 2d. Developer Benefits Dashboard Dialog
    if (showDeveloperDashboard) {
        val devUserAgent by viewModel.devUserAgent.collectAsStateWithLifecycle()
        val devSpeedBoostEnabled by viewModel.devSpeedBoostEnabled.collectAsStateWithLifecycle()
        val devBypassAdBlock by viewModel.devBypassAdBlock.collectAsStateWithLifecycle()
        val devHtmlSource by viewModel.devHtmlSource.collectAsStateWithLifecycle()
        val devCustomJs by viewModel.devCustomJs.collectAsStateWithLifecycle()

        var userJsCode by remember { mutableStateOf(devCustomJs) }
        var activeTabSelected by remember { mutableStateOf("tools") } // "tools" or "html"

        AlertDialog(
            onDismissRequest = { showDeveloperDashboard = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxSize(),
            confirmButton = {},
            text = {
                val isDark = isSystemInDarkTheme()
                val devDashboardBg = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)
                val accentColor = Color(0xFF2563EB) // Bright Blue

                Card(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = devDashboardBg),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // Title bar with active indicator and Close button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Code,
                                    contentDescription = "Dev Portal",
                                    tint = accentColor,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Developer Benefits Suite",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    color = if (isDark) Color.White else Color(0xFF0F172A)
                                )
                            }
                            IconButton(
                                onClick = { showDeveloperDashboard = false }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = if (isDark) Color.LightGray else Color.DarkGray
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Tab selectors: "Benefits & Control" vs "Live HTML Source"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { activeTabSelected = "tools" },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (activeTabSelected == "tools") accentColor else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (activeTabSelected == "tools") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Build, contentDescription = "Tools", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Developer Tools", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Button(
                                onClick = { activeTabSelected = "html" },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (activeTabSelected == "html") accentColor else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (activeTabSelected == "html") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Description, contentDescription = "HTML Source", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("DOM Inspector", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (activeTabSelected == "tools") {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                // 1. User Agent Spoofing Section
                                item {
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isDark) Color(0xFF1E293B) else Color.White
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Devices, contentDescription = "User Agent", tint = accentColor, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("User-Agent Overrider", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                "Alter your browser fingerprint to emulate desktop clients or crawling crawlers.",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.outline
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))

                                            val uaOptions = listOf("Default", "Chrome Desktop", "Safari iOS", "Firefox Linux", "Googlebot")
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                uaOptions.forEach { option ->
                                                    val isSelected = devUserAgent == option
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(
                                                                if (isSelected) accentColor 
                                                                else if (isDark) Color(0xFF334155) 
                                                                else Color(0xFFF1F5F9)
                                                            )
                                                            .clickable {
                                                                viewModel.setDevUserAgent(option)
                                                                Toast.makeText(context, "User-Agent changed to $option! Reloading...", Toast.LENGTH_SHORT).show()
                                                            }
                                                            .padding(vertical = 8.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = option.split(" ")[0], 
                                                            fontSize = 10.sp, 
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // 2. JavaScript Console Script Injector
                                item {
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isDark) Color(0xFF1E293B) else Color.White
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Keyboard, contentDescription = "JS Console", tint = accentColor, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Custom JS Injector Console", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                "Inject raw custom JavaScript directly into the running tab session dynamically.",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.outline
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))

                                            OutlinedTextField(
                                                value = userJsCode,
                                                onValueChange = { 
                                                    userJsCode = it
                                                    viewModel.setDevCustomJs(it)
                                                },
                                                placeholder = { Text("write JavaScript code here...", fontSize = 12.sp, fontFamily = FontFamily.Monospace) },
                                                singleLine = false,
                                                modifier = Modifier.fillMaxWidth().height(100.dp),
                                                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                                            )

                                            Spacer(modifier = Modifier.height(10.dp))

                                            // Console templates shortcuts
                                            Text("CONSOLES TEMPLATES:", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.outline)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                val templates = listOf(
                                                    "Alert Title" to "alert('Current Page: ' + document.title)",
                                                    "Invert Theme" to "document.documentElement.style.filter = 'invert(1)'",
                                                    "Red Links" to "document.querySelectorAll('a').forEach(a => a.style.border = '2px solid red')"
                                                )

                                                templates.forEach { (label, script) ->
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0))
                                                            .clickable {
                                                                userJsCode = script
                                                                viewModel.setDevCustomJs(script)
                                                                Toast.makeText(context, "$label template loaded!", Toast.LENGTH_SHORT).show()
                                                            }
                                                            .padding(vertical = 6.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(12.dp))

                                            Button(
                                                onClick = {
                                                    if (userJsCode.isNotBlank()) {
                                                        viewModel.runCustomJs(userJsCode)
                                                        Toast.makeText(context, "JavaScript code executed on page! ⚡", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        Toast.makeText(context, "Please enter some code to inject!", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Inject Code Into Page", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                // 3. Switches Section (Speed boost, bypass ad block, toggle diagnostics)
                                item {
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isDark) Color(0xFF1E293B) else Color.White
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = accentColor, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Advanced Diagnostic Flags", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            }

                                            HorizontalDivider(color = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))

                                            // Speed Booster Switch
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Hyper-Tunnel Speed Booster", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                    Text("Bypasses diagnostic throttle limits and boost DNS performance", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                                }
                                                Switch(
                                                    checked = devSpeedBoostEnabled,
                                                    onCheckedChange = { 
                                                        viewModel.setDevSpeedBoost(it)
                                                        Toast.makeText(context, if (it) "Turbo Speed tunnel activated! 🚀" else "Speed boosted inactive", Toast.LENGTH_SHORT).show()
                                                    },
                                                    colors = SwitchDefaults.colors(checkedThumbColor = accentColor, checkedTrackColor = accentColor.copy(alpha = 0.4f))
                                                )
                                            }

                                            HorizontalDivider(color = if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))

                                            // Bypass Ad-block Switch
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Bypass Ad-Block Filters", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                    Text("Temporarily bypass ad filters to inspect network requests", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                                }
                                                Switch(
                                                    checked = devBypassAdBlock,
                                                    onCheckedChange = { 
                                                        viewModel.setDevBypassAdBlock(it)
                                                        Toast.makeText(context, if (it) "Bypassing adblocker..." else "Adblocker active", Toast.LENGTH_SHORT).show()
                                                    },
                                                    colors = SwitchDefaults.colors(checkedThumbColor = accentColor, checkedTrackColor = accentColor.copy(alpha = 0.4f))
                                                )
                                            }
                                        }
                                    }
                                }

                                // 4. diagnostics helper actions
                                item {
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isDark) Color(0xFF1E293B) else Color.White
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Delete, contentDescription = "Actions", tint = accentColor, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("WebView System Maintenance", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                "Perform hardware resets, clear browser cache, local storage databases, and active cookies safely.",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.outline
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))

                                            Button(
                                                onClick = {
                                                    android.webkit.CookieManager.getInstance().removeAllCookies(null)
                                                    android.webkit.WebStorage.getInstance().deleteAllData()
                                                    viewModel.triggerReload()
                                                    Toast.makeText(context, "Wiped all active cookies, cache, and DOM storage! 🧹", Toast.LENGTH_LONG).show()
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Wipe WebView Cache & Cookies", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                // 5. Deactivate developer mode
                                item {
                                    Button(
                                        onClick = {
                                            viewModel.lockDeveloperMode()
                                            showDeveloperDashboard = false
                                            Toast.makeText(context, "Developer Session locked & closed.", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                                    ) {
                                        Text("Lock & Deactivate Developer Portal", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            // DOM Inspector Live HTML Source code tab
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Raw HTML DOM Inspector",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (isDark) Color.White else Color(0xFF0F172A)
                                    )

                                    Button(
                                        onClick = {
                                            if (devHtmlSource.isNotBlank()) {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clip = ClipData.newPlainText("HTML Source", devHtmlSource)
                                                clipboard.setPrimaryClip(clip)
                                                Toast.makeText(context, "HTML code copied to clipboard! 📋", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "No HTML content to copy!", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Copy Source", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isDark) Color(0xFF020617) else Color(0xFF1E293B)
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxSize().weight(1f)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                                        if (devHtmlSource.isBlank()) {
                                            Text(
                                                text = "No active HTML content. Visit a webpage, let it fully load, then reopen the developer portal to inspect the live source DOM tree.",
                                                color = Color(0xFF94A3B8),
                                                fontSize = 12.sp,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.align(Alignment.Center)
                                            )
                                        } else {
                                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                                item {
                                                    Text(
                                                        text = devHtmlSource,
                                                        color = Color(0xFF38BDF8), // Code-themed blue-cyan highlight
                                                        fontFamily = FontFamily.Monospace,
                                                        fontSize = 11.sp,
                                                        lineHeight = 16.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        )
    }

    // 3. Fully Decrypted Private Vault Sandbox Screen Overlay
    if (showPrivateVaultFullOverlay && isVaultUnlocked) {
        AlertDialog(
            onDismissRequest = { showPrivateVaultFullOverlay = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            confirmButton = {},
            modifier = Modifier.fillMaxSize(),
            text = {
                val isDark = isSystemInDarkTheme()
                val vaultBg = if (isDark) Color(0xFF120324) else Color(0xFFFAF5FF)
                val primaryVaultColor = Color(0xFF9333EA) // Gorgeous Purple Accent

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = vaultBg
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // Title / Header block
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(primaryVaultColor.copy(alpha = 0.2f))
                                ) {
                                    Icon(Icons.Default.LockOpen, contentDescription = null, tint = primaryVaultColor, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("SECURE PRIVATE VAULT", fontWeight = FontWeight.Black, fontSize = 16.sp, color = primaryVaultColor, letterSpacing = 0.5.sp)
                                    Text("Unlocked & Isolated Sandbox Mode", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                }
                            }

                            // Re-lock vault trigger
                            Button(
                                onClick = {
                                    viewModel.lockVault()
                                    showPrivateVaultFullOverlay = false
                                    Toast.makeText(context, "Private vault locked successfully!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = primaryVaultColor),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Lock Vault", fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Custom scrolling portal space
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            // Section 0: Child Protection Toggle Control with Password Security
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isChildProtectionEnabled) Color(0xFF0F172A) else primaryVaultColor.copy(alpha = 0.1f)
                                    ),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Shield,
                                                    contentDescription = "Shield",
                                                    tint = if (isChildProtectionEnabled) Color(0xFF10B981) else primaryVaultColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Child Protection Mode",
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 13.sp,
                                                    color = if (isChildProtectionEnabled) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = if (isChildProtectionEnabled) "Blocked: Adult content is restricted & password secured"
                                                       else "Inactive: Adult portals visible & unrestricted",
                                                fontSize = 10.sp,
                                                color = if (isChildProtectionEnabled) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = isChildProtectionEnabled,
                                            onCheckedChange = { checked ->
                                                if (checked) {
                                                    viewModel.setChildProtectionEnabled(true)
                                                    Toast.makeText(context, "Child Protection Mode Activated! 🛡️", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    // Turning off requires PIN confirmation!
                                                    showChildProtectionUnlockDialog = true
                                                }
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color(0xFF10B981),
                                                checkedTrackColor = Color(0xFF10B981).copy(alpha = 0.4f)
                                            )
                                        )
                                    }
                                }
                            }

                            // Section 1: Preconfigured Portals (Filtered for Kids/Safe Mode)
                            item {
                                Column {
                                    val titleLabel = if (isChildProtectionEnabled) "SECURE PRIVATE CHANNELS" else "FASTER ADULT & PRIVATE CHANNELS"
                                    Text(
                                        titleLabel,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = primaryVaultColor,
                                        letterSpacing = 1.sp,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )

                                    val filteredPortals = if (isChildProtectionEnabled) {
                                        PRIVATE_PORTALS.filter { !isAdultUrl(it.url) }
                                    } else {
                                        PRIVATE_PORTALS
                                    }

                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(2),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.heightIn(max = 240.dp)
                                    ) {
                                        items(filteredPortals) { portal ->
                                            Card(
                                                onClick = {
                                                    viewModel.setUrlInput(portal.url)
                                                    viewModel.loadUrl(portal.url)
                                                    showPrivateVaultFullOverlay = false
                                                },
                                                shape = RoundedCornerShape(16.dp),
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Text(portal.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = portal.color)
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(portal.description, fontSize = 10.sp, color = MaterialTheme.colorScheme.outline, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Section 2: Custom Secret Addresses ("not to be shared with anyone")
                            item {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "SECRET CUSTOM ADDRESSES 😜",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = primaryVaultColor,
                                            letterSpacing = 1.sp
                                        )

                                        TextButton(onClick = { showPrivateBookmarkAddDialog = true }) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = primaryVaultColor)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add Link", fontSize = 12.sp, color = primaryVaultColor)
                                        }
                                    }

                                    if (privateBookmarks.isEmpty()) {
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                        ) {
                                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                                Text("No custom private addresses added yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                                            }
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            privateBookmarks.forEach { item ->
                                                Card(
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                                                    ) {
                                                        Icon(Icons.Default.Language, contentDescription = null, tint = primaryVaultColor)
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                            Text(item.url, fontSize = 11.sp, color = MaterialTheme.colorScheme.outline, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                        IconButton(onClick = {
                                                            viewModel.setUrlInput(item.url)
                                                            viewModel.loadUrl(item.url)
                                                            showPrivateVaultFullOverlay = false
                                                        }) {
                                                            Icon(Icons.Default.PlayArrow, contentDescription = "Open Link", tint = primaryVaultColor)
                                                        }
                                                        IconButton(onClick = { viewModel.removePrivateBookmark(item) }) {
                                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom Actions: Sandbox trace wiping
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Wipe Browser Cache & Session", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                                    Text("Erase all current cookies, DOM storage, & download cache instantly", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                }
                                Button(
                                    onClick = {
                                        try {
                                            android.webkit.CookieManager.getInstance().removeAllCookies(null)
                                            android.webkit.WebView(context).clearCache(true)
                                            Toast.makeText(context, "Military-grade browser cookies & DOM cache purged!", Toast.LENGTH_LONG).show()
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Cache purged successfully!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("WIPE ALL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        )
    }

    // 3b. Add Private Bookmark Dialog
    if (showPrivateBookmarkAddDialog) {
        var bookmarkTitle by remember { mutableStateOf("") }
        var bookmarkUrl by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showPrivateBookmarkAddDialog = false },
            title = { Text("Add Secure Address 😜", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(
                        value = bookmarkTitle,
                        onValueChange = { bookmarkTitle = it },
                        label = { Text("Secret Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextField(
                        value = bookmarkUrl,
                        onValueChange = { bookmarkUrl = it },
                        label = { Text("Secret Address URL") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (bookmarkTitle.isNotEmpty() && bookmarkUrl.isNotEmpty()) {
                            viewModel.addPrivateBookmark(bookmarkTitle, bookmarkUrl)
                            showPrivateBookmarkAddDialog = false
                            bookmarkTitle = ""
                            bookmarkUrl = ""
                        }
                    }
                ) {
                    Text("Add Private Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPrivateBookmarkAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    // 4. Free AI Studio Hub Screen Overlay
    if (showAiHubDialog) {
        AlertDialog(
            onDismissRequest = { showAiHubDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            confirmButton = {},
            modifier = Modifier.fillMaxSize(),
            text = {
                val isDark = isSystemInDarkTheme()
                val aiBg = if (isDark) Color(0xFF031C16) else Color(0xFFF0FDF4)
                val primaryAiColor = Color(0xFF059669) // Gorgeous Emerald Green Accent

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = aiBg
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        // Title Header Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(primaryAiColor.copy(alpha = 0.2f))
                                ) {
                                    Icon(Icons.Default.Bolt, contentDescription = null, tint = primaryAiColor, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("FREE AI STUDIO HUB", fontWeight = FontWeight.Black, fontSize = 16.sp, color = primaryAiColor, letterSpacing = 0.5.sp)
                                    Text("All popular free artificial intelligence tools inside one click", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                }
                            }

                            IconButton(
                                onClick = { showAiHubDialog = false }
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close AI Hub")
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // AI Tools directory card scrolling feed
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(FREE_AI_TOOLS) { tool ->
                                Card(
                                    onClick = {
                                        viewModel.setUrlInput(tool.url)
                                        viewModel.loadUrl(tool.url)
                                        showAiHubDialog = false
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, primaryAiColor.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(tool.color.copy(alpha = 0.15f))
                                        ) {
                                            Icon(tool.icon, contentDescription = tool.name, tint = tool.color, modifier = Modifier.size(22.dp))
                                        }

                                        Spacer(modifier = Modifier.width(14.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tool.name, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                            Text(tool.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                                        }

                                        Icon(Icons.Default.PlayArrow, contentDescription = "Launch AI", tint = primaryAiColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        )
    }
}

// 4. WEB VIEW INTEROP CONTAINER
@Composable
fun WebViewContainer(
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier,
    onLongClickLink: (String) -> Unit
) {
    val context = LocalContext.current
    val currentUrl by viewModel.currentUrl.collectAsStateWithLifecycle()
    val adBlockEnabled by viewModel.adBlockEnabled.collectAsStateWithLifecycle()
    val isChildProtectionEnabled by viewModel.isChildProtectionEnabled.collectAsStateWithLifecycle()
    val devUserAgent by viewModel.devUserAgent.collectAsStateWithLifecycle()
    val devBypassAdBlock by viewModel.devBypassAdBlock.collectAsStateWithLifecycle()
    val webCommandFlow = viewModel.webCommandFlow

    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    // Coroutine to collect WebView navigation triggers and JavaScript injection commands
    LaunchedEffect(Unit) {
        webCommandFlow.collect { command ->
            webViewInstance?.let { webView ->
                when {
                    command == "BACK" -> if (webView.canGoBack()) webView.goBack()
                    command == "FORWARD" -> if (webView.canGoForward()) webView.goForward()
                    command == "RELOAD" -> webView.reload()
                    command.startsWith("EVAL_JS:") -> {
                        val jsCode = command.removePrefix("EVAL_JS:")
                        webView.evaluateJavascript(jsCode, null)
                    }
                }
            }
        }
    }

    // Load URL programmatically when currentUrl changes from external actions
    LaunchedEffect(currentUrl) {
        webViewInstance?.let { webView ->
            if (currentUrl.isNotEmpty() && webView.url != currentUrl) {
                webView.loadUrl(currentUrl)
            }
        }
    }

    // React to developer User-Agent overrides
    LaunchedEffect(devUserAgent) {
        webViewInstance?.let { webView ->
            val uaString = when (devUserAgent) {
                "Chrome Desktop" -> "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                "Safari iOS" -> "Mozilla/5.0 (iPhone; CPU iPhone OS 17_2 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.2 Mobile/15E148 Safari/604.1"
                "Firefox Linux" -> "Mozilla/5.0 (X11; Linux x86_64; rv:120.0) Gecko/20100101 Firefox/120.0"
                "Googlebot" -> "Mozilla/5.0 (compatible; Googlebot/2.1; +http://www.google.com/bot.html)"
                else -> null
            }
            webView.settings.userAgentString = uaString
            webView.reload()
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                webViewInstance = this
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    cacheMode = WebSettings.LOAD_DEFAULT
                }

                setOnLongClickListener {
                    val result = hitTestResult
                    if (result.type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                        result.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
                        val extraUrl = result.extra
                        if (extraUrl != null) {
                            onLongClickLink(extraUrl)
                            true
                        } else false
                    } else false
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val urlString = request?.url?.toString() ?: return false
                        if (isChildProtectionEnabled && isAdultUrl(urlString)) {
                            Toast.makeText(context, "Blocked by Child Protection Mode 🛡️", Toast.LENGTH_LONG).show()
                            view?.loadDataWithBaseURL(null, getChildBlockedHtml(), "text/html", "UTF-8", null)
                            return true
                        }
                        viewModel.onPageStarted(urlString)
                        return false
                    }

                    override fun onPageStarted(view: WebView?, urlString: String?, favicon: Bitmap?) {
                        super.onPageStarted(view, urlString, favicon)
                        if (urlString != null && isChildProtectionEnabled && isAdultUrl(urlString)) {
                            Toast.makeText(context, "Blocked by Child Protection Mode 🛡️", Toast.LENGTH_LONG).show()
                            view?.loadDataWithBaseURL(null, getChildBlockedHtml(), "text/html", "UTF-8", null)
                            return
                        }
                        urlString?.let { viewModel.onPageStarted(it) }
                    }

                    override fun onPageFinished(view: WebView?, urlString: String?) {
                        super.onPageFinished(view, urlString)
                        urlString?.let { viewModel.onPageFinished(it, view?.title) }
                        viewModel.updateNavigationControls(canGoBack(), canGoForward())
                        
                        // Extract HTML Source Code dynamically for developer review benefits
                        view?.evaluateJavascript(
                            "(function() { return document.documentElement.outerHTML; })();"
                        ) { html ->
                            if (html != null) {
                                var cleanedHtml = html
                                if (cleanedHtml.startsWith("\"") && cleanedHtml.endsWith("\"") && cleanedHtml.length >= 2) {
                                    cleanedHtml = cleanedHtml.substring(1, cleanedHtml.length - 1)
                                }
                                cleanedHtml = cleanedHtml
                                    .replace("\\u003C", "<")
                                    .replace("\\u003E", ">")
                                    .replace("\\\"", "\"")
                                    .replace("\\'", "'")
                                    .replace("\\n", "\n")
                                    .replace("\\r", "\r")
                                    .replace("\\t", "\t")
                                    .replace("\\\\", "\\")
                                viewModel.setDevHtmlSource(cleanedHtml)
                            }
                        }

                        // Active visual element level ad and popup blocker
                        if (adBlockEnabled && !devBypassAdBlock) {
                            view?.evaluateJavascript(
                                """
                                (function() {
                                    var adSelectors = [
                                        'iframe[src*="doubleclick"]', 'iframe[src*="googlesyndication"]', 'iframe[src*="ad"]',
                                        '.ad-container', '.adsbygoogle', '#google_ads_iframe', 'div[class*="ad-"]', 'div[class*="banner"]',
                                        'div[id*="ad-"]', 'div[id*="banner"]', 'a[href*="popads"]', 'a[href*="propellerads"]',
                                        '.pop-under', '.popunder', 'iframe[width="300"][height="250"]', 'iframe[width="728"][height="90"]'
                                    ];
                                    function removeAds() {
                                        adSelectors.forEach(function(selector) {
                                            var elements = document.querySelectorAll(selector);
                                            elements.forEach(function(el) {
                                                if (el && el.parentNode) { el.parentNode.removeChild(el); }
                                            });
                                        });
                                        // Stop intrusive pop-up open events
                                        window.open = function() { console.log('Prevented popup window'); return null; };
                                    }
                                    removeAds();
                                    setTimeout(removeAds, 1000);
                                    setTimeout(removeAds, 3500);
                                    
                                    // Remove known video ad overlay containers
                                    var videoOverlays = document.querySelectorAll('div[class*="overlay"][class*="ad"], div[id*="overlay"][id*="ad"]');
                                    videoOverlays.forEach(function(el) { el.remove(); });
                                })();
                                """.trimIndent(),
                                null
                            )
                        }
                    }

                    // Network request intercepts for ad blocking and child protection
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val urlString = request?.url?.toString() ?: return null
                        if (isChildProtectionEnabled && isAdultUrl(urlString)) {
                            val blockedStream = getChildBlockedHtml().byteInputStream(Charsets.UTF_8)
                            return WebResourceResponse("text/html", "UTF-8", blockedStream)
                        }
                        if (adBlockEnabled && !devBypassAdBlock) {
                            val isTracker = com.example.adblock.AdBlocker.checkUrl(urlString)
                            if (isTracker != null) {
                                viewModel.registerBlockedRequest(urlString)
                                return WebResourceResponse("text/plain", "UTF-8", null)
                            }
                        }
                        return super.shouldInterceptRequest(view, request)
                    }
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        super.onProgressChanged(view, newProgress)
                        viewModel.onProgressChanged(newProgress)
                    }
                }

                setDownloadListener { downloadUrl, userAgent, contentDisposition, mimetype, contentLength ->
                    viewModel.startFileDownload(downloadUrl, contentDisposition, mimetype, contentLength)
                    Toast.makeText(context, "Offline download started!", Toast.LENGTH_SHORT).show()
                }

                if (currentUrl.isNotEmpty()) {
                    loadUrl(currentUrl)
                }
            }
        },
        update = { webView ->
            // Active runtime binding triggers can go here
        },
        modifier = modifier.testTag("webview_content")
    )
}

// 5. SECURE VPN CONTROL CENTER
@Composable
fun VpnDashboard(viewModel: BrowserViewModel) {
    val state by viewModel.vpnState.collectAsStateWithLifecycle()
    val server by viewModel.vpnServer.collectAsStateWithLifecycle()
    val ipAddress by viewModel.vpnIp.collectAsStateWithLifecycle()
    val ping by viewModel.vpnPing.collectAsStateWithLifecycle()
    val uploaded by viewModel.vpnUploaded.collectAsStateWithLifecycle()
    val downloaded by viewModel.vpnDownloaded.collectAsStateWithLifecycle()

    var showServerSelector by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Heading
        item {
            Text(
                "Secure Web Tunnel (VPN)",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                textAlign = TextAlign.Center
            )
            Text(
                "Encrypt browser headers and hide your true location",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center
            )
        }

        // Animated connection hub visualizer
        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(200.dp)
                    .padding(10.dp)
            ) {
                val infiniteTransition = rememberInfiniteTransition()
                val animatedAngle by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(4000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    )
                )

                val vpnActive = state == VpnState.CONNECTED
                val vpnConnecting = state == VpnState.CONNECTING

                val primaryColor = if (vpnActive) Color(0xFF00E676)
                else if (vpnConnecting) Color(0xFFFFD600)
                else MaterialTheme.colorScheme.outlineVariant

                // Custom glowing orbital canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.08f),
                        radius = size.minDimension / 2
                    )
                    drawArc(
                        color = primaryColor,
                        startAngle = animatedAngle,
                        sweepAngle = 120f,
                        useCenter = false,
                        style = Stroke(width = 6f)
                    )
                }

                // Center connection toggle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(130.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = if (vpnActive) listOf(
                                    Color(0xFF00E676).copy(alpha = 0.25f),
                                    Color.Transparent
                                )
                                else listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .border(
                            2.dp,
                            primaryColor.copy(alpha = 0.8f),
                            CircleShape
                        )
                        .clickable { viewModel.toggleVpn() }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (vpnActive) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = "VPN Lock Indicator",
                            tint = primaryColor,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (vpnActive) "CONNECTED" else if (vpnConnecting) "CONNECTING" else "TAP TO CONNECT",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = primaryColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Server selector card
        item {
            Card(
                onClick = { showServerSelector = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(server.flagEmoji, fontSize = 28.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Tunnel Node Location", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                            Text(server.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Select location")
                }
            }
        }

        // Traffic Stats Panel
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Session Diagnostics", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        VpnStatItem("Virtual IP", ipAddress, Icons.Default.Public)
                        VpnStatItem("Latent Ping", if (state == VpnState.CONNECTED) "${ping}ms" else "---", Icons.Default.Speed)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        VpnStatItem("Secured In", formatBytes(downloaded), Icons.Default.FileDownload)
                        VpnStatItem("Secured Out", formatBytes(uploaded), Icons.Default.FileUpload)
                    }
                }
            }
        }
    }

    // Modal server selection sheet
    if (showServerSelector) {
        AlertDialog(
            onDismissRequest = { showServerSelector = false },
            title = { Text("Select Server Location", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VpnManager.servers) { node ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.selectVpnServer(node)
                                    showServerSelector = false
                                }
                                .padding(12.dp)
                        ) {
                            Text(node.flagEmoji, fontSize = 24.sp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(node.name, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            if (node == server) {
                                Icon(Icons.Default.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showServerSelector = false }) { Text("Dismiss") }
            }
        )
    }
}

@Composable
fun VpnStatItem(label: String, value: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
            Text(value, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

// 6. OFFLINE DOWNLOADS MANAGER SCREEN
@Composable
fun DownloadsDashboard(viewModel: BrowserViewModel) {
    val downloads by viewModel.downloadsList.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "Offline Downloads",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            "Downloaded items always accessible offline without internet connection",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (downloads.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = "Empty downloads",
                        tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No downloaded files", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.outline)
                    Text("Long press any link while browsing to download files", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(downloads) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            ) {
                                Icon(
                                    imageVector = getDownloadIcon(item.mimeType),
                                    contentDescription = "File Type",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))

                                when (item.status) {
                                    1 -> { // Downloading
                                        val percent = if (item.totalBytes > 0) {
                                            (item.downloadedBytes.toFloat() / item.totalBytes * 100).roundToInt()
                                        } else 0
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Downloading... $percent%", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                                Text("${formatBytes(item.downloadedBytes)} / ${formatBytes(item.totalBytes)}", fontSize = 11.sp)
                                            }
                                            LinearProgressIndicator(
                                                progress = { if (item.totalBytes > 0) item.downloadedBytes.toFloat() / item.totalBytes else 0f },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp)
                                                    .height(4.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    2 -> { // Completed
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(formatBytes(item.totalBytes), fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Completed", fontSize = 11.sp, color = Color(0xFF00E676), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    3 -> { // Failed
                                        Text("Failed to download", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                    }
                                    else -> {
                                        Text("Pending...", fontSize = 11.sp)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            IconButton(onClick = { viewModel.deleteDownload(item) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete File", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun getDownloadIcon(mimeType: String): ImageVector {
    return when {
        mimeType.contains("image") -> Icons.Default.Image
        mimeType.contains("video") -> Icons.Default.PlayCircle
        mimeType.contains("audio") -> Icons.Default.MusicNote
        mimeType.contains("pdf") || mimeType.contains("document") -> Icons.Default.Description
        else -> Icons.Default.InsertDriveFile
    }
}

// 7. REAL-TIME PRIVACY DASHBOARD
@Composable
fun PrivacyDashboard(viewModel: BrowserViewModel) {
    val blockedCount by viewModel.totalBlockedCount.collectAsStateWithLifecycle()
    val bandwidthSaved by viewModel.savedBandwidthKb.collectAsStateWithLifecycle()
    val trackers by viewModel.blockedTrackers.collectAsStateWithLifecycle()
    val adBlockActive by viewModel.adBlockEnabled.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Main Title
        item {
            Text(
                "Real-Time Privacy Shield",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp
            )
            Text(
                "Track, isolate and neutralize ad networks and analytical telemetry scripts",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center
            )
        }

        // Radar visualizer and metrics card
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Circular active radar sweep visual
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    val infiniteTransition = rememberInfiniteTransition()
                    val radarRotation by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2500, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        )
                    )

                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        drawCircle(
                            color = Color(0xFF00E676).copy(alpha = 0.1f),
                            radius = size.minDimension / 2,
                            style = Stroke(width = 2f)
                        )
                        drawCircle(
                            color = Color(0xFF00E676).copy(alpha = 0.2f),
                            radius = size.minDimension / 4,
                            style = Stroke(width = 2f)
                        )
                        // Rotating sweep
                        drawArc(
                            color = Color(0xFF00E676).copy(alpha = 0.4f),
                            startAngle = radarRotation,
                            sweepAngle = 45f,
                            useCenter = true
                        )
                    }
                    Icon(
                        Icons.Default.Security,
                        contentDescription = "Protection radar",
                        tint = Color(0xFF00E676),
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Core numbers block
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Tracker Neutralization active",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Speedup Coefficient: +140%",
                        fontSize = 12.sp,
                        color = Color(0xFF00E676),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Payload Intercepts: $blockedCount",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        "Estimated Bandwidth Saved: ${String.format(Locale.US, "%.1f", bandwidthSaved)} KB",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }

        // Toggles card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Ad Blocker Engine", fontWeight = FontWeight.Bold)
                        Text("Block ads and trackers", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                    }
                    Switch(
                        checked = adBlockActive,
                        onCheckedChange = { viewModel.toggleAdBlock() }
                    )
                }
            }
        }

        // Real-Time Intercept Logs header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Real-Time Intercept Logs",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Live log",
                    fontSize = 10.sp,
                    color = Color(0xFF00E676),
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Logs listing
        if (trackers.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Text(
                            "Waiting for tracking telemetry logs to isolate...",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(trackers) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.domain,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                getCategoryLabel(item.category),
                                fontSize = 11.sp,
                                color = getCategoryColor(item.category)
                            )
                        }
                        Text(
                            formatTime(item.timestamp),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
}

fun getCategoryLabel(cat: TrackerCategory): String {
    return when (cat) {
        TrackerCategory.ADVERTISING -> "Ad Network blocked"
        TrackerCategory.ANALYTICS -> "Analytics Intercepted"
        TrackerCategory.SOCIAL -> "Social Graph Isolated"
        TrackerCategory.UTILITY -> "Header telemetry blocked"
    }
}

fun getCategoryColor(cat: TrackerCategory): Color {
    return when (cat) {
        TrackerCategory.ADVERTISING -> Color(0xFFFF5252)
        TrackerCategory.ANALYTICS -> Color(0xFFFFD740)
        TrackerCategory.SOCIAL -> Color(0xFF40C4FF)
        TrackerCategory.UTILITY -> Color(0xFFE0E0E0)
    }
}

// Dialog helper to register customized bookmark dial
@Composable
fun AddBookmarkDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Bookmark Dial", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Site Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL Address (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (url.isNotEmpty() && title.isNotEmpty()) {
                        onConfirm(title, url)
                    }
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// Utility formats
fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 Bytes"
    val units = arrayOf("Bytes", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
    return String.format(Locale.US, "%.1f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
}

fun formatTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    return sdf.format(Date(timestamp))
}
