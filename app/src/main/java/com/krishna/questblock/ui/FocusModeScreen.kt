@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.krishna.questblock.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.net.Uri
import android.telecom.TelecomManager
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.krishna.questblock.data.*
import com.krishna.questblock.util.Haptics
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// ── Blockit Industrial Minimalist Palette (Teenage Engineering x Mirko Dimartino) ──
internal val BlockitBg        = Color(0xFF0A0A0B)
internal val BlockitSurface   = Color(0xFF131316)
internal val BlockitCard      = Color(0xFF1A1A1E)
internal val BlockitElevated  = Color(0xFF232328)
internal val BlockitBorder    = Color(0xFF2C2C32)
internal val BlockitText      = Color(0xFFF4F4F6)
internal val BlockitMuted     = Color(0xFF8A8A93)
internal val BlockitOrange    = Color(0xFFFF5500)
internal val BlockitOrangeDim = Color(0x26FF5500)
internal val BlockitGreen     = Color(0xFF22C55E)

private val QUICK_DURATIONS = listOf(25, 45, 60, 90, 120, 180)
private const val MIN_BLOCK_MIN = 5
private const val MAX_BLOCK_MIN = 360

@HiltViewModel
class FocusViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val repo: GameRepository,
) : ViewModel() {
    val player = repo.player.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Player())
    val tasks  = repo.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val logs   = repo.focusLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init { settle() }

    fun bonus(): Int = repo.focusBonus()
    fun breakUntil(): Long = repo.breakUntil()
    fun keepAwake(): Boolean = repo.keepScreenAwakeInFocus()
    fun breakIsLong(): Boolean = repo.breakIsLong()
    fun skipBreak() = repo.skipBreak()
    fun allowed(): List<String> = repo.focusAllowed().take(MAX_FOCUS_SUITCASE_APPS)
    fun strictDefault(): Boolean = true
    fun strict(): Boolean = true

    /** Always starts a Blockit-strict session with at most 3 suitcase study apps (+ Phone). */
    fun start(durationMs: Long, quest: TaskEntity?, allowed: List<String>) = viewModelScope.launch {
        val capped = allowed.filter { it.isNotBlank() }.distinct().take(MAX_FOCUS_SUITCASE_APPS).toSet()
        repo.setFocusAllowed(capped)
        repo.setFocusStrict(true)
        repo.startFocus(durationMs, quest)
    }

    private val _installed = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installed = _installed.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val pm = ctx.packageManager
            val dialer = runCatching { ctx.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull()
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            _installed.value = pm.queryIntentActivities(intent, 0)
                .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
                .filter { it.pkg != ctx.packageName && it.pkg != dialer }
                .distinctBy { it.pkg }
                .sortedBy { it.label.lowercase() }
        }
    }

    fun end() = viewModelScope.launch { repo.abandonFocus() }
    fun penalty(): Int = repo.focusPenalty()
    fun settle() = viewModelScope.launch { repo.settleFocus() }
}

/** Loads a crisp Bitmap icon for a package name, or null if unavailable. */
@Composable
internal fun rememberAppIcon(pkg: String): ImageBitmap? {
    val ctx = LocalContext.current
    return remember(pkg) {
        if (pkg.isBlank()) null
        else runCatching {
            val d = ctx.packageManager.getApplicationIcon(pkg)
            val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, 96, 96)
            d.draw(AndroidCanvas(bmp))
            bmp.asImageBitmap()
        }.getOrNull()
    }
}

/** Launches a packed suitcase app safely. */
internal fun launchSuitcaseApp(ctx: Context, pkg: String) {
    runCatching {
        ctx.packageManager.getLaunchIntentForPackage(pkg)?.let { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
        }
    }
}

