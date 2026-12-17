package com.krishna.questblock.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.questblock.data.ChecklistItem
import com.krishna.questblock.data.DayCountdownItem
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.Flags
import com.krishna.questblock.data.SmarterPrefs
import com.krishna.questblock.data.UsageTracker
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.UUID

@Composable
fun SmarterExtrasScreen(
    onBack: () -> Unit,
    onOpenLockScreens: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenGame: (String) -> Unit,
    initialTool: String? = null,
) {
    val ctx = LocalContext.current
    SmarterPrefs.ensureLoaded(ctx)
    val colors = SmarterPrefs.resolveColors()
    var activeTool by remember(initialTool) { mutableStateOf(initialTool) }

    BackHandler(enabled = activeTool != null) {
        if (activeTool == "walkman" && SmarterPrefs.walkmanLockedAsPage) {
            Toast.makeText(ctx, "Walkman is locked. Turn LOCK off to exit.", Toast.LENGTH_SHORT).show()
        } else if (initialTool != null) {
            onBack()
        } else {
            activeTool = null
        }
    }

    when (activeTool) {
        "walkman" -> WalkmanYtMusicScreen(colors = colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "insights" -> InsightsExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "habits" -> HabitsEditorView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "checklist" -> ChecklistExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "notes" -> NotesExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "calculator" -> CalculatorExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "timer" -> TimerExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "feature_adder" -> FeatureAdderScreen(colors = colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "days" -> DaysExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "converter" -> ConverterExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "currency" -> CurrencyExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        else -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.bg)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                LcdBackHeader(title = "Extras", colors = colors, onBack = onBack)
                Spacer(Modifier.height(6.dp))

                LcdInvertedPill(text = "APPS", colors = colors)
                Spacer(Modifier.height(8.dp))
                val apps = buildList {
                    if (Flags.get("walkman_ytm")) {
                        add(Triple("walkman", "Walkman YT Music", "India picks, login, offline downloads") to "INCLUDED")
                    }
                    addAll(listOf(
                    Triple("insights", "Insights", "Your phone time and movement") to "INCLUDED",
                    Triple("habits", "Habits", "Three a day, ticked off") to "INCLUDED",
                    Triple("checklist", "Checklist", "A plain to-do list") to "OWNED",
                    Triple("notes", "Notes", "A plain memo pad") to "OWNED",
                    Triple("converter", "Converter", "Units, for travelers") to "OWNED",
                    Triple("currency", "Currency", "Exchange rates, for travelers") to "OWNED",
                    Triple("calculator", "Calculator", "Add, subtract, multiply, divide") to "OWNED",
                    Triple("timer", "Timer", "A countdown and a stopwatch") to "OWNED",
                    Triple("feature_adder", "Feature Adder", "Offline AI prompt, icons & settings") to "OWNED",
                    Triple("days", "Days", "Countdowns to the days ahead") to "OWNED",
                    ))
                }
                apps.forEachIndexed { idx, (triple, badge) ->
                    ExtrasRow(triple.second, triple.third, badge, colors) { activeTool = triple.first }
                    if (idx < apps.lastIndex) LcdDottedDivider(colors)
                }

                Spacer(Modifier.height(18.dp))
                LcdInvertedPill(text = "GAMES", colors = colors)
                Spacer(Modifier.height(8.dp))
                val games = listOf(
                    Triple("snake", "Snake", "Keypad controls") to "INCLUDED",
                    Triple("bricks", "Bricks", "Ten walls, three lives") to "OWNED",
                    Triple("pairs", "Pairs", "Find eight pairs") to "OWNED",
                    Triple("mines", "Mines", "Clear the board") to "OWNED",
                    Triple("raiders", "Raiders", "Ten waves, three lives") to "OWNED",
                    Triple("solitaire", "Solitaire", "The classic card game") to "OWNED",
                    Triple("chess", "Chess", "Against the phone or a friend") to "OWNED",
                    Triple("checkers", "Checkers", "Against the phone or a friend") to "OWNED",
                )
                games.forEachIndexed { idx, (triple, badge) ->
                    ExtrasRow(triple.second, triple.third, badge, colors) { onOpenGame(triple.first) }
                    if (idx < games.lastIndex) LcdDottedDivider(colors)
                }

                Spacer(Modifier.height(18.dp))
                LcdInvertedPill(text = "THEMES", colors = colors)
                Spacer(Modifier.height(8.dp))
                SmarterPrefs.PALETTES.forEachIndexed { idx, p ->
                    val inUse = SmarterPrefs.paletteId == p.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { SmarterPrefs.setPalette(ctx, p.id) }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier.size(26.dp).border(1.5.dp, colors.ink).background(Color(p.swatchHex)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.size(10.dp).background(Color(p.lightInk)))
                            }
                            Column {
                                Text(p.name, color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(p.subtitle, color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                            }
                        }
                        if (inUse) {
                            LcdInvertedPill("IN USE", colors)
                        } else {
                            Text("OWNED", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 0.8.sp)
                        }
                    }
                    if (idx < SmarterPrefs.PALETTES.lastIndex) LcdDottedDivider(colors)
                }

                Spacer(Modifier.height(18.dp))
                LcdInvertedPill(text = "LOCK SCREENS", colors = colors)
                Spacer(Modifier.height(8.dp))
                LOCK_SCREEN_ARTS.forEachIndexed { idx, art ->
                    val onLock = SmarterPrefs.activeLockScreen == art.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenLockScreens)
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Canvas(modifier = Modifier.size(34.dp).border(1.dp, colors.ink).padding(2.dp)) {
                                drawLockScreenArtCompose(art.id, colors.ink)
                            }
                            Column {
                                Text(art.title, color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(art.subtitle, color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                            }
                        }
                        if (onLock) {
                            LcdInvertedPill("ON LOCK SCREEN", colors)
                        } else {
                            Text(if (art.id == "plain") "INCLUDED" else "OWNED", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 0.8.sp)
                        }
                    }
                    if (idx < LOCK_SCREEN_ARTS.lastIndex) LcdDottedDivider(colors)
                }

                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .border(1.dp, colors.border)
                        .clickable { Toast.makeText(ctx, "All SmarterPhone extras included with QuestBlock", Toast.LENGTH_SHORT).show() }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text("RESTORE PURCHASES", color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Each item is included with QuestBlock. No account, no subscription.",
                    color = colors.muted,
                    fontFamily = LcdMono,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ExtrasRow(
    title: String,
    subtitle: String,
    badge: String,
    colors: SmarterLcdColors,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
        }
        Text(badge, color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 0.8.sp)
    }
}

