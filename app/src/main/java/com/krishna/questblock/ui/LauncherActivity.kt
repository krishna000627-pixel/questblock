package com.krishna.questblock.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.os.BatteryManager
import android.os.Bundle
import android.provider.CalendarContract
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.krishna.questblock.data.GameRepository
import com.krishna.questblock.data.BlockedApp
import com.krishna.questblock.data.Player
import com.krishna.questblock.data.dayNumber
import com.krishna.questblock.data.enforcedAt
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.Flags
import com.krishna.questblock.data.SmarterPrefs
import com.krishna.questblock.data.TaskEntity
import com.krishna.questblock.data.UsageTracker
import com.krishna.questblock.data.YtMusicEngine
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

internal const val WALKMAN_PKG = "__questblock_walkman__"

internal data class LaunchableApp(
    val pkg: String,
    val label: String,
)

private sealed class LauncherPage {
    data object Home : LauncherPage()
    data object Drawer : LauncherPage()
    data class Settings(val sub: String? = null) : LauncherPage()
    data class Extras(val tool: String? = null) : LauncherPage()
    data object LockScreens : LauncherPage()
    data class Game(val id: String) : LauncherPage()
    data object Walkman : LauncherPage()
}

/**
 * 100% faithful SmarterPhone monochrome LCD Android Home Launcher, synced live with QuestBlock:
 * - Header telemetry replaces STEPS with live COINS (tap to flip to STREAK)
 * - Main box shows TODAY's Calendar + Top 3 live QuestBlock Quests
 * - Exact 2-item bottom soft-key bar: SETTINGS (left) and APPS (right)
 */
@AndroidEntryPoint
class LauncherActivity : ComponentActivity() {
    @Inject lateinit var repo: GameRepository