/** Launches the device's default Phone / Dialer app. */
internal fun launchPhoneApp(ctx: Context) {
    runCatching {
        val dialer = ctx.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        val launch = dialer?.let { ctx.packageManager.getLaunchIntentForPackage(it) }
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(launch)
        } else {
            ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

internal fun cleanAmbientLabel(raw: String): String =
    raw.replace(Regex("[^A-Za-z0-9 ]"), "").trim().uppercase(Locale.ROOT).ifBlank { "SOUND" }

internal fun formatBlockCountdown(ms: Long): String {
    val totalSec = ((ms + 999L) / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

internal fun formatDurationHuman(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "$m MIN"
        m == 0 -> "${h}H"
        else   -> "${h}H ${m}M"
    }
}

@Composable
fun FocusModeScreen(vm: FocusViewModel = hiltViewModel()) {
    val player by vm.player.collectAsStateWithLifecycle()
    val tasks  by vm.tasks.collectAsStateWithLifecycle()
    val logs   by vm.logs.collectAsStateWithLifecycle()
    val installed by vm.installed.collectAsStateWithLifecycle()

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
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
    LaunchedEffect(player.focusModeUntil, running) {
        if (player.focusModeUntil > 0L && !running) vm.settle()
    }

    val view = LocalView.current
    val awake = running && vm.keepAwake()
    DisposableEffect(awake) {
        view.keepScreenOn = awake
        onDispose { view.keepScreenOn = false }
    }

    var ambChoice by remember { mutableStateOf(com.krishna.questblock.util.Sounds.ambient) }
    LaunchedEffect(running, player.focusModeUntil, ambChoice) {
        if (running) com.krishna.questblock.util.Sounds.startAmbient(player.focusModeUntil)
        else { com.krishna.questblock.util.Sounds.stopAmbient(); ambChoice = "off" }
    }

    val timerQuests = tasks.filter { it.isTimerQuest && it.isAvailableNow(now) }
    val activeQuest = timerQuests.firstOrNull { it.id == player.focusQuestId }
        ?: tasks.firstOrNull { it.id == player.focusQuestId && player.focusQuestId > 0 }

    if (running) {
        BlockitActiveLock(
            remainingMs = remaining,
            totalMs = player.focusTotalMs,
            endsAtMs = player.focusModeUntil,
            questTitle = activeQuest?.title,
            suitcasePkgs = vm.allowed(),
            installed = installed,
            ambChoice = ambChoice,
            onPickAmbient = {
                Haptics.tick()
                ambChoice = it
                com.krishna.questblock.util.Sounds.ambient = it
            },
        )
    } else {
        BlockitSetupScreen(
            now = now,
            logs = logs,
            timerQuests = timerQuests,
            bonus = vm.bonus(),
            breakLeftMs = (vm.breakUntil() - now).coerceAtLeast(0L),
            breakIsLong = vm.breakIsLong(),
            onSkipBreak = { vm.skipBreak() },
            installed = installed,
            initialAllowed = remember { vm.allowed() },
            onStart = { dur, quest, picked ->
                ambChoice = "off"
                Haptics.event("chime")
                vm.start(dur, quest, picked)
            },
        )
    }
}

// ── ACTIVE LOCK SCREEN (BLOCKIT MONOLITH) ────────────────────────────────────
@Composable
private fun BlockitActiveLock(
    remainingMs: Long,
    totalMs: Long,
    endsAtMs: Long,
    questTitle: String?,
    suitcasePkgs: List<String>,
    installed: List<InstalledApp>,
    ambChoice: String,
    onPickAmbient: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val frac = if (totalMs > 0L) (remainingMs.toFloat() / totalMs).coerceIn(0f, 1f) else 0f
    val endFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val unlockLabel = remember(endsAtMs) { endFormat.format(Date(endsAtMs)) }
    val pulse by rememberInfiniteTransition(label = "led").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "led_alpha",
    )

    fun labelOf(pkg: String): String =
        installed.find { it.pkg == pkg }?.label
            ?: runCatching {
                ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg)

    Column(
        Modifier
            .fillMaxSize()
            .background(BlockitBg)
            .systemBarsPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // ── Top Hardware Status Bar ──
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(BlockitOrange.copy(alpha = pulse))
                )
                Text(
                    "SESSION LOCKED",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.6.sp,
                    color = BlockitText,
                )
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(BlockitOrangeDim)
                    .border(1.dp, BlockitOrange.copy(0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    "STRICT · NO EXIT",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = BlockitOrange,
                )
            }
        }

        // ── Center Precision Radial Analog Gauge ──
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!questTitle.isNullOrBlank()) {
                Text(
                    questTitle.uppercase(Locale.ROOT),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.4.sp,
                    color = BlockitOrange,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(276.dp),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerR = size.minDimension / 2f - 6.dp.toPx()
                    val tickCount = 60
                    val litTicks = (frac * tickCount).roundToInt().coerceIn(0, tickCount)
                    for (i in 0 until tickCount) {
                        val angleDeg = -90.0 + (i * 360.0 / tickCount)
                        val rad = angleDeg * PI / 180.0
                        val isMajor = i % 5 == 0
                        val tickLen = if (isMajor) 16.dp.toPx() else 9.dp.toPx()
                        val innerR = outerR - tickLen
                        val isLit = i < litTicks
                        val start = Offset(cx + (innerR * cos(rad)).toFloat(), cy + (innerR * sin(rad)).toFloat())
                        val end = Offset(cx + (outerR * cos(rad)).toFloat(), cy + (outerR * sin(rad)).toFloat())
                        drawLine(
                            color = if (isLit) BlockitOrange else BlockitBorder,
                            start = start,
                            end = end,
                            strokeWidth = if (isMajor) 3.dp.toPx() else 1.8.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                    // Inner subtle hardware ring
                    drawCircle(
                        color = BlockitSurface,
                        radius = outerR - 26.dp.toPx(),
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = BlockitBorder,
                        radius = outerR - 26.dp.toPx(),
                        center = Offset(cx, cy),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        formatBlockCountdown(remainingMs),
                        fontFamily = FontFamily.Monospace,
                        fontSize = if (remainingMs >= 3_600_000L) 38.sp else 52.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp,
                        color = BlockitText,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "UNLOCKS AT $unlockLabel",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 1.1.sp,
                        color = BlockitMuted,
                    )
                }
            }

            // Minimalist Ambient Audio Strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                items(com.krishna.questblock.util.Sounds.AMBIENTS) { (key, rawLabel) ->
                    val sel = ambChoice == key
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) BlockitOrange else BlockitSurface)
                            .border(1.dp, if (sel) BlockitOrange else BlockitBorder, RoundedCornerShape(8.dp))
                            .clickable { onPickAmbient(key) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            cleanAmbientLabel(rawLabel),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = if (sel) BlockitBg else BlockitMuted,
                        )
                    }
                }
            }
        }

        // ── Bottom Suitcase Dock: 3 Study Apps + 1 Phone App ──
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(BlockitSurface)
                    .border(1.dp, BlockitBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "SUITCASE · ALLOWED ONLY",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        color = BlockitMuted,
                    )
                    Text(
                        "${suitcasePkgs.size}/3 APPS + PHONE",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        color = BlockitOrange,
                    )
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (slot in 0 until MAX_FOCUS_SUITCASE_APPS) {
                        val pkg = suitcasePkgs.getOrNull(slot)
                        SuitcaseDockTile(
                            slotCode = "0${slot + 1}",
                            pkg = pkg,
                            label = if (pkg != null) labelOf(pkg) else "EMPTY",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (pkg != null) {
                                    Haptics.tick()
                                    launchSuitcaseApp(ctx, pkg)
                                }
                            },
                        )
                    }

                    // Hairline divider before Phone slot
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(54.dp)
                            .background(BlockitBorder)
                    )

                    // Dedicated 1 Phone App Dock Tile
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BlockitOrangeDim)
                            .border(1.dp, BlockitOrange.copy(0.7f), RoundedCornerShape(14.dp))
                            .clickable {
                                Haptics.tick()
                                launchPhoneApp(ctx)
                            }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(BlockitOrange),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.Call,
                                contentDescription = "Phone",
                                tint = BlockitBg,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            "PHONE",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp,
                            color = BlockitOrange,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = BlockitMuted,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "STUDY LOCK ACTIVE · FINISH TIMER TO UNLOCK PHONE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 0.9.sp,
                    color = BlockitMuted,
                )
            }
        }
    }
}

