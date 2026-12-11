package com.krishna.questblock.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * High-reliability bidirectional IPC & auto-yield bridge between QuestBlock and QuestPhone.
 *
 * Features:
 * 1. Guaranteed-Delivery Outbox: every coin delta is persisted with a unique UUID `event_id`
 *    and retried on handshake/startup until acknowledged by QuestPhone via ACTION_SYNC_ACK.
 * 2. Idempotent Deduplication: tracks the last 500 applied `event_id`s so retries or
 *    re-deliveries can never double-apply coins or trigger echo loops.
 * 3. Balance Reconciliation: one-tap Push/Pull balance sync between both apps.
 * 4. Cross-App Quest Sync: push/receive active quests cleanly with title deduplication.
 * 5. Auto-Yield: pauses QuestBlock's blocker automatically when QuestPhone is default launcher.
 */
object QuestPhoneBridge {
    const val QUESTPHONE_PKG = "neth.iecal.questphone"
    const val QUESTBLOCK_PKG = "com.krishna.questblock"

    // Inbound actions handled by QuestPhoneSyncReceiver in QuestBlock
    const val ACTION_SYNC_EVENTS = "com.krishna.questblock.ACTION_SYNC_EVENTS"
    const val ACTION_COIN_DELTA = "com.krishna.questblock.ACTION_COIN_DELTA"
    const val ACTION_SYNC_ACK = "com.krishna.questblock.ACTION_SYNC_ACK"
    const val ACTION_REQUEST_STATUS = "com.krishna.questblock.ACTION_REQUEST_STATUS"
    const val ACTION_BALANCE_RECONCILE = "com.krishna.questblock.ACTION_BALANCE_RECONCILE"
    const val ACTION_QUEST_SYNC = "com.krishna.questblock.ACTION_QUEST_SYNC"
    const val ACTION_RULES_SYNC = "com.krishna.questblock.ACTION_RULES_SYNC"
    const val ACTION_FOCUS_STATE = "com.krishna.questblock.ACTION_FOCUS_STATE"
    const val ACTION_COMPLETION_EVENT = "com.krishna.questblock.ACTION_COMPLETION_EVENT"

    // Outbound actions sent by QuestBlock to QuestPhone
    const val QP_ACTION_SYNC_EVENTS = "neth.iecal.questphone.ACTION_SYNC_EVENTS"
    const val QP_ACTION_COIN_DELTA = "neth.iecal.questphone.ACTION_COIN_DELTA"
    const val QP_ACTION_SYNC_ACK = "neth.iecal.questphone.ACTION_SYNC_ACK"
    const val QP_ACTION_REQUEST_STATUS = "neth.iecal.questphone.ACTION_REQUEST_STATUS"
    const val QP_ACTION_BALANCE_RECONCILE = "neth.iecal.questphone.ACTION_BALANCE_RECONCILE"
    const val QP_ACTION_QUEST_SYNC = "neth.iecal.questphone.ACTION_QUEST_SYNC"
    const val QP_ACTION_RULES_SYNC = "neth.iecal.questphone.ACTION_RULES_SYNC"
    const val QP_ACTION_FOCUS_STATE = "neth.iecal.questphone.ACTION_FOCUS_STATE"
    const val QP_ACTION_COMPLETION_EVENT = "neth.iecal.questphone.ACTION_COMPLETION_EVENT"
    const val QP_PROVIDER_AUTHORITY = "neth.iecal.questphone.syncprovider"
    const val ACTION_STATUS_REPLY = "com.krishna.questblock.ACTION_STATUS_REPLY"

    // Shared extras
    const val EXTRA_EVENT_ID = "event_id"
    const val EXTRA_EVENTS_JSON = "events_json"
    const val EXTRA_ACK_IDS_JSON = "ack_ids_json"
    const val EXTRA_QUESTS_JSON = "quests_json"
    const val EXTRA_DELTA = "delta"
    const val EXTRA_TARGET_COINS = "target_coins"
    const val EXTRA_REASON = "reason"
    const val EXTRA_SOURCE = "source"
    const val EXTRA_COINS = "coins"
    const val EXTRA_XP = "xp"
    const val EXTRA_STREAK = "streak"
    const val EXTRA_ACTIVE_QUESTS = "active_quests"
    const val EXTRA_YIELDED = "yielded"
    const val EXTRA_FOCUS_ACTIVE = "focus_active"
    const val EXTRA_DEFAULT_LAUNCHER = "default_launcher"
    const val EXTRA_REPLY_PACKAGE = "reply_package"
    const val EXTRA_TIMESTAMP = "timestamp"
    const val EXTRA_RULES_JSON = "rules_json"
    const val EXTRA_FOCUS_UNTIL = "focus_until"
    const val EXTRA_FOCUS_TITLE = "focus_title"
    const val EXTRA_FOCUS_STRICT = "focus_strict"
    const val EXTRA_COMPLETION_TYPE = "completion_type"
    const val EXTRA_COMPLETION_TITLE = "completion_title"