// ── 1. HABITS EDITOR ──
@Composable
fun HabitsEditorView(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    var h0 by remember { mutableStateOf(SmarterPrefs.habits.getOrElse(0) { "" }) }
    var h1 by remember { mutableStateOf(SmarterPrefs.habits.getOrElse(1) { "" }) }
    var h2 by remember { mutableStateOf(SmarterPrefs.habits.getOrElse(2) { "" }) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            LcdBackHeader(title = "Habits", colors = colors, onBack = onBack)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Up to three things you want to do most days. They show on Home and reset each morning.",
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(16.dp))
            LcdFrameBox(colors) {
                HabitInputRow(1, "e.g. Read 10 pages", h0, colors) { h0 = it }
                LcdDottedDivider(colors)
                HabitInputRow(2, "e.g. Walk 20 minutes", h1, colors) { h1 = it }
                LcdDottedDivider(colors)
                HabitInputRow(3, "e.g. Call someone", h2, colors) { h2 = it }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, colors.ink)
                .background(colors.pillBg)
                .clickable {
                    SmarterPrefs.saveHabits(ctx, h0, h1, h2)
                    onBack()
                }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("DONE", color = colors.pillFg, fontFamily = LcdMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        }
    }
}

@Composable
private fun HabitInputRow(
    num: Int,
    placeholder: String,
    value: String,
    colors: SmarterLcdColors,
    onChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LcdInvertedPill("$num", colors)
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, color = colors.muted, fontFamily = LcdMono, fontSize = 13.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp),
                cursorBrush = SolidColor(colors.ink),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ── 2. INSIGHTS (Visual LCD Bar Chart + Daily Budget) ──
