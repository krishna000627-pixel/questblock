package com.krishna.questblock.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import neth.iecal.questphone.MainActivity as QuestPhoneActivity

object LauncherStore {
    private const val PREFS_NAME = "quest_home_prefs"
    private const val KEY_SYNC_ENABLED = "qp_link_sync_enabled"

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isSyncEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_SYNC_ENABLED, true)

    fun setSyncEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_SYNC_ENABLED, enabled).apply()
    }

    fun isLauncherEnabled(ctx: Context): Boolean {
        val cn = ComponentName(ctx, QuestPhoneActivity::class.java)
        val state = ctx.packageManager.getComponentEnabledSetting(cn)
        return state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    }

    fun setLauncherEnabled(ctx: Context, enabled: Boolean) {
        val cn = ComponentName(ctx, QuestPhoneActivity::class.java)
        val newState = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        ctx.packageManager.setComponentEnabledSetting(cn, newState, PackageManager.DONT_KILL_APP)
    }

    fun isDefaultHome(ctx: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = ctx.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == ctx.packageName
    }

    fun openDefaultHomeSettings(ctx: Context) {
        val homeIntent = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fallback = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(homeIntent) }
            .onFailure { runCatching { ctx.startActivity(fallback) } }
    }

    fun launchQuestPhone(ctx: Context) {
        if (!isLauncherEnabled(ctx)) setLauncherEnabled(ctx, true)
        val intent = Intent(ctx, QuestPhoneActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    }
}
