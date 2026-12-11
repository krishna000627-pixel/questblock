package neth.iecal.questphone.app.screens.game

import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import nethical.questphone.core.core.utils.QuestLinkHooks
import nethical.questphone.core.core.utils.UnifiedSnapshot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ToolEmerald = Color(0xFF10B981)
private val ToolAmber = Color(0xFFF59E0B)
private val ToolDanger = Color(0xFFEF4444)
private val ToolCyan = Color(0xFF38BDF8)

/**
 * Native QuestPhone mirror modals for QuestBlock's core tools so users stay
 * inside QuestPhone with live unified data and mutations.
 */
@Composable
fun UnifiedNativeToolDialog(
    toolId: String,
    onDismiss: () -> Unit,
) {
    val snap by QuestLinkHooks.unifiedState.collectAsState()
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme

    val title = when (toolId) {
        "vault" -> "Vault Manager"
        "unlock_timers" -> "Active Unlock Timers"
        "hub_sites" -> "Websites Blocker"
        "hub_rules" -> "Fun & Study Rules"
        "coins" -> "Unified Coin Log"
        "hub_badges" -> "Badges & Achievements"
        "ideas" -> "Ideas Scratchpad"
        "reliability" -> "Reliability & Permissions"
        else -> "Command Tool"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = cs.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, cs.outlineVariant, RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = cs.onSurfaceVariant)
                    }
                }

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (toolId) {
                        "vault" -> NativeVaultBody(snap)
                        "unlock_timers" -> NativeTimersBody(snap)
                        "hub_sites" -> NativeSitesBody(snap)
                        "hub_rules" -> NativeRulesBody(snap)
                        "coins" -> NativeCoinLogBody(snap)
                        "hub_badges" -> NativeBadgesBody(snap)
                        "ideas" -> NativeIdeasBody(snap)
                        "reliability" -> NativeReliabilityBody()
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            val route = if (toolId == "ideas") "settings" else toolId
                            QuestLinkHooks.openQuestBlock(ctx, route)
                        },
                    ) {
                        Text("Open Full View", color = ToolCyan, fontSize = 12.sp)
                    }
                    Button(onClick = onDismiss, shape = RoundedCornerShape(10.dp)) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun NativeVaultBody(snap: UnifiedSnapshot) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(snap.vaultApps, query) {
        if (query.isBlank()) snap.vaultApps
        else snap.vaultApps.filter {
            it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Filter Vault apps...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(filtered, key = { it.packageName }) { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(cs.surfaceVariant.copy(alpha = 0.4f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, fontWeight = FontWeight.SemiBold, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val status = when {
                            app.isStudyApp -> "Study app (free)"
                            app.unlockedRemainingMin > 0 -> "Unlocked · ${app.unlockedRemainingMin}m left"
                            else -> "Locked · ${app.ratePer5} coins/5m"
                        }
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                app.isStudyApp -> ToolEmerald
                                app.unlockedRemainingMin > 0 -> ToolAmber
                                else -> cs.onSurfaceVariant
                            },
                        )
                    }
                    if (app.unlockedRemainingMin > 0) {
                        OutlinedButton(
                            onClick = {
                                QuestLinkHooks.relockApp(app.packageName)
                                Toast.makeText(ctx, "Relocked ${app.label}", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text(" Lock", fontSize = 11.sp)
                        }
                    } else {
                        TextButton(
                            onClick = {
                                QuestLinkHooks.toggleStudyApp(app.packageName, app.label, !app.isStudyApp)
                            },
                        ) {
                            Text(if (app.isStudyApp) "Unmark Study" else "Study", fontSize = 11.sp, color = ToolCyan)
                        }
                    }
                    IconButton(
                        onClick = { QuestLinkHooks.removeFromVault(app.packageName, app.label) },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = ToolDanger, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun NativeTimersBody(snap: UnifiedSnapshot) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    if (snap.unlockedApps.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No apps are temporarily unlocked right now.", color = cs.onSurfaceVariant)
        }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        items(snap.unlockedApps, key = { it.packageName }) { app ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.surfaceVariant.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.label, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                    Text("${app.remainingMin} min remaining", style = MaterialTheme.typography.labelSmall, color = ToolAmber)
                }
                OutlinedButton(
                    onClick = {
                        QuestLinkHooks.relockApp(app.packageName)
                        Toast.makeText(ctx, "Relocked ${app.label}", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("Relock Now", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun NativeSitesBody(snap: UnifiedSnapshot) {
    val cs = MaterialTheme.colorScheme
    var domain by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = domain,
                onValueChange = { domain = it },
                placeholder = { Text("example.com") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    if (domain.isNotBlank()) {
                        QuestLinkHooks.addBlockedSite(domain.trim())
                        domain = ""
                    }
                },
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(snap.blockedSites, key = { it }) { site ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(cs.surfaceVariant.copy(alpha = 0.4f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(site, color = cs.onSurface, fontWeight = FontWeight.Medium)
                    IconButton(onClick = { QuestLinkHooks.removeBlockedSite(site) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = ToolDanger, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun NativeRulesBody(snap: UnifiedSnapshot) {
    val cs = MaterialTheme.colorScheme
    val r = snap.rules
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        RuleStepper("Daily Fun Limit", "${r.funLimitMin} min", onMinus = {
            QuestLinkHooks.updateRules(funLimitMin = (r.funLimitMin - 5).coerceAtLeast(0))
        }, onPlus = {
            QuestLinkHooks.updateRules(funLimitMin = (r.funLimitMin + 5).coerceAtMost(360))
        })
        RuleStepper("Unlock Cost / 5 min", "${r.ratePer5} coins", onMinus = {
            QuestLinkHooks.updateRules(ratePer5 = (r.ratePer5 - 1).coerceAtLeast(1))
        }, onPlus = {
            QuestLinkHooks.updateRules(ratePer5 = (r.ratePer5 + 1).coerceAtMost(100))
        })
        RuleStepper("Study Minutes / Coin", "${r.studyMinPerCoin} min", onMinus = {
            QuestLinkHooks.updateRules(studyMinPerCoin = (r.studyMinPerCoin - 1).coerceAtLeast(1))
        }, onPlus = {
            QuestLinkHooks.updateRules(studyMinPerCoin = (r.studyMinPerCoin + 1).coerceAtMost(30))
        })
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Strict Mode", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                Text("Protects blocker rules from quick disabling", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
            Switch(checked = r.strictMode, onCheckedChange = { QuestLinkHooks.updateRules(strictMode = it) })
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Cultivation Realms", fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                Text("Show cultivation realm progression over XP", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
            Switch(checked = r.cultivationOn, onCheckedChange = { QuestLinkHooks.updateRules(cultivationOn = it) })
        }
    }
}

@Composable
private fun RuleStepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            Text(value, style = MaterialTheme.typography.labelSmall, color = ToolEmerald)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onMinus, shape = RoundedCornerShape(8.dp)) { Text("-") }
            OutlinedButton(onClick = onPlus, shape = RoundedCornerShape(8.dp)) { Text("+") }
        }
    }
}

@Composable
private fun NativeCoinLogBody(snap: UnifiedSnapshot) {
    val cs = MaterialTheme.colorScheme
    val fmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }
    if (snap.coinLog.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No coin transactions logged yet.", color = cs.onSurfaceVariant)
        }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
        items(snap.coinLog) { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(cs.surfaceVariant.copy(alpha = 0.4f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.source, fontWeight = FontWeight.SemiBold, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub = listOf(entry.detail, fmt.format(Date(entry.timestamp))).filter { it.isNotBlank() }.joinToString(" · ")
                    Text(sub, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = if (entry.amount >= 0) "+${entry.amount}" else "${entry.amount}",
                    fontWeight = FontWeight.Bold,
                    color = if (entry.amount >= 0) ToolEmerald else ToolDanger,
                )
            }
        }
    }
}

@Composable
private fun NativeBadgesBody(snap: UnifiedSnapshot) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
        items(snap.badges, key = { it.id }) { b ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (b.unlocked) ToolEmerald.copy(alpha = 0.14f) else cs.surfaceVariant.copy(alpha = 0.35f))
                    .border(1.dp, if (b.unlocked) ToolEmerald.copy(alpha = 0.5f) else cs.outlineVariant, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(b.title, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    Text(b.description, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
                Text(
                    text = if (b.unlocked) "UNLOCKED" else "LOCKED",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (b.unlocked) ToolEmerald else cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NativeIdeasBody(snap: UnifiedSnapshot) {
    val cs = MaterialTheme.colorScheme
    var text by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Capture an idea...") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    if (text.isNotBlank()) {
                        QuestLinkHooks.addIdea(text.trim(), "launcher")
                        text = ""
                    }
                },
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(snap.ideas) { idea ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(cs.surfaceVariant.copy(alpha = 0.4f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(idea.text, color = cs.onSurface, modifier = Modifier.weight(1f))
                    if (idea.tag.isNotBlank()) {
                        Text(idea.tag.uppercase(Locale.getDefault()), fontSize = 10.sp, color = ToolCyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun NativeReliabilityBody() {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val snap by QuestLinkHooks.unifiedState.collectAsState()
    val perms = snap.permissions
    LaunchedEffect(Unit) { QuestLinkHooks.refreshUnified() }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        item {
            PermCheckRow("Accessibility Blocker", "Required for Vault, Shorts & YouTube Gate", perms.accessibility) {
                QuestLinkHooks.requestPermission(ctx, "accessibility")
            }
        }
        item {
            PermCheckRow("Draw Over Other Apps", "Required for lock screen & Focus overlay", perms.overlay) {
                QuestLinkHooks.requestPermission(ctx, "overlay")
            }
        }
        item {
            PermCheckRow("Usage Access", "Tracks daily app usage and study sessions", perms.usageAccess) {
                QuestLinkHooks.requestPermission(ctx, "usage")
            }
        }
        item {
            PermCheckRow("Battery Unrestricted", "Prevents Android from killing the blocker", perms.batteryExempt) {
                QuestLinkHooks.requestPermission(ctx, "battery")
            }
        }
        item {
            PermCheckRow("Notifications", "Unlock timers, reminders & Focus alerts", perms.notifications) {
                QuestLinkHooks.requestPermission(ctx, "notifications")
            }
        }
        item {
            PermCheckRow("Notification Access", "Music detection while studying", perms.notificationAccess) {
                QuestLinkHooks.requestPermission(ctx, "notification_access")
            }
        }
        item {
            PermCheckRow("Device Admin", "Protects Focus Mode & blocker", perms.deviceAdmin) {
                QuestLinkHooks.requestPermission(ctx, "device_admin")
            }
        }
        item {
            PermCheckRow("Default Launcher", "Keeps QuestPhone as your home screen", perms.defaultLauncher) {
                QuestLinkHooks.requestPermission(ctx, "default_launcher")
            }
        }
        item {
            Text(
                text = "Synced permissions (${perms.allGrantedCount}/8) apply to both QuestBlock and QuestPhone.",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PermCheckRow(title: String, subtitle: String, granted: Boolean?, onFix: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(cs.surfaceVariant.copy(alpha = 0.4f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
        OutlinedButton(onClick = onFix, shape = RoundedCornerShape(8.dp)) {
            val label = when (granted) {
                true -> "OK"
                false -> "Fix"
                null -> "Open"
            }
            Text(label, fontSize = 12.sp, color = if (granted == true) ToolEmerald else ToolAmber)
        }
    }
}
