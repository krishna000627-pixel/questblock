package com.krishna.questblock.data

import androidx.compose.runtime.mutableStateMapOf

/** v215: switches that cut a feature loose without deleting it. v219: the homework switch is a flag (flags page / terminal flags), off by default. v225: more flags (EXTRA), on by default. */
object Flags {
    class Def(val id: String, val label: String, val desc: String, val default: Boolean = true)

    /** v225: flags that hide one feature on the normal pages and in the terminal. */
    val EXTRA: List<Def> = listOf(
        // v282: switches for the v281 UI additions (all on by default)
        Def("ui_swipe_hint", "Swipe hint", "The one-time line on Quests that explains the swipes", false),
        Def("ui_empty_quick", "One-tap suggestion", "The one-tap button on Home's Nothing planned card", false),
        Def("ui_streak_cal", "Streak calendar", "The 5-week calendar on Profile (off = a small Streak map link instead)", false),
        Def("ui_daily_ring", "Daily ring", "The ring in the Quests tile on Home (off = the old check tile)", false),
        Def("ui_skeleton", "Loading placeholder", "The shimmering placeholder on Home during the first load"),
        Def("ui_haptic_ticks", "Tap ticks", "The light tick on filter pills and the Home shortcut pills (also needs the Haptics flag)"),
        // v292: animation, theme redesign, and new sound engine flags (all toggleable on/off)
        Def("anim_master", "Animations (master)", "Master switch for all UI, transition, and theme animations"),
        Def("anim_transitions", "Screen transitions", "Smooth directional slide + fade + scale between tabs and subpages"),
        Def("anim_stagger", "Card entrance cascade", "Staggered slide & fade entrance when cards and lists appear"),
        Def("anim_press", "Tactile press physics", "Springy press-scale bounce on buttons, cards, and chips"),
        Def("anim_counters", "Animated counters", "Rolling count-up animation for coins, XP, and streaks"),
        Def("anim_xp_shimmer", "XP bar shimmer", "Traveling light & spark sweep across XP bars"),
        Def("anim_hold_fx", "Hold-to-unlock FX", "Radial charge glow, pulse, and shatter/iris unlock animation on the lock screen"),
        Def("anim_ambient_bg", "Living theme backgrounds", "Animated particles, caustics, scanlines, mist, stars, and petals in themes"),
        Def("anim_combo", "Quest combo popups", "Escalating 2x/3x combo badge & rising chime when clearing quests back-to-back"),
        Def("anim_empty_states", "Animated empty states", "Gentle floating/breathing animation on empty state cards"),
        Def("snd_ui", "UI animation sounds", "Theme-matched tap, tab switch, toggle, open/close, and swipe sounds"),
        Def("snd_hold", "Hold-to-unlock ticks", "Rising-pitch audio ticks while holding to unlock an app"),
        Def("snd_ambient_theme", "Theme-matched Focus ambient", "Synthesized Focus soundscapes (Cyber Hum, Night Forest, Library Hearth, Deep Space)"),
        Def("haptics_sync", "Animation-synced haptics", "Rising hold-to-unlock ramp, multi-beat level-up/combo patterns, and theme-tuned tap feel"),
        Def("adopt", "Companion (Adopt)", "Adopt, name, feed, and level up an RPG study companion on Home and Profile", false),
        Def("ui_redesign", "Redesigned App UI", "Modernized cards, elevated surfaces, and sleek navigation styling across the whole app"),
        Def("walkman_ytm", "Walkman YT Music Client", "Built-in lightweight YT Music Walkman under Extras (Indian picks, login, offline downloads)", true),
        Def("ui_redesign_paper", "Paper Momentum UI (Redesign)", "Paper-white bento cards, solid ink active nav slab, terracotta & lime accents across QuestBlock (off = previous UI)", false),
        Def("theme_ux_v2", "New Theme UI/UX (v295)", "Reworked per-theme UI/UX navigation bar, card surfaces, and spacing across all themes (off = classic look)"),
        Def("power_suite", "Command Deck (55 features)", "Unified 55-feature Command Deck card on Home and in the Tavern Drawer", false),
        Def("ui_compact", "Compact card density", "Tighter padding on Command Deck and redesigned cards"),
        Def("ui_high_contrast", "High-contrast borders", "Crisper outlines around cards and chips"),
        Def("ui_night_dim", "Night glare dimmer", "Softer contrast for late-night study sessions"),
        Def("ui_no_emoji", "Zero-emoji mode", "Hides decorative emojis in labels and uses clean text"),
        Def("boss_battle", "Weekly study boss", "Boss HP bar and damage tracking in Command Deck"),
        Def("loot_chest", "Daily loot chest", "Free daily mystery RPG reward roll"),
        Def("coin_vault", "Coin savings vault", "Lock coins aside from impulse app unlocks"),
        Def("flashcards", "Quick flashcards", "In-app Q/A flashcard drill in Command Deck"),
        Def("water_tracker", "Hydration & eye breaks", "Water intake and 20-20-20 eye break tracker"),
        Def("scratchpad", "Study scratchpad", "Persistent brain-dump note pad during focus"),
        Def("focus_presets", "Focus presets & subject tags", "Pomodoro 15/25/50/90 presets and subject tagger in Command Deck"),
        Def("urge_shield", "Daily focus goal & urge shield", "Daily focus minute progress bar, urge counter, and session intention"),
        Def("focus_mixer", "Focus audio mixer & 10m chime", "Ambient volume level and 10-minute checkpoint chime"),
        Def("hero_titles", "Hero titles & daily quota", "Unlockable hero titles, daily quest quota, and crit chance"),
        Def("daily_fortune", "Daily fortune & pet energy", "Daily RPG fortune, pet nap, and crown visibility"),
        Def("exam_countdown", "Exam countdown & weak topics", "Exam days-left counter, weak topics, and daily wins"),
        Def("morning_night_routines", "Morning & night routines", "Customizable morning and wind-down habit checklists"),
        Def("audio_haptic_presets", "Audio & haptic presets", "Crisp/Warm/Retro audio and Light/Med/Strong haptic presets"),
        Def("json_export", "JSON stats snapshot", "Copy RPG, Pet, and Command Deck stats to clipboard"),
        Def("theme_strings", "Per-theme UI strings", "Changes tab labels, counters, and action text to match the equipped theme"),
        Def("a11y_bits", "Accessibility extras", "48 dp plus and minus buttons in the quest creator and spoken labels on icons"),
        Def("mood", "Mood check-in", "The Mood section on the Attendance page, terminal mood"),
        Def("leaderboard", "Daily leaderboard", "The leaderboard card on Stats, terminal leaderboard"),
        Def("experiments", "Experiments card", "The Experiments card in the Hub"),
        Def("themeicon", "Theme app icon", "The app icon on the home screen follows the equipped theme (Ninja, System, Paper, Gothic shields; Mono, Whitespace, Zen, Carnival, Baroque, Vaporwave have their own logos). Off = always the gold one. Choose picks one icon yourself"),
        Def("themefx", "Theme extras (all)", "Master switch for the own words and effects of the style themes. Each theme also has its own switch below"),
        Def("fx_system", "System extras", "System Window: HUD Focus ring, XP blocks, bracket level up, [SYSTEM] words and quest done pop, lock screen"),
        Def("fx_ninja", "Ninja Scroll extras", "Ninja Scroll: ink brush Focus ring and XP bar, red seal level up, DONE pop, lock screen"),
        Def("fx_hashira", "Hashira Mist extras", "Hashira Mist: breathing mist Focus ring, pill XP bar, mist level up, Form 1 to 3 words, lock screen"),
        Def("fx_monarch", "Shadow Monarch extras", "Shadow Monarch: violet Focus ring with motes, glow XP bar, ARISE level up, shadow army counter, lock screen"),
        Def("fx_gothic", "Gothic Halo extras", "Gothic Halo: double ring and diamond Focus ring, line XP bar, red halo level up, days left, rite words, lock screen"),
        Def("fx_guild", "Guild Board extras", "Guild Board: brass stud Focus ring, plank XP bar, wax seal level up, tilted notices, Copper Silver Gold words, lock screen"),
        Def("fx_pixel", "Pixel Arcade extras", "Pixel Arcade: pixel Focus ring, block XP bar, confetti level up, GAME OVER, STAGE words, lock screen"),
        Def("fx_handheld", "Handheld extras", "Handheld: dot matrix Focus ring, LCD XP bar, LEVEL UP box, QUESTBOY boot screen, SAVING box, lock screen"),
        Def("fx_blueprint", "Blueprint extras", "Blueprint: drafting Focus ring, dimension line XP bar, REVISION ACCEPTED stamp, dimension lines, TYPE words, lock screen"),
        Def("fx_sunset", "Sunset extras", "Sunset: sun ray Focus ring, sun XP bar, rising sun level up, Golden hour pop, header strip, quest cards, lock screen"),
        Def("fx_ocean", "Ocean extras", "Ocean: ripple Focus ring, wave XP bar, ripple level up, Tide is in pop, header strip, quest cards, lock screen"),
        Def("fx_forest", "Forest extras", "Forest: leaf Focus ring, vine XP bar, falling leaves level up, Grown pop, header strip, quest cards, lock screen"),
        Def("fx_neon", "Neon extras", "Neon: glow tube Focus ring and XP bar, flickering sign level up, NICE pop, header strip, quest cards, lock screen"),
        Def("fx_scifi", "Sci-Fi extras", "Sci-Fi: segment Focus ring and XP bar, hex scan level up, SYNC COMPLETE pop, grid background, header strip, quest cards, lock screen"),
        Def("fx_amoled", "AMOLED extras", "AMOLED: hairline Focus ring and XP bar, thin ring level up, Done pop, header strip, quest cards, lock screen"),
        Def("fx_terminal", "Terminal extras", "Terminal: tick Focus ring with cursor, text XP bar, typed level up, exit 0 pop, scan lines, header strip, quest cards, lock screen"),
        Def("fx_paper", "Paper extras", "Paper: pencil sketch Focus ring and XP bar, NEW CHAPTER stamp, Noted pop, paper specks, header strip, quest cards, lock screen"),
        Def("fx_linen", "Linen extras", "Linen: stitched Focus ring and XP bar, stitched ring level up, Stitched pop, header strip, quest cards, lock screen"),
        Def("fx_sage", "Sage extras", "Sage: dotted Focus ring with sprout, sprout XP bar, leaf burst level up, Sprouted pop, header strip, quest cards, lock screen"),
        Def("fx_sky", "Sky extras", "Sky: sun and cloud Focus ring and XP bar, sun rays level up, Clear skies pop, header strip, quest cards, lock screen"),
        Def("fx_lilac", "Lilac extras", "Lilac: petal Focus ring, flower bead XP bar, petal burst level up, In bloom pop, header strip, quest cards, lock screen"),
        Def("fx_chalk", "Chalk extras", "Chalk: chalk Focus ring and XP bar, A+ level up, Marked pop, chalk dust, header strip, quest cards, lock screen"),
        Def("fx_rose", "Rose extras", "Rose: heart Focus ring and XP bar, floating hearts level up, Lovely pop, header strip, quest cards, lock screen"),
        Def("fx_indigo", "Indigo extras", "Indigo: star Focus ring and XP bar, twinkling stars level up, Shooting star pop, star background, header strip, quest cards, lock screen"),
        Def("fx_mono", "Mono extras", "Mono: thin line Focus ring, 2 px XP rule, the level number fading in, a small Done. pop, hairline strip and cards, lock screen"),
        Def("fx_whitespace", "Whitespace extras", "Whitespace: hairline Focus ring and XP rule, two quiet lines level up, divider-only cards, light header strip, lock page with the time"),
        Def("fx_zen", "Zen extras", "Zen: ens\u014D brush Focus ring and XP stroke, the number in a brush circle level up, light line strip and card line, lock screen"),
        Def("fx_carnival", "Carnival extras", "Carnival: marquee bulb Focus ring, candy stripe XP bar, fireworks level up with a light border, confetti pop, striped cards, bunting strip, lock screen"),
        Def("fx_baroque", "Baroque extras", "Baroque: gold double ring Focus ring, gold frame XP bar, wax seal level up, Gilded pop, ornate frames and dividers, lock screen"),
        Def("fx_vaporwave", "Vaporwave extras", "Vaporwave: gradient Focus ring, glitch XP bar, sun grid level up and background, chrome text, INSERT COIN words, lock screen"),
        Def("fx_ds_maximalist", "Maximalist Studio extras", "Maximalist: kinetic neon-gold palette, glowing borders, HQ/Missions/Hyper/Fortress/Legend strings"),
        Def("fx_ds_minimalist", "Minimalist Studio extras", "Minimalist: pure ivory hairlines, quiet Today/Tasks/Timer/Locks/Me strings"),
        Def("fx_ds_glass", "Glassmorphism extras", "Glassmorphism: translucent crystal surfaces, Prism/Quests/Flow/Shield/Aura strings"),
        Def("fx_ds_clay", "Claymorphism Studio extras", "Claymorphism: puffy 3D pastel surfaces, Desk/Goals/Studio/Safe/Buddy strings"),
        Def("fx_ds_brutal", "Neobrutalism extras", "Neobrutalism: hard ink borders, offset shadows, BASE/GRIND/LOCK/VAULT/STATS strings"),
        Def("fx_ds_neumorph", "Neumorphism extras", "Neumorphism: extruded soft slate, Core/Queue/Pulse/Guard/User strings"),
        Def("fx_ds_cyber", "Cyber HUD extras", "Cyber HUD: tactical monospace telemetry, CMD/OPS/SYNC/WALL/PILOT strings"),
        Def("fx_ds_swiss", "Swiss Editorial extras", "Swiss Editorial: international red/black grid, Index/Agenda/Clock/Locks/Dossier strings"),
    )

    var HOMEWORK_ENABLED: Boolean = false
        private set

    private val state = mutableStateMapOf<String, Boolean>()

    private fun sp(ctx: android.content.Context) = ctx.getSharedPreferences("questblock", android.content.Context.MODE_PRIVATE)

    fun load(ctx: android.content.Context) {
        HOMEWORK_ENABLED = sp(ctx).getBoolean("flag_homework", false)
        EXTRA.forEach { state[it.id] = sp(ctx).getBoolean("flag_" + it.id, it.default) }
    }

    fun setHomework(ctx: android.content.Context, on: Boolean) {
        sp(ctx).edit().putBoolean("flag_homework", on).apply()
        HOMEWORK_ENABLED = on
    }

    /** Whether one of the EXTRA flags is on (reads the saved switch, recomposes when it changes). */
    fun get(id: String): Boolean = state[id] ?: EXTRA.firstOrNull { it.id == id }?.default ?: true

    fun set(ctx: android.content.Context, id: String, on: Boolean) {
        sp(ctx).edit().putBoolean("flag_$id", on).apply()
        state[id] = on
        if (id == "themeicon") com.krishna.questblock.ui.AppName.applyAll(ctx)
    }
}
