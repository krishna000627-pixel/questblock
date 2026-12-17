package com.krishna.questblock.data

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class SmarterPaletteSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val lightBg: Long,
    val lightInk: Long,
    val darkBg: Long,
    val darkInk: Long,
    val swatchHex: Long,
)

data class SmarterLcdColors(
    val bg: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val border: Color,
    val pillBg: Color,
    val pillFg: Color,
    val isDark: Boolean,
)

data class DayCountdownItem(
    val id: String,
    val title: String,
    val targetEpochDay: Long,
)

data class ChecklistItem(
    val id: String,
    val text: String,
    val done: Boolean,
)

/**
 * Reactive store for the SmarterPhone LCD Launcher, Pocket Theme Engine,
 * Code Gate, Telemetry Widgets, Lock Screen Studio, and Extras Hub.
 */
object SmarterPrefs {
    private const val PREFS_NAME = "questblock_smarter"

    val PALETTES: List<SmarterPaletteSpec> = listOf(
        SmarterPaletteSpec(
            id = "classic",
            name = "Classic",
            subtitle = "Pocket organizer LCD.",
            lightBg = 0xFFA6B496,
            lightInk = 0xFF1C2319,
            darkBg = 0xFF161A14,
            darkInk = 0xFFB8C6A7,
            swatchHex = 0xFFA6B496,
        ),
        SmarterPaletteSpec(
            id = "amber",
            name = "Amber",
            subtitle = "A backlit keypad phone's warm orange glow.",
            lightBg = 0xFFD9A33A,
            lightInk = 0xFF231607,
            darkBg = 0xFF1F1406,
            darkInk = 0xFFE5A93B,
            swatchHex = 0xFFD99A2E,
        ),
        SmarterPaletteSpec(
            id = "teal",
            name = "Teal",
            subtitle = "Cool electroluminescent watch backlight.",
            lightBg = 0xFF7CB7AD,
            lightInk = 0xFF0E211E,
            darkBg = 0xFF0E1B19,
            darkInk = 0xFF8CD3C7,
            swatchHex = 0xFF6AB5A9,
        ),
        SmarterPaletteSpec(
            id = "slate",
            name = "Slate",
            subtitle = "Cool steel-blue digital dashboard.",
            lightBg = 0xFF9EAAB8,
            lightInk = 0xFF141B24,
            darkBg = 0xFF12171E,
            darkInk = 0xFFB7C5D6,
            swatchHex = 0xFF7E92A8,
        ),
        SmarterPaletteSpec(
            id = "paper",
            name = "Paper",
            subtitle = "Crisp matte e-ink monochrome.",
            lightBg = 0xFFE3E1D8,
            lightInk = 0xFF161614,
            darkBg = 0xFF141413,
            darkInk = 0xFFE6E4DC,
            swatchHex = 0xFFE3E1D8,
        ),
        SmarterPaletteSpec(
            id = "emerald",
            name = "Emerald",
            subtitle = "Phosphor terminal green.",
            lightBg = 0xFF7EC98E,
            lightInk = 0xFF0C2111,
            darkBg = 0xFF0B1A0E,
            darkInk = 0xFF6BE085,
            swatchHex = 0xFF39B563,
        ),
        SmarterPaletteSpec(
            id = "indigo",
            name = "Indigo",
            subtitle = "Deep nocturnal LCD ink.",
            lightBg = 0xFF8C94D6,
            lightInk = 0xFF13152E,
            darkBg = 0xFF101224,
            darkInk = 0xFFA6AEF0,
            swatchHex = 0xFF3B49C6,
        ),
        SmarterPaletteSpec(
            id = "cobalt",
            name = "Cobalt",
            subtitle = "Bright sky-blue handheld display.",
            lightBg = 0xFF84B6E8,
            lightInk = 0xFF0E1D2E,
            darkBg = 0xFF0D1724,
            darkInk = 0xFF8CC4FF,
            swatchHex = 0xFF4F93E6,
        ),
        SmarterPaletteSpec(
            id = "bone",
            name = "Bone",
            subtitle = "Warm ivory pocket diary.",
            lightBg = 0xFFD8D3C2,
            lightInk = 0xFF221F18,
            darkBg = 0xFF1C1A15,
            darkInk = 0xFFE0DAC8,
            swatchHex = 0xFFCFC8B4,
        ),
    )

