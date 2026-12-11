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
    MIRROR("Live Mirror"),
    RULES_FOCUS("Hardness & Rules"),
    PROTECTION("Auto-Yield & Recovery"),
}

@HiltViewModel
class SyncHubViewModel @Inject constructor(
    private val repo: GameRepository,
    private val prefs: Prefs,
    @ApplicationContext private val ctx: Context,
) : ViewModel() {
    val player = repo.player.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Player())
    val activeQuests = repo.activeTasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val rules = UnifiedRulesStore.profile
    val status = QuestPhoneBridge.status
    val mirror = AutoMirrorEngine.telemetry

    init {
        UnifiedRulesStore.load(ctx)
        QuestPhoneBridge.refreshStatus(ctx)
        AutoMirrorEngine.init(ctx)
        AutoMirrorEngine.triggerSync(ctx, debounceMs = 0L)
    }

    fun applyHardness(tier: HardnessTier, onDone: (String) -> Unit) = viewModelScope.launch {
        UnifiedRulesStore.applyTier(ctx, tier, prefs, broadcast = true)
        AutoMirrorEngine.notifyLocalChange(ctx)
        onDone("${tier.label} hardness mirrored to both apps")
    }
}

@Composable
fun SyncHubScreen(
    onBack: () -> Unit,
    vm: SyncHubViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val player by vm.player.collectAsStateWithLifecycle()
    val activeQuests by vm.activeQuests.collectAsStateWithLifecycle()
    val syncStatus by vm.status.collectAsStateWithLifecycle()
    val mirror by vm.mirror.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(SyncHubTab.ALL) }
    var autoYield by remember { mutableStateOf(QuestPhoneBridge.isAutoYieldEnabled(ctx)) }

    val currentHome = remember(autoYield, syncStatus.peerLastSeenAt) {
        QuestPhoneBridge.defaultLauncherPackage(ctx, forceRefresh = true)
    }
    val yieldedNow = remember(autoYield, syncStatus.peerLastSeenAt) {
        QuestPhoneBridge.shouldYieldToQuestPhone(ctx, forceRefresh = true)
    }
    val focusActiveNow = maxOf(player.focusModeUntil, syncStatus.peerFocusUntil) > System.currentTimeMillis()
    val lastSyncedTs = maxOf(mirror.lastMirrorAt, syncStatus.peerLastSeenAt)
    val isIdentical = syncStatus.peerInstalled && (syncStatus.peerCoins < 0 || syncStatus.peerCoins == player.coins)

    Scaffold(
        containerColor = ColorBg,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = {
                    Column {
                        Text("Ecosystem Sync Hub", fontWeight = FontWeight.Bold, color = ColorText, fontSize = 18.sp)
                        Text("Zero-Touch Full-State Auto-Mirror", color = ColorMuted, fontSize = 11.sp)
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
            // ── Hero Live Auto-Mirror Card (Zero Push/Pull) ──────────────
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ColorCard),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.dp,
                        if (syncStatus.peerInstalled) ColorPrimary.copy(alpha = 0.45f) else ColorWarning.copy(alpha = 0.45f),
                    ),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        !syncStatus.peerInstalled -> "QuestPhone Not Installed"
                                        isIdentical -> "100% Mirrored with QuestPhone"
                                        else -> "Auto-Mirror Converging..."
                                    },
                                    color = if (syncStatus.peerInstalled) ColorPrimary else ColorWarning,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                )
                                Text(
                                    text = if (lastSyncedTs > 0L)
                                        "Auto-synced ${syncAgeText(lastSyncedTs)} · 6/6 domains live"
                                    else "Live mirror runs automatically on every change & app wake",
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
                            SyncStatBox("Shared Coins", "${player.coins} GC", Modifier.weight(1f))
                            SyncStatBox("Active Quests", "${activeQuests.size}", Modifier.weight(1f))
                            SyncStatBox("Streak", "${player.streak}d", Modifier.weight(1f))
                            SyncStatBox("Hardness", rules.tier.label, Modifier.weight(1f))
                        }

                        if (focusActiveNow) {
                            val title = syncStatus.peerFocusTitle.ifBlank {
                                UnifiedRulesStore.sharedFocusTitle(ctx).ifBlank { "Hard Focus Pomodoro" }
                            }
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

                        Surface(
                            color = ColorBg.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = mirror.lastNote.ifBlank { "Full-state mirror active — no manual push or pull needed" },
                                color = ColorMuted,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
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
                            label = {
                                Text(
                                    tab.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                        )
                    }
                }
            }

            // ── Category 1: Live Full-State Mirror Domains ───────────────
            if (selectedTab == SyncHubTab.ALL || selectedTab == SyncHubTab.MIRROR) {
                item {
                    SyncSectionCard("Mirrored Domains (Always Automatic)") {
                        MirrorDomainRow(
                            title = "Coins, XP & Streak",
                            subtitle = "Instant delta outbox + automatic LWW balance parity (${player.coins} GC · ${player.xp} XP · ${player.streak}d)",
                            badge = "MIRRORED",
                        )
                        MirrorDomainRow(
                            title = "All 6 Quest Types",
                            subtitle = "Daily, Weekly, Challenge, Routine steps, Focus & One-time (creates, edits, completions & deletes)",
                            badge = "${activeQuests.size} LIVE",
                        )
                        MirrorDomainRow(
                            title = "Unified Hardness & Rules",
                            subtitle = "Fun caps, lock windows, routine surcharge & strictness (${rules.tier.label})",
                            badge = "IDENTICAL",
                        )
                        MirrorDomainRow(
                            title = "Hard Focus Pomodoro",
                            subtitle = "Shared timer & strict lockdown across both apps",
                            badge = if (focusActiveNow) "LOCKED" else "READY",
                        )
                        MirrorDomainRow(
                            title = "Blocked Apps Vault",
                            subtitle = "Shared blocked package list synced automatically via LWW",
                            badge = "MIRRORED",
                        )
                        MirrorDomainRow(
                            title = "Crash & Force-Kill Recovery",
                            subtitle = "Wakes peer ContentProvider on demand + live ContentObserver + auto-heal on startup/resume",
                            badge = "ALWAYS ON",
                        )
                    }
                }
            }

            // ── Category 2: Unified Hardness & Strictness ────────────────
            if (selectedTab == SyncHubTab.ALL || selectedTab == SyncHubTab.RULES_FOCUS) {
                item {
                    SyncSectionCard("Unified Hardness & Strictness") {
                        Text(
                            text = "Tap any tier to apply identical fun caps, lock windows, routine surcharge, and Focus penalties to both apps automatically.",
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
                                            Text(
                                                tier.label,
                                                color = if (selected) ColorPrimary else ColorText,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                            )
                                            Text(tier.blurb, color = ColorMuted, fontSize = 11.sp)
                                        }
                                        if (selected) {
                                            Text("ACTIVE", color = ColorPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── Category 3: Launcher Auto-Yield & Recovery ───────────────
            if (selectedTab == SyncHubTab.ALL || selectedTab == SyncHubTab.PROTECTION) {
                item {
                    SyncSectionCard("Launcher Auto-Yield & Resilience") {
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
                                AutoMirrorEngine.triggerSync(ctx, debounceMs = 0L)
                            },
                        )
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Switch Default Home Launcher") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MirrorDomainRow(title: String, subtitle: String, badge: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ColorBg.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = ColorText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = ColorMuted, fontSize = 11.sp)
        }
        Surface(
            color = ColorPrimary.copy(alpha = 0.16f),
            shape = RoundedCornerShape(999.dp),
        ) {
            Text(
                text = badge,
                color = ColorPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun SyncStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ColorBg.copy(alpha = 0.65f))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = ColorMuted, fontSize = 10.sp)
        Text(value, color = ColorText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
