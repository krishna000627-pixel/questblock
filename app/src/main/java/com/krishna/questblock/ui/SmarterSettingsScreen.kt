package com.krishna.questblock.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.SmarterPrefs
import com.krishna.questblock.data.UsageTracker
import com.krishna.questblock.data.YtMusicEngine
import com.krishna.questblock.util.Perms

@Composable
fun SmarterSettingsScreen(
    onBack: () -> Unit,
    onOpenLockScreens: () -> Unit,
    onOpenQuestBlockApp: () -> Unit = {},
    initialSubPage: String? = null,
) {
    val ctx = LocalContext.current
    SmarterPrefs.ensureLoaded(ctx)
    val colors = SmarterPrefs.resolveColors()
    var subPage by remember(initialSubPage) { mutableStateOf(initialSubPage) }

    BackHandler(enabled = subPage != null) {
        if (initialSubPage != null) onBack() else subPage = null
    }

    when (subPage) {
        "theme" -> SmarterThemePickerView(colors, onBack = { if (initialSubPage != null) onBack() else subPage = null })
        "apps" -> SmarterAppsSettingsView(colors, onBack = { if (initialSubPage != null) onBack() else subPage = null })
        "widgets" -> SmarterWidgetsSettingsView(colors, onBack = { if (initialSubPage != null) onBack() else subPage = null })
        "focus" -> SmarterFocusSettingsView(colors, onBack = { if (initialSubPage != null) onBack() else subPage = null }, onOpenFocus = { onOpenQuestBlockApp() })
        "pager" -> SmarterPagerSettingsView(colors, onBack = { if (initialSubPage != null) onBack() else subPage = null })
        "permissions" -> SmarterPermissionsView(colors, onBack = { if (initialSubPage != null) onBack() else subPage = null })
        "data" -> SmarterDataView(colors, onBack = { if (initialSubPage != null) onBack() else subPage = null })
        "walkman" -> WalkmanSettingsView(colors = colors, onBack = { if (initialSubPage != null) onBack() else subPage = null })
        else -> {
            var resumeTick by remember { mutableIntStateOf(0) }
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) resumeTick++ }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }
            val isDefaultHome = remember(resumeTick) { isQuestBlockDefaultLauncher(ctx) }
            val missingPerms = remember(resumeTick) { countMissingPerms(ctx, isDefaultHome) }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.bg)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LcdBackHeader(title = "SmarterPhone settings", colors = colors, onBack = onBack)

                // SCREEN
                LcdFrameBox(colors) {
                    Text("SCREEN", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(10.dp))
                    SettingsNavRow("Theme", "${SmarterPrefs.paletteSpec().name} ▸", colors) { subPage = "theme" }
                    Spacer(Modifier.height(10.dp))
                    SettingsNavRow("Lock screen", "${SmarterPrefs.activeLockScreen.replaceFirstChar { it.uppercase() }} ▸", colors, onOpenLockScreens)
                    Spacer(Modifier.height(12.dp))
                    Text("Colors", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LcdToggleBadge("LIGHT", SmarterPrefs.colorMode == 0, colors, { SmarterPrefs.setColorModeValue(ctx, 0) }, Modifier.weight(1f).height(34.dp))
                        LcdToggleBadge("DARK", SmarterPrefs.colorMode == 1, colors, { SmarterPrefs.setColorModeValue(ctx, 1) }, Modifier.weight(1f).height(34.dp))
                        LcdToggleBadge("FOLLOW SUN", SmarterPrefs.colorMode == 2, colors, { SmarterPrefs.setColorModeValue(ctx, 2) }, Modifier.weight(1f).height(34.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    LcdSegmentedBar("Tint", SmarterPrefs.tintLevel, colors) { SmarterPrefs.setTint(ctx, it) }
                    Spacer(Modifier.height(14.dp))
                    LcdSegmentedBar("Contrast", SmarterPrefs.contrastLevel, colors) { SmarterPrefs.setContrast(ctx, it) }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Notification bar", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp)
                        LcdToggleBadge(
                            label = if (SmarterPrefs.hideStatusBar) "HIDE" else "SHOW",
                            active = SmarterPrefs.hideStatusBar,
                            colors = colors,
                            onClick = { SmarterPrefs.setHideStatusBarValue(ctx, !SmarterPrefs.hideStatusBar) },
                        )
                    }
                }

                // HOME
                LcdFrameBox(colors) {
                    Text("HOME", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(10.dp))
                    SettingsNavRow("Apps", "${SmarterPrefs.essentials.size} on Home ▸", colors) { subPage = "apps" }
                    Spacer(Modifier.height(10.dp))
                    val wSummary = if (SmarterPrefs.homeWidgets.isEmpty()) "None" else SmarterPrefs.homeWidgets.joinToString(", ") { if (it == "habits") "Quests" else it.replaceFirstChar { c -> c.uppercase() } }
                    SettingsNavRow("Widgets", "$wSummary ▸", colors) { subPage = "widgets" }
                    Spacer(Modifier.height(10.dp))
                    SettingsNavRow("Focus", "Pager ▸", colors) { subPage = "focus" }
                    Spacer(Modifier.height(10.dp))
                    SettingsNavRow("Pager", "${if (SmarterPrefs.pagerEnabled) "On" else "Off"} ▸", colors) { subPage = "pager" }
                    Spacer(Modifier.height(10.dp))
                    SettingsNavRow("Walkman YT Music", "${if (SmarterPrefs.walkmanLockedAsPage) "Locked" else if (SmarterPrefs.walkmanShowOnHome) "On Home" else "Hidden"} ▸", colors) { subPage = "walkman" }
                }

                // REGION
                LcdFrameBox(colors) {
                    Text("REGION", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(10.dp))
                    SettingsNavRow("Time zones", if (SmarterPrefs.extraTimeZone.isBlank()) "Just here ▸" else "${SmarterPrefs.extraTimeZone} ▸", colors) {
                        val next = if (SmarterPrefs.extraTimeZone.isBlank()) "UTC" else ""
                        SmarterPrefs.setExtraTz(ctx, next)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Temperature", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LcdToggleBadge("BOTH", SmarterPrefs.tempUnit == 0, colors, { SmarterPrefs.setTempUnitValue(ctx, 0) }, Modifier.weight(1f).height(34.dp))
                        LcdToggleBadge("°C", SmarterPrefs.tempUnit == 1, colors, { SmarterPrefs.setTempUnitValue(ctx, 1) }, Modifier.weight(1f).height(34.dp))
                        LcdToggleBadge("°F", SmarterPrefs.tempUnit == 2, colors, { SmarterPrefs.setTempUnitValue(ctx, 2) }, Modifier.weight(1f).height(34.dp))
                    }
                }

                // PHONE & QUESTBLOCK
                LcdFrameBox(colors) {
                    Text("PHONE", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(10.dp))
                    SettingsNavRow("Permissions", if (missingPerms == 0) "All set ▸" else "$missingPerms to allow ▸", colors) { subPage = "permissions" }
                    Spacer(Modifier.height(10.dp))
                    SettingsNavRow("Your data", "Export & reset ▸", colors) { subPage = "data" }
                    Spacer(Modifier.height(10.dp))
                    SettingsNavRow("Your phone", if (isDefaultHome) "Default home ▸" else "Change home app ▸", colors) {
                        runCatching { ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                    }
                    Spacer(Modifier.height(10.dp))
                    LcdDottedDivider(colors)
                    Spacer(Modifier.height(10.dp))
                    SettingsNavRow("QuestBlock RPG Hub", "Quests, Focus, Vault ▸", colors, onOpenQuestBlockApp)
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    left: String,
    right: String,
    colors: SmarterLcdColors,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(left, color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp)
        Text(right, color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
    }
}

@Composable
private fun SmarterThemePickerView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var previewId by remember { mutableStateOf(SmarterPrefs.paletteId) }
    var previewDark by remember { mutableStateOf(colors.isDark) }
    val spec = SmarterPrefs.paletteSpec(previewId)
    val previewColors = SmarterPrefs.resolveColors(previewId, previewDark, SmarterPrefs.tintLevel, SmarterPrefs.contrastLevel)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(previewColors.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LcdBackHeader(title = spec.name, colors = previewColors, onBack = onBack)
        LcdInvertedPill("THEME", previewColors)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, previewColors.border)
                .clickable {
                    SmarterPrefs.setPalette(ctx, previewId)
                    SmarterPrefs.setColorModeValue(ctx, if (previewDark) 1 else 0)
                    ShopTheme = "theme_ds_pocket"
                    applyLockScreenWallpaper(ctx, SmarterPrefs.activeLockScreen, previewColors)
                    Toast.makeText(ctx, "${spec.name} LCD theme & wallpaper applied", Toast.LENGTH_SHORT).show()
                    onBack()
                }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("USE THIS THEME", color = previewColors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        }
        Text(spec.subtitle, color = previewColors.muted, fontFamily = LcdMono, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LcdToggleBadge("LIGHT", !previewDark, previewColors, { previewDark = false }, Modifier.weight(1f).height(34.dp))
            LcdToggleBadge("DARK", previewDark, previewColors, { previewDark = true }, Modifier.weight(1f).height(34.dp))
        }
        LcdFrameBox(previewColors) {
            SmarterPrefs.PALETTES.forEachIndexed { idx, p ->
                val active = p.id == previewId
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { previewId = p.id }.padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(p.name, color = previewColors.ink, fontFamily = LcdMono, fontSize = 14.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        Text(p.subtitle, color = previewColors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                    }
                    if (p.id == SmarterPrefs.paletteId) LcdInvertedPill("IN USE", previewColors)
                }
                if (idx < SmarterPrefs.PALETTES.lastIndex) LcdDottedDivider(previewColors)
            }
        }
    }
}

@Composable
private fun SmarterAppsSettingsView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf("essentials") } // essentials, hidden, rename
    var search by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var renameInput by remember { mutableStateOf("") }

    val allApps = remember {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                val label = ri.loadLabel(pm)?.toString() ?: pkg
                pkg to label
            }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }
    val filtered = remember(allApps, search) {
        if (search.isBlank()) allApps else allApps.filter { it.second.contains(search, ignoreCase = true) }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LcdBackHeader(title = "Apps", colors = colors, onBack = onBack)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            LcdToggleBadge("HOME (${SmarterPrefs.essentials.size})", tab == "essentials", colors, { tab = "essentials" }, Modifier.weight(1f))
            LcdToggleBadge("HIDE (${SmarterPrefs.hiddenApps.size})", tab == "hidden", colors, { tab = "hidden" }, Modifier.weight(1f))
            LcdToggleBadge("RENAME", tab == "rename", colors, { tab = "rename" }, Modifier.weight(1f))
            LcdToggleBadge("PKGS", tab == "pkgs", colors, { tab = "pkgs" }, Modifier.weight(1f))
        }
        if (tab == "pkgs") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LcdToggleBadge(
                    label = "COPY ALL (${allApps.size})",
                    active = true,
                    colors = colors,
                    onClick = {
                        val dump = allApps.joinToString("\n") { (p, l) -> "$l | $p" }
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("questblock_all_pkgs", dump))
                        Toast.makeText(ctx, "Copied ${allApps.size} apps + packages", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                )
                LcdToggleBadge(
                    label = "PKGS ONLY",
                    active = false,
                    colors = colors,
                    onClick = {
                        val dump = allApps.joinToString("\n") { (p, _) -> p }
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("questblock_pkgs_only", dump))
                        Toast.makeText(ctx, "Copied ${allApps.size} package names", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().border(1.dp, colors.border).padding(horizontal = 10.dp, vertical = 8.dp)) {
            if (search.isEmpty()) Text("Filter ${allApps.size} apps...", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
            BasicTextField(
                value = search,
                onValueChange = { search = it },
                singleLine = true,
                textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp),
                cursorBrush = SolidColor(colors.ink),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (renameTarget != null) {
            LcdFrameBox(colors) {
                Text("RENAME: ${renameTarget!!.second}", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                BasicTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp),
                    cursorBrush = SolidColor(colors.ink),
                    modifier = Modifier.fillMaxWidth().border(1.dp, colors.border).padding(8.dp),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LcdToggleBadge("SAVE", true, colors, {
                        SmarterPrefs.renameApp(ctx, renameTarget!!.first, renameInput)
                        renameTarget = null
                    })
                    LcdToggleBadge("RESET", false, colors, {
                        SmarterPrefs.renameApp(ctx, renameTarget!!.first, "")
                        renameTarget = null
                    })
                }
            }
        }

        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            filtered.forEachIndexed { idx, (pkg, label) ->
                val shownName = SmarterPrefs.renamedApps[pkg] ?: label
                val marked = when (tab) {
                    "essentials" -> pkg in SmarterPrefs.essentials
                    "hidden" -> pkg in SmarterPrefs.hiddenApps
                    else -> pkg in SmarterPrefs.renamedApps
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            when (tab) {
                                "essentials" -> SmarterPrefs.toggleEssential(ctx, pkg)
                                "hidden" -> SmarterPrefs.toggleHiddenApp(ctx, pkg)
                                "pkgs" -> {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    cm.setPrimaryClip(android.content.ClipData.newPlainText("pkg", "$shownName | $pkg"))
                                    Toast.makeText(ctx, "Copied $pkg", Toast.LENGTH_SHORT).show()
                                }
                                else -> { renameTarget = pkg to label; renameInput = shownName }
                            }
                        }
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(shownName, color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp)
                        if (tab == "pkgs") {
                            Text(pkg, color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
                        }
                    }
                    Text(
                        text = when (tab) {
                            "essentials" -> if (marked) "[ON HOME]" else "[ ]"
                            "hidden" -> if (marked) "[HIDDEN]" else "[ ]"
                            "pkgs" -> "COPY"
                            else -> if (marked) "EDITED" else "EDIT"
                        },
                        color = if (marked) colors.ink else colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 11.sp,
                        fontWeight = if (marked) FontWeight.Bold else FontWeight.Normal,
                    )
                }
                if (idx < filtered.lastIndex) LcdDottedDivider(colors)
            }
        }
    }
}

