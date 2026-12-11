package neth.iecal.questphone.app.screens.game

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import neth.iecal.questphone.app.screens.etc.SettingsSectionCard
import nethical.questphone.core.core.utils.QuestLinkHooks
import nethical.questphone.core.core.utils.UnifiedHwItem

private val UniEmerald = Color(0xFF10B981)
private val UniAmber = Color(0xFFF59E0B)
private val UniDanger = Color(0xFFEF4444)
private val UniCyan = Color(0xFF38BDF8)

@Composable
fun AscensionRealmUnifiedPulse() {
    val snap by QuestLinkHooks.unifiedState.collectAsState()
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { QuestLinkHooks.refreshUnified() }
    if (!snap.linked) return

    val cs = MaterialTheme.colorScheme
    val openHw = snap.homework.count { !it.done }
    val att = snap.attendance
    val attSummary = listOf(
        "S:" + att.todaySchool.ifEmpty { "-" },
        "C1:" + att.todayC1.ifEmpty { "-" },
        "C2:" + att.todayC2.ifEmpty { "-" },
    ).joinToString("  ")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsSectionCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "UNIFIED COMMAND PULSE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = UniEmerald,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        text = "${snap.vaultLockedCount} locked · ${snap.syllabusStudiedPct}% syllabus",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UnifiedKpiTile("Focus Today", "${snap.focusMinToday}m", UniCyan, Modifier.weight(1f))
                    UnifiedKpiTile("Open HW", "$openHw", if (openHw > 0) UniAmber else UniEmerald, Modifier.weight(1f))
                    UnifiedKpiTile("Attendance", attSummary, UniEmerald, Modifier.weight(1.3f))
                }
            }
        }

        // Live QuestBlock Quests Mirror (Complete natively inside Ascension Hall)
        if (snap.openQuestItems.isNotEmpty()) {
            SettingsSectionCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "QUESTBLOCK QUESTS (${snap.qbQuestsOpen})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = UniCyan,
                            letterSpacing = 1.1.sp,
                        )
                        Text(
                            text = "All Quests",
                            style = MaterialTheme.typography.labelSmall,
                            color = UniEmerald,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { QuestLinkHooks.openQuestBlock(ctx, "quests") },
                        )
                    }
                    snap.openQuestItems.take(5).forEach { q ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(cs.surfaceVariant.copy(alpha = 0.35f))
                                .clickable {
                                    QuestLinkHooks.completeQbQuest(q.id)
                                    Toast.makeText(ctx, "Completed: ${q.title}", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, UniEmerald, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Complete",
                                    tint = UniEmerald.copy(alpha = 0.6f),
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = q.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${q.category} · +${q.rewardCoins} coins",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AscensionStudyUnifiedBlocks() {
    val snap by QuestLinkHooks.unifiedState.collectAsState()
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { QuestLinkHooks.refreshUnified() }
    if (!snap.linked) return

    val cs = MaterialTheme.colorScheme
    var showAddHw by remember { mutableStateOf(false) }
    var hwSubj by remember { mutableStateOf("P") }
    var hwText by remember { mutableStateOf("") }
    var expandedSubjId by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Live Attendance Tracker
        SettingsSectionCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Attendance Today",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "Calendar",
                        style = MaterialTheme.typography.labelSmall,
                        color = UniCyan,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { QuestLinkHooks.openQuestBlock(ctx, "attendance") },
                    )
                }

                Text(
                    text = "School ${snap.attendance.monthSchoolPct}% · Coaching ${snap.attendance.monthCoachingPct}% this month",
                    style = MaterialTheme.typography.labelSmall,
                    color = UniEmerald,
                    fontWeight = FontWeight.SemiBold,
                )

                AttendanceSlotRow("School (+5)", snap.attendance.todaySchool) { v ->
                    QuestLinkHooks.markAttendance("s", v)
                }
                AttendanceSlotRow("Coaching 1 (+3)", snap.attendance.todayC1) { v ->
                    QuestLinkHooks.markAttendance("c1", v)
                }
                AttendanceSlotRow("Coaching 2 (+3)", snap.attendance.todayC2) { v ->
                    QuestLinkHooks.markAttendance("c2", v)
                }

                LinearProgressIndicator(
                    progress = { (snap.attendance.monthSchoolPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = UniEmerald,
                    trackColor = cs.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                )
            }
        }

        // 2. Live Homework Board
        SettingsSectionCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Homework Board",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                        )
                        Text(
                            text = "${snap.homework.count { !it.done }} open · ${snap.homeworkStreak}d clean streak",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = { showAddHw = true },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Add")
                    }
                }

                if (snap.homework.isEmpty()) {
                    Text(
                        text = "No homework queued. Tap Add to log an assignment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                } else {
                    snap.homework.take(8).forEach { hw ->
                        UnifiedHwRow(hw = hw, onToggle = { QuestLinkHooks.toggleHomework(hw.id) })
                    }
                }
            }
        }

        // 3. Interactive Board Syllabus / Chapters Mastery (Tap subject to tick chapters +10 coins)
        SettingsSectionCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Board Syllabus Mastery",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${snap.syllabusStudiedPct}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = UniCyan,
                        )
                        Text(
                            text = "Marks",
                            style = MaterialTheme.typography.labelSmall,
                            color = UniEmerald,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { QuestLinkHooks.openQuestBlock(ctx, "marks") },
                        )
                    }
                }

                snap.subjects.forEach { subj ->
                    val frac = if (subj.total == 0) 0f else (subj.studied.toFloat() / subj.total.toFloat()).coerceIn(0f, 1f)
                    val expanded = expandedSubjId == subj.id
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { expandedSubjId = if (expanded) null else subj.id }
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = subj.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${subj.studied}/${subj.total} studied · ${subj.copyDone}/${subj.taught} copy",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = UniCyan,
                            trackColor = cs.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                        )
                        if (expanded) {
                            Text(
                                text = "Tap chapter numbers to mark Studied (+10 coins once per chapter):",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            ) {
                                for (num in 1..subj.total) {
                                    val done = num in subj.studiedNumbers
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (done) UniEmerald.copy(alpha = 0.24f) else cs.surfaceVariant.copy(alpha = 0.45f))
                                            .border(1.dp, if (done) UniEmerald else cs.outlineVariant, RoundedCornerShape(8.dp))
                                            .clickable { QuestLinkHooks.toggleChapterStudied(subj.id, num) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "$num",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (done) UniEmerald else cs.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddHw) {
        val subjList = listOf("P" to "Phy", "C" to "Chem", "M" to "Math", "H" to "Hin", "E" to "Eng")
        AlertDialog(
            onDismissRequest = { showAddHw = false },
            title = { Text("Add Homework") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        subjList.forEach { (id, label) ->
                            FilterChip(
                                selected = hwSubj == id,
                                onClick = { hwSubj = id },
                                label = { Text(label, fontSize = 11.sp) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = hwText,
                        onValueChange = { hwText = it },
                        label = { Text("Assignment") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (hwText.isNotBlank()) {
                            QuestLinkHooks.addHomework(hwSubj, hwText)
                            Toast.makeText(ctx, "Homework added", Toast.LENGTH_SHORT).show()
                            hwText = ""
                            showAddHw = false
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddHw = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AscensionStatsUnifiedBlocks() {
    val snap by QuestLinkHooks.unifiedState.collectAsState()
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { QuestLinkHooks.refreshUnified() }
    if (!snap.linked) return

    val cs = MaterialTheme.colorScheme
    var activeNativeTool by remember { mutableStateOf<String?>(null) }
    val nativeToolIds = remember {
        setOf("vault", "unlock_timers", "hub_sites", "hub_rules", "coins", "hub_badges", "ideas", "reliability")
    }
    val totalFocusHrs = snap.focusTotalMin / 60
    val totalFocusRemMin = snap.focusTotalMin % 60

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Unified Core Metrics
        SettingsSectionCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "UNIFIED STATS (QUESTBLOCK + QUESTPHONE)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = UniEmerald,
                    letterSpacing = 1.1.sp,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UnifiedKpiTile("Coins", "${snap.coins}", UniAmber, Modifier.weight(1f))
                    UnifiedKpiTile("Streak", "${snap.streak}d", UniEmerald, Modifier.weight(1f))
                    UnifiedKpiTile("Quests Today", "${snap.qbQuestsDoneToday}", UniCyan, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UnifiedKpiTile("Focus Today", "${snap.focusMinToday}m", UniCyan, Modifier.weight(1f))
                    UnifiedKpiTile("All Focus", "${totalFocusHrs}h ${totalFocusRemMin}m", cs.primary, Modifier.weight(1f))
                    UnifiedKpiTile("Syllabus", "${snap.syllabusStudiedPct}%", UniEmerald, Modifier.weight(1f))
                }
            }
        }

        // 2. Live Blocker, YouTube Gate, Shorts/Reels & Focus Controls
        SettingsSectionCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = UniAmber, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Live Blocker & Shield Controls",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UnifiedKpiTile(
                        "YT Shorts Today",
                        "${snap.ytShortsMinToday}m · ${snap.ytShortsSwipesToday}x",
                        if (snap.ytShortsMinToday > 15) UniDanger else UniAmber,
                        Modifier.weight(1f),
                    )
                    UnifiedKpiTile(
                        "IG Reels Today",
                        "${snap.igReelsMinToday}m · ${snap.igReelsSwipesToday}x",
                        if (snap.igReelsMinToday > 15) UniDanger else UniAmber,
                        Modifier.weight(1f),
                    )
                }

                UnifiedSwitchRow(
                    title = "YouTube Study-Only Gate",
                    subtitle = "Studied chapters free; fun videos require coins",
                    checked = snap.ytGateOn,
                    onCheckedChange = { QuestLinkHooks.toggleYtGate(it) },
                )
                UnifiedSwitchRow(
                    title = "Block YouTube Shorts",
                    subtitle = "Locks Shorts feed via BlockerAccessibilityService",
                    checked = snap.ytShortsBlocked,
                    onCheckedChange = { QuestLinkHooks.toggleShortsBlock("yt", it) },
                )
                UnifiedSwitchRow(
                    title = "Block Instagram Reels",
                    subtitle = "Locks Reels feed via BlockerAccessibilityService",
                    checked = snap.igReelsBlocked,
                    onCheckedChange = { QuestLinkHooks.toggleShortsBlock("ig", it) },
                )
                UnifiedSwitchRow(
                    title = "Strict Focus Mode",
                    subtitle = "Blocks distractions strictly during Focus",
                    checked = snap.focusStrictOn,
                    onCheckedChange = { QuestLinkHooks.toggleFocusStrict(it) },
                )

                if (snap.unlockedApps.isNotEmpty()) {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    Text(
                        text = "Unlocked now: " + snap.unlockedApps.joinToString(", ") { "${it.label} (${it.remainingMin}m)" },
                        style = MaterialTheme.typography.labelSmall,
                        color = UniAmber,
                    )
                }

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = {
                            QuestLinkHooks.startFocus(25)
                            Toast.makeText(ctx, "25m Focus Mode started", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (snap.focusActiveRemainingMin > 0) " ${snap.focusActiveRemainingMin}m left" else " 25m Focus",
                            fontSize = 12.sp,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            QuestLinkHooks.buyFunExtension { ok ->
                                Toast.makeText(ctx, if (ok) "+5m Fun time added" else "Not enough coins", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("+5m Fun", fontSize = 12.sp)
                    }
                }
            }
        }

        // 3. Complete QuestBlock Command Suite (1-Tap Access to Every QuestBlock Screen)
        SettingsSectionCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "COMPLETE COMMAND SUITE (ALL TOOLS)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = UniCyan,
                    letterSpacing = 1.1.sp,
                )
                val allTools = listOf(
                    "Vault" to "vault",
                    "Unlock Timers" to "unlock_timers",
                    "Sites Blocker" to "hub_sites",
                    "Fun & Rules" to "hub_rules",
                    "App Categories" to "categories",
                    "App Usage" to "usage",
                    "Focus Mode" to "focus",
                    "Power Suite" to "power_suite",
                    "Full Chapters" to "chapters",
                    "Attendance" to "attendance",
                    "Homework" to "homework",
                    "Marks" to "marks",
                    "Quests" to "quests",
                    "Player Hub" to "hub",
                    "Goals" to "hub_goals",
                    "Badges" to "hub_badges",
                    "Companion" to "adopt",
                    "Ideas" to "ideas",
                    "Shop & Items" to "shop",
                    "Coin Log" to "coins",
                    "Streak Cal" to "streak",
                    "Weekly Review" to "weekly",
                    "Reliability" to "reliability",
                    "Self-Test" to "selftest",
                    "Debug Log" to "debuglog",
                    "Experiments" to "hub_experiments",
                    "QB Settings" to "settings",
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    allTools.forEach { (label, route) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(cs.surfaceVariant.copy(alpha = 0.5f))
                                .border(1.dp, cs.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(9.dp))
                                .clickable { if (route in nativeToolIds) activeNativeTool = route else QuestLinkHooks.openQuestBlock(ctx, route) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = cs.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }

    activeNativeTool?.let { toolId ->
        UnifiedNativeToolDialog(
            toolId = toolId,
            onDismiss = { activeNativeTool = null },
        )
    }
}

@Composable
private fun UnifiedSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun UnifiedKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(cs.surfaceVariant.copy(alpha = 0.45f))
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AttendanceSlotRow(
    label: String,
    current: String,
    onSelect: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = cs.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("P" to UniEmerald, "A" to UniDanger, "L" to UniAmber).forEach { (code, color) ->
                val active = current == code
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) color.copy(alpha = 0.22f) else cs.surfaceVariant.copy(alpha = 0.4f))
                        .border(1.dp, if (active) color else cs.outlineVariant, RoundedCornerShape(8.dp))
                        .clickable { onSelect(if (active) "" else code) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = code,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) color else cs.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun UnifiedHwRow(
    hw: UnifiedHwItem,
    onToggle: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(cs.surfaceVariant.copy(alpha = 0.35f))
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (hw.done) UniEmerald else Color.Transparent)
                .border(1.5.dp, if (hw.done) UniEmerald else cs.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (hw.done) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = hw.text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = if (hw.done) cs.onSurfaceVariant else cs.onSurface,
                textDecoration = if (hw.done) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${hw.subjName} · ${hw.dueLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = if (hw.overdue) UniDanger else cs.onSurfaceVariant,
            )
        }
    }
}