@Composable
private fun InsightsExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val hasUsage = UsageTracker.hasAccess(ctx)
    val todayStats = remember(hasUsage) {
        if (!hasUsage) emptyList() else {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val res = UsageTracker.foreground(ctx, cal.timeInMillis, System.currentTimeMillis())
            res.perPkg.entries
                .filter { it.value >= 60_000L && it.key != ctx.packageName }
                .sortedByDescending { it.value }
                .take(10)
                .map { (pkg, ms) ->
                    val label = runCatching {
                        ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
                    }.getOrDefault(pkg)
                    label to (ms / 60_000L).toInt()
                }
        }
    }
    val totalMin = todayStats.sumOf { it.second }
    val maxAppMin = (todayStats.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val budgetMin = 120 // 2h daily target

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        LcdBackHeader(title = "Insights", colors = colors, onBack = onBack)
        Spacer(Modifier.height(10.dp))
        LcdFrameBox(colors) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("TODAY'S SCREEN TIME", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                LcdInvertedPill("${((totalMin.toFloat() / budgetMin) * 100).toInt()}% OF 2H", colors)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (!hasUsage) "Grant Usage Access in Settings" else "${totalMin / 60}h ${totalMin % 60}m",
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )
            if (hasUsage) {
                Spacer(Modifier.height(10.dp))
                val segs = 16
                val filled = ((totalMin.toFloat() / budgetMin) * segs).toInt().coerceIn(0, segs)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (i in 0 until segs) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .border(1.dp, colors.ink)
                                .background(if (i < filled) colors.ink else Color.Transparent),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (todayStats.isEmpty()) {
            Text("No app usage recorded yet today.", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
        } else {
            LcdFrameBox(colors) {
                Text("TOP APPS TODAY", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(10.dp))
                todayStats.forEachIndexed { idx, (label, mins) ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label, color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("${mins}m", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        val frac = (mins.toFloat() / maxAppMin).coerceIn(0.06f, 1f)
                        Box(modifier = Modifier.fillMaxWidth().height(8.dp).border(1.dp, colors.border)) {
                            Box(modifier = Modifier.fillMaxWidth(frac).fillMaxHeight().background(colors.ink))
                        }
                    }
                    if (idx < todayStats.lastIndex) LcdDottedDivider(colors)
                }
            }
        }
    }
}

// ── 3. CHECKLIST (Drawn 14.dp Square Checkboxes + Progress + Clear Done) ──
@Composable
private fun ChecklistExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var input by remember { mutableStateOf("") }
    val items = SmarterPrefs.checklist
    val doneCount = items.count { it.done }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
    ) {
        LcdBackHeader(
            title = "Checklist",
            colors = colors,
            onBack = onBack,
            trailing = {
                if (items.isNotEmpty()) LcdInvertedPill("$doneCount/${items.size}", colors)
            },
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().border(1.5.dp, colors.ink).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (input.isEmpty()) Text("Add a task...", color = colors.muted, fontFamily = LcdMono, fontSize = 13.sp)
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp),
                    cursorBrush = SolidColor(colors.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            LcdToggleBadge("ADD", input.isNotBlank(), colors, onClick = {
                if (input.isNotBlank()) {
                    SmarterPrefs.saveChecklist(ctx, items + ChecklistItem(UUID.randomUUID().toString(), input.trim(), false))
                    input = ""
                }
            })
        }
        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (items.isEmpty()) {
                Text("Nothing on your checklist.", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
            }
            items.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val next = items.map { if (it.id == item.id) it.copy(done = !it.done) else it }
                            SmarterPrefs.saveChecklist(ctx, next)
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .border(1.5.dp, colors.ink)
                                .background(if (item.done) colors.ink else Color.Transparent),
                        )
                        Text(
                            text = item.text,
                            color = if (item.done) colors.muted else colors.ink,
                            fontFamily = LcdMono,
                            fontSize = 14.sp,
                            textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                        )
                    }
                    Text(
                        "DEL",
                        color = colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 10.sp,
                        modifier = Modifier.clickable {
                            SmarterPrefs.saveChecklist(ctx, items.filterNot { it.id == item.id })
                        }.padding(4.dp),
                    )
                }
                if (idx < items.lastIndex) LcdDottedDivider(colors)
            }
        }
        if (doneCount > 0) {
            Spacer(Modifier.height(8.dp))
            LcdToggleBadge(
                label = "CLEAR $doneCount COMPLETED",
                active = false,
                colors = colors,
                onClick = { SmarterPrefs.saveChecklist(ctx, items.filterNot { it.done }) },
                modifier = Modifier.fillMaxWidth().height(42.dp),
            )
        }
    }
}

