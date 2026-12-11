@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.krishna.questblock.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.krishna.questblock.data.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private enum class SyncHubTab(val label: String) {
    ALL("All"),
    COINS_QUESTS("Coins & Quests"),
    RULES_FOCUS("Rules & Focus"),
    PROTECTION("Resilience"),
}

@HiltViewModel
class SyncHubViewModel @Inject constructor(
    private val repo: GameRepository,
    private val prefs: Prefs,
    @ApplicationContext private val ctx: Context,
) : ViewModel() {
    val player = repo.player.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Player())
    val rules = UnifiedRulesStore.profile
    val status = QuestPhoneBridge.status

    init {
        UnifiedRulesStore.load(ctx)
        QuestPhoneBridge.refreshStatus(ctx)
    }

    fun syncNow(onDone: (String) -> Unit) = viewModelScope.launch {
        val pulled = repo.pullFromQuestPhoneProvider()
        repo.syncWithQuestPhone()
        val msg = if (pulled) "Synced & pulled latest state from QuestPhone" else "Sync request sent to QuestPhone"
        onDone(msg)
    }

    fun forceProviderPull(onDone: (String) -> Unit) = viewModelScope.launch {
        val ok = repo.pullFromQuestPhoneProvider()
        onDone(if (ok) "Pulled live state directly from QuestPhone provider" else "QuestPhone provider unreachable (check if installed)")
    }

    fun pushQuests(onDone: (String) -> Unit) = viewModelScope.launch {
        val n = repo.pushQuestsToQuestPhone()
        onDone("Pushed $n active quest(s) to QuestPhone")
    }

    fun pushCoins(onDone: (String) -> Unit) = viewModelScope.launch {
        repo.pushBalanceToQuestPhone()
        onDone("Pushed QuestBlock coin balance to QuestPhone")
    }

    fun pullCoins(onDone: (String) -> Unit) = viewModelScope.launch {
        val ok = repo.pullBalanceFromQuestPhone()
        onDone(if (ok) "Matched coins to QuestPhone" else "Tap Sync Now first to read QuestPhone balance")
    }

    fun applyHardness(tier: HardnessTier, onDone: (String) -> Unit) = viewModelScope.launch {
        UnifiedRulesStore.applyTier(ctx, tier, prefs, broadcast = true)
        onDone("Applied ${tier.label} hardness to both apps")
    }

    fun pushRules(onDone: (String) -> Unit) = viewModelScope.launch {
        UnifiedRulesStore.captureFromPrefs(ctx, prefs, broadcast = true)
        onDone("Pushed unified rules to QuestPhone")
    }
}

