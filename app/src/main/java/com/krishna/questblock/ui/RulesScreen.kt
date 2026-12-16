@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.krishna.questblock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.krishna.questblock.data.EXAM_FUN_LIMIT_MIN
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import com.krishna.questblock.data.HardnessTier
import com.krishna.questblock.data.Prefs
import com.krishna.questblock.data.UnifiedRulesStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class RulesViewModel @Inject constructor(private val prefs: Prefs, @ApplicationContext private val ctx: Context) : ViewModel() {
    var hardnessId by mutableStateOf(UnifiedRulesStore.load(ctx).hardnessId); private set
    var autoVerifyOn by mutableStateOf(prefs.autoVerify); private set
    var examOn by mutableStateOf(prefs.pendingFlag("exam") ?: prefs.examMode); private set
    var funMin by mutableIntStateOf(prefs.pendingInt("limit") ?: prefs.funLimitMin); private set
    var weekendMin by mutableIntStateOf(prefs.pendingInt("weekend") ?: prefs.weekendFunLimitMin); private set
    var pendingNote by mutableStateOf(prefs.pendingSummary()); private set
    var routineFirstOn by mutableStateOf(prefs.routineFirst); private set
    var pauseMusicOn by mutableStateOf(prefs.pendingFlag("music") ?: prefs.pauseMusicAtLimit); private set
    var penaltyCoins by mutableIntStateOf(prefs.focusExitPenalty); private set
    var quietEnabledOn by mutableStateOf(prefs.pendingFlag("quiet") ?: prefs.quietEnabled); private set
    var quietFrom by mutableIntStateOf(prefs.quietStartMin); private set
    var quietUntil by mutableIntStateOf(prefs.quietEndMin); private set
    var studyEnabledOn by mutableStateOf(prefs.pendingFlag("study") ?: prefs.studyBlockEnabled); private set
    var studyFrom by mutableIntStateOf(prefs.studyStartMin); private set
    var studyUntil by mutableIntStateOf(prefs.studyEndMin); private set

    fun updateAutoVerify(v: Boolean) { prefs.autoVerify = v; autoVerifyOn = v }
    private fun refreshNote() {
        pendingNote = prefs.pendingSummary()
        UnifiedRulesStore.captureFromPrefs(ctx, prefs, broadcast = true)
    }

    fun selectHardness(tier: HardnessTier) {
        val applied = UnifiedRulesStore.applyTier(ctx, tier, prefs, broadcast = true)
        hardnessId = applied.hardnessId
        examOn = prefs.examMode
        funMin = prefs.funLimitMin
        weekendMin = prefs.weekendFunLimitMin
        routineFirstOn = prefs.routineFirst
        penaltyCoins = prefs.focusExitPenalty
        quietEnabledOn = prefs.quietEnabled
        studyEnabledOn = prefs.studyBlockEnabled
        pendingNote = prefs.pendingSummary()
    }
    fun updateRoutineFirst(v: Boolean) { prefs.routineFirst = v; routineFirstOn = v }
    fun updatePauseMusic(v: Boolean) { prefs.changePauseMusic(v); pauseMusicOn = prefs.pendingFlag("music") ?: prefs.pauseMusicAtLimit; refreshNote() }
    fun updateExam(v: Boolean) { prefs.examMode = v; examOn = prefs.pendingFlag("exam") ?: prefs.examMode; refreshNote() }
    fun updateFunLimit(v: Int) { prefs.funLimitMin = v.coerceIn(0, 360); funMin = prefs.pendingInt("limit") ?: prefs.funLimitMin; refreshNote() }
    fun updateWeekend(v: Int) { prefs.weekendFunLimitMin = v.coerceIn(0, 360); weekendMin = prefs.pendingInt("weekend") ?: prefs.weekendFunLimitMin; refreshNote() }
    fun updatePenalty(v: Int) { prefs.focusExitPenalty = v; penaltyCoins = prefs.focusExitPenalty }
    fun updateQuietEnabled(v: Boolean) { prefs.quietEnabled = v; quietEnabledOn = prefs.pendingFlag("quiet") ?: prefs.quietEnabled; refreshNote() }
    fun updateQuietFrom(v: Int) { prefs.quietStartMin = v; quietFrom = prefs.quietStartMin }
    fun updateQuietUntil(v: Int) { prefs.quietEndMin = v; quietUntil = prefs.quietEndMin }
    fun updateStudyEnabled(v: Boolean) { prefs.studyBlockEnabled = v; studyEnabledOn = prefs.pendingFlag("study") ?: prefs.studyBlockEnabled; refreshNote() }
    fun updateStudyFrom(v: Int) { prefs.studyStartMin = v; studyFrom = prefs.studyStartMin }
    fun updateStudyUntil(v: Int) { prefs.studyEndMin = v; studyUntil = prefs.studyEndMin }
}

private fun hhmm(m: Int) = "%02d:%02d".format(m / 60, m % 60)

