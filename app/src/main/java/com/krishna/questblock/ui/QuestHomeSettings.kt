package com.krishna.questblock.ui

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.krishna.questblock.data.LauncherAppEntry
import com.krishna.questblock.data.LauncherStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun QuestHomeSettings(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var config by remember { mutableStateOf(LauncherStore.loadConfig(ctx)) }
    var launcherEnabled by remember { mutableStateOf(LauncherStore.isLauncherEnabled(ctx)) }
    var isDefault by remember { mutableStateOf(LauncherStore.isDefaultHome(ctx)) }
    var installedApps by remember { mutableStateOf<List<LauncherAppEntry>>(emptyList()) }
    var showAppPicker by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                config = LauncherStore.loadConfig(ctx)
                launcherEnabled = LauncherStore.isLauncherEnabled(ctx)
                isDefault = LauncherStore.isDefaultHome(ctx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        installedApps = withContext(Dispatchers.IO) { LauncherStore.loadLaunchableApps(ctx) }
    }

    val appLabelMap = remember(installedApps) { installedApps.associate { it.packageName to it.label } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ColorText)
            }
            Text(
                text = "Quest Home Launcher",
                color = ColorText,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        // Status & Launcher Activation Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ColorSurface)
                .border(1.dp, ColorDivider, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, tint = ColorPrimary, modifier = Modifier.size(20.dp))
                    Text("Launcher Status", color = ColorText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Text(
                    text = if (isDefault) "ACTIVE DEFAULT" else "NOT DEFAULT",
                    color = if (isDefault) Color(0xFF10B981) else ColorMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Text(
                text = "Replace your home screen with QuestBlock's OLED focus HUD, 60-tick daily goal dial, live quests, and right-edge quick-app rail.",
                style = MaterialTheme.typography.bodySmall,
                color = ColorMuted,
            )

            QuestHomeSwitchRow(
                title = "Enable Home Launcher",
                subtitle = "Registers QuestHome in Android's Default Home App picker",
                checked = launcherEnabled,
                onCheckedChange = { on ->
                    LauncherStore.setLauncherEnabled(ctx, on)
                    launcherEnabled = on
                    isDefault = LauncherStore.isDefaultHome(ctx)
                },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (!launcherEnabled) {
                            LauncherStore.setLauncherEnabled(ctx, true)
                            launcherEnabled = true
                        }
                        LauncherStore.openDefaultHomeSettings(ctx)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ColorPrimary, contentColor = ColorOnPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Set Default Home", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        if (!launcherEnabled) {
                            LauncherStore.setLauncherEnabled(ctx, true)
                            launcherEnabled = true
                        }
                        val intent = Intent(ctx, QuestHomeActivity::class.java)
                        ctx.startActivity(intent)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Launch Preview", maxLines = 1)
                }
            }
        }

        // HUD Elements Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ColorSurface)
                .border(1.dp, ColorDivider, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("HUD Layout", color = ColorText, fontWeight = FontWeight.Bold, fontSize = 15.sp)

            QuestHomeSwitchRow(
                title = "OLED Grid Canvas",
                subtitle = "Subtle geometric grid lines and ambient glow",
                checked = config.showGridBg,
                onCheckedChange = {
                    LauncherStore.setShowGridBg(ctx, it)
                    config = config.copy(showGridBg = it)
                },
            )
            HorizontalDivider(color = ColorDivider)
            QuestHomeSwitchRow(
                title = "60-Tick Daily Goal Dial",
                subtitle = "Amber-to-emerald radial dial tracking today's focus minutes",
                checked = config.showDailyDial,
                onCheckedChange = {
                    LauncherStore.setShowDailyDial(ctx, it)
                    config = config.copy(showDailyDial = it)
                },
            )
            HorizontalDivider(color = ColorDivider)
            QuestHomeSwitchRow(
                title = "Today's Quests Card",
                subtitle = "Complete quests or launch Focus directly from Home",
                checked = config.showQuestsOnHome,
                onCheckedChange = {
                    LauncherStore.setShowQuestsOnHome(ctx, it)
                    config = config.copy(showQuestsOnHome = it)
                },
            )
            HorizontalDivider(color = ColorDivider)
            QuestHomeSwitchRow(
                title = "Right-Edge Quick-App Rail",
                subtitle = "Docked vertical shortcut rail on the right edge",
                checked = config.showQuickRail,
                onCheckedChange = {
                    LauncherStore.setShowQuickRail(ctx, it)
                    config = config.copy(showQuickRail = it)
                },
            )
            HorizontalDivider(color = ColorDivider)
            QuestHomeSwitchRow(
                title = "24-Hour Clock",
                subtitle = "Use 24-hour format for the home clock",
                checked = config.use24HourClock,
                onCheckedChange = {
                    LauncherStore.setUse24HourClock(ctx, it)
                    config = config.copy(use24HourClock = it)
                },
            )
            HorizontalDivider(color = ColorDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily Focus Target", color = ColorText, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text("${config.dailyGoalTargetMin} minutes per day", color = ColorMuted, fontSize = 12.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            val next = (config.dailyGoalTargetMin - 15).coerceAtLeast(15)
                            LauncherStore.setDailyGoalTargetMin(ctx, next)
                            config = config.copy(dailyGoalTargetMin = next)
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) { Text("-15") }
                    OutlinedButton(
                        onClick = {
                            val next = (config.dailyGoalTargetMin + 15).coerceAtMost(360)
                            LauncherStore.setDailyGoalTargetMin(ctx, next)
                            config = config.copy(dailyGoalTargetMin = next)
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) { Text("+15") }
                }
            }
        }

        // Quick-App Rail Manager
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ColorSurface)
                .border(1.dp, ColorDivider, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Quick-App Rail (${config.pinnedApps.size}/${LauncherStore.MAX_PINNED_APPS})",
                    color = ColorText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                OutlinedButton(
                    onClick = {
                        if (config.pinnedApps.size >= LauncherStore.MAX_PINNED_APPS) {
                            Toast.makeText(ctx, "Max ${LauncherStore.MAX_PINNED_APPS} pinned apps", Toast.LENGTH_SHORT).show()
                        } else {
                            showAppPicker = true
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Add App")
                }
            }

            if (config.pinnedApps.isEmpty()) {
                Text(
                    text = "No apps pinned yet. Tap Add App or pin apps from the QuestHome App Drawer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ColorMuted,
                )
            } else {
                config.pinnedApps.forEachIndexed { idx, pkg ->
                    val label = appLabelMap[pkg] ?: pkg.substringAfterLast('.')
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ColorBg)
                            .border(1.dp, ColorDivider, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                color = ColorText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = pkg,
                                color = ColorMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = {
                                val updated = LauncherStore.movePinnedApp(ctx, pkg, -1)
                                config = config.copy(pinnedApps = updated)
                            },
                            enabled = idx > 0,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move up", tint = ColorText)
                        }
                        IconButton(
                            onClick = {
                                val updated = LauncherStore.movePinnedApp(ctx, pkg, 1)
                                config = config.copy(pinnedApps = updated)
                            },
                            enabled = idx < config.pinnedApps.lastIndex,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move down", tint = ColorText)
                        }
                        IconButton(
                            onClick = {
                                val updated = LauncherStore.togglePinnedApp(ctx, pkg)
                                config = config.copy(pinnedApps = updated)
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color(0xFFEF4444))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showAppPicker) {
        QuickRailAppPickerDialog(
            apps = installedApps.filter { it.packageName !in config.pinnedApps },
            onDismiss = { showAppPicker = false },
            onSelect = { pkg ->
                val updated = LauncherStore.togglePinnedApp(ctx, pkg)
                config = config.copy(pinnedApps = updated)
                showAppPicker = false
            },
        )
    }
}

@Composable
private fun QuestHomeSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = ColorText, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(subtitle, color = ColorMuted, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ColorOnPrimary, checkedTrackColor = ColorPrimary),
        )
    }
}

@Composable
private fun QuickRailAppPickerDialog(
    apps: List<LauncherAppEntry>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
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
                .padding(horizontal = 16.dp, vertical = 32.dp),
            shape = RoundedCornerShape(18.dp),
            color = ColorBg,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, ColorDivider, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Pin App to Quick Rail", color = ColorText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ColorMuted)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search installed apps...", color = ColorMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ColorMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ColorSurface)
                                .border(1.dp, ColorDivider, RoundedCornerShape(10.dp))
                                .clickable { onSelect(app.packageName) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Column {
                                Text(app.label, color = ColorText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(app.packageName, color = ColorMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