    private const val PREFS_NAME = "questblock_qp_bridge"
    private const val KEY_AUTO_YIELD = "auto_yield_when_qp_launcher"
    private const val KEY_COIN_SYNC = "cross_app_coin_sync"
    private const val KEY_QUEST_SYNC = "cross_app_quest_sync"
    private const val KEY_OUTBOX = "outbox_events_json"
    private const val KEY_APPLIED_IDS = "applied_event_ids_json"
    private const val KEY_PEER_COINS = "peer_coins"
    private const val KEY_PEER_XP = "peer_xp"
    private const val KEY_PEER_STREAK = "peer_streak"
    private const val KEY_PEER_QUESTS = "peer_active_quests"
    private const val KEY_PEER_YIELDED = "peer_yielded"
    private const val KEY_PEER_LAST_SEEN = "peer_last_seen"
    private const val KEY_LAST_SUMMARY = "last_sync_summary"
    private const val KEY_LOCAL_COINS = "local_coins_cache"
    private const val KEY_PEER_FOCUS_UNTIL = "peer_focus_until"
    private const val KEY_PEER_FOCUS_TITLE = "peer_focus_title"

    private const val MAX_OUTBOX = 200
    private const val MAX_APPLIED_IDS = 500

    data class PendingEvent(
        val id: String,
        val delta: Int,
        val reason: String,
        val timestamp: Long,
    )

    data class SyncStatus(
        val peerInstalled: Boolean = false,
        val peerCoins: Int = -1,
        val peerXp: Int = 0,
        val peerStreak: Int = 0,
        val peerActiveQuests: Int = 0,
        val peerYielded: Boolean = false,
        val peerFocusUntil: Long = 0L,
        val peerFocusTitle: String = "",
        val peerLastSeenAt: Long = 0L,
        val pendingCount: Int = 0,
        val lastSummary: String = "",
    )

    private val lock = Any()
    private val _status = MutableStateFlow(SyncStatus())
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    @Volatile
    var isApplyingExternal: Boolean = false

    @Volatile
    private var cachedLauncherPkg: String = ""

    @Volatile
    private var cachedLauncherAt: Long = 0L