@Composable
internal fun SuitcaseDockTile(
    slotCode: String,
    pkg: String?,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val icon = rememberAppIcon(pkg.orEmpty())
    val active = pkg != null
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) BlockitCard else BlockitBg)
            .border(1.dp, if (active) BlockitBorder else BlockitBorder.copy(0.45f), RoundedCornerShape(14.dp))
            .clickable(enabled = active, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (active) BlockitElevated else BlockitSurface),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Image(
                    icon,
                    contentDescription = label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(3.dp),
                )
            } else {
                Text(
                    if (active) label.take(2).uppercase(Locale.ROOT) else slotCode,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (active) BlockitText else BlockitMuted.copy(0.55f),
                )
            }
        }
        Text(
            label.uppercase(Locale.ROOT),
            fontFamily = FontFamily.Monospace,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            fontSize = 9.sp,
            color = if (active) BlockitText else BlockitMuted.copy(0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ── SETUP SCREEN (ANALOG WHEEL + 3-APP SUITCASE + TOWER) ─────────────────────
@Composable
private fun BlockitSetupScreen(
    now: Long,
    logs: List<FocusLog>,
    timerQuests: List<TaskEntity>,
    bonus: Int,
    breakLeftMs: Long,
    breakIsLong: Boolean,
    onSkipBreak: () -> Unit,
    installed: List<InstalledApp>,
    initialAllowed: List<String>,
    onStart: (Long, TaskEntity?, List<String>) -> Unit,
) {
    var minutes by remember { mutableIntStateOf(60) }
    var suitcase by remember { mutableStateOf(initialAllowed.take(MAX_FOCUS_SUITCASE_APPS)) }
    var picking by remember { mutableStateOf(false) }
    var confirmStep by remember { mutableIntStateOf(0) }
    var quest by remember { mutableStateOf<TaskEntity?>(null) }

    val selected = quest?.let { q -> timerQuests.firstOrNull { it.id == q.id } }
    val durationMs = if (selected != null) {
        (selected.timerDurationMs.takeIf { it > 0L } ?: 60 * 60_000L)
    } else {
        minutes * 60_000L
    }
    val shownMin = (durationMs / 60_000L).toInt().coerceAtLeast(1)
    val endFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val endTimeStr = endFormat.format(Date(now + durationMs))

    val doneDays = remember(logs) { logs.filter { it.completed }.map { dayNumber(it.startedAt) }.toSet() }
    val towerFloors = doneDays.size

    fun labelOf(pkg: String): String = installed.find { it.pkg == pkg }?.label ?: pkg

    Column(
        Modifier
            .fillMaxSize()
            .background(BlockitBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ── Header: BLOCKIT // FOCUS + Tower Badge ──
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    "BLOCKIT // FOCUS",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    letterSpacing = 1.6.sp,
                    color = BlockitText,
                )
                Text(
                    "HARDCORE STUDY LOCKDOWN",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp,
                    color = BlockitOrange,
                )
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(BlockitSurface)
                    .border(1.dp, BlockitBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Mini geometric Focus Tower bars
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.height(16.dp),
                ) {
                    val lit = towerFloors.coerceIn(0, 4)
                    listOf(6.dp, 9.dp, 12.dp, 16.dp).forEachIndexed { idx, h ->
                        Box(
                            Modifier
                                .width(3.dp)
                                .height(h)
                                .clip(RoundedCornerShape(1.dp))
                                .background(if (idx < lit) BlockitOrange else BlockitBorder)
                        )
                    }
                }
                Column {
                    Text(
                        "TOWER",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        letterSpacing = 1.sp,
                        color = BlockitMuted,
                    )
                    Text(
                        "FL $towerFloors",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = BlockitText,
                    )
                }
            }
        }

        if (breakLeftMs > 0L) {
            val sec = (breakLeftMs / 1000L).coerceAtLeast(0L)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BlockitSurface)
                    .border(1.dp, BlockitOrange.copy(0.45f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        if (breakIsLong) "LONG BREAK" else "SHORT BREAK",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        color = BlockitOrange,
                    )
                    Text(
                        "%02d:%02d LEFT · REST EYES, NO SCROLLING".format(sec / 60, sec % 60),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = BlockitMuted,
                    )
                }
                TextButton(onClick = onSkipBreak) {
                    Text("SKIP", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = BlockitText)
                }
            }
        }

        // ── Analog Wheel Timer Module ──
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(BlockitSurface)
                .border(1.dp, BlockitBorder, RoundedCornerShape(20.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "DURATION DIAL",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp,
                    color = BlockitMuted,
                )
                Text(
                    "ENDS $endTimeStr",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    color = BlockitOrange,
                )
            }

            // Big Readout + Stepper Buttons
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HardwareStepButton(
                    symbol = "-",
                    enabled = selected == null && minutes > MIN_BLOCK_MIN,
                    onClick = {
                        Haptics.tick()
                        minutes = (minutes - 5).coerceAtLeast(MIN_BLOCK_MIN)
                    },
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        formatDurationHuman(shownMin),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 44.sp,
                        letterSpacing = 1.sp,
                        color = BlockitText,
                    )
                    Text(
                        if (selected != null) "LINKED QUEST TIMER" else "DRAG WHEEL OR TAP PRESET",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        color = BlockitMuted,
                    )
                }
                HardwareStepButton(
                    symbol = "+",
                    enabled = selected == null && minutes < MAX_BLOCK_MIN,
                    onClick = {
                        Haptics.tick()
                        minutes = (minutes + 5).coerceAtMost(MAX_BLOCK_MIN)
                    },
                )
            }

            // Tactile Analog Wheel Ruler (Teenage Engineering / Blockit style)
            if (selected == null) {
                AnalogWheelSelector(
                    minutes = minutes,
                    onMinutesChange = { next ->
                        if (next != minutes) {
                            Haptics.tick()
                            minutes = next
                        }
                    },
                )

                // Quick Duration Presets
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    QUICK_DURATIONS.forEach { m ->
                        val sel = minutes == m
                        Box(
                            Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) BlockitOrange else BlockitCard)
                                .border(1.dp, if (sel) BlockitOrange else BlockitBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    Haptics.tick()
                                    minutes = m
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (m >= 60 && m % 60 == 0) "${m / 60}H" else "${m}M",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (sel) BlockitBg else BlockitMuted,
                            )
                        }
                    }
                }
            }
        }

        // ── THE SUITCASE: Strictly 3 Study Apps + 1 Phone App ──
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(BlockitSurface)
                .border(1.dp, BlockitBorder, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "THE SUITCASE",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        letterSpacing = 1.4.sp,
                        color = BlockitText,
                    )
                    Text(
                        "MAX 3 STUDY APPS + 1 PHONE APP",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp,
                        color = BlockitMuted,
                    )
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(BlockitCard)
                        .border(1.dp, BlockitOrange.copy(0.6f), RoundedCornerShape(8.dp))
                        .clickable {
                            Haptics.tick()
                            picking = true
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        "PACK (${suitcase.size}/3)",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        color = BlockitOrange,
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (slot in 0 until MAX_FOCUS_SUITCASE_APPS) {
                    val pkg = suitcase.getOrNull(slot)
                    SuitcaseSetupSlot(
                        slotIndex = slot + 1,
                        pkg = pkg,
                        label = if (pkg != null) labelOf(pkg) else "ADD APP",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            Haptics.tick()
                            picking = true
                        },
                        onRemove = {
                            if (pkg != null) {
                                Haptics.tick()
                                suitcase = suitcase.filterNot { it == pkg }
                            }
                        },
                    )
                }

                // 4th bay: Locked-in Phone app
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(BlockitOrangeDim)
                        .border(1.dp, BlockitOrange.copy(0.65f), RoundedCornerShape(14.dp))
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BlockitOrange),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Call,
                            contentDescription = "Phone",
                            tint = BlockitBg,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        "PHONE",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = BlockitOrange,
                        maxLines = 1,
                    )
                    Text(
                        "ALWAYS",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        color = BlockitOrange.copy(0.75f),
                    )
                }
            }
        }

        // ── Optional Timer Quest Link ──
        if (timerQuests.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "LINK TIMER QUEST (OPTIONAL)",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = BlockitMuted,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        HardwareChip("QUICK LOCK", selected == null) { quest = null }
                    }
                    items(timerQuests, key = { it.id }) { t ->
                        HardwareChip(t.title.uppercase(Locale.ROOT), selected?.id == t.id) { quest = t }
                    }
                }
            }
        }

        // ── Hardcore Rules Plate ──
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(BlockitCard)
                .border(1.dp, BlockitBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = BlockitOrange, modifier = Modifier.size(13.dp))
                Text(
                    "ULTRA-STRICT STUDY LOCKDOWN",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = BlockitText,
                )
            }
            Text(
                "NO GIVE-UP · NO PAUSE · HOME, RECENTS, SETTINGS & SHADE BLOCKED · DND ON · FINISH FOR +${bonus + (selected?.let { baseReward(it.difficulty) } ?: 0)} COINS",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                lineHeight = 14.sp,
                color = BlockitMuted,
            )
        }

        // ── Primary Blockit Orange Lock Trigger ──
        Button(
            onClick = {
                Haptics.tick()
                confirmStep = 1
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BlockitOrange, contentColor = BlockitBg),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "LOCK PHONE FOR ${formatDurationHuman(shownMin)}",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                letterSpacing = 1.2.sp,
            )
        }

        // ── Telemetry Strip & Recent Sessions ──
        BlockitTelemetry(logs = logs, now = now, towerFloors = towerFloors)
        BlockitRecentSessions(logs = logs)
        Spacer(Modifier.height(12.dp))
    }

    // ── Suitcase Picker Dialog (Max 3 Apps) ──
    if (picking) {
        SuitcasePickerDialog(
            installed = installed,
            initialSelected = suitcase,
            onDismiss = { picking = false },
            onConfirm = { picked ->
                suitcase = picked.take(MAX_FOCUS_SUITCASE_APPS)
                picking = false
            },
        )
    }

    // ── 2-Step Irreversible Commit Confirmation ──
    if (confirmStep == 1) {
        val names = if (suitcase.isEmpty()) "Phone only (0 study apps)"
        else suitcase.joinToString(", ") { labelOf(it) } + " + Phone"
        AlertDialog(
            onDismissRequest = { confirmStep = 0 },
            containerColor = BlockitSurface,
            title = {
                Text(
                    "LOCK PHONE FOR ${formatDurationHuman(shownMin)}?",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    color = BlockitText,
                )
            },
            text = {
                Text(
                    "Allowed suitcase: $names.\n\nEverything else — including Home screen, Settings, Recents, and Notification Shade — will be hard-locked until $endTimeStr.",
                    color = BlockitMuted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { Haptics.tick(); confirmStep = 2 }) {
                    Text("CONTINUE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = BlockitOrange)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmStep = 0 }) {
                    Text("CANCEL", fontFamily = FontFamily.Monospace, color = BlockitMuted)
                }
            },
        )
    }

    if (confirmStep == 2) {
        AlertDialog(
            onDismissRequest = { confirmStep = 0 },
            containerColor = BlockitSurface,
            title = {
                Text(
                    "FINAL LOCK · NO ESCAPE",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    color = BlockitOrange,
                )
            },
            text = {
                Text(
                    "Once locked, there is NO give-up button, NO pause, and NO editing your 3 suitcase apps until the timer hits 00:00.\n\nReady to study?",
                    color = BlockitMuted,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmStep = 0
                        onStart(durationMs, selected, suitcase)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BlockitOrange, contentColor = BlockitBg),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("LOCK NOW", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmStep = 0 }) {
                    Text("GO BACK", fontFamily = FontFamily.Monospace, color = BlockitMuted)
                }
            },
        )
    }
}

