package com.krishna.questblock.ui

import android.content.Context

/** App layout theme registry (Quest Phone standard layout). */
object AppThemes {
    val IDS = listOf("phone")

    fun label(id: String) = "Quest Phone"
    fun itemId(id: String) = "app_$id"
    fun parse(w: String?): String? = when (w?.lowercase()) {
        "phone", "questphone", "default", "normal" -> "phone"
        else -> null
    }

    private fun sp(ctx: Context) = ctx.getSharedPreferences("questblock", Context.MODE_PRIVATE)
    fun enabled(ctx: Context, id: String) = id == "phone" && sp(ctx).getBoolean("flag_theme_$id", true)
    fun enabledList(ctx: Context) = IDS
    fun active(): String = "phone"

    fun setEnabled(ctx: Context, id: String, on: Boolean): String? {
        if (StrictFocusGuard.strictNow(ctx)) return "refused: a strict Focus session is running"
        if (!on) return "keep at least one theme on"
        sp(ctx).edit().putBoolean("flag_theme_$id", true).apply()
        return null
    }

    fun apply(ctx: Context, id: String): String? {
        if (StrictFocusGuard.strictNow(ctx)) return "refused: a strict Focus session is running"
        return null
    }

    fun enforce(ctx: Context) {
        sp(ctx).edit().remove("termux_theme").remove("app_name_mode").apply()
    }
}
