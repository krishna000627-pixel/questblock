@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.krishna.questblock.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import android.content.Intent
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.krishna.questblock.data.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class FocusViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val repo: GameRepository,
) : ViewModel() {
    val player = repo.player.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Player())
    val tasks  = repo.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val logs   = repo.focusLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Session state lives in the database (Player.focusModeUntil), so it survives navigation and app kills.
    init { settle() }

    fun bonus(): Int = repo.focusBonus()
    fun breakUntil(): Long = repo.breakUntil()
    fun keepAwake(): Boolean = repo.keepScreenAwakeInFocus()
    fun breakIsLong(): Boolean = repo.breakIsLong()
    fun skipBreak() = repo.skipBreak()
    fun allowed(): Set<String> = repo.focusAllowed()
    /** v308: Focus sessions are always strict with a 3-app cap + 1 Phone app. */
    fun strictDefault(): Boolean = true
    fun strict(): Boolean = true
    fun isTestSession(): Boolean = Prefs(ctx).focusIsTest
    fun start(durationMs: Long, quest: TaskEntity?, allowed: Set<String>, strict: Boolean, isTest: Boolean = false) = viewModelScope.launch {
        repo.setFocusAllowed(allowed.take(MAX_FOCUS_SUITCASE_APPS).toSet())
        repo.setFocusStrict(true)
        repo.startFocus(durationMs, quest, isTest = isTest)
    }

    private val _installed = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installed = _installed.asStateFlow()
    init {
        viewModelScope.launch(Dispatchers.IO) {
            val pm = ctx.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            _installed.value = pm.queryIntentActivities(intent, 0)
                .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
                .filter { it.pkg != ctx.packageName }.distinctBy { it.pkg }
                .sortedBy { it.label.lowercase() }
        }
    }
    fun end()    = viewModelScope.launch { repo.abandonFocus() }
    fun penalty(): Int = repo.focusPenalty()
    fun settle() = viewModelScope.launch { repo.settleFocus() }
}

private val DURATIONS = listOf(15, 25, 30, 45, 60, 90)

@Composable
fun FocusModeScreen(vm: FocusViewModel = hiltViewModel()) {
    val player by vm.player.collectAsStateWithLifecycle()
    val tasks  by vm.tasks.collectAsStateWithLifecycle()
    val logs   by vm.logs.collectAsStateWithLifecycle()
    val installed by vm.installed.collectAsStateWithLifecycle()

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // v215: wake right after the shown (rounded-up) second changes, instead of every 1000 ms from a random moment, so the clock is never up to a second late
    LaunchedEffect(player.focusModeUntil) {
        while (true) {
            val t = System.currentTimeMillis()
            now = t
            val left = player.focusModeUntil - t
            delay(if (left > 0L) (left % 1000L) + 5L else 1000L)
        }
    }

    val remaining = (player.focusModeUntil - now).coerceAtLeast(0L)
    val running   = player.focusModeUntil > now
    // Timer hit zero (or app was reopened after it expired) -> pay out once.
    LaunchedEffect(player.focusModeUntil, running) {
        if (player.focusModeUntil > 0L && !running) vm.settle()
    }

    // optional: keep the screen on while a Focus session runs and this page is open
    val view = androidx.compose.ui.platform.LocalView.current
    val awake = running && vm.keepAwake()
    DisposableEffect(awake) {
        view.keepScreenOn = awake
        onDispose { view.keepScreenOn = false }
    }

    // background sound: off at the start of every session; plays only after you pick one during the session
    var ambChoice by remember { mutableStateOf(com.krishna.questblock.util.Sounds.ambient) }
    LaunchedEffect(running, player.focusModeUntil, ambChoice) {
        if (running) com.krishna.questblock.util.Sounds.startAmbient(player.focusModeUntil)
        else { com.krishna.questblock.util.Sounds.stopAmbient(); ambChoice = "off" }
    }

    val timerQuests = tasks.filter { it.isTimerQuest && it.isAvailableNow(now) }
    val activeQuest = timerQuests.firstOrNull { it.id == player.focusQuestId }
        ?: tasks.firstOrNull { it.id == player.focusQuestId && player.focusQuestId > 0 }

    if (running) {
        ActiveFocus(
            remainingMs = remaining,
            pickedPkgs = vm.allowed().toList().take(MAX_FOCUS_SUITCASE_APPS),
            installed = installed,
            isTest = vm.isTestSession(),
            onGiveUpTest = { vm.end() },
        )
    } else {
        Column(
            Modifier.fillMaxSize().background(ColorBg).verticalScroll(rememberScrollState()).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TitleWithIcon("\u26A1", "Focus", Modifier.fillMaxWidth())
            val breakLeft = vm.breakUntil() - now
            if (breakLeft > 0L) {
                BreakCard(leftMs = breakLeft, long = vm.breakIsLong(), onSkip = { vm.skipBreak() })
            }
            Setup(
                timerQuests = timerQuests, bonus = vm.bonus(), penalty = vm.penalty(),
                installed = installed, initialAllowed = remember { vm.allowed() }, initialStrict = remember { vm.strictDefault() },
                onStart = { dur, quest, picked, strict -> ambChoice = "off"; vm.start(dur, quest, picked, strict, isTest = false) },
                onStartTest = { dur, picked -> ambChoice = "off"; vm.start(dur, null, picked, strict = true, isTest = true) },
            )
            TodayStrip(logs = logs, now = now)
            FocusStats(logs = logs, now = now)
            RecentSessions(logs = logs)
        }
    }
}