@Composable
private fun SmarterWidgetsSettingsView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LcdBackHeader(title = "Widgets", colors = colors, onBack = onBack)
        Text(
            "Choose what shows under the date, and up to two widgets for the box below it. One fills the whole box; two share it. With none, Home has more room for apps.",
            color = colors.muted,
            fontFamily = LcdMono,
            fontSize = 12.sp,
        )
        LcdFrameBox(colors) {
            Text("UNDER THE DATE", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Quests & coins", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp)
                LcdToggleBadge(if (SmarterPrefs.showStepsCell) "SHOW" else "HIDE", SmarterPrefs.showStepsCell, colors, onClick = {
                    SmarterPrefs.setShowSteps(ctx, !SmarterPrefs.showStepsCell)
                })
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Longest break & screen time", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp)
                LcdToggleBadge(if (SmarterPrefs.showBreakCell) "SHOW" else "HIDE", SmarterPrefs.showBreakCell, colors, onClick = {
                    SmarterPrefs.setShowBreak(ctx, !SmarterPrefs.showBreakCell)
                })
            }
        }
        LcdFrameBox(colors) {
            Text("ON HOME (MAX 2)", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            SmarterPrefs.WIDGET_IDS.forEachIndexed { idx, wid ->
                val checked = wid in SmarterPrefs.homeWidgets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val cur = SmarterPrefs.homeWidgets.toMutableList()
                            if (checked) cur.remove(wid) else if (cur.size < 2) cur.add(wid)
                            SmarterPrefs.setHomeWidgetsList(ctx, cur)
                        }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("${if (checked) "[x]" else "[ ]"}  ${wid.replaceFirstChar { it.uppercase() }}", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp)
                    if (checked) Text("#${SmarterPrefs.homeWidgets.indexOf(wid) + 1}", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                }
                if (idx < SmarterPrefs.WIDGET_IDS.lastIndex) LcdDottedDivider(colors)
            }
        }
    }
}

