package com.krishna.questblock.ui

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.questblock.data.ChecklistItem
import com.krishna.questblock.data.DayCountdownItem
import com.krishna.questblock.data.SmarterLcdColors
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

    when (activeTool) {
        "insights" -> InsightsExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "habits" -> HabitsEditorView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "checklist" -> ChecklistExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "notes" -> NotesExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "calculator" -> CalculatorExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "timer" -> TimerExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "days" -> DaysExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "converter" -> ConverterExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        "currency" -> CurrencyExtraView(colors, onBack = { if (initialTool != null) onBack() else activeTool = null })
        else -> {
            val allLocks = listOf(
                Triple("plain", "Plain", "Just the color"),
                Triple("grid", "Grid", "A striped sun over a floor of lines"),
                Triple("skyline", "Skyline", "A city at night"),
                Triple("hills", "Hills", "Rolling hills, low sun"),
                Triple("moon", "Moon", "A full moon over a calm sea"),
                Triple("rays", "Rays", "A rising sun"),
                Triple("cassette", "Cassette", "A tape cassette"),
                Triple("floppy", "Floppy", "A floppy disk"),
                Triple("equaliser", "Equaliser", "A hi-fi level display"),
                Triple("telly", "Telly", "A television test pattern"),
                Triple("cubes", "Cubes", "Stacked cubes"),
                Triple("globe", "Globe", "A wire globe"),
            )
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
                val apps = listOf(
                    Triple("insights", "Insights", "Your phone time and movement") to "INCLUDED",
                    Triple("habits", "Habits", "Three a day, ticked off") to "INCLUDED",
                    Triple("checklist", "Checklist", "A plain to-do list") to "OWNED",
                    Triple("notes", "Notes", "A plain memo pad") to "OWNED",
                    Triple("converter", "Converter", "Units, for travelers") to "OWNED",
                    Triple("currency", "Currency", "Exchange rates, for travelers") to "OWNED",
                    Triple("calculator", "Calculator", "Add, subtract, multiply, divide") to "OWNED",
                    Triple("timer", "Timer", "A countdown and a stopwatch") to "OWNED",
                    Triple("days", "Days", "Countdowns to the days ahead") to "OWNED",
                )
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
                    Triple("pairs", "Pairs", "Find ten pairs") to "OWNED",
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
                                modifier = Modifier.size(26.dp).border(1.5.dp, colors.ink).background(p.swatch),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.size(10.dp).background(p.lightInk))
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
                allLocks.forEachIndexed { idx, (id, name, sub) ->
                    val onLock = SmarterPrefs.activeLockScreen == id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenLockScreens)
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(modifier = Modifier.size(28.dp).border(1.dp, colors.ink), contentAlignment = Alignment.Center) {
                                Text(name.take(2).uppercase(), color = colors.ink, fontFamily = LcdMono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text(name, color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(sub, color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                            }
                        }
                        if (onLock) {
                            LcdInvertedPill("ON LOCK SCREEN", colors)
                        } else {
                            Text(if (id == "plain") "INCLUDED" else "OWNED", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 0.8.sp)
                        }
                    }
                    if (idx < allLocks.lastIndex) LcdDottedDivider(colors)
                }

                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .border(1.dp, colors.border)
                        .clickable { android.widget.Toast.makeText(ctx, "All SmarterPhone extras included with QuestBlock", android.widget.Toast.LENGTH_SHORT).show() }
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
            Spacer(Modifier.height(20.dp))
            HabitInputRow(1, "e.g. Read 10 pages", h0, colors) { h0 = it }
            LcdDottedDivider(colors)
            HabitInputRow(2, "e.g. Walk 20 minutes", h1, colors) { h1 = it }
            LcdDottedDivider(colors)
            HabitInputRow(3, "e.g. Call someone", h2, colors) { h2 = it }
            LcdDottedDivider(colors)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border)
                .clickable {
                    SmarterPrefs.saveHabits(ctx, h0, h1, h2)
                    onBack()
                }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("DONE", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("$num", color = colors.muted, fontFamily = LcdMono, fontSize = 13.sp)
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, color = colors.muted, fontFamily = LcdMono, fontSize = 14.sp)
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
                .take(12)
                .map { (pkg, ms) ->
                    val label = runCatching {
                        ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
                    }.getOrDefault(pkg)
                    label to (ms / 60_000L).toInt()
                }
        }
    }
    val totalMin = todayStats.sumOf { it.second }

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
            Text("TODAY'S SCREEN TIME", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (!hasUsage) "Grant Usage Access in Settings" else "${totalMin / 60}h ${totalMin % 60}m",
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(14.dp))
        if (todayStats.isEmpty()) {
            Text("No app usage recorded yet today.", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
        } else {
            LcdFrameBox(colors) {
                Text("TOP APPS TODAY", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(8.dp))
                todayStats.forEachIndexed { idx, (label, mins) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(label, color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp)
                        Text("${mins}m", color = colors.muted, fontFamily = LcdMono, fontSize = 13.sp)
                    }
                    if (idx < todayStats.lastIndex) LcdDottedDivider(colors)
                }
            }
        }
    }
}

