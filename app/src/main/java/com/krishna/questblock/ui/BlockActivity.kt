package com.krishna.questblock.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.krishna.questblock.data.GameRepository
import com.krishna.questblock.data.Player
import com.krishna.questblock.data.MAX_UNLOCK_BLOCKS
import com.krishna.questblock.data.UnlockResult
import com.krishna.questblock.data.fmtBlocks
import com.krishna.questblock.data.fmtLeft
import com.krishna.questblock.data.lockKeyOf
import com.krishna.questblock.data.pseudoLabel
import com.krishna.questblock.data.unlockCost
import com.krishna.questblock.service.KeepAlive
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BlockViewModel @Inject constructor(private val repo: GameRepository) : ViewModel() {
    val blocked = repo.blockedApps.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val player = repo.player.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Player())

    fun rate(): Int = repo.ratePer5()
    /** Extra percent on unlock prices while "Routine first" is on and today's routine is unfinished. */
    var surcharge by mutableIntStateOf(0)
        private set
    init { viewModelScope.launch { surcharge = repo.routineSurchargePct() } }
    fun siteUnlockedUntil(domain: String): Long = repo.siteUnlockedUntil(domain)
    fun holdSeconds(): Int = repo.holdSeconds()
    fun showQuotes(): Boolean = repo.showQuotes()
    /** onResult(ok, error): error is non-null only when something actually threw, so it can be shown on screen. */
    fun unlock(pkg: String, blocks: Int, onResult: (UnlockResult, String?) -> Unit) {
        viewModelScope.launch {
            runCatching { repo.unlock(pkg, blocks) }
                .onSuccess { onResult(it, null) }
                .onFailure {
                    android.util.Log.e("QuestBlock", "unlock failed", it)
                    onResult(UnlockResult(ok = false), "${it.javaClass.simpleName}: ${it.message}")
                }
        }
    }
}

@AndroidEntryPoint
class BlockActivity : ComponentActivity() {

