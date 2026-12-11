package com.krishna.questblock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.krishna.questblock.data.LauncherStore

@Composable
fun QuestHomeSettings(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var launcherEnabled by remember { mutableStateOf(LauncherStore.isLauncherEnabled(ctx)) }
    var isDefault by remember { mutableStateOf(LauncherStore.isDefaultHome(ctx)) }
    var syncEnabled by remember { mutableStateOf(LauncherStore.isSyncEnabled(ctx)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                launcherEnabled = LauncherStore.isLauncherEnabled(ctx)
                isDefault = LauncherStore.isDefaultHome(ctx)
                syncEnabled = LauncherStore.isSyncEnabled(ctx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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
                text = "QuestPhone Home Launcher",
                color = ColorText,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }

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
                    Text("Embedded QuestPhone v528", color = ColorText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Text(
                    text = if (isDefault) "ACTIVE DEFAULT" else "NOT DEFAULT",
                    color = if (isDefault) Color(0xFF10B981) else ColorMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Text(
                text = "Full QuestPhone launcher is embedded inside QuestBlock with unified blocking (QuestBlock BlockerAccessibilityService) and 1-tap switching.",
                style = MaterialTheme.typography.bodySmall,
                color = ColorMuted,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text("Enable Home Launcher", color = ColorText, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text("Shows QuestPhone in Android's Default Home App picker", color = ColorMuted, fontSize = 12.sp)
                }
                Switch(
                    checked = launcherEnabled,
                    onCheckedChange = { on ->
                        LauncherStore.setLauncherEnabled(ctx, on)
                        launcherEnabled = on
                        isDefault = LauncherStore.isDefaultHome(ctx)
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = ColorOnPrimary, checkedTrackColor = ColorPrimary),
                )
            }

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
                        LauncherStore.launchQuestPhone(ctx)
                        launcherEnabled = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Open QuestPhone", maxLines = 1)
                }
            }
        }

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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Sync, contentDescription = null, tint = ColorPrimary, modifier = Modifier.size(20.dp))
                Text("Linked Systems", color = ColorText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text("Live Coins & Streak Sync", color = ColorText, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text("Two-way sync between QuestBlock and QuestPhone coins and streak", color = ColorMuted, fontSize = 12.sp)
                }
                Switch(
                    checked = syncEnabled,
                    onCheckedChange = { on ->
                        LauncherStore.setSyncEnabled(ctx, on)
                        syncEnabled = on
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = ColorOnPrimary, checkedTrackColor = ColorPrimary),
                )
            }

            HorizontalDivider(color = ColorDivider)

            Text(
                text = "App Blocking: Unified under QuestBlock's BlockerAccessibilityService and YouTube Study Gate. QuestPhone's duplicate blocker and admin receiver are disabled automatically so both systems never conflict.",
                style = MaterialTheme.typography.bodySmall,
                color = ColorMuted,
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}
