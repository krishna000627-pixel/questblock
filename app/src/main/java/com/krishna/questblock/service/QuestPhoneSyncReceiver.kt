package com.krishna.questblock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.krishna.questblock.data.GameRepository
import com.krishna.questblock.data.QuestPhoneBridge
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Receives cross-app coin deltas and status queries from standalone QuestPhone
 * or a shared companion bridge screen.
 */
@AndroidEntryPoint
class QuestPhoneSyncReceiver : BroadcastReceiver() {

    @Inject lateinit var repo: GameRepository

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appCtx = context.applicationContext
        val replyPkg = intent.getStringExtra(QuestPhoneBridge.EXTRA_REPLY_PACKAGE)
            ?.takeIf { it.isNotBlank() }
            ?: QuestPhoneBridge.QUESTPHONE_PKG

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    QuestPhoneBridge.ACTION_COIN_DELTA -> {
                        if (QuestPhoneBridge.isCoinSyncEnabled(appCtx)) {
                            val delta = intent.getIntExtra(QuestPhoneBridge.EXTRA_DELTA, 0)
                            val reason = intent.getStringExtra(QuestPhoneBridge.EXTRA_REASON)
                                ?.takeIf { it.isNotBlank() }
                                ?: "QuestPhone Sync"
                            val updated = if (delta != 0) {
                                repo.applyExternalCoinDelta(delta, reason)
                            } else {
                                repo.player.first()
                            }
                            QuestPhoneBridge.broadcastStatus(
                                ctx = appCtx,
                                coins = updated.coins,
                                xp = updated.xp,
                                streak = updated.streak,
                                targetPackage = replyPkg,
                            )
                        }
                    }

                    QuestPhoneBridge.ACTION_REQUEST_STATUS -> {
                        val player = repo.player.first()
                        QuestPhoneBridge.broadcastStatus(
                            ctx = appCtx,
                            coins = player.coins,
                            xp = player.xp,
                            streak = player.streak,
                            targetPackage = replyPkg,
                        )
                    }
                }
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}