    private var target by mutableStateOf("")
    /** Bumped on every re-launch so a stale 'paying' / status from an earlier attempt can't freeze the new lock page. */
    private var nonce by mutableIntStateOf(0)
    /** True when the daily fun limit (not an unlock) is why this page is showing. */
    private var funLimit by mutableStateOf(false)
    /** True once we've decided to open the target app — prevents finishAndRemoveTask in onStop. */
    private var launching = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadThemeMode(this)
        SvgIconsMode.load(this)
        com.krishna.questblock.data.SmarterPrefs.ensureLoaded(this)
        val isDefaultHome = isQuestBlockDefaultLauncher(this)
        val initLcd = com.krishna.questblock.data.SmarterPrefs.resolveColors()
        val initLcdBg = if (isDefaultHome) initLcd.bg else ColorBg
        val useDarkBars = if (isDefaultHome) initLcd.isDark else !LightMode
        enableEdgeToEdge(
            statusBarStyle = if (useDarkBars) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = if (useDarkBars) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        target = intent.getStringExtra(EXTRA_PKG).orEmpty()
        funLimit = intent.getBooleanExtra(EXTRA_FUN_LIMIT, false)
        showingFor = target
        com.krishna.questblock.util.DebugLog.d("BlockActivity.onCreate pkg=$target funLimit=$funLimit")
        onBackPressedDispatcher.addCallback(this) { if (target.startsWith("focuslock:")) openQuests() else goHome() }
        window.decorView.setBackgroundColor(android.graphics.Color.argb(
            (initLcdBg.alpha * 255).toInt(),
            (initLcdBg.red * 255).toInt(),
            (initLcdBg.green * 255).toInt(),
            (initLcdBg.blue * 255).toInt(),
        ))
        setContent {
            QuestTheme {
                BlockScreen(
                    pkg = target,
                    nonce = nonce,
                    funLimit = funLimit,
                    onHome = ::goHome,
                    onQuests = ::openQuests,
                    onUnlocked = ::openTarget,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        target = intent.getStringExtra(EXTRA_PKG).orEmpty()
        funLimit = intent.getBooleanExtra(EXTRA_FUN_LIMIT, false)
        showingFor = target
        launching = false
        opened = false
        nonce++
        com.krishna.questblock.util.DebugLog.d("BlockActivity.onNewIntent pkg=$target")
    }

    override fun onResume() {
        super.onResume()
        isForeground = true
        showingFor = target
    }

    override fun onPause() {
        isForeground = false
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        isForeground = false
        // Only self-destruct when we're backgrounded without the user actively launching the target.
        // `launching` is set to true just before we call startActivity so we don't kill ourselves
        // in the same frame. Config changes are excluded via isChangingConfigurations.
        if (!isChangingConfigurations && !isFinishing && !launching) {
            if (showingFor == target) showingFor = ""
            finishAndRemoveTask()
        }
    }

    override fun onDestroy() {
        isForeground = false
        if (showingFor == target) showingFor = ""
        super.onDestroy()
    }

    private fun goHome() {
        // Shorts / Reels lock: go to the app's main screen (home feed), not into Shorts/Reels and not the phone home screen
        if (target.startsWith("short:") || target.startsWith("yt:") || target.startsWith("ytstudy:")) {
            val pkgs = if (target != "short:ig")
                listOf("com.google.android.youtube", "app.revanced.android.youtube", "com.vanced.android.youtube")
            else listOf("com.instagram.android")
            val intent = pkgs.firstNotNullOfOrNull { packageManager.getLaunchIntentForPackage(it) }
            if (intent != null) {
                // CLEAR_TASK restarts the app on its main screen, so it cannot resume inside Shorts/Reels
                runCatching {
                    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                }.onSuccess { launching = true; finishAndRemoveTask(); return }
            }
        }
        // blocked website: send the browser to a neutral page so other sites stay usable
        if (target.startsWith("site:") && browserPkg.isNotEmpty()) {
            runCatching {
                startActivity(
                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com"))
                        .setPackage(browserPkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.onSuccess { finishAndRemoveTask(); return }
        }
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finishAndRemoveTask()
    }

    private fun openQuests() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finishAndRemoveTask()
    }


    private var opened = false

    private fun openTarget() {
        if (opened) return
        opened = true
        launching = true       // ← tell onStop not to destroy us mid-launch
        if (!target.startsWith("site:") && !target.startsWith("short:") && !target.startsWith("yt:")) packageManager.getLaunchIntentForPackage(target)?.let {
            startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        finishAndRemoveTask()
    }

    companion object {
        const val EXTRA_PKG = "target_pkg"
        const val EXTRA_FUN_LIMIT = "fun_limit"
        @Volatile var showingFor: String = ""
        @Volatile var isForeground: Boolean = false
        @Volatile var browserPkg: String = ""
    }
}

private val MOTIVATIONAL_LINES = listOf(
    "Your future self just high-fived you. Keep going.",
    "The reel will wait. Your rank won't climb itself.",
    "Scrolling gives zero XP. Quests give real XP.",
    "Plot twist: you're the main character, not the scroller.",
    "Tiny discipline today, big flex tomorrow.",
    "Close it. Level up instead.",
    "Legends skip the doomscroll.",
    "Boss level is waiting. Your thumb is not the boss.",
    "You didn't come this far to only come this far.",
    "Five focused minutes beat fifty scrolled ones.",
    "Be the person your streak thinks you are.",
    "Future you is cheering from the topper's list.",
)

@Composable
fun BlockScreen(
    pkg: String,
    nonce: Int = 0,
    funLimit: Boolean = false,
    onHome: () -> Unit,
    onQuests: () -> Unit,
    onUnlocked: () -> Unit,
    vm: BlockViewModel = hiltViewModel(),
) {
    if (pkg.startsWith("ytstudy:")) {
        StudyFirstPage(chapter = pkg.removePrefix("ytstudy:"), onHome = onHome, onQuests = onQuests)
        return
    }
    if (pkg.startsWith("focuslock:")) {
        FocusLockPage(pkg = pkg.removePrefix("focuslock:"), onHome = onHome, onQuests = onQuests)
        return
    }
    // Always use SmarterPhone LCD Pay Gate when an app is locked or time limit reaches zero
    val ctx = LocalContext.current
    val blocked by vm.blocked.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val rule = blocked.firstOrNull { it.packageName == pkg }
    val label = remember(pkg) {
        if (pkg.startsWith("site:")) pkg.removePrefix("site:") else if (pkg.startsWith("short:") || pkg.startsWith("yt:")) (pseudoLabel(pkg) ?: pkg) else runCatching {
            ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault(pkg)
    }
    val rate = remember { if (pkg == "yt:fun") com.krishna.questblock.data.YT_FUN_RATE_PER_5 else vm.rate() }
    val holdSteps = remember { vm.holdSeconds() * 10 }
    val quotesOn = remember { vm.showQuotes() }
    // the streak line only appears when there really is a streak
    val quote = remember(pkg, player.streak) {
        val pool = if (player.streak > 0) MOTIVATIONAL_LINES + "Stay locked in. You're on a ${player.streak}-day streak." else MOTIVATIONAL_LINES
        pool.random()
    }

    var blocks by remember { mutableIntStateOf(3) }
    val cost = com.krishna.questblock.data.withSurcharge(unlockCost(blocks, rate, rule), vm.surcharge)
    val canAfford = player.coins >= cost
    val blocksNow by rememberUpdatedState(blocks)
    val costNow by rememberUpdatedState(cost)
    val coinsNow by rememberUpdatedState(player.coins)

    // Hold-to-unlock state
    var holdProgress by remember { mutableFloatStateOf(0f) }
    val animatedHold by animateFloatAsState(
        targetValue = holdProgress,
        animationSpec = tween(durationMillis = 100),
        label = "hold_progress",
    )
    var isHolding by remember { mutableStateOf(false) }
    var paying by remember(pkg, nonce) { mutableStateOf(false) }
    // On-screen status: toasts get hidden on some phones (notifications off), so show everything here.
    var status by remember(pkg, nonce) { mutableStateOf("") }
    val uiScope = rememberCoroutineScope()
    val notifOk = remember { com.krishna.questblock.util.Perms.notificationsOk(ctx) }

    // Already unlocked: exit immediately — single tap scenario covered here too
    val isSite = pkg.startsWith("site:") || pkg.startsWith("short:") || pkg.startsWith("yt:")
    var siteUntil by remember(pkg, nonce) { mutableLongStateOf(if (isSite) vm.siteUnlockedUntil(lockKeyOf(pkg)) else 0L) }
    val unlockedUntil = if (isSite) siteUntil else (rule?.unlockedUntil ?: 0L)
    LaunchedEffect(unlockedUntil) {
        // while we are paying we show the receipt first and exit ourselves
        com.krishna.questblock.util.DebugLog.d("page: pkg=$pkg rule=${rule != null} unlockLeft=${unlockedUntil - System.currentTimeMillis()}ms paying=$paying coins=${player.coins}")
        // No auto-open: the page switches to the "Open now" panel and waits for the user to tap Open.
        if (unlockedUntil > System.currentTimeMillis()) {
            com.krishna.questblock.util.DebugLog.d("page: app is unlocked, waiting for user to tap Open")
            paying = false
        }
    }

    // Live unlock-timer countdown (shown when currently unlocked)
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(unlockedUntil) {
        while (unlockedUntil > System.currentTimeMillis()) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val unlockLeftMs = if (unlockedUntil > nowMs) unlockedUntil - nowMs else 0L
    var lcdStatus by remember(pkg, nonce) { mutableStateOf<String?>(null) }
    com.krishna.questblock.data.SmarterPrefs.ensureLoaded(ctx)
    val lcdColors = com.krishna.questblock.data.SmarterPrefs.resolveColors()

    val useSmarterBlocker = remember(nonce) { isQuestBlockDefaultLauncher(ctx) }
    if (!useSmarterBlocker) {
        // Normal QuestBlock Material 3 blocker when QuestBlock is NOT the default launcher
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ColorBg)
                .systemBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ColorCard, RoundedCornerShape(20.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val m3Icon = remember(pkg) {
                    runCatching {
                        val d = ctx.packageManager.getApplicationIcon(pkg)
                        val w = d.intrinsicWidth.coerceAtLeast(1).coerceAtMost(144)
                        val h = d.intrinsicHeight.coerceAtLeast(1).coerceAtMost(144)
                        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        val cv = Canvas(b)
                        d.setBounds(0, 0, w, h)
                        d.draw(cv)
                        b.asImageBitmap()
                    }.getOrNull()
                }
                if (m3Icon != null) {
                    Image(
                        bitmap = m3Icon,
                        contentDescription = label,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Fit,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Text(
                        text = if (unlockLeftMs == 0L) "APP LOCKED" else "UNLOCKED",
                        color = ColorPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    androidx.compose.material3.Text(
                        text = "· ${player.coins} coins",
                        color = ColorMuted,
                        fontSize = 12.sp,
                    )
                }
                androidx.compose.material3.Text(
                    text = label,
                    color = ColorText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                if (unlockLeftMs == 0L) {
                    if (quotesOn) {
                        androidx.compose.material3.Text(
                            text = quote,
                            color = ColorMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        StepButton("-", blocks > 1) { if (blocks > 1) blocks-- }
                        androidx.compose.material3.Text(
                            text = "${blocks * 5} min · $cost coins",
                            color = ColorText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        StepButton("+", blocks < MAX_UNLOCK_BLOCKS) { if (blocks < MAX_UNLOCK_BLOCKS) blocks++ }
                    }
                    OutlinedButton(
                        onClick = {
                            if (!paying && canAfford) {
                                paying = true
                                vm.unlock(pkg, blocks) { res, err ->
                                    if (res.ok) {
                                        com.krishna.questblock.util.Sounds.unlock()
                                        onUnlocked()
                                    } else {
                                        paying = false
                                        status = err ?: "Not enough coins"
                                    }
                                }
                            }
                        },
                        enabled = canAfford && !paying,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, ColorPrimary),
                    ) {
                        androidx.compose.material3.Text(if (canAfford) "Unlock for $cost coins" else "Need $cost coins (have ${player.coins})")
                    }
                    if (status.isNotEmpty()) {
                        androidx.compose.material3.Text(status, color = ColorPrimary, fontSize = 12.sp)
                    }
                } else {
                    androidx.compose.material3.Text(
                        text = "${fmtLeft(unlockLeftMs)} remaining",
                        color = ColorMuted,
                        fontSize = 14.sp,
                    )
                    OutlinedButton(onClick = onUnlocked, modifier = Modifier.fillMaxWidth()) {
                        androidx.compose.material3.Text("Open $label")
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onQuests) {
                        androidx.compose.material3.Text("Go to Quests", color = ColorPrimary)
                    }
                    TextButton(onClick = onHome) {
                        androidx.compose.material3.Text("Go Home", color = ColorMuted)
                    }
                }
            }
        }
        return
    }

    if (unlockLeftMs == 0L) {
        val todayMins = remember(pkg) {
            if (!com.krishna.questblock.data.UsageTracker.hasAccess(ctx)) 0 else {
                val cal = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
                }
                val res = com.krishna.questblock.data.UsageTracker.foreground(ctx, cal.timeInMillis, System.currentTimeMillis())
                ((res.perPkg[pkg] ?: 0L) / 60_000L).toInt()
            }
        }
        SmarterCoinPayGateView(
            appLabel = label,
            appPkg = pkg,
            todayMinutes = todayMins,
            playerCoins = player.coins,
            surchargePct = vm.surcharge,
            paying = paying,
            statusMsg = lcdStatus,
            colors = lcdColors,
            calcCostForMinutes = { mins ->
                val b = ((mins + 4) / 5).coerceIn(1, MAX_UNLOCK_BLOCKS)
                val c = com.krishna.questblock.data.withSurcharge(unlockCost(b, rate, rule), vm.surcharge)
                b to c
            },
            onConfirmPayBlocks = { b ->
                if (!paying) {
                    paying = true
                    lcdStatus = null
                    vm.unlock(pkg, b) { res, err ->
                        if (res.ok) {
                            com.krishna.questblock.util.Sounds.unlock()
                            onUnlocked()
                        } else {
                            paying = false
                            lcdStatus = err ?: "Not enough coins"
                        }
                    }
                }
            },
            onCancel = onHome,
            onOpenQuests = onQuests,
        )
        return
    }

    // Pure LCD Unlocked state (never flashes the old dark QuestBlock blocker)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(lcdColors.bg)
            .systemBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LcdInvertedPill(if (paying) "UNLOCKING" else "UNLOCKED", lcdColors)
            LcdPixelAppGlyph(label = label, pkg = pkg, colors = lcdColors, modifier = Modifier.size(36.dp))
            androidx.compose.material3.Text(
                text = label,
                color = lcdColors.ink,
                fontFamily = LcdMono,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            androidx.compose.material3.Text(
                text = "${fmtLeft(unlockLeftMs)} remaining",
                color = lcdColors.muted,
                fontFamily = LcdMono,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(6.dp))
            LcdToggleBadge(
                label = "OPEN $label",
                active = true,
                colors = lcdColors,
                onClick = onUnlocked,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            )
            LcdToggleBadge(
                label = "GO HOME",
                active = false,
                colors = lcdColors,
                onClick = onHome,
                modifier = Modifier.fillMaxWidth().height(44.dp),
            )
        }
    }
}

@Composable
private fun StepButton(symbol: String, enabled: Boolean, onStep: () -> Unit) {
    val step by rememberUpdatedState(onStep)
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (enabled) ColorPrimary.copy(alpha = 0.18f) else ColorSurfaceHigh)
            .pointerInput(enabled) {
                if (enabled) {
                    detectTapGestures(
                        onPress = {
                            step()
                            coroutineScope {
                                val repeater = launch {
                                    delay(400L)
                                    while (true) { step(); delay(90L) }
                                }
                                tryAwaitRelease()
                                repeater.cancel()
                            }
                        }
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, fontSize = 28.sp, fontWeight = FontWeight.Bold,
            color = if (enabled) ColorPrimary else ColorMuted)
    }
}