// ── 4. NOTES (Word/Char Count + Copy/Clear + Pocket Memo Frame) ──
@Composable
private fun NotesExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf(SmarterPrefs.notesText) }
    val words = remember(text) { if (text.isBlank()) 0 else text.trim().split(Regex("\\s+")).size }
    val lines = remember(text) { if (text.isEmpty()) 0 else text.count { it == '\n' } + 1 }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LcdBackHeader(
            title = "Notes",
            colors = colors,
            onBack = { SmarterPrefs.saveNotes(ctx, text); onBack() },
            trailing = {
                Text("${text.length}C · ${words}W · ${lines}L", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
            },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.5.dp, colors.ink)
                .padding(12.dp),
        ) {
            if (text.isEmpty()) Text("Plain memo pad...", color = colors.muted, fontFamily = LcdMono, fontSize = 14.sp)
            BasicTextField(
                value = text,
                onValueChange = { text = it; SmarterPrefs.saveNotes(ctx, it) },
                textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp, lineHeight = 22.sp),
                cursorBrush = SolidColor(colors.ink),
                modifier = Modifier.fillMaxSize(),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LcdToggleBadge(
                label = "COPY",
                active = false,
                colors = colors,
                onClick = {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Notes", text))
                    Toast.makeText(ctx, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f).height(42.dp),
            )
            LcdToggleBadge(
                label = "CLEAR",
                active = false,
                colors = colors,
                onClick = { text = ""; SmarterPrefs.saveNotes(ctx, "") },
                modifier = Modifier.weight(1f).height(42.dp),
            )
            LcdToggleBadge(
                label = "SAVE",
                active = true,
                colors = colors,
                onClick = { SmarterPrefs.saveNotes(ctx, text); Toast.makeText(ctx, "Saved", Toast.LENGTH_SHORT).show() },
                modifier = Modifier.weight(1f).height(42.dp),
            )
        }
    }
}