// ── Setup: big dial -> start ──────────────────────────────────────────────────
@Composable
private fun Setup(
    timerQuests: List<TaskEntity>, bonus: Int, penalty: Int,
    installed: List<InstalledApp>, initialAllowed: Set<String>, initialStrict: Boolean,
    onStart: (Long, TaskEntity?, Set<String>, Boolean) -> Unit,
    onStartTest: (Long, Set<String>) -> Unit,
) {
    val strict = true
    var minutes by remember { mutableIntStateOf(25) }
    var allowed by remember { mutableStateOf(initialAllowed.take(MAX_FOCUS_SUITCASE_APPS).toSet()) }
    var picking by remember { mutableStateOf(false) }
    // 0 = nothing asked, 1 = first "start?", 2 = second "commit?"
    var confirm by remember { mutableIntStateOf(0) }
    fun labelOf(pkg: String) = installed.find { it.pkg == pkg }?.label ?: pkg
    var quest by remember { mutableStateOf<TaskEntity?>(null) }
    // quest may be deleted/completed while this screen is open
    val selected = quest?.let { q -> timerQuests.firstOrNull { it.id == q.id } }
    val questMs = selected?.timerDurationMs?.takeIf { it > 0 } ?: 60 * 60_000L
    val durationMs = if (selected != null) questMs else minutes * 60_000L
    val shownMin = (durationMs / 60_000L).toInt()
    val frac = (shownMin / 120f).coerceIn(0.02f, 1f)

    // Dial
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (selected == null) RoundStep("\u2212", enabled = minutes > 5) { minutes = (minutes - 5).coerceAtLeast(5) }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                drawArc(ColorPrimary.copy(0.15f), -90f, 360f, false, style = stroke)
                drawArc(androidx.compose.ui.graphics.Brush.sweepGradient(listOf(ColorPrimary, ColorAccent, ColorPrimary)), -90f, 360f * frac, false, style = stroke)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$shownMin", fontSize = 56.sp, fontWeight = FontWeight.Black, color = ColorText)
                Text("minutes", style = MaterialTheme.typography.labelMedium, color = ColorMuted)
            }
        }
        if (selected == null) RoundStep("+", enabled = minutes < 120) { minutes = (minutes + 5).coerceAtMost(120) }
    }

    if (selected == null) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { PickChip("\uD83E\uDDE0 Deep 60", minutes == 60, ColorPrimary) { minutes = 60 } }
            item { PickChip("\uD83D\uDCDA Study 45", minutes == 45, ColorPrimary) { minutes = 45 } }
            item { PickChip("\uD83D\uDCD6 Reading 30", minutes == 30, ColorPrimary) { minutes = 30 } }
            item { PickChip("\u270F\uFE0F Custom (use + / \u2212)", minutes !in listOf(30, 45, 60), ColorPrimary) { } }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DURATIONS.forEach { m ->
                val sel = minutes == m
                Box(
                    Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(50))
                        .background(if (sel) ColorPrimary else ColorSurfaceHigh)
                        .clickable { minutes = m },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${m}m", maxLines = 1, color = if (sel) ColorOnPrimary else ColorMuted,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    } else {
        val apps = selected.linkedApps.split(",").count { it.isNotBlank() }
        Text("\u23F1\uFE0F Quest timer" + if (apps > 0) " \u00b7 unlocks $apps app${if (apps > 1) "s" else ""}" else "",
            style = MaterialTheme.typography.bodyMedium, color = ColorAccent, fontWeight = FontWeight.SemiBold)
    }

    // What to focus on
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Focus on", style = MaterialTheme.typography.labelLarge, color = ColorMuted, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { PickChip("\u26A1 Quick focus", quest == null, ColorPrimary) { quest = null } }
            items(timerQuests, key = { it.id }) { t ->
                PickChip("\u23F1\uFE0F ${t.title}", selected?.id == t.id, ColorAccent) { quest = t }
            }
        }
    }

    // v204: the apps this session needs; everything else is locked while it runs
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Apps I need this session (${allowed.size}/$MAX_FOCUS_SUITCASE_APPS)", style = MaterialTheme.typography.labelLarge, color = ColorMuted, fontWeight = FontWeight.SemiBold)
        Text("Up to 3 study apps + Phone. Everything else (including Home, Settings, Recents & Shade) is hard-locked with DND on.",
            style = MaterialTheme.typography.bodySmall, color = ColorMuted)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(allowed.toList(), key = { it }) { pkg ->
                PickChip("${labelOf(pkg)}  \u2715", true, ColorAccent) { allowed = allowed - pkg }
            }
            item { PickChip(if (allowed.isEmpty()) "+ Pick apps" else "+ Add / change", false, ColorPrimary) { picking = true } }
        }
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Strict mode (Always on)", style = MaterialTheme.typography.labelLarge, color = ColorText, fontWeight = FontWeight.SemiBold)
            Text("No giving up, no Home escape, Settings & Shade blocked. Only your 3 picked apps + Phone work until the timer ends.",
                style = MaterialTheme.typography.bodySmall, color = ColorMuted)
        }
    }

    val reward = bonus + (selected?.let { baseReward(it.difficulty) } ?: 0)
    Text(
        "Everything but your picked apps is locked \u00b7 finish for +$reward\uD83E\uDE99" + if (selected != null) " and the quest completes" else "",
        style = MaterialTheme.typography.bodySmall, color = ColorMuted,
    )

    if (picking) {
        FocusAppPicker(installed = installed, selected = allowed,
            onDismiss = { picking = false }, onConfirm = { allowed = it; picking = false })
    }
    // v204: asked twice, so a session is never started by mistake
    if (confirm == 1) {
        val names = if (allowed.isEmpty()) "no apps picked" else allowed.map { labelOf(it) }.sorted().joinToString(", ")
        AlertDialog(
            onDismissRequest = { confirm = 0 },
            modifier = Modifier.grayWindow(),
            containerColor = ColorSurface,
            title = { Text("Start $shownMin min focus?", color = ColorText, fontWeight = FontWeight.Bold) },
            text = { Text("Locked for $shownMin min: every app except $names. Do Not Disturb turns on." + if (strict) " Strict mode: you can't give up." else "", color = ColorMuted) },
            confirmButton = { TextButton(onClick = { confirm = 2 }) { Text("Yes, continue", color = ColorPrimary, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { confirm = 0 }) { Text("Cancel", color = ColorMuted) } },
        )
    }
    if (confirm == 2) {
        AlertDialog(
            onDismissRequest = { confirm = 0 },
            modifier = Modifier.grayWindow(),
            containerColor = ColorSurface,
            title = { Text("Commit for $shownMin minutes?", color = ColorText, fontWeight = FontWeight.Bold) },
            text = {
                Text("Last check. The apps can't be changed once it starts." +
                    if (strict) " Strict mode is on: no giving up, and turning accessibility off breaks the session (penalty, no reward)." else if (penalty > 0) " Giving up after the first minute costs $penalty coins and gives no reward." else " Giving up gives no reward.",
                    color = ColorMuted)
            },
            confirmButton = {
                TextButton(onClick = { confirm = 0; onStart(durationMs, selected, allowed, strict) }) {
                    Text("Commit and start", color = ColorPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { confirm = 0 }) { Text("Go back", color = ColorMuted) } },
        )
    }

    Button(
        onClick = { confirm = 1 },
        modifier = Modifier.fillMaxWidth().height(54.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ColorPrimary, contentColor = ColorOnPrimary),
        shape = RoundedCornerShape(50),
    ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("Start ${shownMin} min focus", fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
    OutlinedButton(
        onClick = { onStartTest(durationMs, allowed) },
        modifier = Modifier.fillMaxWidth().height(46.dp),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = ColorPrimary),
    ) {
        Text("Test Focus (real lock + free Give Up)", fontWeight = FontWeight.SemiBold)
    }
}

/** v204: pick the apps this Focus session needs (writing: WhatsApp, Telegram, a music app). */
@Composable
private fun FocusAppPicker(installed: List<InstalledApp>, selected: Set<String>, onDismiss: () -> Unit, onConfirm: (Set<String>) -> Unit) {
    var sel by remember { mutableStateOf(selected) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.grayWindow(),
        containerColor = ColorSurface,
        title = { Text("Apps for this session (${sel.size}/$MAX_FOCUS_SUITCASE_APPS)", color = ColorText, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(Modifier.height(350.dp)) {
                items(installed, key = { it.pkg }) { app ->
                    val picked = app.pkg in sel
                    val canPick = picked || sel.size < MAX_FOCUS_SUITCASE_APPS
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = canPick) {
                            sel = if (picked) sel - app.pkg else (sel + app.pkg).take(MAX_FOCUS_SUITCASE_APPS).toSet()
                        }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Checkbox(checked = picked, enabled = canPick, onCheckedChange = { checked ->
                            sel = if (checked && sel.size < MAX_FOCUS_SUITCASE_APPS) sel + app.pkg else sel - app.pkg
                        }, colors = CheckboxDefaults.colors(checkedColor = ColorPrimary))
                        Text(app.label, color = if (canPick) ColorText else ColorMuted, style = MaterialTheme.typography.bodyMedium)
                    }
                    HorizontalDivider(color = ColorDivider, thickness = 0.5.dp)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(sel) }) { Text("Done", color = ColorPrimary, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = ColorMuted) } },
    )
}

/** Background sound for the session: Off, Rain, Brown, Pink or White noise. */
@Composable
private fun AmbientPicker(choice: String, onPick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("\uD83D\uDD0A Background sound", style = MaterialTheme.typography.labelLarge, color = ColorMuted, fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(com.krishna.questblock.util.Sounds.AMBIENTS) { (key, label) ->
                PickChip(label, choice == key, ColorPrimary) { onPick(key) }
            }
        }
    }
}

