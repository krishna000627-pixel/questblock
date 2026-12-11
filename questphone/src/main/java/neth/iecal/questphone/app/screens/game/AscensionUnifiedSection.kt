package neth.iecal.questphone.app.screens.game

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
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
}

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
                        text = "School ${snap.attendance.monthSchoolPct}% · Coaching ${snap.attendance.monthCoachingPct}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = UniEmerald,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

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

        // 3. Board Syllabus / Chapters Progress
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
                    Text(
                        text = "${snap.syllabusStudiedPct}% studied",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = UniCyan,
                    )
                }

                snap.subjects.forEach { subj ->
                    val frac = if (subj.total == 0) 0f else (subj.studied.toFloat() / subj.total.toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = subj.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                            )
                            Text(
                                text = "${subj.studied}/${subj.total} studied · ${subj.copyDone}/${subj.taught} copy",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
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

@Composable
fun AscensionStatsUnifiedBlocks() {
    val snap by QuestLinkHooks.unifiedState.collectAsState()
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { QuestLinkHooks.refreshUnified() }
    if (!snap.linked) return

    val cs = MaterialTheme.colorScheme
    val totalFocusHrs = snap.focusTotalMin / 60
    val totalFocusRemMin = snap.focusTotalMin % 60

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Unified Core Metrics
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

        // Shorts & Reels Shield Telemetry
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
                        text = "Shorts, Reels & Vault Shield",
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
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${snap.vaultLockedCount} locked · ${snap.vaultStudyCount} study apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = {
                            QuestLinkHooks.startFocus(25)
                            Toast.makeText(ctx, "25m Focus Mode started", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (snap.focusActiveRemainingMin > 0) " ${snap.focusActiveRemainingMin}m left" else " 25m Focus",
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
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