@Composable
fun RulesScreen(onBack: () -> Unit, onOpenSites: () -> Unit, vm: RulesViewModel = hiltViewModel()) {
    LazyColumn(
        Modifier.fillMaxSize().background(ColorBg),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = ColorText) }
                TitleWithIcon("\uD83D\uDCDC", "Rules")
            }
        }
        item {
            HubCard {
                Text("\uD83D\uDD12 Commitment", fontWeight = FontWeight.Bold, color = ColorPrimary, style = MaterialTheme.typography.titleSmall)
                Text("Fun rules: making them tighter applies now. Loosening one (raising a limit, switching a rule off) applies at midnight.",
                    style = MaterialTheme.typography.bodySmall, color = ColorMuted)
                if (vm.pendingNote.isNotEmpty()) Text(vm.pendingNote, style = MaterialTheme.typography.bodySmall, color = ColorWarning, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            HubCard {
                Text("Unified Hardness (Synced with QuestPhone)", fontWeight = FontWeight.Bold, color = ColorPrimary, style = MaterialTheme.typography.titleSmall)
                Text("Applies the same strictness preset across both QuestBlock and QuestPhone.", style = MaterialTheme.typography.bodySmall, color = ColorMuted)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HardnessTier.entries.forEach { tier ->
                        val selected = vm.hardnessId == tier.id
                        Surface(
                            color = if (selected) ColorPrimary.copy(alpha = 0.18f) else ColorBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) ColorPrimary else ColorMuted.copy(alpha = 0.3f)),
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { vm.selectHardness(tier) },
                        ) {
                            Text(
                                text = tier.label.substringBefore(" "),
                                color = if (selected) ColorPrimary else ColorText,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            )
                        }
                    }
                }
            }
        }
        item {
            val rCtx = LocalContext.current
            com.krishna.questblock.data.SmarterPrefs.ensureLoaded(rCtx)
            RpgPanel("Mindful Code Gate & Rules", accent = ColorCoin) {
                Text(
                    "Fun Limit has been removed. Control distractions using SmarterPhone Code Gate, explicit Coin/Hold blocks, and Strict Focus.",
                    style = MaterialTheme.typography.bodySmall, color = ColorMuted)
                SwitchRow(
                    "Code before non-essential apps",
                    "Type a ${com.krishna.questblock.data.SmarterPrefs.codeLength}-digit code in the drawer before opening non-Home apps",
                    com.krishna.questblock.data.SmarterPrefs.codeGateEnabled,
                ) { com.krishna.questblock.data.SmarterPrefs.setCodeGate(rCtx, it) }
                SwitchRow(
                    "Code before Coin Unlock",
                    "Require typing the T9 code before the Hold-to-Unlock button appears",
                    com.krishna.questblock.data.SmarterPrefs.codeBeforeBlocked,
                ) { com.krishna.questblock.data.SmarterPrefs.setCodeBeforeBlockedApps(rCtx, it) }
                SwitchRow("Routine first", "Unlocks cost +50% until today's routine is done", vm.routineFirstOn) { vm.updateRoutineFirst(it) }
            }
        }
        item {
            HubCard {
                Row(Modifier.fillMaxWidth().clickable { onOpenSites() }, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("🌐 Website blocker", fontWeight = FontWeight.Bold, color = ColorPrimary, style = MaterialTheme.typography.titleSmall)
                        Text("Block sites like instagram.com", style = MaterialTheme.typography.bodySmall, color = ColorMuted)
                    }
                    Text("›", color = ColorMuted)
                }
            }
        }
        item {
            HubCard {
                Text("🤖 Automation", fontWeight = FontWeight.Bold, color = ColorPrimary, style = MaterialTheme.typography.titleSmall)
                SwitchRow("Auto-complete quests", "Study and coding quests with a time in the name", vm.autoVerifyOn) { vm.updateAutoVerify(it) }
                val rc = androidx.compose.ui.platform.LocalContext.current
                TextButton(onClick = {
                    runCatching { rc.startActivity(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) { Text("🎧 Name the music app exactly (notification access)") }
            }
        }
        item {
            HubCard {
                Text("🔒 Lock windows", fontWeight = FontWeight.Bold, color = ColorPrimary, style = MaterialTheme.typography.titleSmall)
                SwitchRow("Quiet hours", "Fun apps locked", vm.quietEnabledOn) { vm.updateQuietEnabled(it) }
                if (vm.quietEnabledOn) {
                    StepRow("From", hhmm(vm.quietFrom), { vm.updateQuietFrom(vm.quietFrom - 30) }, { vm.updateQuietFrom(vm.quietFrom + 30) })
                    StepRow("Until", hhmm(vm.quietUntil), { vm.updateQuietUntil(vm.quietUntil - 30) }, { vm.updateQuietUntil(vm.quietUntil + 30) })
                }
                SwitchRow("Study hours", "Fun apps locked", vm.studyEnabledOn) { vm.updateStudyEnabled(it) }
                if (vm.studyEnabledOn) {
                    StepRow("From", hhmm(vm.studyFrom), { vm.updateStudyFrom(vm.studyFrom - 30) }, { vm.updateStudyFrom(vm.studyFrom + 30) })
                    StepRow("Until", hhmm(vm.studyUntil), { vm.updateStudyUntil(vm.studyUntil - 30) }, { vm.updateStudyUntil(vm.studyUntil + 30) })
                }
            }
        }
        item {
            HubCard {
                Text("⚖️ Penalties", fontWeight = FontWeight.Bold, color = ColorPrimary, style = MaterialTheme.typography.titleSmall)
                StepRow("Focus give-up cost", if (vm.penaltyCoins == 0) "off" else "${vm.penaltyCoins} \uD83E\uDE99",
                    { vm.updatePenalty(vm.penaltyCoins - 5) }, { vm.updatePenalty(vm.penaltyCoins + 5) })
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = ColorText)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = ColorMuted)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun StepRow(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = ColorText, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onMinus, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(34.dp)) { Text("−") }
        Text(value, color = ColorText, fontWeight = FontWeight.Bold,
            modifier = Modifier.widthIn(min = 70.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = onPlus, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(34.dp)) { Text("+") }
    }
}