@Composable
fun SyncHubScreen(
    onBack: () -> Unit,
    vm: SyncHubViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val player by vm.player.collectAsStateWithLifecycle()
    val syncStatus by vm.status.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(SyncHubTab.ALL) }
    var autoYield by remember { mutableStateOf(QuestPhoneBridge.isAutoYieldEnabled(ctx)) }
    var coinSync by remember { mutableStateOf(QuestPhoneBridge.isCoinSyncEnabled(ctx)) }
    var questSync by remember { mutableStateOf(QuestPhoneBridge.isQuestSyncEnabled(ctx)) }

    LaunchedEffect(Unit) {
        vm.syncNow {}
    }

    val currentHome = remember(autoYield, syncStatus.peerLastSeenAt) {
        QuestPhoneBridge.defaultLauncherPackage(ctx, forceRefresh = true)
    }
    val yieldedNow = remember(autoYield, syncStatus.peerLastSeenAt) {
        QuestPhoneBridge.shouldYieldToQuestPhone(ctx, forceRefresh = true)
    }
    val focusActiveNow = maxOf(player.focusModeUntil, syncStatus.peerFocusUntil) > System.currentTimeMillis()

    Scaffold(
        containerColor = ColorBg,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = {
                    Column {
                        Text("Ecosystem Sync Hub", fontWeight = FontWeight.Bold, color = ColorText, fontSize = 18.sp)
                        Text("QuestBlock <-> QuestPhone Bridge", color = ColorMuted, fontSize = 11.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = ColorText)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ColorBg),
            )
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ── Hero Connection & Parity Card ────────────────────────────
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ColorCard),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (syncStatus.peerInstalled) ColorPrimary.copy(alpha = 0.4f) else ColorWarning.copy(alpha = 0.4f)),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        !syncStatus.peerInstalled -> "QuestPhone Not Installed"
                                        syncStatus.peerLastSeenAt > 0L -> "Connected to QuestPhone"
                                        else -> "QuestPhone Ready"
                                    },
                                    color = if (syncStatus.peerInstalled) ColorPrimary else ColorWarning,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                )
                                Text(
                                    text = if (syncStatus.peerLastSeenAt > 0L)
                                        "Last sync ${syncAgeText(syncStatus.peerLastSeenAt)} · Queue: ${syncStatus.pendingCount}"
                                    else "Tap Sync Now to run initial handshake",
                                    color = ColorMuted,
                                    fontSize = 12.sp,
                                )
                            }
                            Surface(
                                color = (if (yieldedNow) ColorWarning else ColorPrimary).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = if (yieldedNow) "QuestPhone Active" else "QuestBlock Active",
                                    color = if (yieldedNow) ColorWarning else ColorPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SyncStatBox("QuestBlock", "${player.coins} GC", Modifier.weight(1f))
                            SyncStatBox("QuestPhone", if (syncStatus.peerCoins >= 0) "${syncStatus.peerCoins} GC" else "--", Modifier.weight(1f))
                            SyncStatBox("Hardness", rules.tier.label, Modifier.weight(1f))
                        }

                        if (focusActiveNow) {
                            val title = syncStatus.peerFocusTitle.ifBlank { UnifiedRulesStore.sharedFocusTitle(ctx).ifBlank { "Hard Focus Pomodoro" } }
                            Surface(
                                color = ColorWarning.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Shared Hard Focus Active: $title",
                                    color = ColorWarning,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        Button(
                            onClick = { vm.syncNow { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() } },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Sync Everything Now (Push + Provider Pull)", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // ── Category Filter Chips ────────────────────────────────────
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SyncHubTab.entries.forEach { tab ->
                        val active = selectedTab == tab
                        FilterChip(
                            selected = active,
                            onClick = { selectedTab = tab },
                            label = { Text(tab.label, fontSize = 12.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium) },
                        )
                    }
                }
            }

            // ── Category 1: Coins & Quests ───────────────────────────────
            if (selectedTab == SyncHubTab.ALL || selectedTab == SyncHubTab.COINS_QUESTS) {
                item {
                    SyncSectionCard("Coins & 6-Type Quests") {
                        SyncToggleRow(
                            title = "Guaranteed Coin Sync",
                            subtitle = "Persistent outbox + UUID ACK deduplication across both apps",
                            checked = coinSync,
                            onChange = { coinSync = it; QuestPhoneBridge.setCoinSyncEnabled(ctx, it) },
                        )
                        SyncToggleRow(
                            title = "Cross-App Quest Sync",
                            subtitle = "Syncs Daily, Weekly, Challenge, Routine, Focus, and One-time quests",
                            checked = questSync,
                            onChange = { questSync = it; QuestPhoneBridge.setQuestSyncEnabled(ctx, it) },
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.pushCoins { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() } },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) { Text("Push Coins") }
                            OutlinedButton(
                                onClick = { vm.pullCoins { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() } },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) { Text("Pull Coins") }
                        }
                        OutlinedButton(
                            onClick = { vm.pushQuests { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() } },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Push All Active Quests to QuestPhone") }
                    }
                }
            }

            // ── Category 2: Unified Rules & Hardness ─────────────────────
            if (selectedTab == SyncHubTab.ALL || selectedTab == SyncHubTab.RULES_FOCUS) {
                item {
                    SyncSectionCard("Unified Hardness & Strictness") {
                        Text(
                            text = "Picking a hardness tier applies identical fun caps, commitment lock, routine surcharge, and Focus penalties to both apps.",
                            color = ColorMuted,
                            fontSize = 12.sp,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HardnessTier.entries.forEach { tier ->
                                val selected = rules.hardnessId == tier.id
                                Surface(
                                    color = if (selected) ColorPrimary.copy(alpha = 0.16f) else ColorBg.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) ColorPrimary else ColorMuted.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                        vm.applyHardness(tier) { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
                                    },
                                ) {
                                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(tier.label, color = if (selected) ColorPrimary else ColorText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text(tier.blurb, color = ColorMuted, fontSize = 11.sp)
                                        }
                                        if (selected) {
                                            Text("ACTIVE", color = ColorPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { vm.pushRules { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() } },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Push Current Rules to QuestPhone") }
                    }
                }
            }

            // ── Category 3: Force-Kill Resilience & Launcher Auto-Yield ──
            if (selectedTab == SyncHubTab.ALL || selectedTab == SyncHubTab.PROTECTION) {
                item {
                    SyncSectionCard("Launcher Auto-Yield & Force-Kill Capture") {
                        Text(
                            text = if (yieldedNow) "QuestBlock: Paused (QuestPhone is Home) · QuestPhone: Active"
                            else "QuestBlock: Active (${currentHome.ifBlank { "default launcher" }}) · QuestPhone: ${if (syncStatus.peerYielded) "Paused" else "Yields when not Home"}",
                            color = if (yieldedNow) ColorWarning else ColorText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        SyncToggleRow(
                            title = "Auto-pause on QuestPhone launcher",
                            subtitle = "Zero double-blocking: only the active launcher's blocker enforces rules",
                            checked = autoYield,
                            onChange = {
                                autoYield = it
                                QuestPhoneBridge.setAutoYieldEnabled(ctx, it)
                                vm.syncNow {}
                            },
                        )
                        Text(
                            text = "3-Layer Sync: Live Broadcast Push + Force-Kill-Proof ContentProvider Pull + KeepAlive Watchdog",
                            color = ColorMuted,
                            fontSize = 11.sp,
                        )
                        if (syncStatus.lastSummary.isNotBlank()) {
                            Text("Last event: ${syncStatus.lastSummary}", color = ColorMuted, fontSize = 11.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.forceProviderPull { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() } },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) { Text("Force Pull") }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) { Text("Switch Home") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ColorBg.copy(alpha = 0.65f))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = ColorMuted, fontSize = 11.sp)
        Text(value, color = ColorText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun SyncSectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ColorCard),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = ColorPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            content()
        }
    }
}

@Composable
private fun SyncToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = ColorText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = ColorMuted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun syncAgeText(ts: Long): String {
    val sec = ((System.currentTimeMillis() - ts).coerceAtLeast(0L)) / 1000L
    return when {
        sec < 5 -> "just now"
        sec < 60 -> "${sec}s ago"
        sec < 3600 -> "${sec / 60}m ago"
        else -> "${sec / 3600}h ago"
    }
}