@Composable
private fun ChecklistExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var input by remember { mutableStateOf("") }
    val items = SmarterPrefs.checklist

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(16.dp),
    ) {
        LcdBackHeader(title = "Checklist", colors = colors, onBack = onBack)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().border(1.dp, colors.border).padding(horizontal = 10.dp, vertical = 10.dp),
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
                        Text(if (item.done) "[x]" else "[ ]", color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(item.text, color = if (item.done) colors.muted else colors.ink, fontFamily = LcdMono, fontSize = 14.sp)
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
    }
}

@Composable
private fun NotesExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf(SmarterPrefs.notesText) }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
    ) {
        LcdBackHeader(
            title = "Notes",
            colors = colors,
            onBack = { SmarterPrefs.saveNotes(ctx, text); onBack() },
            trailing = {
                LcdToggleBadge("SAVE", true, colors, onClick = { SmarterPrefs.saveNotes(ctx, text) })
            },
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, colors.border)
                .padding(12.dp),
        ) {
            if (text.isEmpty()) Text("Plain memo pad...", color = colors.muted, fontFamily = LcdMono, fontSize = 14.sp)
            BasicTextField(
                value = text,
                onValueChange = { text = it; SmarterPrefs.saveNotes(ctx, it) },
                textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp, lineHeight = 20.sp),
                cursorBrush = SolidColor(colors.ink),
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun CalculatorExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    var display by remember { mutableStateOf("0") }
    var acc by remember { mutableStateOf<Double?>(null) }
    var op by remember { mutableStateOf<String?>(null) }
    var fresh by remember { mutableStateOf(true) }

    fun press(k: String) {
        when (k) {
            "C" -> { display = "0"; acc = null; op = null; fresh = true }
            "DEL" -> { display = if (display.length > 1) display.dropLast(1) else "0" }
            "+", "-", "*", "/" -> {
                acc = display.toDoubleOrNull() ?: 0.0
                op = k
                fresh = true
            }
            "=" -> {
                val a = acc ?: return
                val b = display.toDoubleOrNull() ?: 0.0
                val res = when (op) {
                    "+" -> a + b
                    "-" -> a - b
                    "*" -> a * b
                    "/" -> if (b == 0.0) 0.0 else a / b
                    else -> b
                }
                display = if (res % 1.0 == 0.0) res.toLong().toString() else "%.4f".format(res).trimEnd('0').trimEnd('.')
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
        listOf("C", "DEL", "/", "*"),
        listOf("7", "8", "9", "-"),
        listOf("4", "5", "6", "+"),
        listOf("1", "2", "3", "="),
        listOf("0", ".", "", ""),
    )

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(title = "Calculator", colors = colors, onBack = onBack)
        LcdFrameBox(colors, padding = 16.dp) {
            Text(op ?: "", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
            Text(
                text = display,
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { r ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    r.forEach { k ->
                        if (k.isEmpty()) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .border(1.dp, colors.border)
                                    .background(if (k == "=") colors.pillBg else colors.bg)
                                    .clickable { press(k) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = k,
                                    color = if (k == "=") colors.pillFg else colors.ink,
                                    fontFamily = LcdMono,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    var modeStopwatch by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var seconds by remember { mutableLongStateOf(300L) }

    LaunchedEffect(running, modeStopwatch) {
        while (running) {
            delay(1000L)
            if (modeStopwatch) {
                seconds++
            } else {
                if (seconds > 0) seconds-- else running = false
            }
        }
    }

    val mm = seconds / 60
    val ss = seconds % 60

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(title = "Timer", colors = colors, onBack = onBack)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LcdToggleBadge("COUNTDOWN", !modeStopwatch, colors, { modeStopwatch = false; running = false; seconds = 300L }, Modifier.weight(1f).height(38.dp))
            LcdToggleBadge("STOPWATCH", modeStopwatch, colors, { modeStopwatch = true; running = false; seconds = 0L }, Modifier.weight(1f).height(38.dp))
        }
        LcdFrameBox(colors, padding = 24.dp) {
            Text(
                text = "%02d:%02d".format(mm, ss),
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            if (!modeStopwatch) {
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 5, 15, 25).forEach { m ->
                        LcdToggleBadge("${m}M", seconds == m * 60L, colors, { running = false; seconds = m * 60L }, Modifier.weight(1f))
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LcdToggleBadge(if (running) "PAUSE" else "START", running, colors, { running = !running }, Modifier.weight(1f).height(46.dp))
            LcdToggleBadge("RESET", false, colors, { running = false; seconds = if (modeStopwatch) 0L else 300L }, Modifier.weight(1f).height(46.dp))
        }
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
        }
        Spacer(Modifier.height(12.dp))
        list.forEachIndexed { idx, item ->
            val left = (item.targetEpochDay - todayEpochDay).coerceAtLeast(0L)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(item.title, color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LcdInvertedPill("${left}D LEFT", colors)
                    Text("DEL", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, modifier = Modifier.clickable {
                        SmarterPrefs.saveDays(ctx, list.filterNot { it.id == item.id })
                    })
                }
            }
            if (idx < list.lastIndex) LcdDottedDivider(colors)
        }
    }
}

@Composable
private fun ConverterExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    var mode by remember { mutableIntStateOf(0) } // 0=Temp, 1=Length, 2=Weight
    var input by remember { mutableStateOf("25") }
    val v = input.toDoubleOrNull() ?: 0.0
    val outText = when (mode) {
        0 -> "${"%.1f".format(v)} C = ${"%.1f".format(v * 9.0 / 5.0 + 32.0)} F\n${"%.1f".format(v)} F = ${"%.1f".format((v - 32.0) * 5.0 / 9.0)} C"
        1 -> "${"%.2f".format(v)} km = ${"%.2f".format(v * 0.621371)} mi\n${"%.2f".format(v)} cm = ${"%.2f".format(v / 2.54)} in"
        else -> "${"%.2f".format(v)} kg = ${"%.2f".format(v * 2.20462)} lb\n${"%.2f".format(v)} lb = ${"%.2f".format(v / 2.20462)} kg"
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LcdBackHeader(title = "Converter", colors = colors, onBack = onBack)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LcdToggleBadge("TEMP", mode == 0, colors, { mode = 0 }, Modifier.weight(1f))
            LcdToggleBadge("LENGTH", mode == 1, colors, { mode = 1 }, Modifier.weight(1f))
            LcdToggleBadge("WEIGHT", mode == 2, colors, { mode = 2 }, Modifier.weight(1f))
        }
        LcdFrameBox(colors) {
            Text("VALUE", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
            Spacer(Modifier.height(6.dp))
            BasicTextField(
                value = input,
                onValueChange = { input = it.filter { c -> c.isDigit() || c == '.' || c == '-' }.take(10) },
                singleLine = true,
                textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 24.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(colors.ink),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        LcdFrameBox(colors) {
            Text(outText, color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp, lineHeight = 22.sp)
        }
    }
}


@Composable
private fun CurrencyExtraView(colors: SmarterLcdColors, onBack: () -> Unit) {
    val pairs = listOf(
        "USD -> INR" to 84.8,
        "EUR -> INR" to 89.2,
        "GBP -> INR" to 107.4,
        "JPY -> INR" to 0.55,
    )
    var pairIdx by remember { mutableIntStateOf(0) }
    var amountStr by remember { mutableStateOf("10") }
    val amount = amountStr.toDoubleOrNull() ?: 0.0
    val (label, rate) = pairs[pairIdx]
    val result = "%.2f".format(amount * rate)

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LcdBackHeader(title = "Currency", colors = colors, onBack = onBack)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pairs.forEachIndexed { idx, (pLabel, _) ->
                LcdToggleBadge(pLabel.substringBefore(" "), pairIdx == idx, colors, { pairIdx = idx }, Modifier.weight(1f).height(34.dp))
            }
        }
        LcdFrameBox(colors) {
            Text(label, color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
            Spacer(Modifier.height(6.dp))
            BasicTextField(
                value = amountStr,
                onValueChange = { if (it.length <= 10) amountStr = it },
                singleLine = true,
                textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 22.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(colors.ink),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            LcdDottedDivider(colors)
            Spacer(Modifier.height(8.dp))
            Text("= $result INR", color = colors.ink, fontFamily = LcdMono, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}
