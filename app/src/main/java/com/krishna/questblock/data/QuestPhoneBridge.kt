package com.krishna.questblock.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock

/**
 * Lightweight standalone IPC & auto-yield bridge between QuestBlock and a separate QuestPhone app.
 *
 * 1. Auto-Yield: When QuestPhone is set as the device's default Home launcher, QuestBlock
 *    automatically pauses its accessibility blocker so there is zero double-blocking.
 *    When any other launcher is set as default, QuestBlock automatically resumes blocking.
 * 2. Cross-App Coin Chat: Exposes standard Android broadcast actions so QuestBlock and
 *    standalone QuestPhone (or a shared screen) can exchange coin deltas and live balances.
 */
object QuestPhoneBridge {
    const val QUESTPHONE_PKG = "neth.iecal.questphone"

    // Inbound actions handled by QuestPhoneSyncReceiver in QuestBlock
    const val ACTION_COIN_DELTA = "com.krishna.questblock.ACTION_COIN_DELTA"
    const val ACTION_REQUEST_STATUS = "com.krishna.questblock.ACTION_REQUEST_STATUS"

    // Outbound actions sent by QuestBlock to standalone QuestPhone / shared bridge
    const val ACTION_STATUS_REPLY = "com.krishna.questblock.ACTION_STATUS_REPLY"
    const val QP_ACTION_COIN_DELTA = "neth.iecal.questphone.ACTION_COIN_DELTA"

    const val EXTRA_DELTA = "delta"
    const val EXTRA_REASON = "reason"
    const val EXTRA_SOURCE = "source"
    const val EXTRA_COINS = "coins"
    const val EXTRA_XP = "xp"
    const val EXTRA_STREAK = "streak"
    const val EXTRA_YIELDED = "yielded"
    const val EXTRA_DEFAULT_LAUNCHER = "default_launcher"
    const val EXTRA_REPLY_PACKAGE = "reply_package"

    private const val PREFS_NAME = "questblock_qp_bridge"
    private const val KEY_AUTO_YIELD = "auto_yield_when_qp_launcher"
    private const val KEY_COIN_SYNC = "cross_app_coin_sync"

    @Volatile
    var isApplyingExternal: Boolean = false

    @Volatile
    private var cachedLauncherPkg: String = ""

    @Volatile
    private var cachedLauncherAt: Long = 0L

    fun isAutoYieldEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_AUTO_YIELD, true)

    fun setAutoYieldEnabled(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_AUTO_YIELD, enabled)
            .apply()
    }

    fun isCoinSyncEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_COIN_SYNC, true)

    fun setCoinSyncEnabled(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_COIN_SYNC, enabled)
            .apply()
    }

    fun defaultLauncherPackage(ctx: Context, forceRefresh: Boolean = false): String {
        val now = SystemClock.elapsedRealtime()
        if (!forceRefresh && now - cachedLauncherAt < 2_000L && cachedLauncherPkg.isNotEmpty()) {
            return cachedLauncherPkg
        }
        val pkg = runCatching {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val res = ctx.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            res?.activityInfo?.packageName.orEmpty()
        }.getOrDefault("")
        cachedLauncherPkg = pkg
        cachedLauncherAt = now
        return pkg
    }

    fun isQuestPhoneDefaultLauncher(ctx: Context, forceRefresh: Boolean = false): Boolean {
        val pkg = defaultLauncherPackage(ctx, forceRefresh)
        if (pkg.isBlank() || pkg == ctx.packageName) return false
        return pkg == QUESTPHONE_PKG ||
            pkg == "nethical.questphone" ||
            pkg.contains("questphone", ignoreCase = true)
    }

    fun shouldYieldToQuestPhone(ctx: Context, forceRefresh: Boolean = false): Boolean =
        isAutoYieldEnabled(ctx) && isQuestPhoneDefaultLauncher(ctx, forceRefresh)

    fun broadcastCoinDelta(ctx: Context, delta: Int, reason: String) {
        if (delta == 0 || isApplyingExternal || !isCoinSyncEnabled(ctx)) return
        runCatching {
            val intent = Intent(QP_ACTION_COIN_DELTA).apply {
                setPackage(QUESTPHONE_PKG)
                putExtra(EXTRA_DELTA, delta)
                putExtra(EXTRA_REASON, reason)
                putExtra(EXTRA_SOURCE, "questblock")
            }
            ctx.sendBroadcast(intent)
        }
    }

    fun broadcastStatus(
        ctx: Context,
        coins: Int,
        xp: Int,
        streak: Int,
        targetPackage: String? = null,
    ) {
        runCatching {
            val intent = Intent(ACTION_STATUS_REPLY).apply {
                val pkg = targetPackage?.takeIf { it.isNotBlank() } ?: QUESTPHONE_PKG
                setPackage(pkg)
                putExtra(EXTRA_COINS, coins)
                putExtra(EXTRA_XP, xp)
                putExtra(EXTRA_STREAK, streak)
                putExtra(EXTRA_YIELDED, shouldYieldToQuestPhone(ctx, forceRefresh = true))
                putExtra(EXTRA_DEFAULT_LAUNCHER, defaultLauncherPackage(ctx, forceRefresh = true))
                putExtra(EXTRA_SOURCE, "questblock")
            }
            ctx.sendBroadcast(intent)
        }
    }
}