// ── Tactile Horizontal Analog Wheel Selector ─────────────────────────────────
@Composable
private fun AnalogWheelSelector(
    minutes: Int,
    onMinutesChange: (Int) -> Unit,
) {
    val currentMinutes by rememberUpdatedState(minutes)
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(BlockitBg)
            .border(1.dp, BlockitBorder, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { dragAccum = 0f },
                    onDragCancel = { dragAccum = 0f },
                ) { _, dragAmount ->
                    dragAccum -= dragAmount
                    val pxPerStep = 22f
                    val steps = (dragAccum / pxPerStep).toInt()
                    if (steps != 0) {
                        dragAccum -= steps * pxPerStep
                        val next = (currentMinutes + steps * 5).coerceIn(MIN_BLOCK_MIN, MAX_BLOCK_MIN)
                        onMinutesChange(next)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
            val midX = size.width / 2f
            val midY = size.height / 2f
            val stepPx = 11.dp.toPx()
            val visibleRange = 18 // ticks left & right of center
            val centerTick = minutes / 5

            for (offset in -visibleRange..visibleRange) {
                val tickIdx = centerTick + offset
                val tickMin = tickIdx * 5
                if (tickMin < MIN_BLOCK_MIN || tickMin > MAX_BLOCK_MIN) continue
                val x = midX + offset * stepPx
                if (x < 0f || x > size.width) continue
                val distFrac = (kotlin.math.abs(offset).toFloat() / visibleRange).coerceIn(0f, 1f)
                val alpha = (1f - distFrac * 0.78f).coerceIn(0.15f, 1f)
                val isMajor = tickMin % 30 == 0
                val isMid = tickMin % 15 == 0
                val halfH = when {
                    isMajor -> 17.dp.toPx()
                    isMid   -> 12.dp.toPx()
                    else    -> 7.dp.toPx()
                }
                drawLine(
                    color = (if (offset == 0) BlockitOrange else BlockitMuted).copy(alpha = alpha),
                    start = Offset(x, midY - halfH),
                    end = Offset(x, midY + halfH),
                    strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Fixed Signal Orange center needle
            drawLine(
                color = BlockitOrange,
                start = Offset(midX, 5.dp.toPx()),
                end = Offset(midX, size.height - 5.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = BlockitOrange,
                radius = 3.5.dp.toPx(),
                center = Offset(midX, 6.dp.toPx()),
            )
        }
    }
}

@Composable
private fun HardwareStepButton(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) BlockitCard else BlockitBg)
            .border(1.dp, if (enabled) BlockitBorder else BlockitBorder.copy(0.4f), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            symbol,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = if (enabled) BlockitText else BlockitMuted.copy(0.4f),
        )
    }
}

