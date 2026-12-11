@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.krishna.questblock.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

@HiltViewModel
class SyncHubViewModel @Inject constructor(
    private val repo: GameRepository,
    private val prefs: Prefs,
    @ApplicationContext private val ctx: Context,
) : ViewModel() {
    val player = repo.player.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Player())
    val activeQuests = repo.activeTasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val blockedApps = repo.blockedApps.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val rules = UnifiedRulesStore.profile
    val status = QuestPhoneBridge.status
    val mirror = AutoMirrorEngine.telemetry

    fun refresh() {
        QuestPhoneBridge.refreshStatus(ctx)
        AutoMirrorEngine.triggerSync(ctx, debounceMs = 0L)
    }

    fun selectHardness(tier: HardnessTier) {
        viewModelScope.launch {
            UnifiedRulesStore.applyHardness(ctx, tier, prefs, broadcast = true)
            AutoMirrorEngine.recordBlockerLimitsUpdated(ctx)
            AutoMirrorEngine.notifyLocalChange(ctx)
        }
    }

    fun currentFunLimit(): Int = prefs.funLimitMin
    fun blockedSitesCount(): Int = prefs.blockedSites().size
}

@Composable
fun SyncHubScreen(
    onBack: () -> Unit,
    vm: SyncHubViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val player by vm.player.collectAsStateWithLifecycle()
    val activeQuests by vm.activeQuests.collectAsStateWithLifecycle()
    val blockedApps by vm.blockedApps.collectAsStateWithLifecycle()
    val syncStatus by vm.status.collectAsStateWithLifecycle()
    val mirror by vm.mirror.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.refresh() }

    val liveGreen = Color(0xFF2E7D32)
    val accent = when {
        !syncStatus.peerInstalled -> cs.error
        mirror.parityMatched -> liveGreen
        else -> cs.primary
    }
    val limitsCount = remember(blockedApps) { blockedApps.count { it.dailyLimitMin > 0 } }
    val funLimit = remember(rules, mirror.cycles) { vm.currentFunLimit() }
    val sitesCount = remember(mirror.cycles) { vm.blockedSitesCount() }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Ecosystem Mirror",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (syncStatus.peerInstalled) "QuestBlock <-> QuestPhone" else "QuestPhone not installed",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            vm.refresh()
                            Toast.makeText(ctx, "Mirroring now...", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Re-sync")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background)
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
        ) {
            // 1. Hero Live Mirror Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.11f), Color.Transparent)))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Text(
                                    text = when {
                                        !syncStatus.peerInstalled -> "Peer Disconnected"
                                        mirror.parityMatched -> "Auto-Mirror Live"
                                        else -> "Mirroring Changes"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (syncStatus.peerInstalled && mirror.parityMatched) "100% PARITY" else "${mirror.cycles} CYCLES",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // App <-> App Bridge Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(cs.surfaceVariant.copy(alpha = 0.45f))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("QuestBlock", fontSize = 11.sp, color = cs.onSurfaceVariant)
                                Text(
                                    "${player.coins} GC",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                                Text(
                                    "${activeQuests.size} quests · ${player.streak}d",
                                    fontSize = 11.sp,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "<->",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text("QuestPhone", fontSize = 11.sp, color = cs.onSurfaceVariant)
                                Text(
                                    if (syncStatus.peerCoins >= 0) "${syncStatus.peerCoins} GC" else "--",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                                Text(
                                    if (syncStatus.peerInstalled) "${mirror.peerQuests} quests · ${syncStatus.peerStreak}d" else "Not installed",
                                    fontSize = 11.sp,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = if (mirror.lastMirrorAt > 0L) {
                                "${mirror.lastNote.ifBlank { "Zero-touch automatic sync active" }} · ${qbFormatAgo(mirror.lastMirrorAt)}"
                            } else {
                                "Automatic bidirectional sync runs continuously without manual push/pull."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 2. Mirrored Data Pillars (2x3 Bento Grid)
            item {
                Text(
                    text = "MIRRORED DOMAINS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = cs.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QbMirrorPillarCard("Economy", "${player.coins} GC · ${player.xp} XP", "Shared wallet & streak", Modifier.weight(1f))
                        QbMirrorPillarCard("6-Type Quests", "${activeQuests.size} active", "Steps, streaks & ticks", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QbMirrorPillarCard("Vault & Apps", "${blockedApps.size} apps", "Distraction blocklist", Modifier.weight(1f))
                        QbMirrorPillarCard("Per-App Limits", "$limitsCount capped", "Daily free budgets", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QbMirrorPillarCard("Fun & Windows", if (funLimit > 0) "${funLimit}m cap" else "Off", "Quiet, Study & Exam", Modifier.weight(1f))
                        QbMirrorPillarCard("Web & Guards", "$sitesCount sites", "Shorts, YT & Bedtime", Modifier.weight(1f))
                    }
                }
            }

            // 3. Unified Hardness Tier Selector (2x2 Grid)
            item {
                Text(
                    text = "UNIFIED HARDNESS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = cs.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            item {
                val tiers = HardnessTier.entries
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    tiers.chunked(2).forEach { rowTiers ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            rowTiers.forEach { tier ->
                                val selected = rules.tier == tier
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) cs.primary.copy(alpha = 0.14f) else cs.surface,
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) cs.primary else cs.outline.copy(alpha = 0.22f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            vm.selectHardness(tier)
                                            Toast.makeText(ctx, "${tier.label} mirrored to both apps", Toast.LENGTH_SHORT).show()
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = tier.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) cs.primary else cs.onSurface
                                            )
                                            if (selected) {
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = cs.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${tier.funLimitMin}m fun · ${tier.focusGiveUpPenalty} GC pen",
                                            fontSize = 11.sp,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Blocking Authority & Auto-Yield
            item {
                val yielded = QuestPhoneBridge.shouldYieldToQuestPhone(ctx)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching {
                                    ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (yielded) "QuestPhone Enforcing Blocker" else "QuestBlock Enforcing Blocker",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (yielded) {
                                    "QuestPhone is your Home launcher; QuestBlock auto-yielded"
                                } else {
                                    "Tap to switch default Home launcher anytime"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Switch",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QbMirrorPillarCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cs.surface)
            .border(1.dp, cs.outline.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = cs.onSurfaceVariant)
        Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text = subtitle, fontSize = 11.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun qbFormatAgo(ts: Long): String {
    val sec = ((System.currentTimeMillis() - ts) / 1000L).coerceAtLeast(0L)
    return when {
        sec < 5L -> "Just now"
        sec < 60L -> "${sec}s ago"
        sec < 3600L -> "${sec / 60L}m ago"
        else -> "${sec / 3600L}h ago"
    }
}
