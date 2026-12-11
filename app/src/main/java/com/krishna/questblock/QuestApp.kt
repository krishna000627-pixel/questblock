package com.krishna.questblock

import android.app.Application
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.krishna.questblock.data.LauncherStore
import com.krishna.questblock.data.UnifiedBridgeManager
import com.krishna.questblock.ui.EXTRA_OPEN_ROUTE
import com.krishna.questblock.ui.EXTRA_SINGLE_PAGE
import com.krishna.questblock.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import neth.iecal.questphone.backed.repositories.QuestRepository
import neth.iecal.questphone.backed.repositories.UserRepository
import neth.iecal.questphone.backed.sync.SyncTrigger
import nethical.questphone.core.core.utils.QuestLinkHooks
import nethical.questphone.core.core.utils.VibrationHelper
import com.krishna.questblock.service.Reminders
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.launch

@HiltAndroidApp
class QuestApp : Application(), Configuration.Provider {
    @javax.inject.Inject lateinit var qpUserRepository: UserRepository
    @javax.inject.Inject lateinit var qpQuestRepository: QuestRepository
    @javax.inject.Inject lateinit var hiltWorkerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(hiltWorkerFactory)
            .build()
    @javax.inject.Inject lateinit var prefs: com.krishna.questblock.data.Prefs
    @javax.inject.Inject lateinit var repo: com.krishna.questblock.data.GameRepository

    override fun onCreate() {
        super.onCreate()
        com.krishna.questblock.data.Flags.load(this)
        com.krishna.questblock.util.DebugLog.init(this)
        com.krishna.questblock.util.Sounds.init(this)
        Reminders.ensureChannel(this)
        com.krishna.questblock.util.ScreenLog.start(this)
        com.krishna.questblock.util.MusicLog.start(this, prefs)
        com.krishna.questblock.service.WidgetFeed.start(this, repo)
        // Initialize embedded QuestPhone launcher & bidirectional QuestLink bridge
        runCatching { VibrationHelper.init(this) }
        UnifiedBridgeManager.start(this, repo, prefs, qpQuestRepository, qpUserRepository)
        QuestLinkHooks.onOpenQuestBlock = { ctx, route, singlePage ->
            val i = Intent(ctx, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN_ROUTE, route)
                putExtra(EXTRA_SINGLE_PAGE, singlePage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            ctx.startActivity(i)
        }
        QuestLinkHooks.onQuestPhoneCoinsDelta = { delta, reason ->
            if (LauncherStore.isSyncEnabled(this)) {
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching { repo.applyExternalCoinDelta(delta, reason) }
                }
            }
        }
        CoroutineScope(Dispatchers.IO).launch {
            repo.player.collectLatest { p ->
                if (LauncherStore.isSyncEnabled(this@QuestApp)) {
                    runCatching { qpUserRepository.applySyncedFromQuestBlock(p.coins, p.streak) }
                }
            }
        }
        Handler(Looper.getMainLooper()).postDelayed({
            runCatching { SyncTrigger.init(this, qpUserRepository, qpQuestRepository) }
        }, 1500L)
        val sp = getSharedPreferences("questblock", MODE_PRIVATE)
        val mig = getSharedPreferences("qb_migrations", MODE_PRIVATE)   // survives the reset below
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            runCatching {
                var studyFirstPending = false
                // v103: one-time full reset (database + settings), then balanced starting rules
                if (!mig.getBoolean("reset_v103", false)) {
                    repo.resetAll()
                    sp.edit()
                        .putInt("fun_limit_min", 0).putInt("weekend_fun_limit", 0)
                        .putBoolean("strict", false).putBoolean("cultivation_on", false)
                        .putBoolean("opt_counter", false).putBoolean("opt_undo", true)
                        .putBoolean("opt_warn80", false).putBoolean("opt_focus_notif", true)
                        .apply()
                    mig.edit().putBoolean("reset_v103", true).apply()
                }
                // v104 (v286: now off): YouTube Shorts lock is not picked by default; turn it on in the Vault
                if (!mig.getBoolean("yt_shorts_v104", false)) {
                    sp.edit().putBoolean("short_yt", false).apply()
                    mig.edit().putBoolean("yt_shorts_v104", true).apply()
                }
                // v106 study first, then coding, far less fun (one time; you can change everything after)
                if (!mig.getBoolean("study_first_v106", false)) {
                    sp.edit().putInt("fun_limit_min", 0).putInt("weekend_fun_limit", 0).putInt("study_min", 3).apply()
                    mig.edit().putBoolean("study_first_v106", true).apply()
                    studyFirstPending = true
                }
                if (!sp.getBoolean("starter_vault_v103", false)) {
                    val pm = packageManager
                    val i = android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER)
                    val labels = pm.queryIntentActivities(i, 0).associate { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                    repo.seedStarterVault(labels)
                    sp.edit().putBoolean("starter_vault_v103", true).apply()
                }
                if (studyFirstPending || !mig.getBoolean("fun_price_v106", false)) {
                    repo.makeFunExpensive()
                    mig.edit().putBoolean("fun_price_v106", true).apply()
                }
                // v291: a fresh install starts on Chalk & Charcoal (phones that already finished onboarding keep their look)
                if (!mig.getBoolean("starter_chalk_v291", false)) {
                    if (!sp.getBoolean("onboarding_done", false)) {
                        repo.seedStarterTheme()
                        sp.edit().putString("shop_theme", "theme_chalk").apply()
                    }
                    mig.edit().putBoolean("starter_chalk_v291", true).apply()
                }
            }
        }
    }
}
