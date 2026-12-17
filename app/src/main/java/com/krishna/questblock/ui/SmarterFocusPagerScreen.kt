package com.krishna.questblock.ui

import android.content.Intent
import android.provider.Settings
import android.telecom.TelecomManager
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krishna.questblock.data.MAX_FOCUS_SUITCASE_APPS
import com.krishna.questblock.data.SmarterPrefs
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PAGER_DURATIONS = listOf(15, 25, 30, 45, 60, 90)

/**
 * SmarterPhone-style Pager Focus screen replacing the standard Focus page.
 * Idle: pick duration + 3 Suitcase study apps (+ always-on Phone dialer) and launch Strict Pager Focus.
 * Active: ultra-minimal monochrome LCD countdown + 3 Suitcase apps + Phone dialer (strict, no give-up).
 */
@Composable
fun SmarterFocusPagerScreen(vm: FocusViewModel) {
    val ctx = LocalContext.current
    SmarterPrefs.ensureLoaded(ctx)
    val colors = SmarterPrefs.resolveColors()

    val player by vm.player.collectAsStateWithLifecycle()
    val installed by vm.installed.collectAsStateWithLifecycle()

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            if (player.focusModeUntil in 1..nowMs) vm.settle()
            delay(1000L)
        }
    }

    val active = player.focusModeUntil > nowMs
    val leftMs = (player.focusModeUntil - nowMs).coerceAtLeast(0L)
    val dialerPkg = remember {
        runCatching { ctx.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull().orEmpty()
    }

    fun launchPkg(pkg: String) {
        if (pkg.isBlank()) return
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(i) }
    }

    fun openPagerHome() {
        SmarterPrefs.setPager(ctx, true)
        val i = Intent(ctx, LauncherActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        runCatching { ctx.startActivity(i) }
    }

    if (active) {
        val totalSec = (leftMs / 1000L).toInt()
        val mins = totalSec / 60
        val secs = totalSec % 60
        val allowedSet = remember(player.focusModeUntil) { vm.allowed().take(MAX_FOCUS_SUITCASE_APPS) }
        val byPkg = remember(installed) { installed.associateBy { it.pkg } }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            val isTest = remember(player.focusModeUntil) { vm.isTestSession() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LcdInvertedPill(if (isTest) "TEST FOCUS · PAGER" else "STRICT FOCUS · PAGER", colors)
                Text(if (isTest) "FREE GIVE UP" else "NO ESCAPE", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TIME REMAINING", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.4.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "%02d:%02d".format(mins, secs),
                    color = colors.ink,
                    fontFamily = LcdMono,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "+${vm.bonus()} COINS ON FINISH",
                    color = colors.muted,
                    fontFamily = LcdMono,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                )
            }

            LcdFrameBox(colors = colors, padding = 12.dp) {
                Text("SUITCASE APPS (3 + DIALER)", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    allowedSet.forEach { pkg ->
                        val label = byPkg[pkg]?.label ?: pkg.substringAfterLast('.')
                        Column(
                            modifier = Modifier.weight(1f).clickable { launchPkg(pkg) }.padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            LcdPixelAppGlyph(label = label, pkg = pkg, colors = colors, modifier = Modifier.size(30.dp))
                            Text(label, color = colors.ink, fontFamily = LcdMono, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    // Always-on Phone dialer
                    Column(
                        modifier = Modifier.weight(1f).clickable {
                            if (dialerPkg.isNotBlank()) launchPkg(dialerPkg)
                            else runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }.padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        LcdPixelAppGlyph(label = "Phone", pkg = dialerPkg, colors = colors, modifier = Modifier.size(30.dp))
                        Text("Phone", color = colors.ink, fontFamily = LcdMono, fontSize = 10.sp, maxLines = 1)
                    }
                }
            }

            if (isTest) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.border)
                        .clickable { vm.end() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "GIVE UP (TEST FOCUS)",
                        color = colors.ink,
                        fontFamily = LcdMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                }
            } else {
                Text(
                    text = "Home, Recents, Settings and non-suitcase apps snap back here until 00:00.",
                    color = colors.muted,
                    fontFamily = LcdMono,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    // ── IDLE PAGER FOCUS SETUP ──
    var selectedMin by remember { mutableIntStateOf(25) }
    var pickedApps by remember { mutableStateOf(vm.allowed().take(MAX_FOCUS_SUITCASE_APPS).toSet()) }
    var pickingSuitcase by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    val dateStr = remember(nowMs) { SimpleDateFormat("EEE MMM d", Locale.US).format(Date(nowMs)) }
    val timeStr = remember(nowMs) { SimpleDateFormat("h:mma", Locale.US).format(Date(nowMs)).lowercase() }

    if (pickingSuitcase) {
        val filtered = remember(installed, search) {
            if (search.isBlank()) installed else installed.filter { it.label.contains(search, ignoreCase = true) }
        }
        Column(
            modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LcdBackHeader(
                title = "Suitcase (${pickedApps.size}/$MAX_FOCUS_SUITCASE_APPS)",
                colors = colors,
                onBack = { pickingSuitcase = false },
            )
            Box(modifier = Modifier.fillMaxWidth().border(1.dp, colors.border).padding(horizontal = 10.dp, vertical = 8.dp)) {
                if (search.isEmpty()) Text("Filter apps...", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
                BasicTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp),
                    cursorBrush = SolidColor(colors.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                filtered.forEachIndexed { idx, app ->
                    val on = app.pkg in pickedApps
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            pickedApps = when {
                                on -> pickedApps - app.pkg
                                pickedApps.size < MAX_FOCUS_SUITCASE_APPS -> pickedApps + app.pkg
                                else -> pickedApps
                            }
                        }.padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(app.label, color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text(if (on) "[SUITCASE]" else "[ ]", color = if (on) colors.ink else colors.muted, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                    }
                    if (idx < filtered.lastIndex) LcdDottedDivider(colors)
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LcdInvertedPill("PAGER · FOCUS", colors)
            Text("$dateStr · $timeStr", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
        }

        // Giant quiet Pager clock readout
        LcdFrameBox(colors = colors, padding = 18.dp) {
            Text("STRICT PAGER SESSION", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(6.dp))
            Text(
                text = "%02d:00".format(selectedMin),
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PAGER_DURATIONS.forEach { m ->
                    LcdToggleBadge("${m}m", selectedMin == m, colors, { selectedMin = m }, Modifier.weight(1f).height(32.dp))
                }
            }
        }

        // Suitcase & Pager DND box
        LcdFrameBox(colors = colors, padding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { pickingSuitcase = true },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("SUITCASE APPS", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                    Spacer(Modifier.height(2.dp))
                    Text("${pickedApps.size} of $MAX_FOCUS_SUITCASE_APPS study apps + Phone", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp)
                }
                Text("EDIT >", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
            }
            Spacer(Modifier.height(10.dp))
            LcdDottedDivider(colors)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Home Pager Mode", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp)
                    Text("Strip Home down to clock + essentials", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                }
                LcdToggleBadge(if (SmarterPrefs.pagerEnabled) "ON" else "OFF", SmarterPrefs.pagerEnabled, colors, onClick = {
                    SmarterPrefs.setPager(ctx, !SmarterPrefs.pagerEnabled)
                })
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clickable {
                    runCatching { ctx.startActivity(Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)) }
                        .onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) } }
                },
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Do Not Disturb settings", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
                Text(">", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
            }
        }

        // Start button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.ink)
                .background(colors.pillBg)
                .clickable {
                    vm.start(
                        durationMs = selectedMin * 60_000L,
                        quest = null,
                        allowed = pickedApps,
                        strict = true,
                    )
                    openPagerHome()
                }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "START STRICT PAGER (${selectedMin}M · +${vm.bonus()} COINS)",
                color = colors.pillFg,
                fontFamily = LcdMono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
        }

        // Test Focus button (real lock + free Give Up)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border)
                .clickable {
                    vm.start(
                        durationMs = 2 * 60_000L,
                        quest = null,
                        allowed = pickedApps,
                        strict = true,
                        isTest = true,
                    )
                    openPagerHome()
                }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "TEST FOCUS (2M PAGER LOCK + FREE GIVE UP)",
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
        }
    }
}

/**
 * Monochrome LCD Pager Lockdown screen shown when the user tries to leave Strict Focus.
 */
@Composable
fun SmarterFocusLockPagerView(
    pkg: String,
    onReturnFocus: () -> Unit,
) {
    val ctx = LocalContext.current
    SmarterPrefs.ensureLoaded(ctx)
    val colors = SmarterPrefs.resolveColors()
    val label = remember(pkg) {
        runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            LcdInvertedPill("STRICT FOCUS · PAGER", colors)
            Text("LOCKED", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LcdPixelAppGlyph(label = label, pkg = pkg, colors = colors, modifier = Modifier.size(38.dp))
            Text(label, color = colors.ink, fontFamily = LcdMono, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text("Not in your 3 allowed Suitcase apps.", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp, textAlign = TextAlign.Center)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.ink)
                .background(colors.pillBg)
                .clickable(onClick = onReturnFocus)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("RETURN TO PAGER FOCUS", color = colors.pillFg, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        }
    }
}