    val WIDGET_IDS = listOf("quotes", "habits", "calendar", "checklist", "notes")

    private var loaded = false

    var paletteId by mutableStateOf("paper")
    /** 0 = LIGHT, 1 = DARK, 2 = FOLLOW SUN */
    var colorMode by mutableIntStateOf(2)
    /** 1..10 */
    var tintLevel by mutableIntStateOf(5)
    /** 1..10 */
    var contrastLevel by mutableIntStateOf(5)
    var hideStatusBar by mutableStateOf(false)

    var essentials by mutableStateOf<List<String>>(emptyList())
    var hiddenApps by mutableStateOf<Set<String>>(emptySet())
    var renamedApps by mutableStateOf<Map<String, String>>(emptyMap())
    var customAppIcons by mutableStateOf<Map<String, String>>(emptyMap())
    var walkmanShowOnHome by mutableStateOf(false)
        private set
    var walkmanLockedAsPage by mutableStateOf(false)
        private set

    var showStepsCell by mutableStateOf(true)
    var showBreakCell by mutableStateOf(true)
    var homeWidgets by mutableStateOf(listOf("quotes", "habits"))
    var showAllDayEvents by mutableStateOf(true)

    var codeGateEnabled by mutableStateOf(true)
    /** 4, 6, or 8 */
    var codeLength by mutableIntStateOf(4)
    var codeBeforeBlocked by mutableStateOf(false)
    var goodMorningEnabled by mutableStateOf(true)
    var lastGoodMorningDate by mutableStateOf("")

    var pagerEnabled by mutableStateOf(false)
    /** 0 = BOTH, 1 = C, 2 = F */
    var tempUnit by mutableIntStateOf(0)
    var extraTimeZone by mutableStateOf("")
    var activeLockScreen by mutableStateOf("bonsai")

    // Habits (up to 3, reset each morning)
    var habits by mutableStateOf(listOf("", "", ""))
    var habitsDoneMask by mutableIntStateOf(0)
    var habitsDate by mutableStateOf("")

    // Extras data
    var checklist by mutableStateOf<List<ChecklistItem>>(emptyList())
    var notesText by mutableStateOf("")
    var daysCountdowns by mutableStateOf<List<DayCountdownItem>>(emptyList())
    var snakeHighScore by mutableIntStateOf(0)
    var minesBestSec by mutableIntStateOf(0)
    var bricksHighScore by mutableIntStateOf(0)