@Composable
private fun SmarterFocusSettingsView(colors: SmarterLcdColors, onBack: () -> Unit, onOpenFocus: () -> Unit = {}) {
    val ctx = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LcdBackHeader(title = "Focus", colors = colors, onBack = onBack)
        LcdFrameBox(colors) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Code before non-essential apps", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp, modifier = Modifier.weight(1f))
                LcdToggleBadge(if (SmarterPrefs.codeGateEnabled) "ON" else "OFF", SmarterPrefs.codeGateEnabled, colors, onClick = {
                    SmarterPrefs.setCodeGate(ctx, !SmarterPrefs.codeGateEnabled)
                })
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "A code to type before any app that isn't on Home. It's always shown on screen, so it slows you down but never locks you out. Apps on Home never ask.",
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(12.dp))
            Text("Code length", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(4, 6, 8).forEach { len ->
                    LcdToggleBadge("$len DIGITS", SmarterPrefs.codeLength == len, colors, { SmarterPrefs.setCodeLen(ctx, len) }, Modifier.weight(1f).height(34.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            LcdDottedDivider(colors)
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Code before Coin Unlock too", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp, modifier = Modifier.weight(1f))
                LcdToggleBadge(if (SmarterPrefs.codeBeforeBlocked) "ON" else "OFF", SmarterPrefs.codeBeforeBlocked, colors, onClick = {
                    SmarterPrefs.setCodeBeforeBlockedApps(ctx, !SmarterPrefs.codeBeforeBlocked)
                })
            }
            Spacer(Modifier.height(12.dp))
            LcdDottedDivider(colors)
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Good morning screen", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp, modifier = Modifier.weight(1f))
                LcdToggleBadge(if (SmarterPrefs.goodMorningEnabled) "ON" else "OFF", SmarterPrefs.goodMorningEnabled, colors, onClick = {
                    SmarterPrefs.setGoodMorning(ctx, !SmarterPrefs.goodMorningEnabled)
                })
            }
            Spacer(Modifier.height(4.dp))
            Text("Your day at a glance after a long break from the phone, such as first thing in the morning.", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
            Spacer(Modifier.height(12.dp))
            LcdDottedDivider(colors)
            Spacer(Modifier.height(12.dp))
            SettingsNavRow("Test Focus (real lock + Give Up)", "OPEN ▸", colors, onOpenFocus)
        }
    }
}