@Composable
private fun SuitcaseSetupSlot(
    slotIndex: Int,
    pkg: String?,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val icon = rememberAppIcon(pkg.orEmpty())
    val filled = pkg != null
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (filled) BlockitCard else BlockitBg)
            .border(1.dp, if (filled) BlockitBorder else BlockitBorder.copy(0.55f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
        if (filled) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(BlockitElevated)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Close, contentDescription = "Remove", tint = BlockitMuted, modifier = Modifier.size(11.dp))
            }
        }
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (filled) BlockitElevated else BlockitSurface),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) {
                    Image(icon, contentDescription = label, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(3.dp))
                } else {
                    Icon(Icons.Default.Add, contentDescription = "Add", tint = BlockitMuted, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                label.uppercase(Locale.ROOT),
                fontFamily = FontFamily.Monospace,
                fontWeight = if (filled) FontWeight.Bold else FontWeight.Normal,
                fontSize = 9.sp,
                color = if (filled) BlockitText else BlockitMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "0$slotIndex",
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                color = BlockitMuted.copy(0.7f),
            )
        }
    }
}

@Composable
private fun HardwareChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) BlockitOrangeDim else BlockitSurface)
            .border(1.dp, if (selected) BlockitOrange else BlockitBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .widthIn(max = 200.dp),
    ) {
        Text(
            text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            color = if (selected) BlockitOrange else BlockitMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ── Suitcase Picker Dialog (Hard-Capped at 3 Study Apps + Search) ────────────
@Composable
private fun SuitcasePickerDialog(
    installed: List<InstalledApp>,
    initialSelected: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit,
) {
    var sel by remember { mutableStateOf(initialSelected.take(MAX_FOCUS_SUITCASE_APPS)) }
    var query by remember { mutableStateOf("") }
    val filtered = remember(installed, query) {
        if (query.isBlank()) installed
        else installed.filter { it.label.contains(query, ignoreCase = true) || it.pkg.contains(query, ignoreCase = true) }
    }
    val full = sel.size >= MAX_FOCUS_SUITCASE_APPS

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BlockitSurface,
        title = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "PACK SUITCASE",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    color = BlockitText,
                )
                Box(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (full) BlockitOrange else BlockitCard)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        "${sel.size} / $MAX_FOCUS_SUITCASE_APPS",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (full) BlockitBg else BlockitOrange,
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Pick up to 3 study apps. Phone dialer is always allowed as slot 4.",
                    fontSize = 12.sp,
                    color = BlockitMuted,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Search apps...", fontSize = 13.sp, color = BlockitMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = BlockitMuted, modifier = Modifier.size(18.dp)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BlockitOrange,
                        unfocusedBorderColor = BlockitBorder,
                        focusedTextColor = BlockitText,
                        unfocusedTextColor = BlockitText,
                        cursorColor = BlockitOrange,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.height(310.dp)) {
                    items(filtered, key = { it.pkg }) { app ->
                        val picked = app.pkg in sel
                        val canPick = picked || sel.size < MAX_FOCUS_SUITCASE_APPS
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (picked) {
                                        Haptics.tick()
                                        sel = sel - app.pkg
                                    } else if (canPick) {
                                        Haptics.tick()
                                        sel = sel + app.pkg
                                    } else {
                                        Haptics.event("alarm")
                                    }
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (picked) BlockitOrange else BlockitCard)
                                    .border(1.dp, if (picked) BlockitOrange else BlockitBorder, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (picked) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = BlockitBg, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                app.label,
                                color = if (canPick) BlockitText else BlockitMuted.copy(0.45f),
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        HorizontalDivider(color = BlockitBorder.copy(0.5f), thickness = 0.5.dp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(sel) },
                colors = ButtonDefaults.buttonColors(containerColor = BlockitOrange, contentColor = BlockitBg),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text("SAVE SUITCASE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 12.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", fontFamily = FontFamily.Monospace, color = BlockitMuted)
            }
        },
    )
}

