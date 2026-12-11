package neth.iecal.questphone.app.screens.etc

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import neth.iecal.questphone.app.theme.LocalCustomTheme
import neth.iecal.questphone.backed.repositories.UserRepository
import nethical.questphone.core.core.utils.QuestLinkHooks
import nethical.questphone.core.core.utils.UnifiedAllowedApp
import java.util.Locale
import javax.inject.Inject

enum class PomodoroPhase { WORK, SHORT_BREAK, LONG_BREAK }

@HiltViewModel
class FocusTimerViewModel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
    val userRepository: UserRepository
) : ViewModel() {

    private val _phase = MutableStateFlow(PomodoroPhase.WORK)
    val phase = _phase.asStateFlow()

    private val _secondsLeft = MutableStateFlow(0)
    val secondsLeft = _secondsLeft.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning = _isRunning.asStateFlow()

    private val _sessionCount = MutableStateFlow(0)
    val sessionCount = _sessionCount.asStateFlow()

    private val _coinsEarned = MutableStateFlow(0)
    val coinsEarned = _coinsEarned.asStateFlow()

    private val _installedApps = MutableStateFlow<List<UnifiedAllowedApp>>(emptyList())
    val installedApps = _installedApps.asStateFlow()

    private var timerJob: Job? = null

    init {
        resetTimer()
        loadInstalledApps()
    }

    private fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val pm = appContext.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = runCatching {
                pm.queryIntentActivities(intent, 0)
                    .map {
                        UnifiedAllowedApp(
                            packageName = it.activityInfo.packageName,
                            label = it.loadLabel(pm).toString()
                        )
                    }
                    .filter { it.packageName != appContext.packageName }
                    .distinctBy { it.packageName }
                    .sortedBy { it.label.lowercase(Locale.US) }
            }.getOrDefault(emptyList())
            _installedApps.value = list
        }
    }

    private fun totalSeconds(): Int {
        val u = userRepository.userInfo
        return when (_phase.value) {
            PomodoroPhase.WORK -> u.pomodoroWorkMinutes * 60
            PomodoroPhase.SHORT_BREAK -> u.pomodoroBreakMinutes * 60
            PomodoroPhase.LONG_BREAK -> u.pomodoroBreakMinutes * 60 * 3
        }
    }

    fun selectPhase(newPhase: PomodoroPhase) {
        timerJob?.cancel()
        _isRunning.value = false
        _phase.value = newPhase
        _secondsLeft.value = totalSeconds()
    }

    fun resetTimer() {
        timerJob?.cancel()
        _isRunning.value = false
        _secondsLeft.value = totalSeconds()
    }

    fun toggleTimer() {
        if (_isRunning.value) {
            timerJob?.cancel()
            _isRunning.value = false
        } else {
            _isRunning.value = true
            timerJob = viewModelScope.launch {
                while (_secondsLeft.value > 0) {
                    delay(1000)
                    _secondsLeft.value--
                }
                onPhaseComplete()
            }
        }
    }

    private fun onPhaseComplete() {
        _isRunning.value = false
        if (_phase.value == PomodoroPhase.WORK) {
            val reward = userRepository.userInfo.pomodoroCoinReward
            userRepository.addCoins(reward)
            _coinsEarned.value += reward
            _sessionCount.value++
            FocusSessionStore.save(
                appContext,
                FocusSession(
                    startMs = System.currentTimeMillis() - totalSeconds() * 1000L,
                    durationMs = totalSeconds() * 1000L,
                    coinsEarned = reward,
                    phase = "WORK"
                )
            )
            _phase.value = if (_sessionCount.value % 4 == 0) PomodoroPhase.LONG_BREAK
            else PomodoroPhase.SHORT_BREAK
        } else {
            _phase.value = PomodoroPhase.WORK
        }
        resetTimer()
    }

    fun skipPhase() {
        timerJob?.cancel()
        onPhaseComplete()
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusTimerScreen(
    navController: NavController,
    vm: FocusTimerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val snap by QuestLinkHooks.unifiedState.collectAsState()
    val installedApps by vm.installedApps.collectAsState()
    val phase by vm.phase.collectAsState()
    val secondsLeft by vm.secondsLeft.collectAsState()
    val isRunning by vm.isRunning.collectAsState()
    val sessionCount by vm.sessionCount.collectAsState()
    val coinsEarned by vm.coinsEarned.collectAsState()

    val colors = MaterialTheme.colorScheme
    val labels = LocalCustomTheme.current.labels
    val u = vm.userRepository.userInfo

    LaunchedEffect(Unit) { QuestLinkHooks.refreshUnified() }

    // 1-second live clock for QuestBlock DeepFocus countdown
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(snap.focusModeUntil) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val qbRemainingMs = (snap.focusModeUntil - nowMs).coerceAtLeast(0L)
    val isQbFocusActive = snap.linked && qbRemainingMs > 0L

    // DeepFocus Quest-style Back Blocker: stop Back navigation while strict focus is active
    BackHandler(enabled = isQbFocusActive) {
        Toast.makeText(
            context,
            "DeepFocus Lock active. Finish session or use End Session Early.",
            Toast.LENGTH_SHORT
        ).show()
    }

    var useDeepFocusTab by remember(snap.linked) { mutableStateOf(snap.linked) }
    var selectedDurationMin by remember { mutableIntStateOf(25) }
    var selectedAllowedPkgs by remember(snap.focusAllowedApps) {
        mutableStateOf(snap.focusAllowedApps.map { it.packageName }.toSet())
    }
    var showAppPicker by remember { mutableStateOf(false) }
    var showEndConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isQbFocusActive) "DeepFocus Lock Active" else labels.focus,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onBackground
                        )
                        Text(
                            text = if (isQbFocusActive) {
                                "Strict Mode · Back Locked · Only Allowed Apps"
                            } else if (snap.linked) {
                                "Today: ${snap.focusMinToday}m · Bonus: +${snap.focusBonusCoins} coins"
                            } else {
                                "Session ${sessionCount + 1} · +${u.pomodoroCoinReward} ${labels.currency.lowercase()}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (!isQbFocusActive) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.onBackground
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = "Locked",
                                tint = colors.primary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        containerColor = colors.background
    ) { padding ->
        if (isQbFocusActive) {
            // =========================================================================
            // ACTIVE DEEPFOCUS QUEST-STYLE LOCKDOWN VIEW
            // =========================================================================
            val totalDurMs = snap.focusDurationMs.coerceAtLeast(qbRemainingMs).coerceAtLeast(60_000L)
            val progress = (1f - (qbRemainingMs.toFloat() / totalDurMs.toFloat())).coerceIn(0f, 1f)
            val animProgress by animateFloatAsState(progress, tween(450), label = "qbFocusProg")
            val totalSec = (qbRemainingMs / 1000L).toInt()
            val hrs = totalSec / 3600
            val mins = (totalSec % 3600) / 60
            val secs = totalSec % 60
            val timeText = if (hrs > 0) {
                String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
            } else {
                String.format(Locale.US, "%02d:%02d", mins, secs)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Status pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "STRICT DEEPFOCUS · BACK BUTTON LOCKED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                // DeepFocus Countdown Ring
                Box(
                    modifier = Modifier.size(230.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 14.dp.toPx()
                        drawArc(
                            color = colors.surfaceVariant,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = colors.primary,
                            startAngle = -90f,
                            sweepAngle = 360f * animProgress,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = timeText,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "REMAINING",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            letterSpacing = 1.4.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "+${snap.focusBonusCoins} coins on finish",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // DeepFocus Allowed Apps Launcher (ONLY open the apps wanted)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "ALLOWED APPS (FOCUS SUITCASE)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary,
                            letterSpacing = 0.9.sp
                        )
                        Text(
                            text = "Tap an allowed study app to open it. All other apps remain hard-blocked by QuestBlock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )

                        if (snap.focusAllowedApps.isEmpty()) {
                            Text(
                                text = "No extra apps allowed in this session. Pure distraction-free focus.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                snap.focusAllowedApps.forEach { app ->
                                    FilledTonalButton(
                                        onClick = {
                                            val launch = context.packageManager.getLaunchIntentForPackage(app.packageName)
                                            if (launch != null) {
                                                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                context.startActivity(launch)
                                            } else {
                                                Toast.makeText(context, "Cannot launch ${app.label}", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = app.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { showEndConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("End DeepFocus Session Early", fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            // =========================================================================
            // IDLE VIEW: DEEPFOCUS LOCK SETUP (QUESTBLOCK MIRROR) + POMODORO
            // =========================================================================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (snap.linked) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.outline.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(true to "DeepFocus Lock", false to "Pomodoro").forEach { (isDeep, title) ->
                            val selected = useDeepFocusTab == isDeep
                            Surface(
                                onClick = { useDeepFocusTab = isDeep },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) colors.primary else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimary else colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (snap.linked && useDeepFocusTab) {
                    // Summary metrics row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val totalH = snap.focusTotalMin / 60
                        val totalM = snap.focusTotalMin % 60
                        FocusStatBox("Today", "${snap.focusMinToday}m", Modifier.weight(1f))
                        FocusStatBox("All Time", "${totalH}h ${totalM}m", Modifier.weight(1f))
                        FocusStatBox("Bonus", "+${snap.focusBonusCoins}c", Modifier.weight(1f))
                    }

                    // Duration Selector
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceContainerLow,
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "SESSION DURATION",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary,
                                letterSpacing = 0.9.sp
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(15, 25, 45, 60, 90, 120).forEach { min ->
                                    FilterChip(
                                        selected = selectedDurationMin == min,
                                        onClick = { selectedDurationMin = min },
                                        label = { Text("${min}m", fontWeight = FontWeight.SemiBold) }
                                    )
                                }
                            }
                        }
                    }

                    // Allowed Apps (Focus Suitcase - Max 3)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceContainerLow,
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ALLOWED APPS (${selectedAllowedPkgs.size}/3)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primary,
                                    letterSpacing = 0.9.sp
                                )
                                TextButton(onClick = { showAppPicker = true }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pick Apps")
                                }
                            }
                            Text(
                                text = "Only these apps can be opened during DeepFocus. Back navigation and all other apps are blocked.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            if (selectedAllowedPkgs.isEmpty()) {
                                Text(
                                    text = "None selected (strict zero-app lockdown).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            } else {
                                val labelMap = remember(installedApps, snap.focusAllowedApps) {
                                    (installedApps + snap.focusAllowedApps).associate { it.packageName to it.label }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    selectedAllowedPkgs.forEach { pkg ->
                                        InputChip(
                                            selected = true,
                                            onClick = {
                                                val updated = selectedAllowedPkgs - pkg
                                                selectedAllowedPkgs = updated
                                                QuestLinkHooks.setFocusAllowedApps(updated)
                                            },
                                            label = { Text(labelMap[pkg] ?: pkg.substringAfterLast('.')) },
                                            trailingIcon = {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Remove",
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            QuestLinkHooks.startFocusWithApps(
                                durationMs = selectedDurationMin * 60_000L,
                                allowedPkgs = selectedAllowedPkgs,
                                strict = true
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Start DeepFocus Lock (${selectedDurationMin}m)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    // Classic Pomodoro Timer View
                    val workMins = u.pomodoroWorkMinutes
                    val breakMins = u.pomodoroBreakMinutes
                    val totalSecs = when (phase) {
                        PomodoroPhase.WORK -> workMins * 60
                        PomodoroPhase.SHORT_BREAK -> breakMins * 60
                        PomodoroPhase.LONG_BREAK -> breakMins * 60 * 3
                    }.coerceAtLeast(1)
                    val progress = (secondsLeft.toFloat() / totalSecs).coerceIn(0f, 1f)
                    val animProgress by animateFloatAsState(progress, tween(450), label = "focusProgress")
                    val phaseColor = when (phase) {
                        PomodoroPhase.WORK -> colors.primary
                        PomodoroPhase.SHORT_BREAK -> colors.tertiary
                        PomodoroPhase.LONG_BREAK -> colors.secondary
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.outline.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            PomodoroPhase.WORK to "Focus",
                            PomodoroPhase.SHORT_BREAK to "Short Break",
                            PomodoroPhase.LONG_BREAK to "Long Break"
                        ).forEach { (itemPhase, text) ->
                            val selected = phase == itemPhase
                            Surface(
                                onClick = { vm.selectPhase(itemPhase) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) phaseColor else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimary else colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.size(210.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 12.dp.toPx()
                            drawArc(
                                color = colors.surfaceVariant,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = phaseColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animProgress,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val m = secondsLeft / 60
                            val s = secondsLeft % 60
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", m, s),
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onBackground
                            )
                            Text(
                                text = "Earned: +$coinsEarned coins",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { vm.toggleTimer() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(if (isRunning) "Pause" else "Start", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { vm.resetTimer() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }
        }
    }

    // Allowed Apps Picker Dialog (max 3 apps)
    if (showAppPicker) {
        var query by remember { mutableStateOf("") }
        val filtered = remember(installedApps, query) {
            if (query.isBlank()) installedApps
            else installedApps.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            title = { Text("Pick Allowed Focus Apps (max 3)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search installed apps...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            val picked = app.packageName in selectedAllowedPkgs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val updated = if (picked) {
                                            selectedAllowedPkgs - app.packageName
                                        } else if (selectedAllowedPkgs.size < 3) {
                                            selectedAllowedPkgs + app.packageName
                                        } else {
                                            Toast.makeText(context, "Max 3 allowed apps in Focus Suitcase", Toast.LENGTH_SHORT).show()
                                            selectedAllowedPkgs
                                        }
                                        selectedAllowedPkgs = updated
                                        QuestLinkHooks.setFocusAllowedApps(updated)
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (picked) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = colors.primary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppPicker = false }) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Early Exit Confirmation Dialog
    if (showEndConfirm) {
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            title = { Text("End DeepFocus Early?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Stopping before the timer ends forfeits your +${snap.focusBonusCoins} coin completion bonus and may apply your early-exit penalty.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndConfirm = false
                        QuestLinkHooks.abandonFocus()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error)
                ) {
                    Text("End Session")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndConfirm = false }) {
                    Text("Stay Focused")
                }
            }
        )
    }
}

@Composable
private fun FocusStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
            Text(label, fontSize = 11.sp, color = colors.onSurfaceVariant)
        }
    }
}