@Composable
private fun SmarterPagerSettingsView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LcdBackHeader(title = "Pager", colors = colors, onBack = onBack)
        LcdFrameBox(colors) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pager", color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp)
                LcdToggleBadge(if (SmarterPrefs.pagerEnabled) "ON" else "OFF", SmarterPrefs.pagerEnabled, colors, onClick = {
                    SmarterPrefs.setPager(ctx, !SmarterPrefs.pagerEnabled)
                })
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "When Pager is on, Home becomes a quiet pager: just the date, time, and your essential calls/messages.",
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(12.dp))
            LcdDottedDivider(colors)
            Spacer(Modifier.height(10.dp))
            SettingsNavRow("Do Not Disturb settings", ">", colors) {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)) }
                    .onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) } }
            }
        }
    }
}

@Composable
private fun SmarterPermissionsView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) resumeTick++ }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    val isHome = remember(resumeTick) { isQuestBlockDefaultLauncher(ctx) }
    val hasAccess = remember(resumeTick) { Perms.accessibilityEnabled(ctx) }
    val hasUsage = remember(resumeTick) { UsageTracker.hasAccess(ctx) }
    val hasOverlay = remember(resumeTick) { Perms.overlayGranted(ctx) }
    val hasBattery = remember(resumeTick) { Perms.batteryExempt(ctx) }
    val hasNotifPost = remember(resumeTick) { Perms.notificationsOk(ctx) }
    val hasNotifAccess = remember(resumeTick) { Perms.notificationAccess(ctx) }
    val hasCal = remember(resumeTick) { ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED }
    var hasStorage by remember(resumeTick) { mutableStateOf(YtMusicEngine.hasAudioStoragePermission(ctx)) }
    val storagePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasStorage = granted || YtMusicEngine.hasAudioStoragePermission(ctx)
        if (hasStorage) {
            Toast.makeText(ctx, "Audio storage permission granted", Toast.LENGTH_SHORT).show()
            YtMusicEngine.scanLocalAudio(ctx)
        } else {
            Toast.makeText(ctx, "Storage permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LcdBackHeader(title = "Permissions", colors = colors, onBack = onBack)
        Text(
            "Synced with QuestBlock blocker, Focus lockdown, and SmarterPhone Home.",
            color = colors.muted,
            fontFamily = LcdMono,
            fontSize = 11.sp,
        )
        LcdFrameBox(colors) {
            PermRow("Home app", "Set QuestBlock as your default launcher", isHome, colors) {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
            }
            LcdDottedDivider(colors)
            PermRow("Accessibility", "Vault blocker and Pager Focus lockdown", hasAccess, colors) {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            }
            LcdDottedDivider(colors)
            PermRow("Usage access", "Track app minutes and screen time", hasUsage, colors) {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
            }
            LcdDottedDivider(colors)
            PermRow("Display over apps", "Show T9 Pay Gate reliably over Vault apps", hasOverlay, colors) {
                runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${ctx.packageName}")))
                }
            }
            LcdDottedDivider(colors)
            PermRow("Battery unrestricted", "Keep QuestBlock blocker alive in background", hasBattery, colors) {
                runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:${ctx.packageName}")))
                }.onFailure {
                    runCatching { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                }
            }
            LcdDottedDivider(colors)
            PermRow("Notifications", "Show Focus timer and quest alerts", hasNotifPost, colors) {
                runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                }
            }
            LcdDottedDivider(colors)
            PermRow("Notification access", "Track media and study alerts", hasNotifAccess, colors) {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            }
            LcdDottedDivider(colors)
            PermRow("Calendar", "Show TODAY events on Home", hasCal, colors) {
                runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${ctx.packageName}")))
                }
            }
            LcdDottedDivider(colors)
            PermRow("Music & storage", "Read local audio files in Walkman", hasStorage, colors) {
                if (!hasStorage) {
                    storagePermLauncher.launch(YtMusicEngine.audioStoragePermission())
                } else {
                    runCatching {
                        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${ctx.packageName}")))
                    }
                }
            }
        }
    }
}

