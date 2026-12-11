package com.krishna.questblock.ui

import android.content.Context

/** Strict Focus check used by developer/theme pages to refuse changes during a strict Focus session. */
object StrictFocusGuard {
    fun strictNow(ctx: Context): Boolean {
        val sp = ctx.getSharedPreferences("questblock", Context.MODE_PRIVATE)
        return sp.getBoolean("focus_strict", false) && sp.getLong("focus_until_cache", 0L) > System.currentTimeMillis()
    }
}

/**
 * Manages the home screen launcher icon aliases for QuestBlock's themes.
 * Swapping aliases waits until the app moves to the background (MainActivity.onStop calls [flush]).
 */
object AppName {
    private const val ALIAS_QB = "com.krishna.questblock.ui.AliasQuestBlock"
    private const val PKG = "com.krishna.questblock.ui."

    private val THEME_ALIASES = mapOf(
        "theme_ninja" to "AliasNinja",
        "theme_system" to "AliasSystem",
        "theme_paper" to "AliasPaper",
        "theme_gothic" to "AliasGothic",
        "theme_mono" to "AliasMono",
        "theme_whitespace" to "AliasWhitespace",
        "theme_zen" to "AliasZen",
        "theme_carnival" to "AliasCarnival",
        "theme_baroque" to "AliasBaroque",
        "theme_vaporwave" to "AliasVaporwave",
    )

    class IconChoice(val id: String, val label: String, val note: String, val alias: String, val res: Int)

    val CHOICES: List<IconChoice> = listOf(
        IconChoice("gold", "Gold", "The normal QuestBlock shield", "AliasQuestBlock", com.krishna.questblock.R.mipmap.ic_launcher),
        IconChoice("ninja", "Ninja", "Shield in the Ninja Scroll colours", "AliasNinja", com.krishna.questblock.R.mipmap.ic_shield_ninja),
        IconChoice("system", "System", "Shield in the System Window colours", "AliasSystem", com.krishna.questblock.R.mipmap.ic_shield_system),
        IconChoice("paper", "Paper", "Shield in the Paper colours", "AliasPaper", com.krishna.questblock.R.mipmap.ic_shield_paper),
        IconChoice("gothic", "Gothic", "Shield in the Gothic Halo colours", "AliasGothic", com.krishna.questblock.R.mipmap.ic_shield_gothic),
        IconChoice("mono", "Mono", "A hairline ring with one red dot", "AliasMono", com.krishna.questblock.R.mipmap.ic_logo_mono),
        IconChoice("whitespace", "Whitespace", "A single dot and a rule on white", "AliasWhitespace", com.krishna.questblock.R.mipmap.ic_logo_whitespace),
        IconChoice("zen", "Zen", "An ens\u014D brush circle on stone", "AliasZen", com.krishna.questblock.R.mipmap.ic_logo_zen),
        IconChoice("carnival", "Carnival", "A striped circus tent, clashing colours", "AliasCarnival", com.krishna.questblock.R.mipmap.ic_logo_carnival),
        IconChoice("baroque", "Baroque", "A gold-leaf frame with a diamond on velvet red", "AliasBaroque", com.krishna.questblock.R.mipmap.ic_logo_baroque),
        IconChoice("vaporwave", "Vaporwave", "A striped sun over a cyan grid", "AliasVaporwave", com.krishna.questblock.R.mipmap.ic_logo_vaporwave),
    )

    fun findChoice(id: String?): IconChoice? = CHOICES.firstOrNull { it.id == id?.lowercase() }

    /** The icon you picked (an id of [CHOICES]), or null = follow the theme. */
    fun iconPick(ctx: Context): String? =
        ctx.getSharedPreferences("questblock", Context.MODE_PRIVATE)
            .getString("app_icon_pick", null)
            ?.takeIf { findChoice(it) != null }

    /** [id] null = follow the theme. The launcher entry swap waits while the app is open (see [applyAll]). */
    fun setIconPick(ctx: Context, id: String?) {
        val ed = ctx.getSharedPreferences("questblock", Context.MODE_PRIVATE).edit()
        if (id == null) ed.remove("app_icon_pick") else ed.putString("app_icon_pick", id)
        ed.apply()
        applyAll(ctx)
    }

    /** What "Follow the theme" shows right now: the theme's own colours while the Theme app icon flag is on, else gold. */
    fun followChoice(): IconChoice {
        val a = if (com.krishna.questblock.data.Flags.get("themeicon")) THEME_ALIASES[ShopTheme] else null
        return CHOICES.firstOrNull { it.alias == a } ?: CHOICES[0]
    }

    @Volatile var inForeground = false

    fun applyAll(ctx: Context) {
        if (!inForeground) applyLauncher(ctx)
    }

    fun flush(ctx: Context) = applyLauncher(ctx)

    private fun applyLauncher(ctx: Context) {
        val pm = ctx.packageManager
        val picked = findChoice(iconPick(ctx))?.let { PKG + it.alias }
        val themed = if (picked == null && com.krishna.questblock.data.Flags.get("themeicon")) {
            THEME_ALIASES[ShopTheme]?.let { PKG + it }
        } else null
        val want = picked ?: themed ?: ALIAS_QB
        val all = listOf(ALIAS_QB) + THEME_ALIASES.values.map { PKG + it }
        setEnabled(ctx, pm, want, true)
        all.filter { it != want }.forEach { setEnabled(ctx, pm, it, false) }
    }

    private fun setEnabled(ctx: Context, pm: android.content.pm.PackageManager, cls: String, on: Boolean) {
        val cn = android.content.ComponentName(ctx.packageName, cls)
        val want = if (on) {
            android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        runCatching {
            if (pm.getComponentEnabledSetting(cn) != want) {
                pm.setComponentEnabledSetting(cn, want, android.content.pm.PackageManager.DONT_KILL_APP)
            }
        }
    }
}