// ── Telemetry & Recent Blocks ────────────────────────────────────────────────
@Composable
private fun BlockitTelemetry(logs: List<FocusLog>, now: Long, towerFloors: Int) {
    val dayStart = startOfToday(now)
    val today = logs.filter { it.startedAt >= dayStart }
    val minutes = today.sumOf { it.minutes }
    val best = logs.filter { it.completed }.maxOfOrNull { it.minutes } ?: 0

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TelemetryCell("TODAY", "${minutes}M", Modifier.weight(1f))
        TelemetryCell("TOWER", "FL $towerFloors", Modifier.weight(1f), accent = true)
        TelemetryCell("BEST", "${best}M", Modifier.weight(1f))
    }
}

@Composable
private fun TelemetryCell(label: String, value: String, modifier: Modifier, accent: Boolean = false) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(BlockitSurface)
            .border(1.dp, if (accent) BlockitOrange.copy(0.45f) else BlockitBorder, RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            value,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
            color = if (accent) BlockitOrange else BlockitText,
        )
        Text(
            label,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            letterSpacing = 1.2.sp,
            color = BlockitMuted,
        )
    }
}

@Composable
private fun BlockitRecentSessions(logs: List<FocusLog>) {
    if (logs.isEmpty()) {
        Text(
            "NO COMPLETED BLOCKS YET",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 1.2.sp,
            color = BlockitMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
        return
    }
    val sdf = remember { SimpleDateFormat("dd MMM · hh:mm a", Locale.getDefault()) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "RECENT BLOCKS",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp,
            color = BlockitMuted,
        )
        logs.take(5).forEach { l ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BlockitSurface)
                    .border(1.dp, BlockitBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (l.completed) BlockitGreen else BlockitMuted)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        l.questTitle.ifBlank { "STRICT STUDY BLOCK" }.uppercase(Locale.ROOT),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = BlockitText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        sdf.format(Date(l.startedAt)),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = BlockitMuted,
                    )
                }
                Text(
                    "${l.minutes}M",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    color = if (l.completed) BlockitOrange else BlockitMuted,
                )
            }
        }
    }
}