@Composable
private fun RoundStep(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape)
            .background(if (enabled) ColorSurfaceHigh else ColorSurfaceHigh.copy(0.4f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 22.sp, fontWeight = FontWeight.Bold,
            color = if (enabled) ColorText else ColorMuted)
    }
}

// ── Today strip + recent sessions ────────────────────────────────────────────
@Composable
private fun TodayStrip(logs: List<FocusLog>, now: Long) {
    val dayStart = startOfToday(now)
    val today = logs.filter { it.startedAt >= dayStart }
    val minutes = today.sumOf { it.minutes }
    val sessions = today.count { it.completed }
    val best = logs.filter { it.completed }.maxOfOrNull { it.minutes } ?: 0
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StripCell("Today", "$minutes min", Modifier.weight(1f))
        StripCell("Sessions", "$sessions", Modifier.weight(1f))
        StripCell("Best", "$best min", Modifier.weight(1f))
    }
}

@Composable
private fun StripCell(label: String, value: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(ColorCard).border(1.dp, ColorPrimary.copy(0.22f), RoundedCornerShape(14.dp)).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ColorText)
        Text(label, style = MaterialTheme.typography.labelSmall, color = ColorMuted)
    }
}

@Composable
private fun RecentSessions(logs: List<FocusLog>) {
    if (logs.isEmpty()) {
        Text("Your finished sessions will show up here.", style = MaterialTheme.typography.bodySmall, color = ColorMuted)
        return
    }
    val sdf = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Recent sessions", style = MaterialTheme.typography.labelLarge, color = ColorMuted, fontWeight = FontWeight.SemiBold)
        logs.take(5).forEach { l ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ColorCard).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(if (l.completed) "\u2705" else "\u23F9\uFE0F", fontSize = 18.sp)
                Column(Modifier.weight(1f)) {
                    Text(l.questTitle.ifBlank { "Quick focus" }, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = ColorText)
                    Text(sdf.format(java.util.Date(l.startedAt)), style = MaterialTheme.typography.bodySmall, color = ColorMuted)
                }
                Text("${l.minutes} min", style = MaterialTheme.typography.labelLarge,
                    color = if (l.completed) ColorPrimary else ColorMuted, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PickChip(text: String, selected: Boolean, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(20.dp))
            .background(if (selected) color.copy(0.2f) else ColorSurfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .widthIn(max = 200.dp),
    ) {
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = if (selected) color else ColorMuted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ActiveFocus(
    remainingMs: Long,
    pickedPkgs: List<String>,
    installed: List<InstalledApp>,
    isTest: Boolean,
    onGiveUpTest: () -> Unit,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val focusPrefs = remember { Prefs(ctx) }
    fun labelOf(pkg: String) = installed.find { it.pkg == pkg }?.label ?: runCatching {
        ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var resumeTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val dialerPkg = remember {
        runCatching { ctx.getSystemService(android.telecom.TelecomManager::class.java)?.defaultDialerPackage }.getOrNull()
    }
    val studyApps = remember(pickedPkgs, dialerPkg) { pickedPkgs.filter { it != dialerPkg } }
    val targetStudyPkg = remember(studyApps, resumeTick) {
        focusPrefs.focusLastStudyPkg.takeIf { it.isNotBlank() && it in studyApps } ?: studyApps.firstOrNull()
    }

    var redirectSec by remember(resumeTick) { mutableIntStateOf(5) }
    LaunchedEffect(resumeTick, targetStudyPkg) {
        redirectSec = 5
        for (s in 5 downTo 1) {
            redirectSec = s
            delay(1_000L)
        }
        redirectSec = 0
        if (targetStudyPkg != null) {
            focusPrefs.focusLastStudyPkg = targetStudyPkg
            runCatching {
                ctx.packageManager.getLaunchIntentForPackage(targetStudyPkg)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ?.let { ctx.startActivity(it) }
            }
        } else {
            com.krishna.questblock.service.BlockerAccessibilityService.lockScreen()
        }
    }

    ThroneFocusPage(
        badgeText = (if (isTest) "TEST FOCUS" else "FOCUS ACTIVE") + " · " + com.krishna.questblock.data.fmtLeft(remainingMs),
        redirectSec = redirectSec,
        redirectTargetLabel = targetStudyPkg?.let { labelOf(it) },
        typingTrigger = resumeTick,
        studyLabels = studyApps.map { it to labelOf(it) },
        activeStudyKey = targetStudyPkg,
        onOpenStudy = { pkg ->
            focusPrefs.focusLastStudyPkg = pkg
            runCatching {
                ctx.packageManager.getLaunchIntentForPackage(pkg)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ?.let { ctx.startActivity(it) }
            }
        },
        onOpenPhone = {
            runCatching {
                val launch = dialerPkg?.let { ctx.packageManager.getLaunchIntentForPackage(it) }
                if (launch != null) ctx.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                else ctx.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        },
        onLockScreen = { com.krishna.questblock.service.BlockerAccessibilityService.lockScreen() },
        isTest = isTest,
        onGiveUpTest = onGiveUpTest,
    )
}

/**
 * v312: Full-page themed typewriter Throne screen (no Pomodoro ring).
 * Used for both real Active Focus sessions and full-page Theme effects previews.
 */
@Composable
fun ThroneFocusPage(
    badgeText: String,
    redirectSec: Int,
    redirectTargetLabel: String?,
    typingTrigger: Int,
    studyLabels: List<Pair<String, String>>,
    activeStudyKey: String?,
    onOpenStudy: (String) -> Unit,
    onOpenPhone: () -> Unit,
    onLockScreen: () -> Unit,
    isTest: Boolean = false,
    onGiveUpTest: (() -> Unit)? = null,
    isPreview: Boolean = false,
    onReplayPreview: (() -> Unit)? = null,
    onClosePreview: (() -> Unit)? = null,
) {
    val fullQuote = "Ohh babes, you got onto the wrong destination.\nGo and see yourself on your throne."
    var typedCount by remember(typingTrigger) { mutableIntStateOf(0) }
    var cursorOn by remember { mutableStateOf(true) }

    LaunchedEffect(typingTrigger) {
        typedCount = 0
        for (i in 1..fullQuote.length) {
            typedCount = i
            val ch = fullQuote[i - 1]
            delay(when (ch) {
                '.', ',' -> 140L
                '\n' -> 220L
                else -> 32L
            })
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(460L)
            cursorOn = !cursorOn
        }
    }

    val shownText = fullQuote.substring(0, typedCount.coerceIn(0, fullQuote.length))
    val cursorSuffix = if (cursorOn) "|" else " "

    Box(
        Modifier
            .fillMaxSize()
            .background(ColorBg)
            .let { if (AnyFx.on) it.fxBackground() else it }
            .padding(horizontal = 24.dp, vertical = 28.dp),
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ColorCard)
                    .border(1.dp, ColorPrimary.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 7.dp),
            ) {
                Text(
                    badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = ColorPrimary,
                    letterSpacing = 1.sp,
                )
            }

            Column(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(
                    "WRONG DESTINATION",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = ColorPrimary,
                    letterSpacing = 3.sp,
                )

                Text(
                    text = shownText + cursorSuffix,
                    fontSize = 27.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Black,
                    color = ColorText,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 130.dp),
                )

                Column(
                    Modifier.fillMaxWidth(0.86f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LinearProgressIndicator(
                        progress = { (redirectSec / 5f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                        color = ColorPrimary,
                        trackColor = ColorSurfaceHigh,
                    )
                    Text(
                        if (redirectTargetLabel != null) "Returning to $redirectTargetLabel in ${redirectSec}s"
                        else "Turning off screen in ${redirectSec}s",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ColorMuted,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }

            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) {
                    items(studyLabels, key = { it.first }) { (pkg, label) ->
                        PickChip(label, pkg == activeStudyKey, ColorPrimary) { onOpenStudy(pkg) }
                    }
                    item {
                        PickChip("Phone", false, ColorAccent) { onOpenPhone() }
                    }
                }

                OutlinedButton(
                    onClick = onLockScreen,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ColorMuted),
                    shape = RoundedCornerShape(50),
                ) {
                    Text("Turn off screen now", fontWeight = FontWeight.SemiBold)
                }

                if (isTest && onGiveUpTest != null) {
                    Button(
                        onClick = onGiveUpTest,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ColorDanger, contentColor = ColorOnPrimary),
                    ) {
                        Text("Give Up (Test Mode — Free)", fontWeight = FontWeight.Bold)
                    }
                }

                if (isPreview) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (onReplayPreview != null) {
                            OutlinedButton(
                                onClick = onReplayPreview,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) { Text("Replay 5s", fontWeight = FontWeight.SemiBold) }
                        }
                        if (onClosePreview != null) {
                            Button(
                                onClick = onClosePreview,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ColorPrimary, contentColor = ColorOnPrimary),
                            ) { Text("Close preview", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakCard(leftMs: Long, long: Boolean, onSkip: () -> Unit) {
    val sec = (leftMs / 1000).coerceAtLeast(0)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ColorAccent.copy(alpha = 0.14f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("\u2615", fontSize = 26.sp)
        Column(Modifier.weight(1f)) {
            Text(if (long) "Long break" else "Short break",
                fontWeight = FontWeight.Bold, color = ColorAccent)
            Text("%02d:%02d left \u00b7 stretch, drink water, no phone".format(sec / 60, sec % 60),
                style = MaterialTheme.typography.bodySmall, color = ColorText)
        }
        TextButton(onClick = onSkip) { Text("Skip", color = ColorMuted, fontWeight = FontWeight.Bold) }
    }
}
// ── Focus streak, score and break nudge ──────────────────────────────────────
@Composable
private fun FocusStats(logs: List<FocusLog>, now: Long) {
    val todayNo = dayNumber(now)
    val doneDays = logs.filter { it.completed }.map { dayNumber(it.startedAt) }.toSet()
    var streak = 0
    var d = if (todayNo in doneDays) todayNo else todayNo - 1
    while (d in doneDays) { streak++; d-- }
    val recent = logs.filter { it.startedAt >= now - 14 * 86_400_000L }
    val score = if (recent.isEmpty()) 0 else {
        val rate = recent.count { it.completed }.toDouble() / recent.size
        val mins = recent.filter { it.completed }.sumOf { it.minutes }
        (rate * 60 + minOf(40.0, mins * 40.0 / 300.0)).toInt().coerceIn(0, 100)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StripCell("Focus streak", "$streak d", Modifier.weight(1f))
        StripCell("Focus score", "$score", Modifier.weight(1f))
        StripCell("Focus XP", "+1 / 5 min", Modifier.weight(1f))
    }
}

@Composable
private fun BreakCard(leftMs: Long, long: Boolean, onSkip: () -> Unit) {
    val sec = (leftMs / 1000).coerceAtLeast(0)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ColorAccent.copy(alpha = 0.14f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("\u2615", fontSize = 26.sp)
        Column(Modifier.weight(1f)) {
            Text(if (long) "Long break" else "Short break",
                fontWeight = FontWeight.Bold, color = ColorAccent)
            Text("%02d:%02d left \u00b7 stretch, drink water, no phone".format(sec / 60, sec % 60),
                style = MaterialTheme.typography.bodySmall, color = ColorText)
        }
        TextButton(onClick = onSkip) { Text("Skip", color = ColorMuted, fontWeight = FontWeight.Bold) }
    }
}