// ── 5. CALCULATOR (Double-Bezel Casio LCD + Expression Tape + Full 5x4 Keypad) ──
@Composable
private fun CalculatorExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    var display by remember { mutableStateOf("0") }
    var tape by remember { mutableStateOf("") }
    var acc by remember { mutableStateOf<Double?>(null) }
    var op by remember { mutableStateOf<String?>(null) }
    var fresh by remember { mutableStateOf(true) }
    var lastAns by remember { mutableStateOf(0.0) }

    fun fmt(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "ERR"
        return if (v % 1.0 == 0.0 && kotlin.math.abs(v) < 1e12) v.toLong().toString()
        else "%.6f".format(v).trimEnd('0').trimEnd('.')
    }

    fun compute(a: Double, b: Double, oper: String): Double = when (oper) {
        "+" -> a + b
        "-" -> a - b
        "*" -> a * b
        "/" -> if (b == 0.0) Double.NaN else a / b
        else -> b
    }

    fun press(k: String) {
        when (k) {
            "C" -> { display = "0"; tape = ""; acc = null; op = null; fresh = true }
            "DEL" -> { display = if (display.length > 1) display.dropLast(1) else "0" }
            "+/-" -> {
                val cur = display.toDoubleOrNull() ?: return
                display = fmt(-cur)
            }
            "%" -> {
                val cur = display.toDoubleOrNull() ?: return
                display = fmt(cur / 100.0)
                fresh = true
            }
            "ANS" -> {
                display = fmt(lastAns)
                fresh = false
            }
            "+", "-", "*", "/" -> {
                val cur = display.toDoubleOrNull() ?: 0.0
                if (acc != null && op != null && !fresh) {
                    val res = compute(acc!!, cur, op!!)
                    acc = res
                    display = fmt(res)
                } else {
                    acc = cur
                }
                op = k
                tape = "${fmt(acc!!)} $k"
                fresh = true
            }
            "=" -> {
                val a = acc ?: return
                val b = display.toDoubleOrNull() ?: 0.0
                val curOp = op ?: return
                val res = compute(a, b, curOp)
                tape = "${fmt(a)} $curOp ${fmt(b)} ="
                display = fmt(res)
                if (!res.isNaN()) lastAns = res
                acc = null; op = null; fresh = true
            }
            "." -> {
                if (fresh) { display = "0."; fresh = false }
                else if ('.' !in display) display += "."
            }
            else -> {
                display = if (fresh || display == "0") k else display + k
                fresh = false
            }
        }
    }

    val rows = listOf(
        listOf("C", "+/-", "%", "/"),
        listOf("7", "8", "9", "*"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "DEL", "="),
    )

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(
            title = "Calculator",
            colors = colors,
            onBack = onBack,
            trailing = {
                LcdToggleBadge("ANS", false, colors, onClick = { press("ANS") })
            },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, colors.ink)
                .padding(4.dp)
                .border(1.dp, colors.border)
                .padding(14.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                Text(
                    text = tape.ifEmpty { "READY" },
                    color = colors.muted,
                    fontFamily = LcdMono,
                    fontSize = 12.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = display,
                    color = colors.ink,
                    fontFamily = LcdMono,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { r ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    r.forEach { k ->
                        val isEq = k == "="
                        val isOp = k in listOf("/", "*", "-", "+", "C", "+/-", "%", "DEL")
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .border(if (isEq || isOp) 1.5.dp else 1.dp, if (isEq) colors.ink else colors.border)
                                .background(if (isEq) colors.pillBg else if (isOp) colors.surface else colors.bg)
                                .clickable { press(k) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = k,
                                color = if (isEq) colors.pillFg else colors.ink,
                                fontFamily = LcdMono,
                                fontSize = if (k == "DEL" || k == "+/-") 13.sp else 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── 6. TIMER (16-Segment LCD Progress + Fine-Tune + Centisecond Stopwatch + Laps) ──
@Composable
private fun LcdPixelClockReadout(
    text: String,
    colors: SmarterLcdColors,
    modifier: Modifier = Modifier,
    cellDp: Float = 6f,
) {
    val glyphs = remember {
        mapOf(
            '0' to listOf(".###.", "#...#", "#...#", "#...#", ".###."),
            '1' to listOf("..#..", ".##..", "..#..", "..#..", ".###."),
            '2' to listOf(".###.", "#...#", "..##.", ".#...", "#####"),
            '3' to listOf("####.", "....#", ".###.", "....#", "####."),
            '4' to listOf("#...#", "#...#", "#####", "....#", "....#"),
            '5' to listOf("#####", "#....", "####.", "....#", "####."),
            '6' to listOf(".###.", "#....", "####.", "#...#", ".###."),
            '7' to listOf("#####", "....#", "...#.", "..#..", "..#.."),
            '8' to listOf(".###.", "#...#", ".###.", "#...#", ".###."),
            '9' to listOf(".###.", "#...#", ".####", "....#", ".###."),
            ':' to listOf("..", ".#", "..", ".#", ".."),
            '.' to listOf("..", "..", "..", "..", ".#"),
        )
    }
    val totalCols = text.sumOf { ch -> (glyphs[ch]?.firstOrNull()?.length ?: 3) + 1 } - 1
    val widthDp = (totalCols.coerceAtLeast(1) * cellDp).dp
    val heightDp = (5 * cellDp).dp
    Canvas(modifier = modifier.size(width = widthDp, height = heightDp)) {
        val u = size.height / 5f
        var colOffset = 0
        text.forEach { ch ->
            val rows = glyphs[ch]
            if (rows != null) {
                rows.forEachIndexed { r, row ->
                    row.forEachIndexed { c, pxChar ->
                        if (pxChar == '#') {
                            drawRect(
                                color = colors.ink,
                                topLeft = androidx.compose.ui.geometry.Offset((colOffset + c) * u, r * u),
                                size = androidx.compose.ui.geometry.Size(u, u),
                            )
                        }
                    }
                }
                colOffset += (rows.firstOrNull()?.length ?: 3) + 1
            } else {
                colOffset += 3
            }
        }
    }
}

@Composable
private fun TimerExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var cdRunning by remember { mutableStateOf(false) }
    var cdSeconds by remember { mutableLongStateOf(0L) }
    var swRunning by remember { mutableStateOf(false) }
    var swElapsedMs by remember { mutableLongStateOf(0L) }
    var laps by remember { mutableStateOf<List<Long>>(emptyList()) }
    val notifAllowed = remember { com.krishna.questblock.util.Perms.notificationsOk(ctx) }

    LaunchedEffect(cdRunning) {
        while (cdRunning) {
            delay(1000L)
            if (cdSeconds > 0L) {
                cdSeconds--
                if (cdSeconds == 0L) {
                    cdRunning = false
                    Toast.makeText(ctx, "Timer finished", Toast.LENGTH_SHORT).show()
                }
            } else {
                cdRunning = false
            }
        }
    }

    LaunchedEffect(swRunning) {
        var last = System.currentTimeMillis()
        while (swRunning) {
            delay(50L)
            val now = System.currentTimeMillis()
            swElapsedMs += (now - last)
            last = now
        }
    }

    fun fmtCd(sec: Long): String {
        val m = sec / 60L
        val s = sec % 60L
        return "$m:%02d".format(s)
    }

    fun fmtSw(ms: Long): String {
        val totalSec = ms / 1000L
        val m = totalSec / 60L
        val s = totalSec % 60L
        val tenth = (ms % 1000L) / 100L
        return "$m:%02d.$tenth".format(s)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LcdBackHeader(title = "Timer", colors = colors, onBack = onBack)

        // Card 1: COUNTDOWN
        LcdFrameBox(colors = colors, padding = 16.dp) {
            Text("COUNTDOWN", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(22.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                LcdPixelClockReadout(text = fmtCd(cdSeconds), colors = colors, cellDp = 7.5f)
            }
            Spacer(Modifier.height(22.dp))
            if (!notifAllowed) {
                Text(
                    text = "Allow notifications so the timer can ring with the screen off >",
                    color = colors.muted,
                    fontFamily = LcdMono,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching {
                                ctx.startActivity(
                                    android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                                )
                            }
                        }
                        .padding(bottom = 10.dp),
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 5, 10).forEach { mins ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .border(1.dp, colors.ink)
                            .clickable {
                                cdRunning = false
                                cdSeconds += mins * 60L
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+${mins} MIN", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .border(1.dp, colors.ink)
                        .clickable {
                            cdRunning = false
                            cdSeconds = 0L
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("CLEAR", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(2f)
                        .height(44.dp)
                        .border(1.dp, colors.ink)
                        .background(if (cdRunning) colors.ink else Color.Transparent)
                        .clickable {
                            if (cdSeconds > 0L) cdRunning = !cdRunning
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (cdRunning) "PAUSE" else "START",
                        color = if (cdRunning) colors.bg else colors.ink,
                        fontFamily = LcdMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                }
            }
        }

        // Card 2: STOPWATCH
        LcdFrameBox(colors = colors, padding = 16.dp) {
            Text("STOPWATCH", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(26.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                LcdPixelClockReadout(text = fmtSw(swElapsedMs), colors = colors, cellDp = 7.5f)
            }
            Spacer(Modifier.height(26.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .border(1.dp, colors.ink)
                        .clickable {
                            if (swRunning) {
                                laps = listOf(swElapsedMs) + laps
                            } else {
                                swElapsedMs = 0L
                                laps = emptyList()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (swRunning) "LAP" else "RESET", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(2f)
                        .height(44.dp)
                        .background(colors.ink)
                        .clickable { swRunning = !swRunning },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (swRunning) "STOP" else "START",
                        color = colors.bg,
                        fontFamily = LcdMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                }
            }
            if (laps.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                LcdDottedDivider(colors)
                Spacer(Modifier.height(8.dp))
                laps.forEachIndexed { idx, lMs ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("LAP ${laps.size - idx}", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                        Text(fmtSw(lMs), color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Quick link to System Clock & Alarms
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border)
                .clickable {
                    val i = ctx.packageManager.getLaunchIntentForPackage("com.google.android.deskclock")
                        ?: android.content.Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)
                    runCatching { ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("CLOCK & ALARMS", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("OPEN >", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun DaysExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var title by remember { mutableStateOf("") }
    var daysAhead by remember { mutableStateOf("30") }
    val list = SmarterPrefs.daysCountdowns
    val todayEpochDay = System.currentTimeMillis() / 86_400_000L

    Column(modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp)) {
        LcdBackHeader(title = "Days", colors = colors, onBack = onBack)
        Spacer(Modifier.height(10.dp))
        LcdFrameBox(colors) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) {
                    if (title.isEmpty()) Text("Event name...", color = colors.muted, fontFamily = LcdMono, fontSize = 13.sp)
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp),
                        cursorBrush = SolidColor(colors.ink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Box(modifier = Modifier.size(width = 56.dp, height = 28.dp).border(1.dp, colors.border).padding(horizontal = 6.dp), contentAlignment = Alignment.CenterStart) {
                    BasicTextField(
                        value = daysAhead,
                        onValueChange = { daysAhead = it.filter { c -> c.isDigit() }.take(4) },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp),
                        cursorBrush = SolidColor(colors.ink),
                    )
                }
                LcdToggleBadge("ADD", title.isNotBlank(), colors, onClick = {
                    val d = daysAhead.toLongOrNull() ?: 1L
                    if (title.isNotBlank()) {
                        SmarterPrefs.saveDays(ctx, list + DayCountdownItem(UUID.randomUUID().toString(), title.trim(), todayEpochDay + d))
                        title = ""
                    }
                })
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("7", "30", "90", "365").forEach { preset ->
                    LcdToggleBadge("${preset}D", daysAhead == preset, colors, { daysAhead = preset }, Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (list.isEmpty()) Text("No countdowns yet.", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
            list.forEachIndexed { idx, item ->
                val left = (item.targetEpochDay - todayEpochDay).coerceAtLeast(0L)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(item.title, color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        LcdInvertedPill(if (left == 0L) "TODAY" else "${left}D LEFT", colors)
                        Text("DEL", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, modifier = Modifier.clickable {
                            SmarterPrefs.saveDays(ctx, list.filterNot { it.id == item.id })
                        })
                    }
                }
                if (idx < list.lastIndex) LcdDottedDivider(colors)
            }
        }
    }
}

// ── 8. CONVERTER (Built-in LCD Keypad + 4 Categories) ──
@Composable
private fun ConverterExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    var mode by remember { mutableIntStateOf(0) } // 0=Temp, 1=Length, 2=Weight, 3=Data
    var input by remember { mutableStateOf("25") }
    val v = input.toDoubleOrNull() ?: 0.0
    val outLines = when (mode) {
        0 -> listOf(
            "${"%.1f".format(v)} C  ->  ${"%.1f".format(v * 9.0 / 5.0 + 32.0)} F",
            "${"%.1f".format(v)} F  ->  ${"%.1f".format((v - 32.0) * 5.0 / 9.0)} C",
            "${"%.1f".format(v)} C  ->  ${"%.2f".format(v + 273.15)} K",
        )
        1 -> listOf(
            "${"%.2f".format(v)} km ->  ${"%.2f".format(v * 0.621371)} mi",
            "${"%.2f".format(v)} m  ->  ${"%.2f".format(v * 3.28084)} ft",
            "${"%.2f".format(v)} cm ->  ${"%.2f".format(v / 2.54)} in",
        )
        2 -> listOf(
            "${"%.2f".format(v)} kg ->  ${"%.2f".format(v * 2.20462)} lb",
            "${"%.2f".format(v)} lb ->  ${"%.2f".format(v / 2.20462)} kg",
            "${"%.2f".format(v)} g  ->  ${"%.2f".format(v / 28.3495)} oz",
        )
        else -> listOf(
            "${"%.2f".format(v)} GB ->  ${"%.0f".format(v * 1024)} MB",
            "${"%.2f".format(v)} MB ->  ${"%.3f".format(v / 1024)} GB",
            "${"%.2f".format(v)} TB ->  ${"%.0f".format(v * 1024)} GB",
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
        LcdBackHeader(title = "Converter", colors = colors, onBack = onBack)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("TEMP", "LENGTH", "WEIGHT", "DATA").forEachIndexed { idx, lbl ->
                LcdToggleBadge(lbl, mode == idx, colors, { mode = idx }, Modifier.weight(1f))
            }
        }
        LcdFrameBox(colors) {
            Text("INPUT: $input", color = colors.ink, fontFamily = LcdMono, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LcdDottedDivider(colors)
            Spacer(Modifier.height(8.dp))
            outLines.forEach { line ->
                Text(line, color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp))
            }
        }
        LcdNumericKeypad(
            colors = colors,
            onKey = { k ->
                input = when (k) {
                    "C" -> "0"
                    "DEL" -> if (input.length > 1) input.dropLast(1) else "0"
                    "." -> if ('.' in input) input else "$input."
                    else -> if (input == "0") k else (input + k).take(10)
                }
            },
        )
    }
}

// ── 9. CURRENCY (Built-in LCD Keypad + 6 Currencies + Swap) ──
@Composable
private fun CurrencyExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    // Base rates relative to 1 USD
    val rates = listOf(
        "INR" to 84.8,
        "USD" to 1.0,
        "EUR" to 0.95,
        "GBP" to 0.79,
        "JPY" to 154.0,
        "AED" to 3.67,
    )
    var fromIdx by remember { mutableIntStateOf(1) } // USD
    var toIdx by remember { mutableIntStateOf(0) } // INR
    var amountStr by remember { mutableStateOf("10") }

    val amount = amountStr.toDoubleOrNull() ?: 0.0
    val (fromCode, fromPerUsd) = rates[fromIdx]
    val (toCode, toPerUsd) = rates[toIdx]
    val converted = (amount / fromPerUsd) * toPerUsd

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(
            title = "Currency",
            colors = colors,
            onBack = onBack,
            trailing = {
                LcdToggleBadge("SWAP", false, colors, { val t = fromIdx; fromIdx = toIdx; toIdx = t })
            },
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("FROM", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp, letterSpacing = 1.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                rates.forEachIndexed { idx, (code, _) ->
                    LcdToggleBadge(code, fromIdx == idx, colors, { fromIdx = idx }, Modifier.weight(1f))
                }
            }
            Text("TO", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp, letterSpacing = 1.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                rates.forEachIndexed { idx, (code, _) ->
                    LcdToggleBadge(code, toIdx == idx, colors, { toIdx = idx }, Modifier.weight(1f))
                }
            }
        }
        LcdFrameBox(colors) {
            Text("$amountStr $fromCode", color = colors.muted, fontFamily = LcdMono, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text("= ${"%.2f".format(converted)} $toCode", color = colors.ink, fontFamily = LcdMono, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        LcdNumericKeypad(
            colors = colors,
            onKey = { k ->
                amountStr = when (k) {
                    "C" -> "0"
                    "DEL" -> if (amountStr.length > 1) amountStr.dropLast(1) else "0"
                    "." -> if ('.' in amountStr) amountStr else "$amountStr."
                    else -> if (amountStr == "0") k else (amountStr + k).take(10)
                }
            },
        )
    }
}

@Composable
private fun LcdNumericKeypad(colors: SmarterLcdColors, onKey: (String) -> Unit) {
    val rows = listOf(
        listOf("7", "8", "9"),
        listOf("4", "5", "6"),
        listOf("1", "2", "3"),
        listOf(".", "0", "DEL"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { r ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                r.forEach { k ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .border(1.dp, colors.border)
                            .background(if (k == "DEL") colors.surface else colors.bg)
                            .clickable { onKey(k) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(k, color = colors.ink, fontFamily = LcdMono, fontSize = if (k == "DEL") 12.sp else 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
