package com.krishna.questblock.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.Drawable
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.krishna.questblock.data.BlockedApp
import com.krishna.questblock.data.FocusLog
import com.krishna.questblock.data.GameRepository
import com.krishna.questblock.data.LauncherAppEntry
import com.krishna.questblock.data.LauncherStore
import com.krishna.questblock.data.Player
import com.krishna.questblock.data.TaskEntity
import com.krishna.questblock.data.baseReward
import com.krishna.questblock.data.dayNumber
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val QhBg = Color(0xFF06070B)
private val QhSurface = Color(0xFF0E1118)
private val QhSurfaceGlass = Color(0xCC121620)
private val QhBorder = Color(0xFF1E2432)
private val QhText = Color(0xFFF3F5FA)
private val QhMuted = Color(0xFF8A93A6)
private val QhAmber = Color(0xFFF59E0B)
private val QhEmerald = Color(0xFF10B981)
private val QhCyan = Color(0xFF38BDF8)
private val QhDanger = Color(0xFFEF4444)

@HiltViewModel
class QuestHomeViewModel @Inject constructor(
    private val repo: GameRepository,
) : ViewModel() {
    val player: StateFlow<Player> = repo.player.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        Player(),
    )
    val tasks: StateFlow<List<TaskEntity>> = repo.tasks.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )
    val focusLogs: StateFlow<List<FocusLog>> = repo.focusLogs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )
    val blockedApps: StateFlow<List<BlockedApp>> = repo.blockedApps.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    fun completeTask(task: TaskEntity) = viewModelScope.launch {
        repo.completeTask(task)
    }

    fun startQuickFocus(task: TaskEntity, minutes: Int = 25, onStarted: () -> Unit) = viewModelScope.launch {
        val dur = if (task.timerDurationMs > 0L) task.timerDurationMs else minutes * 60_000L
        repo.startFocus(dur, task)
        onStarted()
    }
}

