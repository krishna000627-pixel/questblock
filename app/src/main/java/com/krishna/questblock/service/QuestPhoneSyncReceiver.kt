package com.krishna.questblock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.krishna.questblock.data.GameRepository
import com.krishna.questblock.data.Prefs
import com.krishna.questblock.data.UnifiedRuleProfile
import com.krishna.questblock.data.UnifiedRulesStore
import com.krishna.questblock.data.dayNumber
import com.krishna.questblock.data.QuestPhoneBridge
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import javax.inject.Inject

/**
 * Receives high-reliability cross-app sync broadcasts from QuestPhone:
 * - ACTION_SYNC_EVENTS: batched idempotent coin deltas (deduplicated by event_id, ACKed back)
 * - ACTION_COIN_DELTA: single coin delta fallback
 * - ACTION_SYNC_ACK: confirms QuestPhone applied our queued outbox events + updates peer snapshot
 * - ACTION_REQUEST_STATUS: replies with live QuestBlock status + flushes any pending outbox
 * - ACTION_BALANCE_RECONCILE: aligns QuestBlock coins to QuestPhone's balance
 * - ACTION_QUEST_SYNC: imports quests pushed from QuestPhone (title-deduplicated)
 */
@AndroidEntryPoint
class QuestPhoneSyncReceiver : BroadcastReceiver() {

    @Inject lateinit var repo: GameRepository
    @Inject lateinit var prefs: Prefs

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appCtx = context.applicationContext
        val replyPkg = intent.getStringExtra(QuestPhoneBridge.EXTRA_REPLY_PACKAGE)
            ?.takeIf { it.isNotBlank() }
            ?: QuestPhoneBridge.QUESTPHONE_PKG

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Record peer snapshot whenever carried on an inbound packet
                val peerCoins = intent.getIntExtra(QuestPhoneBridge.EXTRA_COINS, -1)
                val peerXp = intent.getIntExtra(QuestPhoneBridge.EXTRA_XP, 0)
                val peerStreak = intent.getIntExtra(QuestPhoneBridge.EXTRA_STREAK, 0)
                val peerQuests = intent.getIntExtra(QuestPhoneBridge.EXTRA_ACTIVE_QUESTS, 0)
                val peerYielded = intent.getBooleanExtra(QuestPhoneBridge.EXTRA_YIELDED, false)

