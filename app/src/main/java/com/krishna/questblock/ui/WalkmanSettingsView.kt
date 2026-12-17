package com.krishna.questblock.ui

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.krishna.questblock.R
import com.krishna.questblock.data.RepeatMode
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.SmarterPrefs
import com.krishna.questblock.data.YtMusicEngine
import com.krishna.questblock.data.YtTrack
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin


// Reusable Walkman Settings & Echo-Music InnerTube cookie sign-in view.

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WalkmanSettingsView(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val ctxCheck = LocalContext.current
    LaunchedEffect(Unit) { YtMusicEngine.ensureLoaded(ctxCheck) }
    val walkmanPalette = remember(colors, YtMusicEngine.themeMode) {
        buildWalkmanPalette(colors, YtMusicEngine.themeMode)
    }
    CompositionLocalProvider(LocalWalkmanPalette provides walkmanPalette) {
    WalkmanSettingsViewContent(colors = colors, onBack = onBack)
    }
}

@Composable
private fun WalkmanSettingsViewContent(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { YtMusicEngine.ensureLoaded(ctx) }
    var cookieDraft by remember { mutableStateOf("") }
    var showWebView by remember { mutableStateOf(false) }
    var hasStoragePerm by remember { mutableStateOf(YtMusicEngine.hasAudioStoragePermission(ctx)) }
    val storagePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasStoragePerm = granted || YtMusicEngine.hasAudioStoragePermission(ctx)
        if (hasStoragePerm) {
            Toast.makeText(ctx, "Audio storage access granted", Toast.LENGTH_SHORT).show()
            YtMusicEngine.scanLocalAudio(ctx)
        } else {
            Toast.makeText(ctx, "Storage permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler(enabled = showWebView) {
        showWebView = false
    }

    if (showWebView) {
        Column(
            modifier = Modifier.fillMaxSize().background(EchoBg).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EchoGlassIconButton(Icons.Rounded.ArrowBack, "Back") { showWebView = false }
                Text("YouTube Music Login", color = EchoInk, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            EchoPillButton("Save Session Cookies", true, Modifier.fillMaxWidth()) {
                val c = runCatching { CookieManager.getInstance().getCookie("https://music.youtube.com") ?: "" }.getOrDefault("")
                if (YtMusicEngine.saveLoginCookies(ctx, c, "WEBVIEW AUTH")) {
                    Toast.makeText(ctx, "InnerTube cookies saved", Toast.LENGTH_SHORT).show()
                    showWebView = false
                } else {
                    Toast.makeText(ctx, "Sign in on music.youtube.com first", Toast.LENGTH_SHORT).show()
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, EchoGlassBorder, RoundedCornerShape(20.dp)),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (url != null && url.contains("music.youtube.com")) {
                                        val c = CookieManager.getInstance().getCookie("https://music.youtube.com") ?: ""
                                        if (c.contains("SAPISID=") || c.contains("__Secure-3PAPISID=")) {
                                            YtMusicEngine.saveLoginCookies(context, c, "WEBVIEW AUTH")
                                        }
                                    }
                                }
                            }
                            loadUrl("https://accounts.google.com/ServiceLogin?continue=https://music.youtube.com")
                        }
                    },
                )
            }
        }
        return
    }

    val mb = YtMusicEngine.downloadsTotalBytes(ctx) / (1024f * 1024f)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EchoBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EchoGlassIconButton(Icons.Rounded.ArrowBack, "Back", onClick = onBack)
            Text("Walkman Settings", color = EchoInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        // Home & Launcher Card
        EchoGlassCard {
            Text("HOME & LAUNCHER", color = EchoMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
            EchoSettingToggleRow(
                title = "Show Walkman on Home",
                subtitle = "Pin Walkman tile to SmarterPhone Home",
                checked = SmarterPrefs.walkmanShowOnHome,
                onToggle = {
                    val ok = SmarterPrefs.setWalkmanShowHome(ctx, !SmarterPrefs.walkmanShowOnHome)
                    if (!ok) Toast.makeText(ctx, "Home is full (32/32). Remove 1 app first.", Toast.LENGTH_SHORT).show()
                },
            )
            Spacer(Modifier.height(12.dp))
            EchoSettingToggleRow(
                title = "Lock as Launcher Page",
                subtitle = "Keep Walkman active as your Home screen",
                checked = SmarterPrefs.walkmanLockedAsPage,
                onToggle = {
                    val ok = SmarterPrefs.setWalkmanLocked(ctx, !SmarterPrefs.walkmanLockedAsPage)
                    if (!ok) Toast.makeText(ctx, "Home is full (32/32). Remove 1 app first.", Toast.LENGTH_SHORT).show()
                },
            )
        }

        // Album Art Display Card
        EchoGlassCard {
            Text("ALBUM ART DISPLAY", color = EchoMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
            EchoSettingToggleRow(
                title = "Auto-Queue YT Music Radio",
                subtitle = if (YtMusicEngine.autoRadioEnabled) "Pulls real algorithmic Up Next picks when playing a song" else "Queues the list you tapped directly",
                checked = YtMusicEngine.autoRadioEnabled,
                onToggle = { YtMusicEngine.setAutoRadio(ctx, !YtMusicEngine.autoRadioEnabled) },
            )
            Spacer(Modifier.height(10.dp))
            val themeLabel = YtMusicEngine.THEME_MODES.getOrElse(YtMusicEngine.themeMode) { "AUTO" }
            EchoGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { YtMusicEngine.cycleThemeMode(ctx) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Walkman Theme", color = EchoInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("AUTO follows QuestBlock theme, OLED dark, or PAPER light", color = EchoMuted, fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(EchoAccent)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(themeLabel, color = EchoBg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            val artCacheMb = YtMusicEngine.artCacheTotalBytes(ctx) / (1024f * 1024f)
            EchoGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Feed & Art Cache", color = EchoInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Art cache: %.1f MB · Feed cached for instant launch".format(artCacheMb),
                            color = EchoMuted,
                            fontSize = 11.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(EchoAccentSoft)
                            .border(1.dp, EchoGlassBorder, RoundedCornerShape(50))
                            .clickable {
                                YtMusicEngine.clearArtAndFeedCache(ctx)
                                Toast.makeText(ctx, "Art & feed cache cleared", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("Clear", color = EchoInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            EchoSettingToggleRow(
                title = "Full Color Album Art",
                subtitle = if (!YtMusicEngine.lcdArtTint) "Showing vibrant full color covers" else "Showing monochrome LCD tint",
                checked = !YtMusicEngine.lcdArtTint,
                onToggle = { YtMusicEngine.setFullColorArt(ctx, YtMusicEngine.lcdArtTint) },
            )
        }

        // Echo-Music InnerTube Cookie Login Card
        EchoGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("INNERTUBE COOKIE LOGIN", color = EchoMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (YtMusicEngine.isLoggedIn) EchoAccentSoft else EchoGlassFill)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        if (YtMusicEngine.isLoggedIn) "Signed In" else "Guest",
                        color = if (YtMusicEngine.isLoggedIn) EchoAccent else EchoMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val accountDetails = buildList {
                if (YtMusicEngine.accountLabel.isNotBlank()) add(YtMusicEngine.accountLabel)
                if (YtMusicEngine.accountEmail.isNotBlank() && YtMusicEngine.accountEmail != YtMusicEngine.accountLabel) add(YtMusicEngine.accountEmail)
                if (YtMusicEngine.visitorData.isNotBlank()) add("Visitor ID set")
            }.joinToString(" · ")
            Text(
                if (YtMusicEngine.isLoggedIn) "Active: $accountDetails"
                else "Paste Echo-Music export block (***INNERTUBE COOKIE*** =...) or raw cookies with SAPISID / __Secure-3PAPISID.",
                color = EchoMuted,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x6608080E))
                    .border(1.dp, EchoGlassBorder, RoundedCornerShape(16.dp))
                    .padding(10.dp),
            ) {
                if (cookieDraft.isEmpty()) {
                    Text("***INNERTUBE COOKIE*** =... or SAPISID=...;", color = EchoMuted, fontSize = 11.sp)
                }
                BasicTextField(
                    value = cookieDraft,
                    onValueChange = { cookieDraft = it },
                    textStyle = TextStyle(color = EchoInk, fontSize = 11.sp),
                    cursorBrush = SolidColor(EchoAccent),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EchoPillButton("Save Cookie", true, Modifier.weight(1f)) {
                    if (YtMusicEngine.saveLoginCookies(ctx, cookieDraft, "COOKIE AUTH")) {
                        cookieDraft = ""
                        Toast.makeText(ctx, "InnerTube cookie saved", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(ctx, "Cookie must include SAPISID or __Secure-3PAPISID", Toast.LENGTH_SHORT).show()
                    }
                }
                EchoPillButton("WebView Login", false, Modifier.weight(1f)) { showWebView = true }
            }
            if (YtMusicEngine.isLoggedIn) {
                Spacer(Modifier.height(8.dp))
                EchoPillButton("Sign Out", false, Modifier.fillMaxWidth()) {
                    YtMusicEngine.signOut(ctx)
                    Toast.makeText(ctx, "Signed out and cleared cookies", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Local Storage & Cache Card
        EchoGlassCard {
            Text("LOCAL STORAGE & CACHE", color = EchoMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
            EchoSettingToggleRow(
                title = "Audio Storage Permission",
                subtitle = if (hasStoragePerm) "Allowed for local music scan" else "Required to read device audio files",
                checked = hasStoragePerm,
                onToggle = {
                    if (!hasStoragePerm) {
                        storagePermLauncher.launch(YtMusicEngine.audioStoragePermission())
                    }
                },
            )
            Spacer(Modifier.height(10.dp))
            Text("${YtMusicEngine.localTracks.size} local tracks · %.1f MB offline cache".format(mb), color = EchoMuted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EchoPillButton("Rescan Local", false, Modifier.weight(1f)) {
                    if (!YtMusicEngine.hasAudioStoragePermission(ctx)) {
                        storagePermLauncher.launch(YtMusicEngine.audioStoragePermission())
                    } else {
                        YtMusicEngine.scanLocalAudio(ctx)
                        Toast.makeText(ctx, "Scanning device audio...", Toast.LENGTH_SHORT).show()
                    }
                }
                EchoPillButton("Clear Cache", false, Modifier.weight(1f)) {
                    YtMusicEngine.clearDownloadsCache(ctx)
                    Toast.makeText(ctx, "Offline cache cleared", Toast.LENGTH_SHORT).show()
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

// =========================================================================
// ECHO REUSABLE GLASS UI COMPONENTS
