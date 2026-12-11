package com.krishna.questblock.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import com.krishna.questblock.ui.QuestHomeActivity

data class LauncherAppEntry(
    val packageName: String,
    val label: String,
)

data class QuestHomeConfig(
    val showGridBg: Boolean = true,
    val showDailyDial: Boolean = true,
    val showQuestsOnHome: Boolean = true,
    val showQuickRail: Boolean = true,
    val use24HourClock: Boolean = true,
    val dailyGoalTargetMin: Int = 60,
    val pinnedApps: List<String> = emptyList(),
)

object LauncherStore {
    private const val PREFS_NAME = "quest_home_prefs"
    private const val KEY_GRID_BG = "show_grid_bg"
    private const val KEY_DAILY_DIAL = "show_daily_dial"
    private const val KEY_QUESTS_HOME = "show_quests_home"
    private const val KEY_QUICK_RAIL = "show_quick_rail"
    private const val KEY_24H_CLOCK = "use_24h_clock"
    private const val KEY_GOAL_MIN = "daily_goal_min"
    private const val KEY_PINNED_APPS = "pinned_apps_csv"
    private const val KEY_PINNED_SEEDED = "pinned_seeded"

    const val MAX_PINNED_APPS = 6

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadConfig(ctx: Context): QuestHomeConfig {
        val p = prefs(ctx)
        val pinned = getPinnedApps(ctx)
        return QuestHomeConfig(
            showGridBg = p.getBoolean(KEY_GRID_BG, true),
            showDailyDial = p.getBoolean(KEY_DAILY_DIAL, true),
            showQuestsOnHome = p.getBoolean(KEY_QUESTS_HOME, true),
            showQuickRail = p.getBoolean(KEY_QUICK_RAIL, true),
            use24HourClock = p.getBoolean(KEY_24H_CLOCK, true),
            dailyGoalTargetMin = p.getInt(KEY_GOAL_MIN, 60).coerceIn(15, 360),
            pinnedApps = pinned,
        )
    }

    fun setShowGridBg(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_GRID_BG, value).apply()
    }

    fun setShowDailyDial(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_DAILY_DIAL, value).apply()
    }

    fun setShowQuestsOnHome(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_QUESTS_HOME, value).apply()
    }

    fun setShowQuickRail(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_QUICK_RAIL, value).apply()
    }

    fun setUse24HourClock(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_24H_CLOCK, value).apply()
    }

    fun setDailyGoalTargetMin(ctx: Context, minutes: Int) {
        prefs(ctx).edit().putInt(KEY_GOAL_MIN, minutes.coerceIn(15, 360)).apply()
    }

    fun getPinnedApps(ctx: Context): List<String> {
        val p = prefs(ctx)
        if (!p.getBoolean(KEY_PINNED_SEEDED, false)) {
            val seeded = seedDefaultPinnedApps(ctx)
            p.edit()
                .putString(KEY_PINNED_APPS, seeded.joinToString(","))
                .putBoolean(KEY_PINNED_SEEDED, true)
                .apply()
            return seeded
        }
        val raw = p.getString(KEY_PINNED_APPS, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(MAX_PINNED_APPS)
    }

    fun setPinnedApps(ctx: Context, packages: List<String>) {
        val clean = packages.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(MAX_PINNED_APPS)
        prefs(ctx).edit()
            .putString(KEY_PINNED_APPS, clean.joinToString(","))
            .putBoolean(KEY_PINNED_SEEDED, true)
            .apply()
    }

    fun togglePinnedApp(ctx: Context, packageName: String): List<String> {
        val current = getPinnedApps(ctx).toMutableList()
        if (packageName in current) {
            current.remove(packageName)
        } else if (current.size < MAX_PINNED_APPS) {
            current.add(packageName)
        }
        setPinnedApps(ctx, current)
        return current
    }

    fun movePinnedApp(ctx: Context, packageName: String, delta: Int): List<String> {
        val current = getPinnedApps(ctx).toMutableList()
        val idx = current.indexOf(packageName)
        if (idx < 0) return current
        val target = (idx + delta).coerceIn(0, current.lastIndex)
        if (target != idx) {
            val item = current.removeAt(idx)
            current.add(target, item)
            setPinnedApps(ctx, current)
        }
        return current
    }

    fun isLauncherEnabled(ctx: Context): Boolean {
        val pm = ctx.packageManager
        val cn = ComponentName(ctx, QuestHomeActivity::class.java)
        val state = pm.getComponentEnabledSetting(cn)
        return state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    }

    fun setLauncherEnabled(ctx: Context, enabled: Boolean) {
        val pm = ctx.packageManager
        val cn = ComponentName(ctx, QuestHomeActivity::class.java)
        val newState = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        pm.setComponentEnabledSetting(cn, newState, PackageManager.DONT_KILL_APP)
    }

    fun isDefaultHome(ctx: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = ctx.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == ctx.packageName
    }

    fun openDefaultHomeSettings(ctx: Context) {
        val homeIntent = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fallback = Intent(Settings.ACTION_MANAGE_DEFAULT_APPLICATIONS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(homeIntent) }
            .onFailure { runCatching { ctx.startActivity(fallback) } }
    }

    fun loadLaunchableApps(ctx: Context): List<LauncherAppEntry> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == ctx.packageName) return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                LauncherAppEntry(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchApp(ctx: Context, packageName: String): Boolean {
        val intent = ctx.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { ctx.startActivity(intent); true }.getOrDefault(false)
    }

    private fun seedDefaultPinnedApps(ctx: Context): List<String> {
        val pm = ctx.packageManager
        val candidates = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER),
            Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE),
        )
        val picked = mutableListOf<String>()
        for (intent in candidates) {
            val pkg = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            if (!pkg.isNullOrBlank() && pkg != ctx.packageName && pkg != "android" && pkg !in picked) {
                if (pm.getLaunchIntentForPackage(pkg) != null) {
                    picked.add(pkg)
                }
            }
        }
        return picked.take(4)
    }
}