    private fun sp(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isQuestPhoneInstalled(ctx: Context): Boolean = runCatching {
        ctx.packageManager.getPackageInfo(QUESTPHONE_PKG, 0)
        true
    }.getOrDefault(false)

    fun isAutoYieldEnabled(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_AUTO_YIELD, true)

    fun setAutoYieldEnabled(ctx: Context, enabled: Boolean) {
        sp(ctx).edit().putBoolean(KEY_AUTO_YIELD, enabled).apply()
    }

    fun isCoinSyncEnabled(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_COIN_SYNC, true)

    fun setCoinSyncEnabled(ctx: Context, enabled: Boolean) {
        sp(ctx).edit().putBoolean(KEY_COIN_SYNC, enabled).apply()
    }

    fun isQuestSyncEnabled(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_QUEST_SYNC, true)

    fun setQuestSyncEnabled(ctx: Context, enabled: Boolean) {
        sp(ctx).edit().putBoolean(KEY_QUEST_SYNC, enabled).apply()
    }

    fun refreshStatus(ctx: Context): SyncStatus {
        val prefs = sp(ctx)
        val snap = SyncStatus(
            peerInstalled = isQuestPhoneInstalled(ctx),
            peerCoins = prefs.getInt(KEY_PEER_COINS, -1),
            peerXp = prefs.getInt(KEY_PEER_XP, 0),
            peerStreak = prefs.getInt(KEY_PEER_STREAK, 0),
            peerActiveQuests = prefs.getInt(KEY_PEER_QUESTS, 0),
            peerYielded = prefs.getBoolean(KEY_PEER_YIELDED, false),
            peerFocusUntil = prefs.getLong(KEY_PEER_FOCUS_UNTIL, 0L),
            peerFocusTitle = prefs.getString(KEY_PEER_FOCUS_TITLE, "").orEmpty(),
            peerLastSeenAt = prefs.getLong(KEY_PEER_LAST_SEEN, 0L),
            pendingCount = getOutbox(ctx).size,
            lastSummary = prefs.getString(KEY_LAST_SUMMARY, "").orEmpty(),
        )
        _status.value = snap
        return snap
    }

    fun recordPeerSnapshot(
        ctx: Context,
        coins: Int,
        xp: Int,
        streak: Int,
        activeQuests: Int,
        summary: String? = null,
        peerYielded: Boolean = false,
    ) {
        val ed = sp(ctx).edit()
            .putInt(KEY_PEER_COINS, coins)
            .putInt(KEY_PEER_XP, xp)
            .putInt(KEY_PEER_STREAK, streak)
            .putInt(KEY_PEER_QUESTS, activeQuests)
            .putBoolean(KEY_PEER_YIELDED, peerYielded)
            .putLong(KEY_PEER_LAST_SEEN, System.currentTimeMillis())
        if (!summary.isNullOrBlank()) ed.putString(KEY_LAST_SUMMARY, summary)
        ed.apply()
        refreshStatus(ctx)
    }

    // ── Idempotent Event ID Tracking ─────────────────────────────────────

    fun isEventApplied(ctx: Context, eventId: String): Boolean {
        if (eventId.isBlank()) return false
        synchronized(lock) {
            return loadAppliedIds(ctx).contains(eventId)
        }
    }

    fun markEventsApplied(ctx: Context, eventIds: Collection<String>) {
        val clean = eventIds.filter { it.isNotBlank() }
        if (clean.isEmpty()) return
        synchronized(lock) {
            val list = loadAppliedIds(ctx).toMutableList()
            for (id in clean) {
                if (!list.contains(id)) list.add(id)
            }
            val trimmed = if (list.size > MAX_APPLIED_IDS) list.takeLast(MAX_APPLIED_IDS) else list
            val arr = JSONArray()
            trimmed.forEach { arr.put(it) }
            sp(ctx).edit().putString(KEY_APPLIED_IDS, arr.toString()).apply()
        }
    }

    private fun loadAppliedIds(ctx: Context): List<String> {
        val raw = sp(ctx).getString(KEY_APPLIED_IDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    // ── Persistent Outbox ────────────────────────────────────────────────

    fun getOutbox(ctx: Context): List<PendingEvent> = synchronized(lock) {
        val raw = sp(ctx).getString(KEY_OUTBOX, null) ?: return emptyList()
        runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val delta = o.optInt("delta", 0)
                    if (id.isNotBlank() && delta != 0) {
                        add(
                            PendingEvent(
                                id = id,
                                delta = delta,
                                reason = o.optString("reason", "QuestBlock"),
                                timestamp = o.optLong("timestamp", 0L),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveOutbox(ctx: Context, items: List<PendingEvent>) {
        val trimmed = if (items.size > MAX_OUTBOX) items.takeLast(MAX_OUTBOX) else items
        val arr = JSONArray()
        trimmed.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("delta", e.delta)
                    put("reason", e.reason)
                    put("timestamp", e.timestamp)
                }
            )
        }
        sp(ctx).edit().putString(KEY_OUTBOX, arr.toString()).apply()
        refreshStatus(ctx)
    }

    fun acknowledgeOutbox(ctx: Context, ackIds: Collection<String>) {
        if (ackIds.isEmpty()) return
        val ackSet = ackIds.toSet()
        synchronized(lock) {
            val current = getOutbox(ctx)
            val remaining = current.filterNot { it.id in ackSet }
            if (remaining.size != current.size) {
                saveOutbox(ctx, remaining)
            }
        }
    }

    // ── Launcher Auto-Yield ──────────────────────────────────────────────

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

    // ── Outbound Broadcasts ──────────────────────────────────────────────

    private fun makePeerIntent(action: String, targetPackage: String = QUESTPHONE_PKG): Intent =
        Intent(action).apply {
            setPackage(targetPackage)
            addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
            putExtra(EXTRA_SOURCE, "questblock")
            putExtra(EXTRA_REPLY_PACKAGE, QUESTBLOCK_PKG)
            putExtra(EXTRA_TIMESTAMP, System.currentTimeMillis())
        }

    /** Enqueues a coin delta in the durable outbox and immediately flushes it to QuestPhone. */
    fun broadcastCoinDelta(
        ctx: Context,
        delta: Int,
        reason: String,
        currentCoins: Int = -1,
        currentXp: Int = 0,
        currentStreak: Int = 0,
        activeQuests: Int = 0,
    ) {
        if (delta == 0 || isApplyingExternal || !isCoinSyncEnabled(ctx)) return
        val event = PendingEvent(
            id = "qb_${UUID.randomUUID()}",
            delta = delta,
            reason = reason.ifBlank { "QuestBlock" },
            timestamp = System.currentTimeMillis(),
        )
        synchronized(lock) {
            val updated = getOutbox(ctx) + event
            saveOutbox(ctx, updated)
        }
        flushOutbox(ctx, currentCoins, currentXp, currentStreak, activeQuests)
    }

    /** Flushes all unacknowledged coin events to QuestPhone as a single atomic batch. */
    fun flushOutbox(
        ctx: Context,
        currentCoins: Int = -1,
        currentXp: Int = 0,
        currentStreak: Int = 0,
        activeQuests: Int = 0,
    ) {
        if (!isCoinSyncEnabled(ctx) || !isQuestPhoneInstalled(ctx)) return
        val pending = getOutbox(ctx)
        if (pending.isEmpty()) return
        val arr = JSONArray()
        pending.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("delta", e.delta)
                    put("reason", e.reason)
                    put("timestamp", e.timestamp)
                }
            )
        }
        runCatching {
            val intent = makePeerIntent(QP_ACTION_SYNC_EVENTS).apply {
                putExtra(EXTRA_EVENTS_JSON, arr.toString())
                if (currentCoins >= 0) putExtra(EXTRA_COINS, currentCoins)
                putExtra(EXTRA_XP, currentXp)
                putExtra(EXTRA_STREAK, currentStreak)
                putExtra(EXTRA_ACTIVE_QUESTS, activeQuests)
                putExtra(EXTRA_YIELDED, shouldYieldToQuestPhone(ctx))
            }
            ctx.applicationContext.sendBroadcast(intent)
        }
    }

    /** Sends an ACK for received event IDs along with QuestBlock's live snapshot. */
    fun sendAck(
        ctx: Context,
        ackIds: List<String>,
        coins: Int,
        xp: Int,
        streak: Int,
        activeQuests: Int,
        focusActive: Boolean = false,
        targetPackage: String = QUESTPHONE_PKG,
    ) {
        if (!isQuestPhoneInstalled(ctx)) return
        val arr = JSONArray()
        ackIds.forEach { arr.put(it) }
        runCatching {
            val intent = makePeerIntent(QP_ACTION_SYNC_ACK, targetPackage).apply {
                putExtra(EXTRA_ACK_IDS_JSON, arr.toString())
                putExtra(EXTRA_COINS, coins)
                putExtra(EXTRA_XP, xp)
                putExtra(EXTRA_STREAK, streak)
                putExtra(EXTRA_ACTIVE_QUESTS, activeQuests)
                putExtra(EXTRA_YIELDED, shouldYieldToQuestPhone(ctx, forceRefresh = true))
                putExtra(EXTRA_FOCUS_ACTIVE, focusActive)
                putExtra(EXTRA_DEFAULT_LAUNCHER, defaultLauncherPackage(ctx, forceRefresh = true))
            }
            ctx.applicationContext.sendBroadcast(intent)
        }
    }

    /** Requests a live status handshake from QuestPhone and flushes any pending outbox events. */
    fun requestSync(
        ctx: Context,
        coins: Int,
        xp: Int,
        streak: Int,
        activeQuests: Int,
        focusActive: Boolean = false,
    ) {
        if (!isQuestPhoneInstalled(ctx)) {
            refreshStatus(ctx)
            return
        }
        flushOutbox(ctx, coins, xp, streak, activeQuests)
        runCatching {
            val intent = makePeerIntent(QP_ACTION_REQUEST_STATUS).apply {
                putExtra(EXTRA_COINS, coins)
                putExtra(EXTRA_XP, xp)
                putExtra(EXTRA_STREAK, streak)
                putExtra(EXTRA_ACTIVE_QUESTS, activeQuests)
                putExtra(EXTRA_YIELDED, shouldYieldToQuestPhone(ctx, forceRefresh = true))
                putExtra(EXTRA_FOCUS_ACTIVE, focusActive)
                putExtra(EXTRA_DEFAULT_LAUNCHER, defaultLauncherPackage(ctx, forceRefresh = true))
            }
            ctx.applicationContext.sendBroadcast(intent)
        }
    }

    /** Pushes QuestBlock's exact coin balance to QuestPhone so both apps match 1:1. */
    fun pushBalanceReconcile(
        ctx: Context,
        targetCoins: Int,
        xp: Int,
        streak: Int,
        activeQuests: Int,
        reason: String = "Balance matched from QuestBlock",
    ) {
        if (!isQuestPhoneInstalled(ctx)) return
        val eventId = "qb_rec_${UUID.randomUUID()}"
        runCatching {
            val intent = makePeerIntent(QP_ACTION_BALANCE_RECONCILE).apply {
                putExtra(EXTRA_EVENT_ID, eventId)
                putExtra(EXTRA_TARGET_COINS, targetCoins.coerceAtLeast(0))
                putExtra(EXTRA_REASON, reason)
                putExtra(EXTRA_COINS, targetCoins.coerceAtLeast(0))
                putExtra(EXTRA_XP, xp)
                putExtra(EXTRA_STREAK, streak)
                putExtra(EXTRA_ACTIVE_QUESTS, activeQuests)
            }
            ctx.applicationContext.sendBroadcast(intent)
        }
    }

    /** Pushes active quests from QuestBlock to QuestPhone (title-deduplicated on receive). */
    fun pushQuests(
        ctx: Context,
        tasks: List<TaskEntity>,
        coins: Int,
        xp: Int,
        streak: Int,
    ) {
        if (!isQuestSyncEnabled(ctx) || !isQuestPhoneInstalled(ctx)) return
        val arr = JSONArray()
        tasks.take(60).forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("title", t.title)
                    put("notes", t.notes)
                    put("category", t.category)
                    put("difficulty", t.difficulty)
                    put("questType", t.questType)
                    put("isTimerQuest", t.isTimerQuest)
                    put("timerDurationMs", t.timerDurationMs)
                    put("daysMask", t.daysMask)
                }
            )
        }
        val eventId = "qb_q_${UUID.randomUUID()}"
        runCatching {
            val intent = makePeerIntent(QP_ACTION_QUEST_SYNC).apply {
                putExtra(EXTRA_EVENT_ID, eventId)
                putExtra(EXTRA_QUESTS_JSON, arr.toString())
                putExtra(EXTRA_COINS, coins)
                putExtra(EXTRA_XP, xp)
                putExtra(EXTRA_STREAK, streak)
                putExtra(EXTRA_ACTIVE_QUESTS, tasks.size)
            }
            ctx.applicationContext.sendBroadcast(intent)
        }
    }

    fun broadcastStatus(
        ctx: Context,
        coins: Int,
        xp: Int,
        streak: Int,
        activeQuests: Int = 0,
        focusActive: Boolean = false,
        targetPackage: String? = null,
    ) {
        val pkg = targetPackage?.takeIf { it.isNotBlank() } ?: QUESTPHONE_PKG
        runCatching {
            val intent = makePeerIntent(ACTION_STATUS_REPLY, pkg).apply {
                putExtra(EXTRA_COINS, coins)
                putExtra(EXTRA_XP, xp)
                putExtra(EXTRA_STREAK, streak)
                putExtra(EXTRA_ACTIVE_QUESTS, activeQuests)
                putExtra(EXTRA_YIELDED, shouldYieldToQuestPhone(ctx, forceRefresh = true))
                putExtra(EXTRA_FOCUS_ACTIVE, focusActive)
                putExtra(EXTRA_DEFAULT_LAUNCHER, defaultLauncherPackage(ctx, forceRefresh = true))
            }
            ctx.applicationContext.sendBroadcast(intent)
        }
    }

    fun setLastLocalCoins(ctx: Context, coins: Int) {
        if (coins >= 0) sp(ctx).edit().putInt(KEY_LOCAL_COINS, coins).apply()
    }

    fun lastLocalCoins(ctx: Context): Int = sp(ctx).getInt(KEY_LOCAL_COINS, -1)

    fun recordPeerFocus(ctx: Context, untilMs: Long, title: String) {
        sp(ctx).edit()
            .putLong(KEY_PEER_FOCUS_UNTIL, untilMs)
            .putString(KEY_PEER_FOCUS_TITLE, title)
            .apply()
        refreshStatus(ctx)
    }

    fun broadcastRules(ctx: Context, profile: UnifiedRuleProfile) {
        if (!isQuestPhoneInstalled(ctx)) return
        runCatching {
            val intent = makePeerIntent(QP_ACTION_RULES_SYNC).apply {
                putExtra(EXTRA_RULES_JSON, profile.toJson())
                putExtra(EXTRA_COINS, lastLocalCoins(ctx))
                putExtra(EXTRA_YIELDED, shouldYieldToQuestPhone(ctx))
            }
            ctx.applicationContext.sendBroadcast(intent)
        }
    }

    fun broadcastFocusState(ctx: Context, untilMs: Long, title: String, strict: Boolean) {
        UnifiedRulesStore.saveSharedFocus(ctx, untilMs, title, strict)
        if (!isQuestPhoneInstalled(ctx)) return
        runCatching {
            val intent = makePeerIntent(QP_ACTION_FOCUS_STATE).apply {
                putExtra(EXTRA_FOCUS_UNTIL, untilMs)
                putExtra(EXTRA_FOCUS_TITLE, title)
                putExtra(EXTRA_FOCUS_STRICT, strict)
                putExtra(EXTRA_FOCUS_ACTIVE, untilMs > System.currentTimeMillis())
                putExtra(EXTRA_COINS, lastLocalCoins(ctx))
                putExtra(EXTRA_YIELDED, shouldYieldToQuestPhone(ctx))
            }
            ctx.applicationContext.sendBroadcast(intent)
        }
    }

    fun broadcastCompletion(ctx: Context, questType: String, title: String) {
        if (!isQuestPhoneInstalled(ctx)) return
        runCatching {
            val intent = makePeerIntent(QP_ACTION_COMPLETION_EVENT).apply {
                putExtra(EXTRA_COMPLETION_TYPE, questType)
                putExtra(EXTRA_COMPLETION_TITLE, title)
                putExtra(EXTRA_COINS, lastLocalCoins(ctx))
                putExtra(EXTRA_YIELDED, shouldYieldToQuestPhone(ctx))
            }
            ctx.applicationContext.sendBroadcast(intent)
        }
    }

    data class PeerProviderSnapshot(
        val coins: Int,
        val yielded: Boolean,
        val focusUntil: Long,
        val focusTitle: String,
        val focusStrict: Boolean,
        val rulesJson: String,
        val outboxJson: String,
    )

    /** Force-kill-proof pull from QuestPhone's ContentProvider. */
    fun pullPeerProviderState(ctx: Context): PeerProviderSnapshot? {
        if (!isQuestPhoneInstalled(ctx)) return null
        return runCatching {
            val uri = Uri.parse("content://$QP_PROVIDER_AUTHORITY")
            val res = ctx.contentResolver.call(uri, "get_state", null, null) ?: return null
            val raw = res.getString("state_json") ?: return null
            val o = JSONObject(raw)
            PeerProviderSnapshot(
                coins = o.optInt("coins", -1),
                yielded = o.optBoolean("yielded", false),
                focusUntil = o.optLong("focusUntil", 0L),
                focusTitle = o.optString("focusTitle", ""),
                focusStrict = o.optBoolean("focusStrict", false),
                rulesJson = o.optString("rulesJson", ""),
                outboxJson = o.optString("outboxJson", ""),
            )
        }.getOrNull()
    }

    fun ackPeerProviderEvents(ctx: Context, ackIds: List<String>) {
        if (ackIds.isEmpty() || !isQuestPhoneInstalled(ctx)) return
        runCatching {
            val arr = JSONArray()
            ackIds.forEach { arr.put(it) }
            val uri = Uri.parse("content://$QP_PROVIDER_AUTHORITY")
            val extras = Bundle().apply { putString("ack_ids_json", arr.toString()) }
            ctx.contentResolver.call(uri, "ack_events", null, extras)
        }
    }
}