                when (action) {
                    QuestPhoneBridge.ACTION_SYNC_EVENTS -> {
                        if (QuestPhoneBridge.isCoinSyncEnabled(appCtx)) {
                            val raw = intent.getStringExtra(QuestPhoneBridge.EXTRA_EVENTS_JSON).orEmpty()
                            val ackIds = mutableListOf<String>()
                            var totalApplied = 0
                            var appliedCount = 0
                            if (raw.isNotBlank()) {
                                val arr = JSONArray(raw)
                                for (i in 0 until arr.length()) {
                                    val obj = arr.optJSONObject(i) ?: continue
                                    val id = obj.optString("id")
                                    val delta = obj.optInt("delta", 0)
                                    val reason = obj.optString("reason", "QuestPhone Sync")
                                        .ifBlank { "QuestPhone Sync" }
                                    if (id.isNotBlank()) ackIds += id
                                    if (delta != 0 && !QuestPhoneBridge.isEventApplied(appCtx, id)) {
                                        repo.applyExternalCoinDelta(delta, reason)
                                        if (id.isNotBlank()) QuestPhoneBridge.markEventsApplied(appCtx, listOf(id))
                                        totalApplied += delta
                                        appliedCount++
                                    }
                                }
                            }
                            val player = repo.player.first()
                            val activeCount = repo.activeTasks.first().size
                            val focusActive = player.focusModeUntil > System.currentTimeMillis()
                            if (peerCoins >= 0) {
                                val summary = if (appliedCount > 0) {
                                    val sign = if (totalApplied >= 0) "+" else ""
                                    "Synced $appliedCount event(s) ($sign$totalApplied coins)"
                                } else {
                                    "Up to date"
                                }
                                QuestPhoneBridge.recordPeerSnapshot(appCtx, peerCoins, peerXp, peerStreak, peerQuests, summary, peerYielded)
                            }
                            QuestPhoneBridge.sendAck(
                                ctx = appCtx,
                                ackIds = ackIds,
                                coins = player.coins,
                                xp = player.xp,
                                streak = player.streak,
                                activeQuests = activeCount,
                                focusActive = focusActive,
                                targetPackage = replyPkg,
                            )
                            QuestPhoneBridge.flushOutbox(appCtx, player.coins, player.xp, player.streak, activeCount)
                        }
                    }

                    QuestPhoneBridge.ACTION_COIN_DELTA -> {
                        if (QuestPhoneBridge.isCoinSyncEnabled(appCtx)) {
                            val eventId = intent.getStringExtra(QuestPhoneBridge.EXTRA_EVENT_ID).orEmpty()
                            val delta = intent.getIntExtra(QuestPhoneBridge.EXTRA_DELTA, 0)
                            val reason = intent.getStringExtra(QuestPhoneBridge.EXTRA_REASON)
                                ?.takeIf { it.isNotBlank() }
                                ?: "QuestPhone Sync"
                            val updated = if (delta != 0 && !QuestPhoneBridge.isEventApplied(appCtx, eventId)) {
                                val p = repo.applyExternalCoinDelta(delta, reason)
                                if (eventId.isNotBlank()) QuestPhoneBridge.markEventsApplied(appCtx, listOf(eventId))
                                p
                            } else {
                                repo.player.first()
                            }
                            val activeCount = repo.activeTasks.first().size
                            if (peerCoins >= 0) {
                                QuestPhoneBridge.recordPeerSnapshot(appCtx, peerCoins, peerXp, peerStreak, peerQuests, "Coin delta synced", peerYielded)
                            }
                            QuestPhoneBridge.sendAck(
                                ctx = appCtx,
                                ackIds = if (eventId.isNotBlank()) listOf(eventId) else emptyList(),
                                coins = updated.coins,
                                xp = updated.xp,
                                streak = updated.streak,
                                activeQuests = activeCount,
                                focusActive = updated.focusModeUntil > System.currentTimeMillis(),
                                targetPackage = replyPkg,
                            )
                        }
                    }

                    QuestPhoneBridge.ACTION_SYNC_ACK -> {
                        val rawAck = intent.getStringExtra(QuestPhoneBridge.EXTRA_ACK_IDS_JSON).orEmpty()
                        if (rawAck.isNotBlank()) {
                            val arr = JSONArray(rawAck)
                            val ids = List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
                            QuestPhoneBridge.acknowledgeOutbox(appCtx, ids)
                        }
                        if (peerCoins >= 0) {
                            QuestPhoneBridge.recordPeerSnapshot(
                                ctx = appCtx,
                                coins = peerCoins,
                                xp = peerXp,
                                streak = peerStreak,
                                activeQuests = peerQuests,
                                summary = "Connected & synced",
                                peerYielded = peerYielded,
                            )
                        }
                    }

                    QuestPhoneBridge.ACTION_REQUEST_STATUS -> {
                        val player = repo.player.first()
                        val activeCount = repo.activeTasks.first().size
                        val focusActive = player.focusModeUntil > System.currentTimeMillis()
                        if (peerCoins >= 0) {
                            QuestPhoneBridge.recordPeerSnapshot(appCtx, peerCoins, peerXp, peerStreak, peerQuests, "Handshake OK", peerYielded)
                        }
                        QuestPhoneBridge.sendAck(
                            ctx = appCtx,
                            ackIds = emptyList(),
                            coins = player.coins,
                            xp = player.xp,
                            streak = player.streak,
                            activeQuests = activeCount,
                            focusActive = focusActive,
                            targetPackage = replyPkg,
                        )
                        QuestPhoneBridge.flushOutbox(appCtx, player.coins, player.xp, player.streak, activeCount)
                    }

                    QuestPhoneBridge.ACTION_BALANCE_RECONCILE -> {
                        if (QuestPhoneBridge.isCoinSyncEnabled(appCtx)) {
                            val eventId = intent.getStringExtra(QuestPhoneBridge.EXTRA_EVENT_ID).orEmpty()
                            val targetCoins = intent.getIntExtra(QuestPhoneBridge.EXTRA_TARGET_COINS, -1)
                            val reason = intent.getStringExtra(QuestPhoneBridge.EXTRA_REASON)
                                ?.takeIf { it.isNotBlank() }
                                ?: "Balance matched from QuestPhone"
                            val updated = if (targetCoins >= 0 && !QuestPhoneBridge.isEventApplied(appCtx, eventId)) {
                                val p = repo.reconcileExternalCoins(targetCoins, reason)
                                if (eventId.isNotBlank()) QuestPhoneBridge.markEventsApplied(appCtx, listOf(eventId))
                                p
                            } else {
                                repo.player.first()
                            }
                            val activeCount = repo.activeTasks.first().size
                            QuestPhoneBridge.recordPeerSnapshot(
                                ctx = appCtx,
                                coins = if (peerCoins >= 0) peerCoins else updated.coins,
                                xp = peerXp,
                                streak = peerStreak,
                                activeQuests = peerQuests,
                                summary = "Balance matched (${updated.coins} coins)",
                                peerYielded = peerYielded,
                            )
                            QuestPhoneBridge.sendAck(
                                ctx = appCtx,
                                ackIds = if (eventId.isNotBlank()) listOf(eventId) else emptyList(),
                                coins = updated.coins,
                                xp = updated.xp,
                                streak = updated.streak,
                                activeQuests = activeCount,
                                focusActive = updated.focusModeUntil > System.currentTimeMillis(),
                                targetPackage = replyPkg,
                            )
                        }
                    }

                    QuestPhoneBridge.ACTION_QUEST_SYNC -> {
                        if (QuestPhoneBridge.isQuestSyncEnabled(appCtx)) {
                            val eventId = intent.getStringExtra(QuestPhoneBridge.EXTRA_EVENT_ID).orEmpty()
                            val rawQuests = intent.getStringExtra(QuestPhoneBridge.EXTRA_QUESTS_JSON).orEmpty()
                            var imported = 0
                            if (rawQuests.isNotBlank() && !QuestPhoneBridge.isEventApplied(appCtx, eventId)) {
                                imported = repo.importExternalQuests(rawQuests)
                                if (eventId.isNotBlank()) QuestPhoneBridge.markEventsApplied(appCtx, listOf(eventId))
                            }
                            val player = repo.player.first()
                            val activeCount = repo.activeTasks.first().size
                            if (peerCoins >= 0) {
                                QuestPhoneBridge.recordPeerSnapshot(
                                    ctx = appCtx,
                                    coins = peerCoins,
                                    xp = peerXp,
                                    streak = peerStreak,
                                    activeQuests = peerQuests,
                                    summary = if (imported > 0) "Imported $imported quest(s) from QuestPhone" else "Quests already up to date",
                                    peerYielded = peerYielded,
                                )
                            }
                            QuestPhoneBridge.sendAck(
                                ctx = appCtx,
                                ackIds = if (eventId.isNotBlank()) listOf(eventId) else emptyList(),
                                coins = player.coins,
                                xp = player.xp,
                                streak = player.streak,
                                activeQuests = activeCount,
                                focusActive = player.focusModeUntil > System.currentTimeMillis(),
                                targetPackage = replyPkg,
                            )
                        }
                    }

                    QuestPhoneBridge.ACTION_RULES_SYNC -> {
                        val rawRules = intent.getStringExtra(QuestPhoneBridge.EXTRA_RULES_JSON)
                        val parsed = UnifiedRuleProfile.fromJson(rawRules)
                        if (parsed != null) {
                            val applied = UnifiedRulesStore.applyRemote(appCtx, parsed, prefs)
                            if (peerCoins >= 0) {
                                QuestPhoneBridge.recordPeerSnapshot(
                                    appCtx, peerCoins, peerXp, peerStreak, peerQuests,
                                    if (applied) "Rules synced (${parsed.tier.label})" else "Rules up to date",
                                    peerYielded,
                                )
                            }
                        }
                    }

                    QuestPhoneBridge.ACTION_FOCUS_STATE -> {
                        val untilMs = intent.getLongExtra(QuestPhoneBridge.EXTRA_FOCUS_UNTIL, 0L)
                        val title = intent.getStringExtra(QuestPhoneBridge.EXTRA_FOCUS_TITLE).orEmpty()
                        val strict = intent.getBooleanExtra(QuestPhoneBridge.EXTRA_FOCUS_STRICT, false)
                        QuestPhoneBridge.recordPeerFocus(appCtx, untilMs, title)
                        repo.applyRemoteFocusState(untilMs, title, strict)
                        if (peerCoins >= 0) {
                            val summary = if (untilMs > System.currentTimeMillis()) "Focus active: ${title.ifBlank { "Pomodoro" }}" else "Focus ended"
                            QuestPhoneBridge.recordPeerSnapshot(appCtx, peerCoins, peerXp, peerStreak, peerQuests, summary, peerYielded)
                        }
                    }

                    QuestPhoneBridge.ACTION_COMPLETION_EVENT -> {
                        val qType = intent.getStringExtra(QuestPhoneBridge.EXTRA_COMPLETION_TYPE).orEmpty()
                        val title = intent.getStringExtra(QuestPhoneBridge.EXTRA_COMPLETION_TITLE).orEmpty()
                        if (qType.equals("routine", ignoreCase = true)) {
                            UnifiedRulesStore.markRoutineDoneToday(appCtx, dayNumber(System.currentTimeMillis()))
                        }
                        if (peerCoins >= 0) {
                            QuestPhoneBridge.recordPeerSnapshot(
                                appCtx, peerCoins, peerXp, peerStreak, peerQuests,
                                "Completed on QuestPhone: ${title.ifBlank { qType }}",
                                peerYielded,
                            )
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}