@Composable
fun QuestHomeScreen(
    onOpenQuestBlockRoute: (String) -> Unit,
    vm: QuestHomeViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val player by vm.player.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val focusLogs by vm.focusLogs.collectAsStateWithLifecycle()
    val blockedApps by vm.blockedApps.collectAsStateWithLifecycle()

    var config by remember { mutableStateOf(LauncherStore.loadConfig(ctx)) }
    var installedApps by remember { mutableStateOf<List<LauncherAppEntry>>(emptyList()) }
    var showDrawer by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                config = LauncherStore.loadConfig(ctx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        installedApps = withContext(Dispatchers.IO) { LauncherStore.loadLaunchableApps(ctx) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    BackHandler(enabled = true) {
        if (showDrawer) showDrawer = false
    }

    val todayDay = remember(nowMs) { dayNumber(nowMs) }
    val todayFocusMin = remember(focusLogs, todayDay) {
        focusLogs.filter { dayNumber(it.startedAt) == todayDay }.sumOf { it.minutes }
    }
    val activeQuests = remember(tasks) {
        tasks.filter { !it.done }.sortedWith(compareByDescending<TaskEntity> { it.priority }.thenBy { it.createdAt })
    }
    val doneTodayCount = remember(tasks, todayDay) {
        tasks.count { it.done && it.completedAt != null && dayNumber(it.completedAt) == todayDay }
    }
    val focusRemainingMs = (player.focusModeUntil - nowMs).coerceAtLeast(0L)
    val dialProgress = if (config.dailyGoalTargetMin > 0) {
        (todayFocusMin.toFloat() / config.dailyGoalTargetMin.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val blockedMap = remember(blockedApps) { blockedApps.associateBy { it.packageName } }
    val appMap = remember(installedApps) { installedApps.associateBy { it.packageName } }

    val timePattern = if (config.use24HourClock) "HH:mm" else "hh:mm"
    val timeText = remember(nowMs / 1000L, timePattern) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(nowMs))
    }
    val dateText = remember(nowMs / 60_000L) {
        SimpleDateFormat("EEEE · MMM d", Locale.getDefault()).format(Date(nowMs)).uppercase(Locale.getDefault())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(QhBg),
    ) {
        if (config.showGridBg) {
            OledGridBackdrop(modifier = Modifier.fillMaxSize())
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(
                    start = 18.dp,
                    end = if (config.showQuickRail) 72.dp else 18.dp,
                    top = 12.dp,
                    bottom = 86.dp,
                )
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top HUD bar: Brand + Streak + Coins + QuestHome Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudMetricPill(
                        label = "${player.streak}d",
                        accent = QhAmber,
                        icon = Icons.Default.Bolt,
                        onClick = { onOpenQuestBlockRoute("streak") },
                    )
                    HudMetricPill(
                        label = "${player.coins}",
                        accent = QhEmerald,
                        icon = Icons.Default.Shield,
                        onClick = { onOpenQuestBlockRoute("coins") },
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(QhSurfaceGlass)
                        .border(1.dp, QhBorder, CircleShape)
                        .clickable { onOpenQuestBlockRoute("quest_home_settings") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "QuestHome Settings",
                        tint = QhMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Geometric Clock Header
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = timeText,
                    color = QhText,
                    fontSize = 62.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = (-2).sp,
                )
                Text(
                    text = dateText,
                    color = QhMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp,
                )
            }

            // Active Focus Banner (if Focus Mode is running)
            if (focusRemainingMs > 0L) {
                val mins = (focusRemainingMs / 60_000L).toInt()
                val secs = ((focusRemainingMs % 60_000L) / 1000L).toInt()
                val countdown = String.format(Locale.US, "%02d:%02d", mins, secs)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(QhEmerald.copy(alpha = 0.14f))
                        .border(1.dp, QhEmerald.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable { onOpenQuestBlockRoute("focus") }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = QhEmerald,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "FOCUS ACTIVE",
                            color = QhEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                        )
                    }
                    Text(
                        text = countdown,
                        color = QhText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }

            // 60-Tick Radial Daily Goal Dial
            if (config.showDailyDial) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DailyGoalRadialDial(
                        progress = dialProgress,
                        focusMin = todayFocusMin,
                        targetMin = config.dailyGoalTargetMin,
                        doneToday = doneTodayCount,
                        onClick = { onOpenQuestBlockRoute("focus") },
                    )
                }
            }

            // Today's Quests Frosted Card
            if (config.showQuestsOnHome) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(QhSurfaceGlass)
                        .border(1.dp, QhBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "TODAY'S QUESTS",
                            color = QhMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                        )
                        Text(
                            text = "${activeQuests.size} OPEN",
                            color = QhEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.clickable { onOpenQuestBlockRoute("quests") },
                        )
                    }

                    if (activeQuests.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(QhSurface)
                                .clickable { onOpenQuestBlockRoute("quest_types") }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "All clear. Tap to add a new quest.",
                                color = QhMuted,
                                fontSize = 13.sp,
                            )
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = QhEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        activeQuests.take(5).forEach { task ->
                            QuestHomeRow(
                                task = task,
                                onComplete = {
                                    vm.completeTask(task)
                                    Toast.makeText(ctx, "Completed: ${task.title}", Toast.LENGTH_SHORT).show()
                                },
                                onStartFocus = {
                                    vm.startQuickFocus(task) {
                                        onOpenQuestBlockRoute("focus")
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        // Right-Edge Quick-App Rail
        if (config.showQuickRail) {
            QuickAppRail(
                pinnedPackages = config.pinnedApps,
                appMap = appMap,
                blockedMap = blockedMap,
                nowMs = nowMs,
                onLaunch = { pkg ->
                    if (!LauncherStore.launchApp(ctx, pkg)) {
                        Toast.makeText(ctx, "App not installed", Toast.LENGTH_SHORT).show()
                    }
                },
                onOpenDrawer = { showDrawer = true },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp),
            )
        }

        // Floating Bottom Pill Dock
        FloatingQuestDock(
            onQuests = { onOpenQuestBlockRoute("quests") },
            onFocus = { onOpenQuestBlockRoute("focus") },
            onVault = { onOpenQuestBlockRoute("vault") },
            onDrawer = { showDrawer = true },
            onHub = { onOpenQuestBlockRoute("home") },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        )
    }

    if (showDrawer) {
        AppDrawerDialog(
            apps = installedApps,
            pinnedPackages = config.pinnedApps,
            blockedMap = blockedMap,
            nowMs = nowMs,
            onDismiss = { showDrawer = false },
            onLaunch = { pkg ->
                showDrawer = false
                LauncherStore.launchApp(ctx, pkg)
            },
            onTogglePin = { pkg ->
                val updated = LauncherStore.togglePinnedApp(ctx, pkg)
                config = config.copy(pinnedApps = updated)
                val msg = if (pkg in updated) "Pinned to Quick Rail" else "Removed from Quick Rail"
                Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
            },
        )
    }
}

@Composable
private fun OledGridBackdrop(modifier: Modifier = Modifier) {
    val gridColor = Color(0xFF151A26)
    val glowEmerald = Color(0x1810B981)
    val glowAmber = Color(0x14F59E0B)
    Canvas(modifier = modifier) {
        val step = 28.dp.toPx()
        var x = 0f
        while (x <= size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowEmerald, Color.Transparent),
                center = Offset(size.width * 0.82f, size.height * 0.16f),
                radius = size.width * 0.65f,
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.82f, size.height * 0.16f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowAmber, Color.Transparent),
                center = Offset(size.width * 0.15f, size.height * 0.45f),
                radius = size.width * 0.55f,
            ),
            radius = size.width * 0.55f,
            center = Offset(size.width * 0.15f, size.height * 0.45f),
        )
    }
}