@Composable
private fun PermRow(title: String, sub: String, granted: Boolean, colors: SmarterLcdColors, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp)
            Text(sub, color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
        }
        LcdToggleBadge(if (granted) "DONE" else "ALLOW", granted, colors, onClick)
    }
}

@Composable
private fun SmarterDataView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LcdBackHeader(title = "Your data", colors = colors, onBack = onBack)
        LcdFrameBox(colors) {
            SettingsNavRow("Export your data (JSON)", "COPY ▸", colors) {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("QuestBlock SmarterPhone", SmarterPrefs.exportJson()))
                Toast.makeText(ctx, "Exported JSON to clipboard", Toast.LENGTH_SHORT).show()
            }
            Spacer(Modifier.height(12.dp))
            LcdDottedDivider(colors)
            Spacer(Modifier.height(12.dp))
            SettingsNavRow("Reset SmarterPhone defaults", "RESET ▸", colors) {
                SmarterPrefs.resetAll(ctx)
                Toast.makeText(ctx, "SmarterPhone settings reset", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun isQuestBlockDefaultLauncher(ctx: Context): Boolean {
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val res = runCatching { ctx.packageManager.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY) }.getOrNull()
    return res?.activityInfo?.packageName == ctx.packageName
}

private fun countMissingPerms(ctx: Context, isHome: Boolean): Int {
    var n = 0
    if (!isHome) n++
    if (!Perms.accessibilityEnabled(ctx)) n++
    if (!UsageTracker.hasAccess(ctx)) n++
    if (!Perms.overlayGranted(ctx)) n++
    if (!Perms.batteryExempt(ctx)) n++
    if (!Perms.notificationsOk(ctx)) n++
    if (!Perms.notificationAccess(ctx)) n++
    if (ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) n++
    if (!YtMusicEngine.hasAudioStoragePermission(ctx)) n++
    return n
}