    private var page by mutableStateOf<LauncherPage>(LauncherPage.Home)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SmarterPrefs.ensureLoaded(this)
        if (intent?.getBooleanExtra("open_walkman", false) == true) {
            page = LauncherPage.Walkman
        }
        applySystemBars()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                page = when (page) {
                    is LauncherPage.Home -> LauncherPage.Home
                    is LauncherPage.Game -> LauncherPage.Extras()
                    is LauncherPage.LockScreens -> LauncherPage.Settings()
                    else -> LauncherPage.Home
                }
            }
        })

        setContent {
            val colors = SmarterPrefs.resolveColors()
            val player by repo.player.collectAsState(initial = Player())
            val tasks by repo.tasks.collectAsState(initial = emptyList())
            val blockedApps by repo.blockedApps.collectAsState(initial = emptyList())
            val scope = rememberCoroutineScope()

            LaunchedEffect(SmarterPrefs.hideStatusBar, colors.isDark) {
                applySystemBars()
            }
            LauncherRoot(
                page = page,
                colors = colors,
                player = player,
                tasks = tasks,
                onCompleteQuest = { task ->
                    if (!task.done) scope.launch { runCatching { repo.completeTask(task) } }
                },
                onNavigate = { page = it },
                onOpenQuestBlock = { route -> openQuestBlockHub(route) },
                onLaunchPkg = { pkg -> launchPackageOrBlocker(pkg, blockedApps) },
                focusAllowed = repo.focusAllowed(),
                onAbandonFocus = {
                    scope.launch {
                        runCatching { repo.abandonFocus() }
                        SmarterPrefs.setPager(this@LauncherActivity, false)
                    }
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        SmarterPrefs.ensureLoaded(this)
        applySystemBars()
        // Stay right on LauncherActivity so active Focus / Test Focus renders inside PagerHomeScreen.
        if (StrictFocusGuard.strictNow(this)) {
            page = LauncherPage.Home
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        page = if (intent.getBooleanExtra("open_walkman", false)) {
            LauncherPage.Walkman
        } else {
            LauncherPage.Home
        }
        if (StrictFocusGuard.strictNow(this)) {
            openQuestBlockHub("focus")
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            YtMusicEngine.trimMemory()
        }
    }

    private fun applySystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val ctrl = WindowInsetsControllerCompat(window, window.decorView)
        val dark = SmarterPrefs.isDarkNow()
        ctrl.isAppearanceLightStatusBars = !dark
        ctrl.isAppearanceLightNavigationBars = !dark
        if (SmarterPrefs.hideStatusBar) {
            ctrl.hide(WindowInsetsCompat.Type.statusBars())
            ctrl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            ctrl.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    private fun openQuestBlockHub(route: String? = null) {
        val i = Intent(this, MainActivity::class.java).apply {
            if (!route.isNullOrBlank()) putExtra("open_route", route)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(i) }
    }

    private fun launchPackageOrBlocker(pkg: String, blockedApps: List<BlockedApp>) {
        if (pkg == packageName) {
            openQuestBlockHub()
            return
        }
        val rule = blockedApps.firstOrNull { it.packageName == pkg }
        if (rule != null && !rule.isStudyApp) {
            val cal = Calendar.getInstance()
            val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val enforced = rule.enforcedAt(minuteOfDay)
            val now = System.currentTimeMillis()
            val today = dayNumber(now)
            val used = if (rule.usedDay == today) rule.usedTodayMs else 0L
            val dailyLeft = rule.dailyLimitMin > 0 && used < rule.dailyLimitMin * 60_000L
            val unlocked = rule.unlockedUntil > now
            if (enforced && !dailyLeft && !unlocked) {
                startActivity(
                    Intent(this, BlockActivity::class.java)
                        .putExtra(BlockActivity.EXTRA_PKG, pkg)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                )
                return
            }
        }
        val i = packageManager.getLaunchIntentForPackage(pkg) ?: return
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(i) }
    }
}

@Composable
private fun LauncherRoot(
    page: LauncherPage,
    colors: SmarterLcdColors,
    player: Player,
    tasks: List<TaskEntity>,
    onCompleteQuest: (TaskEntity) -> Unit,
    onNavigate: (LauncherPage) -> Unit,
    onOpenQuestBlock: (String?) -> Unit,
    onLaunchPkg: (String) -> Unit,
    focusAllowed: Set<String> = emptySet(),
    onAbandonFocus: () -> Unit = {},
) {
    val ctx = LocalContext.current
    var allApps by remember { mutableStateOf(loadInstalledApps(ctx)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(ctx, lifecycleOwner) {
        val pkgReceiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                val pkg = intent.data?.schemeSpecificPart
                val replacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
                if (action == Intent.ACTION_PACKAGE_REMOVED && !replacing && !pkg.isNullOrBlank()) {
                    SmarterPrefs.removeUninstalledPackage(ctx, pkg)
                }
                allApps = loadInstalledApps(ctx)
            }
        }
        val filter = android.content.IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        androidx.core.content.ContextCompat.registerReceiver(
            ctx,
            pkgReceiver,
            filter,
            androidx.core.content.ContextCompat.RECEIVER_EXPORTED,
        )
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                allApps = loadInstalledApps(ctx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            runCatching { ctx.unregisterReceiver(pkgReceiver) }
            lifecycleOwner.lifecycle.removeObserver(obs)
        }
    }
    val showGoodMorning = remember(SmarterPrefs.goodMorningEnabled, SmarterPrefs.lastGoodMorningDate) {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        SmarterPrefs.goodMorningEnabled && h in 5..11 && SmarterPrefs.lastGoodMorningDate != SmarterPrefs.todayKey()
    }
    var dismissedMorning by remember { mutableStateOf(false) }
    var pendingCodeGateApp by remember { mutableStateOf<LaunchableApp?>(null) }
    var longPressApp by remember { mutableStateOf<LaunchableApp?>(null) }

    BackHandler(enabled = true) {
        when {
            pendingCodeGateApp != null -> pendingCodeGateApp = null
            longPressApp != null -> longPressApp = null
            page is LauncherPage.Walkman || (page is LauncherPage.Home && Flags.get("walkman_ytm") && SmarterPrefs.walkmanLockedAsPage) -> {
                if (SmarterPrefs.walkmanLockedAsPage) {
                    Toast.makeText(ctx, "Walkman is locked. Turn LOCK off to exit.", Toast.LENGTH_SHORT).show()
                } else {
                    onNavigate(LauncherPage.Home)
                }
            }
            page is LauncherPage.Game -> onNavigate(LauncherPage.Extras())
            page is LauncherPage.LockScreens -> onNavigate(LauncherPage.Settings())
            page is LauncherPage.Extras -> {
                if (page.tool != null) onNavigate(LauncherPage.Extras(null))
                else onNavigate(LauncherPage.Drawer)
            }
            page is LauncherPage.Settings -> {
                if (page.sub != null) onNavigate(LauncherPage.Settings(null))
                else onNavigate(LauncherPage.Home)
            }
            page is LauncherPage.Drawer -> onNavigate(LauncherPage.Home)
            else -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .safeDrawingPadding(),
    ) {
        val gateApp = pendingCodeGateApp
        when {
            gateApp != null -> {
                SmarterCodeGateView(
                    appLabel = gateApp.label,
                    appPkg = gateApp.pkg,
                    codeLength = SmarterPrefs.codeLength,
                    colors = colors,
                    onPassed = {
                        pendingCodeGateApp = null
                        onLaunchPkg(gateApp.pkg)
                        onNavigate(LauncherPage.Home)
                    },
                    onCancel = { pendingCodeGateApp = null },
                )
            }
            showGoodMorning && !dismissedMorning && page is LauncherPage.Home -> {
                GoodMorningOverlay(
                    colors = colors,
                    topQuests = tasks.take(3),
                    onContinue = {
                        SmarterPrefs.markGoodMorningSeen(ctx)
                        dismissedMorning = true
                    },
                )
            }
            page is LauncherPage.Walkman || (page is LauncherPage.Home && Flags.get("walkman_ytm") && SmarterPrefs.walkmanLockedAsPage) -> {
                WalkmanYtMusicScreen(
                    colors = colors,
                    onBack = { onNavigate(LauncherPage.Home) },
                )
            }
            page is LauncherPage.Home -> {
                val nowFocusMs = System.currentTimeMillis()
                val focusActive = player.focusModeUntil > nowFocusMs
                if (SmarterPrefs.pagerEnabled || focusActive) {
                    PagerHomeScreen(
                        colors = colors,
                        allApps = allApps,
                        focusUntil = player.focusModeUntil,
                        focusAllowed = focusAllowed,
                        onLaunchPkg = onLaunchPkg,
                        onOpenSettings = { onNavigate(LauncherPage.Settings()) },
                        onAbandonFocus = onAbandonFocus,
                    )
                } else {
                    SmarterHomeScreen(
                        colors = colors,
                        player = player,
                        tasks = tasks,
                        allApps = allApps,
                        onCompleteQuest = onCompleteQuest,
                        onOpenDrawer = { onNavigate(LauncherPage.Drawer) },
                        onOpenSettings = { sub -> onNavigate(LauncherPage.Settings(sub)) },
                        onOpenExtras = { tool -> onNavigate(LauncherPage.Extras(tool)) },
                        onOpenQuestBlock = onOpenQuestBlock,
                        onLaunchPkg = onLaunchPkg,
                        onLongPressApp = { app -> longPressApp = app },
                        onOpenWalkman = { onNavigate(LauncherPage.Walkman) },
                    )
                }
            }
            page is LauncherPage.Drawer -> {
                SmarterDrawerScreen(
                    colors = colors,
                    allApps = allApps,
                    onBack = { onNavigate(LauncherPage.Home) },
                    onOpenExtras = { onNavigate(LauncherPage.Extras()) },
                    onPickApp = { app ->
                        val isEssential = app.pkg in SmarterPrefs.essentials || app.pkg == ctx.packageName
                        if (SmarterPrefs.codeGateEnabled && !isEssential) {
                            pendingCodeGateApp = app
                        } else {
                            onLaunchPkg(app.pkg)
                            onNavigate(LauncherPage.Home)
                        }
                    },
                    onLongPressApp = { app -> longPressApp = app },
                )
            }
            page is LauncherPage.Settings -> {
                SmarterSettingsScreen(
                    onBack = { onNavigate(LauncherPage.Home) },
                    onOpenLockScreens = { onNavigate(LauncherPage.LockScreens) },
                    onOpenQuestBlockApp = { onOpenQuestBlock(null) },
                    initialSubPage = page.sub,
                )
            }
            page is LauncherPage.LockScreens -> {
                LockScreenStudioScreen(onBack = { onNavigate(LauncherPage.Settings()) })
            }
            page is LauncherPage.Extras -> {
                SmarterExtrasScreen(
                    onBack = { onNavigate(LauncherPage.Drawer) },
                    onOpenLockScreens = { onNavigate(LauncherPage.LockScreens) },
                    onOpenThemes = { onNavigate(LauncherPage.Settings("theme")) },
                    onOpenGame = { gid -> onNavigate(LauncherPage.Game(gid)) },
                    initialTool = page.tool,
                )
            }
            page is LauncherPage.Game -> {
                SmarterGameHostScreen(
                    gameId = page.id,
                    onBack = { onNavigate(LauncherPage.Extras()) },
                )
            }
        }
        val actionTarget = longPressApp
        if (actionTarget != null) {
            SmarterAppActionModal(
                app = actionTarget,
                colors = colors,
                onDismiss = { longPressApp = null },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SmarterHomeScreen(
    colors: SmarterLcdColors,
    player: Player,
    tasks: List<TaskEntity>,
    allApps: List<LaunchableApp>,
    onCompleteQuest: (TaskEntity) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSettings: (String?) -> Unit,
    onOpenExtras: (String?) -> Unit,
    onOpenQuestBlock: (String?) -> Unit,
    onLaunchPkg: (String) -> Unit,
    onLongPressApp: (LaunchableApp) -> Unit,
    onOpenWalkman: () -> Unit = {},
) {
    val ctx = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
                nowMs = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    var col2Flip by remember { mutableStateOf(false) }
    var col3Flip by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val dateLabel = remember(nowMs) { SimpleDateFormat("EEE MMM d", Locale.US).format(Date(nowMs)) }
    val timeLabel = remember(nowMs) {
        SimpleDateFormat("h:mma", Locale.US).format(Date(nowMs)).lowercase().replace("am", "a").replace("pm", "p")
    }
    val cityTag = remember {
        TimeZone.getDefault().id.substringAfterLast('/').replace('_', ' ').uppercase().take(10)
    }
    val batteryPct = remember(nowMs) {
        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
    }
    val screenTimeMin = remember(nowMs, resumeTick) { readTotalScreenMinutesToday(ctx) }
    val longestBreakMin = remember(nowMs, resumeTick) { readLongestBreakMinutesToday(ctx) }
    val calendarEvents = remember(nowMs, resumeTick) { readTodayCalendarTitles(ctx) }
    val hasCalPerm = remember(resumeTick) { ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED }
    var quoteOffset by remember { mutableIntStateOf(0) }
    val dayOfYear = remember(nowMs) { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }
    val activeQuote = SmarterPrefs.DAILY_QUOTES[(dayOfYear + quoteOffset) % SmarterPrefs.DAILY_QUOTES.size]

    val essentialApps = remember(allApps, SmarterPrefs.essentials, SmarterPrefs.renamedApps, SmarterPrefs.walkmanShowOnHome) {
        val byPkg = allApps.associateBy { it.pkg }
        val base = SmarterPrefs.essentials.mapNotNull { pkg ->
            val a = byPkg[pkg] ?: return@mapNotNull null
            a.copy(label = SmarterPrefs.renamedApps[pkg] ?: a.label)
        }
        if (Flags.get("walkman_ytm") && SmarterPrefs.walkmanShowOnHome) {
            listOf(LaunchableApp(pkg = WALKMAN_PKG, label = if (SmarterPrefs.walkmanLockedAsPage) "Walkman*" else "Walkman")) + base
        } else {
            base
        }
    }

    val topQuests = remember(tasks) { tasks.take(3) }
    val doneQuestsCount = topQuests.count { it.done }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top bar: inverted date pill + battery icon (exact SmarterPhone layout)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LcdInvertedPill(text = dateLabel, colors = colors)
                LcdBatteryIcon(percent = batteryPct, colors = colors)
            }

            // 3-column telemetry bar: LOCAL TIME | COINS (replaces STEPS) | LONGEST BREAK / SCREEN TIME
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TelemetryCell(
                    title = cityTag,
                    value = timeLabel,
                    showDots = false,
                    flipped = false,
                    colors = colors,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenExtras("timer") },
                )
                if (SmarterPrefs.showStepsCell) {
                    Box(Modifier.width(1.dp).height(34.dp).background(colors.border))
                    TelemetryCell(
                        title = if (col2Flip) "STREAK" else "COINS",
                        value = if (col2Flip) "${player.streak}d" else "${player.coins}",
                        showDots = true,
                        flipped = col2Flip,
                        colors = colors,
                        modifier = Modifier.weight(1f),
                        onClick = { col2Flip = !col2Flip },
                    )
                }
                if (SmarterPrefs.showBreakCell) {
                    Box(Modifier.width(1.dp).height(34.dp).background(colors.border))
                    TelemetryCell(
                        title = if (col3Flip) "SCREEN TIME" else "LONGEST BREAK",
                        value = if (col3Flip) formatMinShort(screenTimeMin) else formatMinShort(longestBreakMin),
                        showDots = true,
                        flipped = col3Flip,
                        colors = colors,
                        modifier = Modifier.weight(1f),
                        onClick = { col3Flip = !col3Flip },
                    )
                }
            }

            // Main bordered widget box (TODAY + Top 3 QuestBlock Quests, exact SmarterPhone layout)
            if (SmarterPrefs.homeWidgets.isNotEmpty()) {
                LcdFrameBox(colors = colors, padding = 12.dp) {
                    SmarterPrefs.homeWidgets.forEachIndexed { idx, wid ->
                        when (wid) {
                            "quotes" -> {
                                val playingTrack = YtMusicEngine.currentTrack
                                val isMusicLive = playingTrack != null && (YtMusicEngine.isPlaying || YtMusicEngine.isBuffering)
                                if (isMusicLive && playingTrack != null) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenWalkman() },
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = if (YtMusicEngine.isBuffering) YtMusicEngine.statusText else "WALKMAN · NOW PLAYING",
                                                color = colors.muted,
                                                fontFamily = LcdMono,
                                                fontSize = 10.sp,
                                                letterSpacing = 1.1.sp,
                                            )
                                            Text(
                                                text = "${formatTrackTimeShort(YtMusicEngine.positionMs)} / ${formatTrackTimeShort(YtMusicEngine.durationMs)}",
                                                color = colors.muted,
                                                fontFamily = LcdMono,
                                                fontSize = 9.sp,
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenWalkman() },
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = playingTrack.title,
                                                color = colors.ink,
                                                fontFamily = LcdMono,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = playingTrack.artist,
                                                color = colors.muted,
                                                fontFamily = LcdMono,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "[PREV]",
                                                color = colors.ink,
                                                fontFamily = LcdMono,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .clickable { YtMusicEngine.prev(ctx) }
                                                    .padding(vertical = 2.dp),
                                            )
                                            Text(
                                                text = if (YtMusicEngine.isPlaying) "[PAUSE]" else "[PLAY]",
                                                color = colors.ink,
                                                fontFamily = LcdMono,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .clickable { YtMusicEngine.togglePlayPause(ctx) }
                                                    .padding(vertical = 2.dp),
                                            )
                                            Text(
                                                text = "[NEXT]",
                                                color = colors.ink,
                                                fontFamily = LcdMono,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .clickable { YtMusicEngine.next(ctx) }
                                                    .padding(vertical = 2.dp),
                                            )
                                            Spacer(Modifier.weight(1f))
                                            Text(
                                                text = "OPEN >",
                                                color = colors.muted,
                                                fontFamily = LcdMono,
                                                fontSize = 9.sp,
                                                modifier = Modifier
                                                    .clickable { onOpenWalkman() }
                                                    .padding(vertical = 2.dp),
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { quoteOffset++ },
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text("DAILY QUOTE", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
                                            Text("TAP", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp)
                                        }
                                        Text(
                                            text = activeQuote,
                                            color = colors.ink,
                                            fontFamily = LcdMono,
                                            fontSize = 12.sp,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            "calendar" -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { if (!hasCalPerm) onOpenSettings("permissions") },
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text("TODAY", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
                                    if (!hasCalPerm) {
                                        Text(
                                            "Allow calendar in SmarterPhone settings",
                                            color = colors.muted,
                                            fontFamily = LcdMono,
                                            fontSize = 12.sp,
                                        )
                                    } else if (calendarEvents.isEmpty()) {
                                        Text("Clear schedule today", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
                                    } else {
                                        calendarEvents.take(3).forEach { ev ->
                                            Text(ev, color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            "habits" -> {
                                // Synced live with QuestBlock's Top 3 Quests
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { onOpenQuestBlock("quests") },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("QUESTS", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
                                        if (topQuests.isNotEmpty()) {
                                            Text("$doneQuestsCount of ${topQuests.size}", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
                                        }
                                    }
                                    if (topQuests.isEmpty()) {
                                        Text(
                                            "Add up to three quests",
                                            color = colors.muted,
                                            fontFamily = LcdMono,
                                            fontSize = 12.sp,
                                            modifier = Modifier.clickable { onOpenQuestBlock("quests") },
                                        )
                                    } else {
                                        topQuests.forEach { q ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onCompleteQuest(q) }
                                                    .padding(vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .border(1.2.dp, colors.ink)
                                                        .background(if (q.done) colors.ink else androidx.compose.ui.graphics.Color.Transparent),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    if (q.done) {
                                                        Text(
                                                            text = "✓",
                                                            color = colors.bg,
                                                            fontFamily = LcdMono,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = q.title,
                                                    color = if (q.done) colors.muted else colors.ink,
                                                    fontFamily = LcdMono,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            "checklist" -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenExtras("checklist") },
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text("CHECKLIST", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
                                    val openItems = SmarterPrefs.checklist.filterNot { it.done }.take(3)
                                    if (openItems.isEmpty()) {
                                        Text("Tap to add checklist items", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
                                    } else {
                                        openItems.forEach { item ->
                                            Text("[ ] ${item.text}", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            "notes" -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenExtras("notes") },
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text("NOTES", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
                                    Text(
                                        text = SmarterPrefs.notesText.ifBlank { "Tap to jot a quick memo..." },
                                        color = if (SmarterPrefs.notesText.isBlank()) colors.muted else colors.ink,
                                        fontFamily = LcdMono,
                                        fontSize = 12.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (idx < SmarterPrefs.homeWidgets.lastIndex) {
                            Spacer(Modifier.height(10.dp))
                            LcdDottedDivider(colors)
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }

            // Essentials dock (exact SmarterPhone icon row; long-press any icon to edit Essentials)
            Spacer(Modifier.height(4.dp))
            val dockRows = essentialApps.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                dockRows.forEach { rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowApps.forEach { app ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .combinedClickable(
                                        onClick = { if (app.pkg == WALKMAN_PKG) onOpenWalkman() else onLaunchPkg(app.pkg) },
                                        onLongClick = { onLongPressApp(app) },
                                    )
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                LcdPixelAppGlyph(label = app.label, pkg = app.pkg, colors = colors, modifier = Modifier.size(30.dp))
                                Text(
                                    text = app.label,
                                    color = colors.ink,
                                    fontFamily = LcdMono,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        repeat(4 - rowApps.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Exact 2-item SmarterPhone bottom bar: SETTINGS (left) and APPS (right) ONLY
        Column {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SoftKeyLabel("SETTINGS", colors) { onOpenSettings(null) }
                SoftKeyLabel("APPS", colors) { onOpenDrawer() }
            }
        }
    }
}

@Composable
private fun TelemetryCell(
    title: String,
    value: String,
    showDots: Boolean,
    flipped: Boolean,
    colors: SmarterLcdColors,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier.clickable(onClick = onClick).padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(title, color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (showDots) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.size(3.dp).background(if (!flipped) colors.ink else colors.muted))
                Box(Modifier.size(3.dp).background(if (flipped) colors.ink else colors.muted))
            }
        }
    }
}

@Composable
private fun SoftKeyLabel(label: String, colors: SmarterLcdColors, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(3.dp))
        Box(Modifier.width(42.dp).height(3.dp).background(colors.ink))
    }
}

@Composable
internal fun PagerHomeScreen(
    colors: SmarterLcdColors,
    allApps: List<LaunchableApp>,
    focusUntil: Long = 0L,
    focusAllowed: Set<String> = emptySet(),
    onLaunchPkg: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onAbandonFocus: () -> Unit = {},
) {
    val ctx = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(focusUntil) {
        while (true) {
            nowMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000L)
        }
    }
    val dateStr = remember(nowMs / 60_000L) { SimpleDateFormat("EEE MMM d", Locale.US).format(Date(nowMs)) }
    val timeStr = remember(nowMs / 60_000L) { SimpleDateFormat("h:mm a", Locale.US).format(Date(nowMs)) }
    val byPkg = remember(allApps) { allApps.associateBy { it.pkg } }

    val focusActive = focusUntil > nowMs
    val isTestFocus = remember(focusUntil, focusActive) {
        focusActive && com.krishna.questblock.data.Prefs(ctx).focusIsTest
    }
    val leftMs = (focusUntil - nowMs).coerceAtLeast(0L)
    val totalSec = (leftMs / 1000L).toInt()
    val minsLeft = totalSec / 60
    val secsLeft = totalSec % 60

    val dialerPkg = remember {
        runCatching { ctx.getSystemService(android.telecom.TelecomManager::class.java)?.defaultDialerPackage }.getOrNull().orEmpty()
    }
    val displayPkgs = remember(focusActive, focusAllowed, dialerPkg) {
        if (focusActive && focusAllowed.isNotEmpty()) {
            val base = focusAllowed.take(3).toMutableList()
            if (dialerPkg.isNotBlank() && dialerPkg !in base) base.add(dialerPkg)
            base
        } else {
            SmarterPrefs.essentials.take(3)
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalTextStyle provides TextStyle.Default) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            LcdInvertedPill("PAGER MODE", colors)
            when {
                isTestFocus -> LcdToggleBadge(label = "EXIT", active = false, colors = colors, onClick = onAbandonFocus)
                focusActive -> Text("FOCUS", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                else -> LcdToggleBadge(label = "EXIT", active = false, colors = colors, onClick = { SmarterPrefs.setPager(ctx, false) })
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(dateStr, color = colors.muted, fontFamily = LcdMono, fontSize = 13.sp)
            Text(timeStr, color = colors.ink, fontFamily = LcdMono, fontSize = 44.sp, fontWeight = FontWeight.Bold)
            if (focusActive) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .border(1.dp, colors.ink)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "%02d:%02d LEFT".format(minsLeft, secsLeft),
                        color = colors.ink,
                        fontFamily = LcdMono,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            displayPkgs.forEach { pkg ->
                val a = byPkg[pkg]
                val lbl = a?.label ?: if (pkg == dialerPkg) "Phone" else pkg.substringAfterLast('.')
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onLaunchPkg(pkg) },
                ) {
                    LcdPixelAppGlyph(lbl, pkg, colors, Modifier.size(30.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(lbl, color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        SoftKeyLabel("SETTINGS", colors, onOpenSettings)
    }
    }
}

@Composable
private fun GoodMorningOverlay(
    colors: SmarterLcdColors,
    topQuests: List<TaskEntity>,
    onContinue: () -> Unit,
) {
    val dateStr = remember { SimpleDateFormat("EEEE, MMM d", Locale.US).format(Date()) }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LcdInvertedPill("GOOD MORNING", colors)
            Text(dateStr, color = colors.ink, fontFamily = LcdMono, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Start calm. Focus on your top quests before opening feeds.", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            LcdFrameBox(colors) {
                Text("TOP QUESTS", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(8.dp))
                if (topQuests.isEmpty()) {
                    Text("No quests planned yet.", color = colors.muted, fontFamily = LcdMono, fontSize = 13.sp)
                } else {
                    topQuests.forEach { q ->
                        Text("${if (q.done) "[x]" else "[ ]"} ${q.title}", color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp, modifier = Modifier.padding(vertical = 3.dp))
                    }
                }
            }
        }
        Box(
            modifier = Modifier.fillMaxWidth().border(1.dp, colors.border).background(colors.pillBg).clickable(onClick = onContinue).padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("BEGIN DAY", color = colors.pillFg, fontFamily = LcdMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SmarterDrawerScreen(
    colors: SmarterLcdColors,
    allApps: List<LaunchableApp>,
    onBack: () -> Unit,
    onOpenExtras: () -> Unit,
    onPickApp: (LaunchableApp) -> Unit,
    onLongPressApp: (LaunchableApp) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val visibleApps = remember(allApps, SmarterPrefs.hiddenApps, SmarterPrefs.renamedApps, query) {
        allApps
            .filterNot { it.pkg in SmarterPrefs.hiddenApps }
            .map { it.copy(label = SmarterPrefs.renamedApps[it.pkg] ?: it.label) }
            .sortedBy { it.label.lowercase() }
            .let { list ->
                if (query.isBlank()) list else list.filter { it.label.contains(query, ignoreCase = true) }
            }
    }
    val letters = remember { listOf("#") + ('A'..'Z').map { it.toString() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenExtras)
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Extras", color = colors.ink, fontFamily = LcdMono, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text("▸", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
        }
        LcdDottedDivider(colors)
        Spacer(Modifier.height(6.dp))

        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                items(visibleApps, key = { it.pkg }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onPickApp(app) },
                                onLongClick = { onLongPressApp(app) },
                            )
                            .padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = app.label,
                            color = colors.ink,
                            fontFamily = LcdMono,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.width(20.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                letters.forEach { ch ->
                    Text(
                        text = ch,
                        color = colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            val idx = if (ch == "#") 0 else visibleApps.indexOfFirst { it.label.startsWith(ch, ignoreCase = true) }
                            if (idx >= 0) scope.launch { listState.scrollToItem(idx) }
                        }.padding(vertical = 1.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border)
                .padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Q", color = colors.muted, fontFamily = LcdMono, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text("Search all ${allApps.size} apps", color = colors.muted, fontFamily = LcdMono, fontSize = 13.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp),
                    cursorBrush = SolidColor(colors.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun loadInstalledApps(ctx: Context): List<LaunchableApp> {
    val pm = ctx.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return runCatching {
        pm.queryIntentActivities(intent, 0)
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                val label = ri.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
                LaunchableApp(pkg, label)
            }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
    }.getOrDefault(emptyList())
}

private fun startOfTodayMs(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun readTotalScreenMinutesToday(ctx: Context): Int {
    if (!UsageTracker.hasAccess(ctx)) return -1
    val res = UsageTracker.foreground(ctx, startOfTodayMs(), System.currentTimeMillis())
    val totalMs = res.perPkg.entries.filter { it.key != ctx.packageName }.sumOf { it.value }
    return (totalMs / 60_000L).toInt()
}

private fun readLongestBreakMinutesToday(ctx: Context): Int {
    val sp = ctx.getSharedPreferences("qb_screen", Context.MODE_PRIVATE)
    val raw = sp.getString("events", "").orEmpty()
    if (raw.isBlank()) return -1
    val dayStart = startOfTodayMs()
    var lastOff = -1L
    var bestMs = 0L
    raw.split(';').forEach { part ->
        val a = part.split(':')
        val t = a.getOrNull(0)?.toLongOrNull() ?: return@forEach
        val on = a.getOrNull(1) == "1"
        if (t < dayStart) return@forEach
        if (!on) {
            lastOff = t
        } else if (lastOff > 0L) {
            val gap = t - lastOff
            if (gap > bestMs) bestMs = gap
            lastOff = -1L
        }
    }
    return if (bestMs <= 0L) -1 else (bestMs / 60_000L).toInt()
}

private fun formatMinShort(min: Int): String = when {
    min < 0 -> "-"
    min >= 1440 -> "${min / 1440}d ${(min % 1440) / 60}h ${min % 60}m"
    min >= 60 -> "${min / 60}h ${min % 60}m"
    else -> "${min}m"
}

private fun formatTrackTimeShort(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val d = totalSec / 86_400L
    val h = (totalSec % 86_400L) / 3_600L
    val m = (totalSec % 3_600L) / 60L
    val s = totalSec % 60L
    return when {
        d > 0L -> "${d}d ${h}h ${m}m"
        h > 0L -> "%dh %02dm".format(h, m)
        else -> "%02d:%02d".format(m, s)
    }
}

private fun readTodayCalendarTitles(ctx: Context): List<String> {
    if (ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
        return emptyList()
    }
    return runCatching {
        val start = startOfTodayMs()
        val end = start + 86_400_000L
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(start.toString())
            .appendPath(end.toString())
            .build()
        val out = ArrayList<String>()
        val cur: Cursor? = ctx.contentResolver.query(
            uri,
            arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN),
            null,
            null,
            "${CalendarContract.Instances.BEGIN} ASC",
        )
        cur?.use {
            val tf = SimpleDateFormat("h:mma", Locale.US)
            while (it.moveToNext() && out.size < 4) {
                val title = it.getString(0)?.trim().orEmpty()
                val begin = it.getLong(1)
                if (title.isNotEmpty()) {
                    val tStr = tf.format(Date(begin)).lowercase().replace("am", "a").replace("pm", "p")
                    out.add("$tStr  $title")
                }
            }
        }
        out
    }.getOrDefault(emptyList())
}


@Composable
private fun SmarterAppActionModal(
    app: LaunchableApp,
    colors: SmarterLcdColors,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val currentName = SmarterPrefs.renamedApps[app.pkg] ?: app.label
    val isHome = app.pkg in SmarterPrefs.essentials
    val isHidden = app.pkg in SmarterPrefs.hiddenApps
    var editingRename by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf(currentName) }
    var pickingIcon by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.bg)
                .border(2.dp, colors.ink)
                .clickable(enabled = false) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LcdPixelAppGlyph(label = currentName, pkg = app.pkg, colors = colors, modifier = Modifier.size(32.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(currentName, color = colors.ink, fontFamily = LcdMono, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(app.pkg, color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("X", color = colors.muted, fontFamily = LcdMono, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp))
            }
            LcdDottedDivider(colors)

            if (editingRename) {
                Text("RENAME APP", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                androidx.compose.foundation.text.BasicTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.ink),
                    modifier = Modifier.fillMaxWidth().border(1.dp, colors.border).padding(10.dp),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LcdToggleBadge("SAVE", true, colors, {
                        SmarterPrefs.renameApp(ctx, app.pkg, renameText)
                        editingRename = false
                        onDismiss()
                    }, Modifier.weight(1f))
                    LcdToggleBadge("RESET", false, colors, {
                        SmarterPrefs.renameApp(ctx, app.pkg, "")
                        editingRename = false
                        onDismiss()
                    }, Modifier.weight(1f))
                }
            } else if (pickingIcon) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("CHOOSE ICON", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                    Text("DEFAULT", color = colors.ink, fontFamily = LcdMono, fontSize = 10.sp, modifier = Modifier.clickable {
                        SmarterPrefs.setAppIcon(ctx, app.pkg, "")
                        pickingIcon = false
                        onDismiss()
                    })
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .border(1.dp, colors.border)
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AVAILABLE_ICON_KEYS.chunked(6).forEach { rowKeys ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowKeys.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .border(1.dp, colors.border)
                                        .clickable {
                                            SmarterPrefs.setAppIcon(ctx, app.pkg, key)
                                            pickingIcon = false
                                            onDismiss()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    LcdPixelAppGlyph(label = currentName, pkg = app.pkg, colors = colors, modifier = Modifier.size(22.dp), overrideIconKey = key)
                                }
                            }
                            repeat(6 - rowKeys.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            } else {
                var homeFullMsg by remember { mutableStateOf<String?>(null) }
                if (homeFullMsg != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, colors.ink)
                            .background(colors.pillBg)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Text(
                            homeFullMsg!!,
                            color = colors.pillFg,
                            fontFamily = LcdMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                val slotCount = SmarterPrefs.totalHomeTilesUsed()
                LcdToggleBadge(
                    if (isHome) "REMOVE FROM HOME ($slotCount/${SmarterPrefs.MAX_HOME_SLOTS})" else "PIN TO HOME ($slotCount/${SmarterPrefs.MAX_HOME_SLOTS})",
                    isHome,
                    colors,
                    {
                        val ok = SmarterPrefs.toggleEssential(ctx, app.pkg)
                        if (ok) {
                            onDismiss()
                        } else {
                            homeFullMsg = if (SmarterPrefs.walkmanShowOnHome) "HOME FULL (31 apps + Walkman = 32/32). Remove an app or hide Walkman." else "HOME IS FULL ($slotCount/${SmarterPrefs.MAX_HOME_SLOTS}). REMOVE AN APP FIRST."
                            android.widget.Toast.makeText(
                                ctx,
                                "Home screen full (${SmarterPrefs.MAX_HOME_SLOTS} apps max). Remove an app first.",
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    Modifier.fillMaxWidth().height(38.dp),
                )
                LcdToggleBadge("RENAME", false, colors, { editingRename = true }, Modifier.fillMaxWidth().height(38.dp))
                LcdToggleBadge("CHANGE ICON", false, colors, { pickingIcon = true }, Modifier.fillMaxWidth().height(38.dp))
                LcdToggleBadge(if (isHidden) "UNHIDE FROM DRAWER" else "HIDE FROM DRAWER", isHidden, colors, {
                    SmarterPrefs.toggleHiddenApp(ctx, app.pkg)
                    onDismiss()
                }, Modifier.fillMaxWidth().height(38.dp))
                LcdToggleBadge("APP INFO", false, colors, {
                    runCatching {
                        ctx.startActivity(
                            Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${app.pkg}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    onDismiss()
                }, Modifier.fillMaxWidth().height(38.dp))
                if (app.pkg != ctx.packageName) {
                    LcdToggleBadge("UNINSTALL APP", false, colors, {
                        runCatching {
                            ctx.startActivity(
                                Intent(Intent.ACTION_DELETE, android.net.Uri.parse("package:${app.pkg}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                        onDismiss()
                    }, Modifier.fillMaxWidth().height(38.dp))
                }
            }
            }
        }
    }
}