@Composable
private fun HudMetricPill(
    label: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(QhSurfaceGlass)
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            color = QhText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun DailyGoalRadialDial(
    progress: Float,
    focusMin: Int,
    targetMin: Int,
    doneToday: Int,
    onClick: () -> Unit,
) {
    val activeTicks = (progress * 60f).toInt().coerceIn(0, 60)
    val inactiveColor = Color(0xFF1F2636)
    val pct = (progress * 100f).toInt().coerceIn(0, 100)

    Box(
        modifier = Modifier
            .size(192.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f - 6.dp.toPx()
            val innerR = outerR - 14.dp.toPx()
            for (i in 0 until 60) {
                val angleRad = ((-90.0 + i * 6.0) * PI / 180.0).toFloat()
                val cosA = cos(angleRad)
                val sinA = sin(angleRad)
                val start = Offset(center.x + innerR * cosA, center.y + innerR * sinA)
                val end = Offset(center.x + outerR * cosA, center.y + outerR * sinA)
                val isFilled = i < activeTicks
                val tickColor = if (isFilled) {
                    lerp(QhAmber, QhEmerald, i / 59f)
                } else {
                    inactiveColor
                }
                val stroke = if (i % 5 == 0) 3.dp.toPx() else 1.8.dp.toPx()
                drawLine(
                    color = tickColor,
                    start = start,
                    end = end,
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "DAILY GOAL",
                color = QhMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$pct%",
                color = QhText,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = "${focusMin}m / ${targetMin}m · $doneToday done",
                color = QhEmerald,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun QuestHomeRow(
    task: TaskEntity,
    onComplete: () -> Unit,
    onStartFocus: () -> Unit,
) {
    val reward = baseReward(task.difficulty)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(QhSurface)
            .border(1.dp, QhBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(1.5.dp, QhEmerald, CircleShape)
                .clickable(onClick = onComplete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Complete quest",
                tint = QhEmerald.copy(alpha = 0.55f),
                modifier = Modifier.size(14.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                color = QhText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${task.category} · +$reward coins",
                color = QhMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(QhEmerald.copy(alpha = 0.14f))
                .clickable(onClick = onStartFocus),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Focus on quest",
                tint = QhEmerald,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun QuickAppRail(
    pinnedPackages: List<String>,
    appMap: Map<String, LauncherAppEntry>,
    blockedMap: Map<String, BlockedApp>,
    nowMs: Long,
    onLaunch: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(QhSurfaceGlass)
            .border(1.dp, QhBorder, RoundedCornerShape(24.dp))
            .padding(vertical = 10.dp, horizontal = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        pinnedPackages.forEach { pkg ->
            val label = appMap[pkg]?.label ?: pkg.substringAfterLast('.')
            val blocked = blockedMap[pkg]
            val isLocked = blocked != null && !blocked.isStudyApp && blocked.unlockedUntil <= nowMs
            val iconBitmap = rememberAppIconBitmap(ctx, pkg)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(QhSurface)
                    .border(
                        width = 1.dp,
                        color = if (isLocked) QhDanger.copy(alpha = 0.7f) else QhBorder,
                        shape = CircleShape,
                    )
                    .clickable { onLaunch(pkg) },
                contentAlignment = Alignment.Center,
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = label,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape),
                    )
                } else {
                    Text(
                        text = label.take(1).uppercase(Locale.getDefault()),
                        color = QhText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(QhEmerald.copy(alpha = 0.16f))
                .border(1.dp, QhEmerald.copy(alpha = 0.5f), CircleShape)
                .clickable(onClick = onOpenDrawer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Apps,
                contentDescription = "All Apps",
                tint = QhEmerald,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun FloatingQuestDock(
    onQuests: () -> Unit,
    onFocus: () -> Unit,
    onVault: () -> Unit,
    onDrawer: () -> Unit,
    onHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(QhSurfaceGlass)
            .border(1.dp, QhBorder, RoundedCornerShape(28.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DockItem(icon = Icons.Default.CheckCircle, label = "Quests", accent = QhCyan, onClick = onQuests)
        DockItem(icon = Icons.Default.Timer, label = "Focus", accent = QhEmerald, onClick = onFocus)
        DockItem(icon = Icons.Default.Lock, label = "Vault", accent = QhAmber, onClick = onVault)
        DockItem(icon = Icons.Default.Apps, label = "Apps", accent = QhText, onClick = onDrawer)
        DockItem(icon = Icons.Default.Shield, label = "Hub", accent = QhEmerald, onClick = onHub)
    }
}

@Composable
private fun DockItem(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            color = QhMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun AppDrawerDialog(
    apps: List<LauncherAppEntry>,
    pinnedPackages: List<String>,
    blockedMap: Map<String, BlockedApp>,
    nowMs: Long,
    onDismiss: () -> Unit,
    onLaunch: (String) -> Unit,
    onTogglePin: (String) -> Unit,
) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 28.dp),
            shape = RoundedCornerShape(22.dp),
            color = QhBg,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, QhBorder, RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "APP DRAWER (${filtered.size})",
                        color = QhText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = QhMuted)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps...", color = QhMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = QhMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = QhText,
                        unfocusedTextColor = QhText,
                        focusedBorderColor = QhEmerald,
                        unfocusedBorderColor = QhBorder,
                        focusedContainerColor = QhSurface,
                        unfocusedContainerColor = QhSurface,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val blocked = blockedMap[app.packageName]
                        val isLocked = blocked != null && !blocked.isStudyApp && blocked.unlockedUntil <= nowMs
                        val isPinned = app.packageName in pinnedPackages
                        val iconBitmap = rememberAppIconBitmap(ctx, app.packageName)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(QhSurface)
                                .border(1.dp, QhBorder, RoundedCornerShape(12.dp))
                                .clickable { onLaunch(app.packageName) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (iconBitmap != null) {
                                Image(
                                    bitmap = iconBitmap,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(QhBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = app.label.take(1).uppercase(Locale.getDefault()),
                                        color = QhText,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    color = QhText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val statusText = when {
                                    blocked?.isStudyApp == true -> "Study app"
                                    isLocked -> "Locked in Vault"
                                    blocked != null -> "Temporarily unlocked"
                                    else -> app.packageName
                                }
                                Text(
                                    text = statusText,
                                    color = if (isLocked) QhDanger else QhMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            IconButton(
                                onClick = { onTogglePin(app.packageName) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = "Pin to Quick Rail",
                                    tint = if (isPinned) QhEmerald else QhMuted.copy(alpha = 0.5f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberAppIconBitmap(ctx: Context, packageName: String): ImageBitmap? {
    return remember(packageName) {
        runCatching {
            val drawable = ctx.packageManager.getApplicationIcon(packageName)
            drawableToBitmap(drawable).asImageBitmap()
        }.getOrNull()
    }
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    val size = 96
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    drawable.setBounds(0, 0, size, size)
    drawable.draw(canvas)
    return bmp
}