    private fun sp(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun ensureLoaded(ctx: Context) {
        if (loaded) {
            rollHabitsIfNewDay(ctx)
            return
        }
        loaded = true
        val p = sp(ctx)
        paletteId = p.getString("palette_id", "paper") ?: "paper"
        colorMode = p.getInt("color_mode", 2).coerceIn(0, 2)
        tintLevel = p.getInt("tint_level", 5).coerceIn(1, 10)
        contrastLevel = p.getInt("contrast_level", 5).coerceIn(1, 10)
        hideStatusBar = p.getBoolean("hide_status_bar", false)

        val essRaw = p.getString("essentials", null)
        essentials = if (essRaw == null) {
            seedDefaultEssentials(ctx).also { saveEssentials(ctx, it) }
        } else {
            essRaw.split('|').filter { it.isNotBlank() }
        }

        hiddenApps = p.getStringSet("hidden_apps", emptySet())?.toSet() ?: emptySet()
        renamedApps = parseMap(p.getString("renamed_apps", "").orEmpty())
        customAppIcons = parseMap(p.getString("custom_app_icons", "").orEmpty())
        walkmanShowOnHome = p.getBoolean("walkman_show_home", false)
        walkmanLockedAsPage = p.getBoolean("walkman_locked_page", false)

        showStepsCell = p.getBoolean("show_steps_cell", true)
        showBreakCell = p.getBoolean("show_break_cell", true)
        val wRaw = p.getString("home_widgets", "calendar|habits").orEmpty()
        homeWidgets = wRaw.split('|').filter { it in WIDGET_IDS }.take(2)
        showAllDayEvents = p.getBoolean("show_all_day", true)

        codeGateEnabled = p.getBoolean("code_gate_enabled", true)
        codeLength = p.getInt("code_length", 4).let { if (it in listOf(4, 6, 8)) it else 4 }
        codeBeforeBlocked = p.getBoolean("code_before_blocked", false)
        goodMorningEnabled = p.getBoolean("good_morning_enabled", true)
        lastGoodMorningDate = p.getString("last_good_morning_date", "").orEmpty()

        pagerEnabled = p.getBoolean("pager_enabled", false)
        tempUnit = p.getInt("temp_unit", 0).coerceIn(0, 2)
        extraTimeZone = p.getString("extra_tz", "").orEmpty()
        activeLockScreen = p.getString("active_lock_screen", "bonsai") ?: "cassette"

        habits = listOf(
            p.getString("habit_0", "").orEmpty(),
            p.getString("habit_1", "").orEmpty(),
            p.getString("habit_2", "").orEmpty(),
        )
        habitsDate = p.getString("habits_date", todayKey()).orEmpty()
        habitsDoneMask = p.getInt("habits_done_mask", 0)
        rollHabitsIfNewDay(ctx)

        checklist = parseChecklist(p.getString("checklist_json", "[]").orEmpty())
        notesText = p.getString("notes_text", "").orEmpty()
        daysCountdowns = parseDays(p.getString("days_json", "[]").orEmpty())
        snakeHighScore = p.getInt("snake_high", 0)
        minesBestSec = p.getInt("mines_best", 0)
        bricksHighScore = p.getInt("bricks_high", 0)
    }

    private fun rollHabitsIfNewDay(ctx: Context) {
        val today = todayKey()
        if (habitsDate != today) {
            habitsDate = today
            habitsDoneMask = 0
            sp(ctx).edit().putString("habits_date", today).putInt("habits_done_mask", 0).apply()
        }
    }

    private val DEFAULT_HOME_PACKAGES = listOf(
        "com.google.android.apps.messaging",       // Messages
        "com.google.android.dialer",               // Phone
        "com.krishna.questblock",                  // QuestBlock
        "com.google.android.apps.bard",            // Gemini
        "com.termux",                              // Termux
        "ru.zdevs.zarchiver",                      // ZArchiver
        "com.google.android.deskclock",            // Clock
        "com.fampay.in",                           // FamApp
        "com.github.android",                      // GitHub
        "com.google.android.googlequicksearchbox", // Google
        "com.google.android.gm",                   // Gmail
        "com.community.oneroom",                   // MovieBox
        "moe.shizuku.privileged.api",              // Shizuku
        "com.redmemories.amazingspiderman2",       // Spider-Man 2
        "org.telegram.messenger.morphe",           // Telegram
        "com.whatsapp",                            // WhatsApp
        "com.google.android.apps.finance",         // Finance
        "com.google.android.apps.photos",          // Photos
        "com.android.vending",                     // Play Store
        "com.pinterest",                           // Pinterest
        "com.reddit.frontpage",                    // Reddit
        "com.krishna.tiledeck",                    // TileDeck
        "com.redmemories.moderncombat4",           // MC4
        "app.morphe.manager",                      // Morphe
        "com.krishna.apphub",                      // App Hub
        "com.gameloft.android.ANMP.GloftA8HM",     // Asphalt 8
        "com.android.camera2",                     // Camera
        "com.openai.chatgpt",                      // ChatGPT
        "com.android.chrome",                      // Chrome
        "app.morphe.android.youtube",              // YouTube
        "syco.panth.krishna.wanotifier",           // WaNotifier
        "com.google.android.apps.docs",            // Drive
    )

    private fun seedDefaultEssentials(ctx: Context): List<String> {
        val pm = ctx.packageManager
        val out = LinkedHashSet<String>()
        val limit = maxRegularHomeApps()

        fun isInstalled(pkg: String): Boolean =
            pkg == ctx.packageName || runCatching { pm.getLaunchIntentForPackage(pkg) != null }.getOrDefault(false)

        for (pkg in DEFAULT_HOME_PACKAGES) {
            if (out.size >= limit) break
            if (isInstalled(pkg)) out.add(pkg)
        }

        // Fill any remaining slots with installed launchable apps alphabetically
        if (out.size < limit) {
            runCatching {
                val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved = pm.queryIntentActivities(launcherIntent, 0)
                    .mapNotNull { ri ->
                        val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                        val label = ri.loadLabel(pm)?.toString().orEmpty()
                        pkg to label
                    }
                    .distinctBy { it.first }
                    .sortedBy { it.second.lowercase(Locale.US) }
                for ((pkg, _) in resolved) {
                    if (out.size >= limit) break
                    out.add(pkg)
                }
            }
        }
        return out.toList().take(limit)
    }

    fun isDarkNow(): Boolean = when (colorMode) {
        0 -> false
        1 -> true
        else -> {
            val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            h < 6 || h >= 18
        }
    }

    fun paletteSpec(id: String = paletteId): SmarterPaletteSpec =
        PALETTES.firstOrNull { it.id == id } ?: PALETTES.firstOrNull { it.id == "paper" } ?: PALETTES.first()

    fun resolveColors(
        id: String = paletteId,
        dark: Boolean = isDarkNow(),
        tint: Int = tintLevel,
        contrast: Int = contrastLevel,
    ): SmarterLcdColors {
        val spec = paletteSpec(id)
        val rawBg = Color(if (dark) spec.darkBg else spec.lightBg)
        val rawInk = Color(if (dark) spec.darkInk else spec.lightInk)

        // Tint shifts saturation/warmth subtly around level 5 (neutral = 5)
        val tintFactor = (tint - 5) / 5f // -0.8f .. +1.0f
        val neutralGrayBg = if (dark) Color(0xFF141414) else Color(0xFFD2D2CC)
        val neutralGrayInk = if (dark) Color(0xFFD4D4CE) else Color(0xFF181816)

        val bgTinted = if (tintFactor < 0f) {
            lerpColor(rawBg, neutralGrayBg, -tintFactor * 0.65f)
        } else {
            boostChroma(rawBg, tintFactor * 0.35f)
        }
        val inkTinted = if (tintFactor < 0f) {
            lerpColor(rawInk, neutralGrayInk, -tintFactor * 0.55f)
        } else {
            boostChroma(rawInk, tintFactor * 0.25f)
        }

        // Contrast adjusts ink/bg separation around level 5
        val contrastFactor = (contrast - 5) / 5f // -0.8f .. +1.0f
        val bgFinal = if (dark) {
            lerpColor(bgTinted, Color.Black, (contrastFactor * 0.45f).coerceAtLeast(0f))
        } else {
            lerpColor(bgTinted, Color.White, (contrastFactor * 0.22f).coerceAtLeast(0f))
        }
        val inkFinal = if (contrastFactor < 0f) {
            lerpColor(inkTinted, bgFinal, -contrastFactor * 0.32f)
        } else {
            lerpColor(inkTinted, if (dark) Color.White else Color.Black, contrastFactor * 0.35f)
        }

        val surface = lerpColor(bgFinal, inkFinal, if (dark) 0.05f else 0.04f)
        val muted = lerpColor(inkFinal, bgFinal, 0.38f)
        val border = lerpColor(inkFinal, bgFinal, if (contrast >= 7) 0.12f else 0.28f)

        return SmarterLcdColors(
            bg = bgFinal,
            surface = surface,
            ink = inkFinal,
            muted = muted,
            border = border,
            pillBg = inkFinal,
            pillFg = bgFinal,
            isDark = dark,
        )
    }

    private fun lerpColor(a: Color, b: Color, t: Float): Color {
        val f = t.coerceIn(0f, 1f)
        return Color(
            red = a.red + (b.red - a.red) * f,
            green = a.green + (b.green - a.green) * f,
            blue = a.blue + (b.blue - a.blue) * f,
            alpha = 1f,
        )
    }

    private fun boostChroma(c: Color, amount: Float): Color {
        val luma = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue
        return Color(
            red = (luma + (c.red - luma) * (1f + amount)).coerceIn(0f, 1f),
            green = (luma + (c.green - luma) * (1f + amount)).coerceIn(0f, 1f),
            blue = (luma + (c.blue - luma) * (1f + amount)).coerceIn(0f, 1f),
            alpha = 1f,
        )
    }

    // ── Mutators ──
    fun setPalette(ctx: Context, id: String) {
        paletteId = id
        sp(ctx).edit().putString("palette_id", id).apply()
    }

    fun setColorModeValue(ctx: Context, mode: Int) {
        colorMode = mode.coerceIn(0, 2)
        sp(ctx).edit().putInt("color_mode", colorMode).apply()
    }

    fun setTint(ctx: Context, v: Int) {
        tintLevel = v.coerceIn(1, 10)
        sp(ctx).edit().putInt("tint_level", tintLevel).apply()
    }

    fun setContrast(ctx: Context, v: Int) {
        contrastLevel = v.coerceIn(1, 10)
        sp(ctx).edit().putInt("contrast_level", contrastLevel).apply()
    }

    fun setHideStatusBarValue(ctx: Context, hide: Boolean) {
        hideStatusBar = hide
        sp(ctx).edit().putBoolean("hide_status_bar", hide).apply()
    }

    fun saveEssentials(ctx: Context, list: List<String>) {
        essentials = list.distinct().take(32)
        sp(ctx).edit().putString("essentials", essentials.joinToString("|")).apply()
    }

    const val MAX_HOME_SLOTS = 32

    /** Max regular apps allowed on Home: 31 when Walkman tile is ON, 32 when OFF. */
    fun maxRegularHomeApps(): Int =
        if (Flags.get("walkman_ytm") && walkmanShowOnHome) MAX_HOME_SLOTS - 1 else MAX_HOME_SLOTS

    /** Total Home tiles currently occupied (regular apps + 1 if Walkman tile is ON). */
    fun totalHomeTilesUsed(): Int =
        essentials.size + if (Flags.get("walkman_ytm") && walkmanShowOnHome) 1 else 0

    /** Returns true if updated, false if Home is full (32 total tiles reached). */
    fun toggleEssential(ctx: Context, pkg: String): Boolean {
        val cur = essentials.toMutableList()
        if (pkg in cur) {
            cur.remove(pkg)
            saveEssentials(ctx, cur)
            return true
        }
        if (cur.size >= maxRegularHomeApps()) return false
        cur.add(pkg)
        saveEssentials(ctx, cur)
        return true
    }

    /** Instantly purges an uninstalled package from Home, Hidden, Rename, and Icon overrides. */
    fun removeUninstalledPackage(ctx: Context, pkg: String) {
        ensureLoaded(ctx)
        if (pkg in essentials) {
            saveEssentials(ctx, essentials.filterNot { it == pkg })
        }
        if (pkg in hiddenApps) {
            val next = hiddenApps.toMutableSet().apply { remove(pkg) }
            hiddenApps = next
            sp(ctx).edit().putStringSet("hidden_apps", next).apply()
        }
        if (renamedApps.containsKey(pkg)) {
            val next = renamedApps.toMutableMap().apply { remove(pkg) }
            renamedApps = next
            sp(ctx).edit().putString("renamed_apps", encodeMap(next)).apply()
        }
        if (customAppIcons.containsKey(pkg)) {
            val next = customAppIcons.toMutableMap().apply { remove(pkg) }
            customAppIcons = next
            sp(ctx).edit().putString("custom_app_icons", encodeMap(next)).apply()
        }
    }

    fun toggleHiddenApp(ctx: Context, pkg: String) {
        val next = hiddenApps.toMutableSet()
        if (pkg in next) next.remove(pkg) else next.add(pkg)
        hiddenApps = next
        sp(ctx).edit().putStringSet("hidden_apps", next).apply()
    }

    fun renameApp(ctx: Context, pkg: String, newName: String) {
        val next = renamedApps.toMutableMap()
        if (newName.isBlank()) next.remove(pkg) else next[pkg] = newName.trim()
        renamedApps = next
        sp(ctx).edit().putString("renamed_apps", encodeMap(next)).apply()
    }

    /** Returns true if updated, false if Home is already full (32/32 regular apps). */
    fun setWalkmanShowHome(ctx: Context, show: Boolean): Boolean {
        if (show && !walkmanShowOnHome && essentials.size >= MAX_HOME_SLOTS) {
            return false
        }
        walkmanShowOnHome = show
        if (!show) {
            walkmanLockedAsPage = false
            sp(ctx).edit().putBoolean("walkman_locked_page", false).apply()
        }
        sp(ctx).edit().putBoolean("walkman_show_home", show).apply()
        return true
    }

    /** Returns true if updated, false if Walkman cannot be added to a full Home (32/32). */
    fun setWalkmanLocked(ctx: Context, locked: Boolean): Boolean {
        if (locked && !walkmanShowOnHome && essentials.size >= MAX_HOME_SLOTS) {
            return false
        }
        walkmanLockedAsPage = locked
        if (locked && !walkmanShowOnHome) {
            walkmanShowOnHome = true
            sp(ctx).edit().putBoolean("walkman_show_home", true).apply()
        }
        sp(ctx).edit().putBoolean("walkman_locked_page", locked).apply()
        return true
    }

    fun setAppIcon(ctx: Context, pkg: String, iconKey: String) {
        val next = customAppIcons.toMutableMap()
        if (iconKey.isBlank()) next.remove(pkg) else next[pkg] = iconKey.trim()
        customAppIcons = next
        sp(ctx).edit().putString("custom_app_icons", encodeMap(next)).apply()
    }

    fun setShowSteps(ctx: Context, v: Boolean) {
        showStepsCell = v
        sp(ctx).edit().putBoolean("show_steps_cell", v).apply()
    }

    fun setShowBreak(ctx: Context, v: Boolean) {
        showBreakCell = v
        sp(ctx).edit().putBoolean("show_break_cell", v).apply()
    }

    fun setHomeWidgetsList(ctx: Context, list: List<String>) {
        homeWidgets = list.filter { it in WIDGET_IDS }.distinct().take(2)
        sp(ctx).edit().putString("home_widgets", homeWidgets.joinToString("|")).apply()
    }

    fun setShowAllDay(ctx: Context, v: Boolean) {
        showAllDayEvents = v
        sp(ctx).edit().putBoolean("show_all_day", v).apply()
    }

    fun setCodeGate(ctx: Context, on: Boolean) {
        codeGateEnabled = on
        sp(ctx).edit().putBoolean("code_gate_enabled", on).apply()
    }

    fun setCodeLen(ctx: Context, len: Int) {
        codeLength = if (len in listOf(4, 6, 8)) len else 4
        sp(ctx).edit().putInt("code_length", codeLength).apply()
    }

    fun setCodeBeforeBlockedApps(ctx: Context, on: Boolean) {
        codeBeforeBlocked = on
        sp(ctx).edit().putBoolean("code_before_blocked", on).apply()
    }

    fun setGoodMorning(ctx: Context, on: Boolean) {
        goodMorningEnabled = on
        sp(ctx).edit().putBoolean("good_morning_enabled", on).apply()
    }

    fun markGoodMorningSeen(ctx: Context) {
        val today = todayKey()
        lastGoodMorningDate = today
        sp(ctx).edit().putString("last_good_morning_date", today).apply()
    }

    fun setPager(ctx: Context, on: Boolean) {
        pagerEnabled = on
        sp(ctx).edit().putBoolean("pager_enabled", on).apply()
    }

    fun setTempUnitValue(ctx: Context, u: Int) {
        tempUnit = u.coerceIn(0, 2)
        sp(ctx).edit().putInt("temp_unit", tempUnit).apply()
    }

    fun setExtraTz(ctx: Context, tz: String) {
        extraTimeZone = tz
        sp(ctx).edit().putString("extra_tz", tz).apply()
    }

    fun setActiveLock(ctx: Context, id: String) {
        activeLockScreen = id
        sp(ctx).edit().putString("active_lock_screen", id).apply()
    }

    fun saveHabits(ctx: Context, h0: String, h1: String, h2: String) {
        habits = listOf(h0.trim(), h1.trim(), h2.trim())
        sp(ctx).edit()
            .putString("habit_0", habits[0])
            .putString("habit_1", habits[1])
            .putString("habit_2", habits[2])
            .apply()
    }

    fun toggleHabitDone(ctx: Context, index: Int) {
        if (index !in 0..2) return
        rollHabitsIfNewDay(ctx)
        habitsDoneMask = habitsDoneMask xor (1 shl index)
        sp(ctx).edit().putInt("habits_done_mask", habitsDoneMask).putString("habits_date", habitsDate).apply()
    }

    fun isHabitDone(index: Int): Boolean = (habitsDoneMask and (1 shl index)) != 0

    fun saveChecklist(ctx: Context, items: List<ChecklistItem>) {
        checklist = items
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().put("id", it.id).put("text", it.text).put("done", it.done))
        }
        sp(ctx).edit().putString("checklist_json", arr.toString()).apply()
    }

    fun saveNotes(ctx: Context, text: String) {
        notesText = text
        sp(ctx).edit().putString("notes_text", text).apply()
    }

    fun saveDays(ctx: Context, list: List<DayCountdownItem>) {
        daysCountdowns = list
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("title", it.title).put("day", it.targetEpochDay))
        }
        sp(ctx).edit().putString("days_json", arr.toString()).apply()
    }

    fun recordSnakeScore(ctx: Context, score: Int) {
        if (score > snakeHighScore) {
            snakeHighScore = score
            sp(ctx).edit().putInt("snake_high", score).apply()
        }
    }

    fun recordBricksScore(ctx: Context, score: Int) {
        if (score > bricksHighScore) {
            bricksHighScore = score
            sp(ctx).edit().putInt("bricks_high", score).apply()
        }
    }

    fun recordMinesBest(ctx: Context, sec: Int) {
        if (sec > 0 && (minesBestSec == 0 || sec < minesBestSec)) {
            minesBestSec = sec
            sp(ctx).edit().putInt("mines_best", sec).apply()
        }
    }

    fun exportJson(): String {
        val o = JSONObject()
        o.put("palette", paletteId)
        o.put("colorMode", colorMode)
        o.put("tint", tintLevel)
        o.put("contrast", contrastLevel)
        o.put("codeGate", codeGateEnabled)
        o.put("codeLength", codeLength)
        o.put("habits", JSONArray(habits))
        o.put("notes", notesText)
        o.put("snakeHigh", snakeHighScore)
        o.put("bricksHigh", bricksHighScore)
        return o.toString(2)
    }

    fun resetAll(ctx: Context) {
        sp(ctx).edit().clear().apply()
        loaded = false
        ensureLoaded(ctx)
    }

    private fun parseMap(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        raw.split('\n').forEach { line ->
            val i = line.indexOf('\t')
            if (i > 0) out[line.substring(0, i)] = line.substring(i + 1)
        }
        return out
    }

    private fun encodeMap(map: Map<String, String>): String =
        map.entries.joinToString("\n") { "${it.key}\t${it.value}" }

    private fun parseChecklist(raw: String): List<ChecklistItem> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ChecklistItem(o.optString("id", "$i"), o.optString("text", ""), o.optBoolean("done", false))
        }
    }.getOrDefault(emptyList())

    private fun parseDays(raw: String): List<DayCountdownItem> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DayCountdownItem(o.optString("id", "$i"), o.optString("title", ""), o.optLong("day", 0L))
        }
    }.getOrDefault(emptyList())
    val DAILY_QUOTES: List<String> = listOf(
        "Do the hard thing first. Everything else gets lighter.",
        "One focused hour beats four distracted ones.",
        "Small daily reps build unshakeable skill.",
        "Guard your attention like your life depends on it.",
        "Clarity comes from action, not overthinking.",
        "Finish what you started before starting what is shiny.",
        "Discipline is choosing what you want most over what you want now.",
        "Make today's future self proud.",
        "Boredom is the doorway to deep work.",
        "Consistency outperforms intensity every single month.",
        "Your phone is a tool, not a destination.",
        "Win the morning, win the day.",
        "Cut the noise. Keep the signal.",
        "Progress is quiet. Results are loud.",
        "Energy flows where attention goes.",
        "Start ugly. Refine later.",
        "A calm mind solves problems a frantic mind misses.",
        "Motion creates clarity.",
        "Protect your streak, even on low-energy days.",
        "Fewer tabs open, sharper mind.",
        "Read the page. Write the line. Ship the build.",
        "Comfort is a slow trap. Lean into friction.",
        "Do not trade your prime hours for cheap dopamine.",
        "Every master was once a stubborn beginner.",
        "Keep promises to yourself.",
        "Slow down to speed up.",
        "If it matters, put it on the schedule.",
        "Leave the room better than you found it.",
        "Depth is the rarest skill left.",
        "Less scrolling, more building.",
        "Show up on the days you do not feel like it.",
        "Great work requires long stretches of quiet.",
        "One step forward is still forward.",
        "Notice the urge to distract. Let it pass.",
        "You do not need more time; you need fewer leaks.",
        "Master the basics before chasing tricks.",
        "Rest deliberately, never accidentally.",
        "Build things that outlast the feed.",
        "Doubt fades the moment you begin.",
        "Keep your standards high and your ego low.",
        "Action cures anxiety.",
        "Make your habits automatic so willpower stays free.",
        "Say no to good so you can say yes to great.",
        "Track what matters. Ignore what flatters.",
        "The work you avoid is usually the work you need.",
        "Stay curious, stay patient, stay lethal.",
        "A clear desk reflects a clear priority.",
        "Earn your leisure.",
        "Think in years. Execute in minutes.",
        "Silence is where original ideas live.",
        "Do not break the chain.",
        "Precision beats speed until speed becomes natural.",
        "Be harder to distract.",
        "Every distraction has a hidden invoice.",
        "Write it down so your brain can think.",
        "Respect your own time first.",
        "Momentum is built one completed task at a time.",
        "Choose long-term peace over short-term escape.",
        "Train your focus like a muscle.",
        "Simplicity is the ultimate sophistication.",
        "Check less. Create more.",
        "Done is better than endlessly planned.",
        "Stay in the arena until the bell rings.",
        "Your environment shapes your defaults.",
        "Measure days by output, not busyness.",
        "Patience with results, urgency with effort.",
        "Keep the main thing the main thing.",
        "Today's effort is tomorrow's ease.",
        "A single page a day is a book a year.",
        "Leave zero rooms for excuses.",
        "Own the next 25 minutes.",
        "Quality is what remains when nobody is watching.",
        "Replace endless research with one real test.",
        "Stay calm under pressure. Breathe and execute.",
        "Never let a bad hour ruin a whole day.",
        "Build systems that catch you when motivation dips.",
        "Focus is an act of courage.",
        "Turn friction into fuel.",
        "The hardest part is opening the blank page.",
        "Protect your sleep like your sharpest weapon.",
        "Learn deeply enough to teach it simply.",
        "Eliminate the trivial to amplify the essential.",
        "Greatness is hidden in the boring repetitions.",
        "Do one thing at a time, completely.",
        "Let your calendar prove your priorities.",
        "Small margins compound into massive gaps.",
        "Seek truth over comfort.",
        "Keep moving, even at a crawl.",
        "Audit your inputs. Upgrade your outputs.",
        "Treat focus as sacred.",
        "You are one session away from momentum.",
        "Strip away what does not serve the goal.",
        "Stay humble enough to iterate.",
        "Make every keystroke count.",
        "Outlast the distraction.",
        "Be present where your feet are.",
        "Finish the drill before checking the score.",
        "Strong roots survive loud storms.",
        "Clarity precedes mastery.",
        "Do the work that makes tomorrow easier.",
        "Quiet confidence comes from preparation.",
        "Trade impulse for intention.",
        "Stay sharp. Stay steady.",
        "One more clean rep.",
        "Begin now."
    )
}
