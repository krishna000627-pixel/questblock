package com.krishna.questblock.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.os.BatteryManager
import android.os.Bundle
import android.provider.CalendarContract
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.SmarterPrefs
import com.krishna.questblock.data.UsageTracker
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private data class LaunchableApp(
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
    data class CodeGate(val app: LaunchableApp) : LauncherPage()
}

/**
 * SmarterPhone-inspired Monochrome LCD Android Home Launcher merged into QuestBlock.
 * Replaces QuestPhone as the default HOME screen while keeping QuestBlock's RPG, Focus,
 * Study Suite, and Blocker one tap away.
 */
class LauncherActivity : ComponentActivity() {
    private var page by mutableStateOf<LauncherPage>(LauncherPage.Home)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SmarterPrefs.ensureLoaded(this)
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
            LaunchedEffect(SmarterPrefs.hideStatusBar, colors.isDark) {
                applySystemBars()
            }
            LauncherRoot(
                page = page,
                colors = colors,
                onNavigate = { page = it },
                onOpenQuestBlock = { route -> openQuestBlockHub(route) },
                onLaunchPkg = { pkg -> launchPackage(pkg) },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        SmarterPrefs.ensureLoaded(this)
        applySystemBars()
        // If Strict Focus is active, snap straight into QuestBlock's Focus screen
        if (StrictFocusGuard.strictNow(this)) {
            openQuestBlockHub("focus")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        page = LauncherPage.Home
        if (StrictFocusGuard.strictNow(this)) {
            openQuestBlockHub("focus")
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

    private fun launchPackage(pkg: String) {
        if (pkg == packageName) {
            openQuestBlockHub()
            return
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
    onNavigate: (LauncherPage) -> Unit,
    onOpenQuestBlock: (String?) -> Unit,
    onLaunchPkg: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val allApps = remember { loadInstalledApps(ctx) }
    val showGoodMorning = remember(SmarterPrefs.goodMorningEnabled, SmarterPrefs.lastGoodMorningDate) {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        SmarterPrefs.goodMorningEnabled && h in 5..11 && SmarterPrefs.lastGoodMorningDate != SmarterPrefs.todayKey()
    }
    var dismissedMorning by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .safeDrawingPadding(),
    ) {
        when {
            showGoodMorning && !dismissedMorning && page is LauncherPage.Home -> {
                GoodMorningOverlay(
                    colors = colors,
                    onContinue = {
                        SmarterPrefs.markGoodMorningSeen(ctx)
                        dismissedMorning = true
                    },
                )
            }
            page is LauncherPage.Home -> {
                if (SmarterPrefs.pagerEnabled) {
                    PagerHomeScreen(
                        colors = colors,
                        allApps = allApps,
                        onLaunchPkg = onLaunchPkg,
                        onOpenSettings = { onNavigate(LauncherPage.Settings()) },
                    )
                } else {
                    SmarterHomeScreen(
                        colors = colors,
                        allApps = allApps,
                        onOpenDrawer = { onNavigate(LauncherPage.Drawer) },
                        onOpenSettings = { sub -> onNavigate(LauncherPage.Settings(sub)) },
                        onOpenExtras = { tool -> onNavigate(LauncherPage.Extras(tool)) },
                        onOpenQuestBlock = onOpenQuestBlock,
                        onLaunchPkg = onLaunchPkg,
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
                            onNavigate(LauncherPage.CodeGate(app))
                        } else {
                            onLaunchPkg(app.pkg)
                            onNavigate(LauncherPage.Home)
                        }
                    },
                )
            }
            page is LauncherPage.CodeGate -> {
                val minsToday = remember(page.app.pkg) { readAppMinutesToday(ctx, page.app.pkg) }
                SmarterCodeGateView(
                    appLabel = page.app.label,
                    appPkg = page.app.pkg,
                    todayMinutes = minsToday,
                    codeLength = SmarterPrefs.codeLength,
                    colors = colors,
                    onPassed = {
                        onLaunchPkg(page.app.pkg)
                        onNavigate(LauncherPage.Home)
                    },
                    onCancel = { onNavigate(LauncherPage.Home) },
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
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SmarterHomeScreen(
    colors: SmarterLcdColors,
    allApps: List<LaunchableApp>,
    onOpenDrawer: () -> Unit,
    onOpenSettings: (String?) -> Unit,
    onOpenExtras: (String?) -> Unit,
    onOpenQuestBlock: (String?) -> Unit,
    onLaunchPkg: (String) -> Unit,
) {
    val ctx = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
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
    val screenTimeMin = remember(nowMs) { readTotalScreenMinutesToday(ctx) }
    val longestBreakMin = remember(nowMs) { readLongestBreakMinutesToday(ctx) }
    val calendarEvents = remember(nowMs) { readTodayCalendarTitles(ctx) }
    val hasCalPerm = ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    val essentialApps = remember(allApps, SmarterPrefs.essentials, SmarterPrefs.renamedApps) {
        val byPkg = allApps.associateBy { it.pkg }
        SmarterPrefs.essentials.mapNotNull { pkg ->
            val a = byPkg[pkg] ?: return@mapNotNull null
            a.copy(label = SmarterPrefs.renamedApps[pkg] ?: a.label)
        }
    }

    val activeHabits = SmarterPrefs.habits.mapIndexedNotNull { idx, h -> if (h.isNotBlank()) idx to h else null }
    val doneHabits = activeHabits.count { (idx, _) -> SmarterPrefs.isHabitDone(idx) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top bar: inverted date tag + battery indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LcdInvertedPill(text = dateLabel, colors = colors)
                LcdBatteryIcon(percent = batteryPct, colors = colors)
            }

            // 3-column telemetry bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Cell 1: Local Time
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
                        title = if (col2Flip) "HABITS" else "QUESTBLOCK",
                        value = if (col2Flip) "$doneHabits/${activeHabits.size.coerceAtLeast(1)}" else "RPG",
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

            // Dual Widget Box (up to 2 widgets from Calendar, Habits, Checklist, Notes)
            if (SmarterPrefs.homeWidgets.isNotEmpty()) {
                LcdFrameBox(colors = colors, padding = 12.dp) {
                    SmarterPrefs.homeWidgets.forEachIndexed { idx, wid ->
                        when (wid) {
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
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { onOpenExtras("habits") },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("HABITS", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
                                        if (activeHabits.isNotEmpty()) {
                                            Text("$doneHabits of ${activeHabits.size}", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
                                        }
                                    }
                                    if (activeHabits.isEmpty()) {
                                        Text(
                                            "Add up to three habits",
                                            color = colors.muted,
                                            fontFamily = LcdMono,
                                            fontSize = 12.sp,
                                            modifier = Modifier.clickable { onOpenExtras("habits") },
                                        )
                                    } else {
                                        activeHabits.forEach { (hIdx, hText) ->
                                            val done = SmarterPrefs.isHabitDone(hIdx)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { SmarterPrefs.toggleHabitDone(ctx, hIdx) }
                                                    .padding(vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(if (done) "[x]" else "[ ]", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                Text(hText, color = if (done) colors.muted else colors.ink, fontFamily = LcdMono, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

            // Essentials dock (4 columns, long-press any icon to edit Essentials)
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
                                        onClick = { onLaunchPkg(app.pkg) },
                                        onLongClick = { onOpenSettings("apps") },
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

        // Bottom soft-key bar: SETTINGS | QUESTBLOCK | APPS
        Column {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SoftKeyLabel("SETTINGS", colors) { onOpenSettings(null) }
                SoftKeyLabel("QUESTS · FOCUS", colors) { onOpenQuestBlock(null) }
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
private fun PagerHomeScreen(
    colors: SmarterLcdColors,
    allApps: List<LaunchableApp>,
    onLaunchPkg: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val ctx = LocalContext.current
    val dateStr = remember { SimpleDateFormat("EEE MMM d", Locale.US).format(Date()) }
    val timeStr = remember { SimpleDateFormat("h:mm a", Locale.US).format(Date()) }
    val byPkg = remember(allApps) { allApps.associateBy { it.pkg } }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            LcdInvertedPill("PAGER MODE", colors)
            LcdToggleBadge("EXIT", false, colors) { SmarterPrefs.setPager(ctx, false) }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(dateStr, color = colors.muted, fontFamily = LcdMono, fontSize = 13.sp)
            Text(timeStr, color = colors.ink, fontFamily = LcdMono, fontSize = 44.sp, fontWeight = FontWeight.Bold)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            SmarterPrefs.essentials.take(3).forEach { pkg ->
                val a = byPkg[pkg]
                if (a != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onLaunchPkg(pkg) }) {
                        LcdPixelAppGlyph(a.label, pkg, colors, Modifier.size(30.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(a.label, color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp)
                    }
                }
            }
        }
        SoftKeyLabel("SETTINGS", colors, onOpenSettings)
    }
}

@Composable
private fun GoodMorningOverlay(
    colors: SmarterLcdColors,
    onContinue: () -> Unit,
) {
    val dateStr = remember { SimpleDateFormat("EEEE, MMM d", Locale.US).format(Date()) }
    val habits = SmarterPrefs.habits.filter { it.isNotBlank() }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LcdInvertedPill("GOOD MORNING", colors)
            Text(dateStr, color = colors.ink, fontFamily = LcdMono, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Start calm. Focus on what matters before opening feeds.", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            LcdFrameBox(colors) {
                Text("TODAY'S HABITS", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(8.dp))
                if (habits.isEmpty()) {
                    Text("No habits set yet.", color = colors.muted, fontFamily = LcdMono, fontSize = 13.sp)
                } else {
                    habits.forEach { h ->
                        Text("[ ] $h", color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp, modifier = Modifier.padding(vertical = 3.dp))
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

@Composable
private fun SmarterDrawerScreen(
    colors: SmarterLcdColors,
    allApps: List<LaunchableApp>,
    onBack: () -> Unit,
    onOpenExtras: () -> Unit,
    onPickApp: (LaunchableApp) -> Unit,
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
        // Extras row pinned at top
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenExtras)
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Extras", color = colors.ink, fontFamily = LcdMono, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(">", color = colors.muted, fontFamily = LcdMono, fontSize = 14.sp)
        }
        LcdDottedDivider(colors)
        Spacer(Modifier.height(6.dp))

        // Main app list + right A-Z index rail
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                items(visibleApps, key = { it.pkg }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPickApp(app) }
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

            // Right A-Z scrub column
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
        // Bottom search bar + HOME back tap
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, colors.border)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
            ) {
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
            LcdToggleBadge("HOME", false, colors, onBack, Modifier.height(40.dp))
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

private fun readAppMinutesToday(ctx: Context, pkg: String): Int {
    if (!UsageTracker.hasAccess(ctx)) return 0
    val res = UsageTracker.foreground(ctx, startOfTodayMs(), System.currentTimeMillis())
    return ((res.perPkg[pkg] ?: 0L) / 60_000L).toInt()
}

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
    min < 60 -> "${min}m"
    else -> "${min / 60}h ${min % 60}m"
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
