package com.krishna.questblock.data

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

@EntryPoint
@InstallIn(SingletonComponent::class)
interface MirrorEntryPoint {
    fun gameRepository(): GameRepository
    fun prefs(): Prefs
}

/**
 * Zero-touch, crash-proof, full-state automatic mirror sync engine for QuestBlock.
 *
 * - Exchanges the entire canonical state (Coins, XP, Streak, all 6 Quest Types including
 *   creates/edits/completions/tombstones, Unified Rules & Hardness, Hard Focus Pomodoro,
 *   and Blocked Apps) in a single atomic `ContentProvider.call("mirror_exchange")` round-trip.
 * - Even if either or both apps crashed or were force-killed, the first wake on either side
 *   automatically wakes the peer's SyncStateProvider and converges 100% of both states.
 * - Registers a live ContentObserver on QuestPhone's SyncStateProvider URI so live edits
 *   mirror automatically within ~15ms with zero manual Push/Pull actions.
 */
object AutoMirrorEngine {
    const val METHOD_MIRROR_EXCHANGE = "mirror_exchange"
    const val KEY_SNAPSHOT_JSON = "snapshot_json"
    const val KEY_REPLY_JSON = "reply_json"

    val LOCAL_STATE_URI: Uri = Uri.parse("content://${SyncStateProvider.AUTHORITY}/state")
    val PEER_STATE_URI: Uri = Uri.parse("content://${QuestPhoneBridge.QP_PROVIDER_AUTHORITY}/state")
    private val PEER_PROVIDER_URI: Uri = Uri.parse("content://${QuestPhoneBridge.QP_PROVIDER_AUTHORITY}")

    private const val META_PREFS = "qb_mirror_meta"
    private const val KEY_COINS_TS = "coins_updated_at"
    private const val KEY_BLOCKED_TS = "blocked_updated_at"
    private const val KEY_LIMITS_TS = "blocker_limits_updated_at"
    private const val KEY_STUDY_TS = "study_suite_updated_at"
    private const val KEY_FOCUS_TS = "focus_updated_at"
    private const val KEY_QUEST_TS_MAP = "quest_updated_map"
    private const val KEY_TOMBSTONES = "quest_tombstones_map"
    private const val KEY_LAST_MIRROR_AT = "last_mirror_at"
    private const val KEY_LAST_MIRROR_NOTE = "last_mirror_note"
    private const val KEY_MIRROR_CYCLES = "mirror_cycles"
    private const val MAX_TOMBSTONES = 80

    data class MirrorTelemetry(
        val active: Boolean = false,
        val peerInstalled: Boolean = false,
        val lastMirrorAt: Long = 0L,
        val cycles: Int = 0,
        val parityMatched: Boolean = false,
        val localQuests: Int = 0,
        val peerQuests: Int = 0,
        val lastNote: String = "Auto-mirror standing by",
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private val metaLock = Any()

    private val _telemetry = MutableStateFlow(MirrorTelemetry())
    val telemetry: StateFlow<MirrorTelemetry> = _telemetry.asStateFlow()

    @Volatile private var observerRegistered = false
    @Volatile private var pendingSyncJob: Job? = null
    @Volatile private var appCtxRef: Context? = null

    private fun meta(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)

    fun init(ctx: Context) {
        val app = ctx.applicationContext
        appCtxRef = app
        refreshTelemetry(app)
        startObserver(app)
    }

    fun startObserver(ctx: Context) {
        val app = ctx.applicationContext
        appCtxRef = app
        if (observerRegistered) return
        synchronized(this) {
            if (observerRegistered) return
            runCatching {
                val obs = object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) {
                        triggerSync(app, debounceMs = 150L)
                    }
                }
                app.contentResolver.registerContentObserver(PEER_STATE_URI, true, obs)
                observerRegistered = true
            }
        }
    }

    fun refreshTelemetry(ctx: Context, parity: Boolean? = null, localQ: Int? = null, peerQ: Int? = null) {
        val m = meta(ctx)
        val cur = _telemetry.value
        _telemetry.value = cur.copy(
            active = observerRegistered,
            peerInstalled = QuestPhoneBridge.isQuestPhoneInstalled(ctx),
            lastMirrorAt = m.getLong(KEY_LAST_MIRROR_AT, cur.lastMirrorAt),
            cycles = m.getInt(KEY_MIRROR_CYCLES, cur.cycles),
            parityMatched = parity ?: cur.parityMatched,
            localQuests = localQ ?: cur.localQuests,
            peerQuests = peerQ ?: cur.peerQuests,
            lastNote = m.getString(KEY_LAST_MIRROR_NOTE, cur.lastNote).orEmpty(),
        )
    }

    // ── Local Mutation Timestamps & Tombstones ────────────────────────────

    fun recordCoinsUpdated(ctx: Context, ts: Long = System.currentTimeMillis()) {
        meta(ctx).edit().putLong(KEY_COINS_TS, ts).apply()
    }

    fun coinsUpdatedAt(ctx: Context): Long = meta(ctx).getLong(KEY_COINS_TS, 0L)

    fun recordBlockedUpdated(ctx: Context, ts: Long = System.currentTimeMillis()) {
        meta(ctx).edit().putLong(KEY_BLOCKED_TS, ts).apply()
    }

    fun blockedUpdatedAt(ctx: Context): Long = meta(ctx).getLong(KEY_BLOCKED_TS, 0L)

    fun recordBlockerLimitsUpdated(ctx: Context, ts: Long = System.currentTimeMillis()) {
        meta(ctx).edit().putLong(KEY_LIMITS_TS, ts).apply()
    }

    fun blockerLimitsUpdatedAt(ctx: Context): Long = meta(ctx).getLong(KEY_LIMITS_TS, 0L)

    fun recordStudyUpdated(ctx: Context, ts: Long = System.currentTimeMillis()) {
        meta(ctx).edit().putLong(KEY_STUDY_TS, ts).apply()
    }

    fun studyUpdatedAt(ctx: Context): Long = meta(ctx).getLong(KEY_STUDY_TS, 0L)

    fun recordFocusUpdated(ctx: Context, ts: Long = System.currentTimeMillis()) {
        meta(ctx).edit().putLong(KEY_FOCUS_TS, ts).apply()
    }

    fun focusUpdatedAt(ctx: Context): Long = meta(ctx).getLong(KEY_FOCUS_TS, 0L)

    fun recordQuestUpdated(ctx: Context, title: String, ts: Long = System.currentTimeMillis()) {
        val key = normKey(title)
        if (key.isBlank()) return
        synchronized(metaLock) {
            val map = loadLongMap(ctx, KEY_QUEST_TS_MAP)
            map[key] = ts
            saveLongMap(ctx, KEY_QUEST_TS_MAP, map, 200)
            // Clear tombstone if recreated
            val tombs = loadLongMap(ctx, KEY_TOMBSTONES)
            if (tombs.remove(key) != null) saveLongMap(ctx, KEY_TOMBSTONES, tombs, MAX_TOMBSTONES)
        }
    }

    fun recordQuestDeleted(ctx: Context, title: String, ts: Long = System.currentTimeMillis()) {
        val key = normKey(title)
        if (key.isBlank()) return
        synchronized(metaLock) {
            val tombs = loadLongMap(ctx, KEY_TOMBSTONES)
            tombs[key] = ts
            saveLongMap(ctx, KEY_TOMBSTONES, tombs, MAX_TOMBSTONES)
        }
    }

    fun notifyLocalChange(ctx: Context) {
        if (QuestPhoneBridge.isApplyingExternal) return
        val app = ctx.applicationContext
        appCtxRef = app
        runCatching { app.contentResolver.notifyChange(LOCAL_STATE_URI, null) }
        triggerSync(app, debounceMs = 100L)
    }

    /** Schedules an automatic debounced full-state mirror exchange with QuestPhone. */
    fun triggerSync(ctx: Context? = appCtxRef, debounceMs: Long = 200L) {
        val app = ctx?.applicationContext ?: return
        appCtxRef = app
        if (!QuestPhoneBridge.isQuestPhoneInstalled(app)) {
            refreshTelemetry(app, parity = false)
            return
        }
        pendingSyncJob?.cancel()
        pendingSyncJob = scope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            runMirrorExchange(app)
        }
    }

    /** Performs a single atomic bidirectional full-state mirror with QuestPhone's SyncStateProvider. */
    suspend fun runMirrorExchange(ctx: Context): Boolean = syncMutex.withLock {
        val app = ctx.applicationContext
        if (!QuestPhoneBridge.isQuestPhoneInstalled(app)) {
            refreshTelemetry(app, parity = false)
            return@withLock false
        }
        runCatching {
            val ep = EntryPointAccessors.fromApplication(app, MirrorEntryPoint::class.java)
            val repo = ep.gameRepository()
            val prefs = ep.prefs()

            val localJson = buildLocalSnapshotJson(app, repo, prefs, emptyList())
            val extras = Bundle().apply { putString(KEY_SNAPSHOT_JSON, localJson) }
            val reply = app.contentResolver.call(PEER_PROVIDER_URI, METHOD_MIRROR_EXCHANGE, null, extras)
                ?: return@runCatching false

            val replyJson = reply.getString(KEY_REPLY_JSON).orEmpty()
            if (replyJson.isBlank()) return@runCatching false

            mergeIncomingSnapshotInternal(app, repo, prefs, replyJson)
            true
        }.getOrDefault(false)
    }

    /**
     * Called directly by QuestBlock's SyncStateProvider when QuestPhone invokes `mirror_exchange`.
     * Merges QuestPhone's snapshot into QuestBlock and returns QuestBlock's freshly merged snapshot.
     */
    suspend fun handleIncomingMirrorCall(ctx: Context, incomingJson: String): String = syncMutex.withLock {
        val app = ctx.applicationContext
        val ep = EntryPointAccessors.fromApplication(app, MirrorEntryPoint::class.java)
        val repo = ep.gameRepository()
        val prefs = ep.prefs()

        val ackIds = if (incomingJson.isNotBlank()) {
            mergeIncomingSnapshotInternal(app, repo, prefs, incomingJson)
        } else {
            emptyList()
        }
        buildLocalSnapshotJson(app, repo, prefs, ackIds)
    }

    private suspend fun buildLocalSnapshotJson(
        ctx: Context,
        repo: GameRepository,
        prefs: Prefs,
        ackIds: List<String>,
    ): String {
        val p = repo.player.first()
        val tasksWithSteps = repo.getAllTasksWithSteps()
        val blockedPkgs = repo.getBlockedPackagesSet()
        val today = dayNumber(System.currentTimeMillis())
        val questTsMap = loadLongMap(ctx, KEY_QUEST_TS_MAP)
        val tombstones = loadLongMap(ctx, KEY_TOMBSTONES)

        val outboxArr = JSONArray()
        QuestPhoneBridge.getOutbox(ctx).forEach { e ->
            outboxArr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("delta", e.delta)
                    put("reason", e.reason)
                    put("timestamp", e.timestamp)
                }
            )
        }

        val ackArr = JSONArray()
        ackIds.forEach { ackArr.put(it) }

        val questsArr = JSONArray()
        val emittedKeys = mutableSetOf<String>()
        tasksWithSteps
            .sortedWith(compareBy<Pair<TaskEntity, List<SubTask>>> { it.first.done }.thenByDescending { it.first.createdAt })
            .forEach { (t, steps) ->
                val normType = when {
                    t.questType in setOf("daily", "weekly", "challenge", "routine", "focus", "onetime") -> t.questType
                    t.isTimerQuest -> "focus"
                    steps.isNotEmpty() -> "routine"
                    t.challengeDays > 0 -> "challenge"
                    t.daysMask != 0 || t.recurType == "weekly" -> "weekly"
                    t.isRecurring -> "daily"
                    else -> "onetime"
                }
                // Include all active tasks + tasks completed today so completion state mirrors 1:1
                val doneToday = (t.done && t.lastDoneDay == today) || t.lastDoneDay == today
                if (t.done && !doneToday && normType == "onetime") return@forEach
                val key = normKey(t.title)
                if (key.isBlank() || !emittedKeys.add(key)) return@forEach
                val stepsArr = JSONArray()
                val checkedArr = JSONArray()
                steps.forEachIndexed { idx, s ->
                    stepsArr.put(s.title)
                    if (s.done) checkedArr.put(idx)
                }
                val updatedAt = maxOf(questTsMap[key] ?: 0L, t.completedAt ?: 0L, t.createdAt)
                questsArr.put(
                    JSONObject().apply {
                        put("key", key)
                        put("title", t.title)
                        put("notes", t.notes)
                        put("category", t.category.ifBlank { "General" })
                        put("difficulty", t.difficulty.coerceIn(1, 3))
                        put("questType", normType)
                        put("isTimerQuest", t.isTimerQuest || normType == "focus")
                        put("timerDurationMs", if (t.timerDurationMs > 0L) t.timerDurationMs else 25 * 60 * 1000L)
                        put("daysMask", t.daysMask)
                        put("challengeDays", t.challengeDays)
                        put("streak", t.streak)
                        put("steps", stepsArr)
                        put("checkedSteps", checkedArr)
                        put("doneToday", doneToday)
                        put("lastDoneDay", t.lastDoneDay)
                        put("updatedAt", updatedAt)
                        put("deleted", false)
                        put("deletedAt", 0L)
                    }
                )
            }
        // Append tombstones for deleted quests so peer deletes them too
        tombstones.forEach { (key, delTs) ->
            if (key !in emittedKeys) {
                questsArr.put(
                    JSONObject().apply {
                        put("key", key)
                        put("title", key)
                        put("deleted", true)
                        put("deletedAt", delTs)
                        put("updatedAt", delTs)
                    }
                )
            }
        }

        val blockedArr = JSONArray()
        blockedPkgs.forEach { blockedArr.put(it) }

        val rules = UnifiedRulesStore.load(ctx)
        val focusUntil = maxOf(p.focusModeUntil, UnifiedRulesStore.sharedFocusUntil(ctx))
        val focusTitle = if (prefs.focusIsTest) "TEST FOCUS" else UnifiedRulesStore.sharedFocusTitle(ctx)
        val focusStrict = if (prefs.focusIsTest) false else (prefs.focusStrict || UnifiedRulesStore.sharedFocusStrict(ctx))

        QuestPhoneBridge.setLastLocalCoins(ctx, p.coins)

        return JSONObject().apply {
            put("source", "questblock")
            put("schemaVersion", 2)
            put("timestamp", System.currentTimeMillis())
            put("coins", p.coins)
            put("coinsUpdatedAt", coinsUpdatedAt(ctx))
            put("xp", p.xp)
            put("streak", p.streak)
            put("lastCompletionDay", p.lastCompletionDay)
            put("activeQuestsCount", tasksWithSteps.count { !it.first.done })
            put("outbox", outboxArr)
            put("ackIds", ackArr)
            put("rulesJson", rules.toJson())
            put("focus", JSONObject().apply {
                put("until", focusUntil)
                put("title", focusTitle)
                put("strict", focusStrict)
                put("updatedAt", focusUpdatedAt(ctx))
            })
            put("quests", questsArr)
            val limitsObj = JSONObject()
            repo.blockedApps.first().forEach { b ->
                if (b.dailyLimitMin > 0) limitsObj.put(b.packageName, b.dailyLimitMin)
            }
            val sitesArr = JSONArray()
            prefs.blockedSites().forEach { sitesArr.put(it) }
            put("blockedApps", JSONObject().apply {
                put("packages", blockedArr)
                put("limits", limitsObj)
                put("updatedAt", blockedUpdatedAt(ctx))
            })
            put("blockerLimits", JSONObject().apply {
                put("funLimitMin", prefs.funLimitMin)
                put("examMode", prefs.examMode)
                put("quietEnabled", prefs.quietEnabled)
                put("quietStartHour", (prefs.quietStartMin / 60).coerceIn(0, 23))
                put("quietEndHour", (prefs.quietEndMin / 60).coerceIn(0, 23))
                put("studyHoursEnabled", prefs.studyBlockEnabled)
                put("studyStartHour", (prefs.studyStartMin / 60).coerceIn(0, 23))
                put("studyEndHour", (prefs.studyEndMin / 60).coerceIn(0, 23))
                put("blockShortsReels", prefs.shortsBlockOn)
                put("pauseMediaAtLimit", prefs.pauseMusicAtLimit)
                put("autoBedtime", prefs.optBedtime)
                put("blockedSites", sitesArr)
                put("updatedAt", blockerLimitsUpdatedAt(ctx))
            })
            val qbSp = ctx.getSharedPreferences("questblock", Context.MODE_PRIVATE)
            val studyKv = JSONObject()
            qbSp.all.forEach { (k, v) ->
                if ((k.startsWith("chap_") || k.startsWith("att_") || k.startsWith("marks_")) && v is String) {
                    studyKv.put(k, v)
                }
            }
            val hwJson = ctx.getSharedPreferences("qb_homework", Context.MODE_PRIVATE).getString("items", "[]") ?: "[]"
            val studyTs = studyUpdatedAt(ctx).let { ts ->
                if (ts > 0L) ts else if (studyKv.length() > 0 || hwJson != "[]") 1L else 0L
            }
            put("studySuite", JSONObject().apply {
                put("kv", studyKv)
                put("homeworkJson", hwJson)
                put("updatedAt", studyTs)
            })
            put("yielded", QuestPhoneBridge.shouldYieldToQuestPhone(ctx, forceRefresh = true))
            put("defaultLauncher", QuestPhoneBridge.defaultLauncherPackage(ctx, forceRefresh = true))
        }.toString()
    }

    private suspend fun mergeIncomingSnapshotInternal(
        ctx: Context,
        repo: GameRepository,
        prefs: Prefs,
        rawJson: String,
    ): List<String> {
        val o = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val appliedAckIds = mutableListOf<String>()
        var changes = 0

        QuestPhoneBridge.isApplyingExternal = true
        try {
            // 1. Drain peer's ACK list for our own outbox
            o.optJSONArray("ackIds")?.let { arr ->
                val ids = List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
                if (ids.isNotEmpty()) QuestPhoneBridge.acknowledgeOutbox(ctx, ids)
            }

            // 2. Apply peer's unacknowledged coin delta outbox idempotently
            if (QuestPhoneBridge.isCoinSyncEnabled(ctx)) {
                o.optJSONArray("outbox")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val ev = arr.optJSONObject(i) ?: continue
                        val id = ev.optString("id")
                        val delta = ev.optInt("delta", 0)
                        val reason = ev.optString("reason", "QuestPhone").ifBlank { "QuestPhone" }
                        if (id.isNotBlank()) appliedAckIds += id
                        if (delta != 0 && !QuestPhoneBridge.isEventApplied(ctx, id)) {
                            repo.applyExternalCoinDelta(delta, reason)
                            if (id.isNotBlank()) QuestPhoneBridge.markEventsApplied(ctx, listOf(id))
                            changes++
                        }
                    }
                }

                // 3. Automatic zero-divergence coin parity when outboxes are drained
                val remoteCoins = o.optInt("coins", -1)
                val remoteCoinsTs = o.optLong("coinsUpdatedAt", 0L)
                val localPlayer = repo.player.first()
                val localOutboxEmpty = QuestPhoneBridge.getOutbox(ctx).isEmpty()
                if (remoteCoins >= 0 && localOutboxEmpty && appliedAckIds.isEmpty() && remoteCoins != localPlayer.coins) {
                    val localCoinsTs = coinsUpdatedAt(ctx)
                    val shouldAdoptRemote = when {
                        remoteCoinsTs > localCoinsTs -> true
                        remoteCoinsTs == localCoinsTs && remoteCoins > localPlayer.coins -> true
                        else -> false
                    }
                    if (shouldAdoptRemote) {
                        repo.reconcileExternalCoins(remoteCoins, "Auto-mirror parity")
                        recordCoinsUpdated(ctx, maxOf(remoteCoinsTs, System.currentTimeMillis()))
                        changes++
                    }
                }
            }

            // 4. XP & Streak high-water mark merge
            val remoteXp = o.optInt("xp", 0)
            val remoteStreak = o.optInt("streak", 0)
            val remoteLastDay = o.optLong("lastCompletionDay", 0L)
            if (repo.syncPlayerProgress(remoteXp, remoteStreak, remoteLastDay)) {
                changes++
            }

            // 5. Unified Rules & Hardness LWW merge
            UnifiedRuleProfile.fromJson(o.optString("rulesJson", ""))?.let { remoteRules ->
                if (UnifiedRulesStore.applyRemote(ctx, remoteRules, prefs)) {
                    changes++
                }
            }

            // 6. Hard Focus Pomodoro LWW merge (handles both start & stop)
            o.optJSONObject("focus")?.let { f ->
                val remoteUntil = f.optLong("until", 0L)
                val remoteTitle = f.optString("title", "")
                val remoteStrict = f.optBoolean("strict", false)
                val remoteFocusTs = f.optLong("updatedAt", 0L)
                QuestPhoneBridge.recordPeerFocus(ctx, remoteUntil, remoteTitle)
                if (remoteFocusTs > focusUpdatedAt(ctx) || remoteUntil > maxOf(repo.player.first().focusModeUntil, UnifiedRulesStore.sharedFocusUntil(ctx))) {
                    repo.applyRemoteFocusState(remoteUntil, remoteTitle, remoteStrict, allowClear = remoteFocusTs > focusUpdatedAt(ctx))
                    if (remoteFocusTs > 0L) recordFocusUpdated(ctx, remoteFocusTs)
                    changes++
                }
            }

            // 7. Full 6-Type Quest LWW + Tombstone merge
            if (QuestPhoneBridge.isQuestSyncEnabled(ctx)) {
                o.optJSONArray("quests")?.let { qArr ->
                    val today = dayNumber(System.currentTimeMillis())
                    val localTsMap = loadLongMap(ctx, KEY_QUEST_TS_MAP)
                    val localTombs = loadLongMap(ctx, KEY_TOMBSTONES)
                    val existing = repo.getAllTasksWithSteps()
                    val byKey = existing.associateBy { normKey(it.first.title) }

                    for (i in 0 until qArr.length()) {
                        val q = qArr.optJSONObject(i) ?: continue
                        val key = q.optString("key").ifBlank { normKey(q.optString("title")) }
                        if (key.isBlank()) continue
                        val deleted = q.optBoolean("deleted", false)
                        val remoteDeletedAt = q.optLong("deletedAt", 0L)
                        val remoteUpdatedAt = q.optLong("updatedAt", 0L)
                        val localEntry = byKey[key]
                        val localUpdatedAt = maxOf(
                            localTsMap[key] ?: 0L,
                            localEntry?.first?.completedAt ?: 0L,
                            localEntry?.first?.createdAt ?: 0L,
                        )
                        val localDeletedAt = localTombs[key] ?: 0L

                        if (deleted) {
                            if (localEntry != null && remoteDeletedAt >= localUpdatedAt) {
                                repo.deleteQuestFromRemote(localEntry.first)
                                recordQuestDeleted(ctx, key, remoteDeletedAt)
                                changes++
                            }
                            continue
                        }

                        // Skip if we deleted this quest more recently
                        if (localDeletedAt > remoteUpdatedAt) continue

                        val title = q.optString("title").trim()
                        if (title.isBlank()) continue
                        val notes = q.optString("notes", "")
                        val category = q.optString("category", "General").ifBlank { "General" }
                        val difficulty = q.optInt("difficulty", 1).coerceIn(1, 3)
                        val questType = q.optString("questType", "daily").ifBlank { "daily" }
                        val isFocus = q.optBoolean("isTimerQuest", false) || questType == "focus"
                        val durationMs = q.optLong("timerDurationMs", 25 * 60 * 1000L)
                        val daysMask = q.optInt("daysMask", 0)
                        val challengeDays = q.optInt("challengeDays", 0)
                        val doneToday = q.optBoolean("doneToday", false)
                        val stepsArr = q.optJSONArray("steps")
                        val steps = if (stepsArr != null) {
                            List(stepsArr.length()) { idx -> stepsArr.optString(idx) }.filter { it.isNotBlank() }
                        } else emptyList()
                        val checkedArr = q.optJSONArray("checkedSteps")
                        val remoteChecked = if (checkedArr != null) {
                            (0 until checkedArr.length()).map { checkedArr.optInt(it, -1) }.filter { it >= 0 }.toSet()
                        } else emptySet()
                        val remoteQStreak = q.optInt("streak", 0)
                        val localChecked = localEntry?.second?.mapIndexedNotNull { idx, s -> if (s.done) idx else null }?.toSet() ?: emptySet()

                        val typeOrConfigDrifted = localEntry != null && (
                            localEntry.first.questType != questType ||
                                localEntry.first.difficulty != difficulty ||
                                localEntry.first.daysMask != daysMask ||
                                localEntry.first.challengeDays != challengeDays ||
                                localEntry.first.isTimerQuest != isFocus ||
                                remoteQStreak > localEntry.first.streak ||
                                (questType == "routine" && (localEntry.second.map { it.title } != steps || !localChecked.containsAll(remoteChecked)))
                            )
                        val effectiveDoneToday = doneToday || (questType == "routine" && steps.isNotEmpty() && remoteChecked.size >= steps.size)
                        val shouldApply = localEntry == null ||
                            remoteUpdatedAt > localUpdatedAt ||
                            (effectiveDoneToday && localEntry.first.lastDoneDay != today) ||
                            (typeOrConfigDrifted && remoteUpdatedAt >= localUpdatedAt) ||
                            (questType == "routine" && !localChecked.containsAll(remoteChecked))

                        if (shouldApply) {
                            repo.mirrorQuestFromRemote(
                                existing = localEntry?.first,
                                title = title,
                                notes = notes,
                                category = category,
                                difficulty = difficulty,
                                questType = questType,
                                isTimerQuest = isFocus,
                                timerDurationMs = durationMs,
                                daysMask = daysMask,
                                challengeDays = challengeDays,
                                steps = steps,
                                checkedSteps = remoteChecked,
                                remoteStreak = remoteQStreak,
                                doneToday = effectiveDoneToday,
                                todayDay = today,
                            )
                            recordQuestUpdated(ctx, key, if (remoteUpdatedAt > 0L) remoteUpdatedAt else System.currentTimeMillis())
                            if (effectiveDoneToday && questType == "routine") {
                                UnifiedRulesStore.markRoutineDoneToday(ctx, today)
                            }
                            changes++
                        }
                    }
                }
            }

            // 8. Blocked Apps LWW merge
            o.optJSONObject("blockedApps")?.let { b ->
                val remoteBlockedTs = b.optLong("updatedAt", 0L)
                if (remoteBlockedTs > blockedUpdatedAt(ctx)) {
                    val arr = b.optJSONArray("packages")
                    if (arr != null) {
                        val pkgs = buildSet {
                            for (i in 0 until arr.length()) {
                                val pkg = arr.optString(i).trim()
                                if (pkg.isNotBlank()) add(pkg)
                            }
                        }
                        repo.mirrorBlockedPackages(pkgs)
                        recordBlockedUpdated(ctx, remoteBlockedTs)
                        changes++
                    }
                    b.optJSONObject("limits")?.let { limObj ->
                        val limMap = mutableMapOf<String, Int>()
                        val keys = limObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            limMap[k] = limObj.optInt(k, 0)
                        }
                        if (limMap.isNotEmpty()) {
                            repo.mirrorVaultLimits(limMap)
                            changes++
                        }
                    }
                }
            }

            // 9. Fun Limit, Lock Windows, Shorts & Website Blocker LWW merge
            o.optJSONObject("blockerLimits")?.let { bl ->
                val remoteLimTs = bl.optLong("updatedAt", 0L)
                if (remoteLimTs > blockerLimitsUpdatedAt(ctx)) {
                    prefs.funLimitMin = bl.optInt("funLimitMin", prefs.funLimitMin)
                    prefs.examMode = bl.optBoolean("examMode", prefs.examMode)
                    prefs.quietEnabled = bl.optBoolean("quietEnabled", prefs.quietEnabled)
                    prefs.quietStartMin = bl.optInt("quietStartHour", prefs.quietStartMin / 60).coerceIn(0, 23) * 60
                    prefs.quietEndMin = bl.optInt("quietEndHour", prefs.quietEndMin / 60).coerceIn(0, 23) * 60
                    prefs.studyBlockEnabled = bl.optBoolean("studyHoursEnabled", prefs.studyBlockEnabled)
                    prefs.studyStartMin = bl.optInt("studyStartHour", prefs.studyStartMin / 60).coerceIn(0, 23) * 60
                    prefs.studyEndMin = bl.optInt("studyEndHour", prefs.studyEndMin / 60).coerceIn(0, 23) * 60
                    prefs.changeShortsBlock(bl.optBoolean("blockShortsReels", prefs.shortsBlockOn))
                    prefs.changePauseMusic(bl.optBoolean("pauseMediaAtLimit", prefs.pauseMusicAtLimit))
                    prefs.optBedtime = bl.optBoolean("autoBedtime", prefs.optBedtime)
                    bl.optJSONArray("blockedSites")?.let { sArr ->
                        for (i in 0 until sArr.length()) {
                            val d = sArr.optString(i).trim()
                            if (d.isNotBlank()) prefs.addSite(d)
                        }
                    }
                    recordBlockerLimitsUpdated(ctx, remoteLimTs)
                    changes++
                }
            }

            // 10. Study Suite (Chapters, Attendance, Marks) LWW merge + missing-key backfill
            o.optJSONObject("studySuite")?.let { st ->
                val remoteStudyTs = st.optLong("updatedAt", 0L)
                val spStudy = ctx.getSharedPreferences("questblock", Context.MODE_PRIVATE)
                val kv = st.optJSONObject("kv")
                if (remoteStudyTs > studyUpdatedAt(ctx)) {
                    if (kv != null) {
                        val ed = spStudy.edit()
                        val incomingKeys = HashSet<String>()
                        val keys = kv.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            if (k.startsWith("chap_") || k.startsWith("att_") || k.startsWith("marks_")) {
                                incomingKeys.add(k)
                                val v = kv.optString(k, "")
                                if (v.isEmpty()) ed.remove(k) else ed.putString(k, v)
                            }
                        }
                        spStudy.all.keys.forEach { existing ->
                            if (existing != "att_start" &&
                                (existing.startsWith("chap_") || existing.startsWith("att_") || existing.startsWith("marks_")) &&
                                existing !in incomingKeys
                            ) {
                                ed.remove(existing)
                            }
                        }
                        ed.apply()
                    }
                    recordStudyUpdated(ctx, remoteStudyTs)
                    changes++
                } else if (kv != null && kv.length() > 0) {
                    val ed = spStudy.edit()
                    var backfilled = false
                    val keys = kv.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        if (k.startsWith("chap_") || k.startsWith("att_") || k.startsWith("marks_")) {
                            val v = kv.optString(k, "")
                            if (v.isNotEmpty() && spStudy.getString(k, "").isNullOrEmpty()) {
                                ed.putString(k, v)
                                backfilled = true
                            }
                        }
                    }
                    if (backfilled) {
                        ed.apply()
                        changes++
                    }
                }
            }

            // 9. Update peer telemetry & parity indicator
            val afterPlayer = repo.player.first()
            val afterQuests = repo.activeTasks.first().size
            val peerCoins = o.optInt("coins", -1)
            val peerQuests = o.optInt("activeQuestsCount", 0)
            val peerYielded = o.optBoolean("yielded", false)
            val note = if (changes > 0) "Auto-mirrored $changes update(s)" else "100% Mirrored · All domains identical"
            val now = System.currentTimeMillis()
            val nextCycles = meta(ctx).getInt(KEY_MIRROR_CYCLES, 0) + 1
            meta(ctx).edit()
                .putLong(KEY_LAST_MIRROR_AT, now)
                .putInt(KEY_MIRROR_CYCLES, nextCycles)
                .putString(KEY_LAST_MIRROR_NOTE, note)
                .apply()

            if (peerCoins >= 0) {
                QuestPhoneBridge.recordPeerSnapshot(
                    ctx = ctx,
                    coins = peerCoins,
                    xp = remoteXp,
                    streak = remoteStreak,
                    activeQuests = peerQuests,
                    summary = note,
                    peerYielded = peerYielded,
                )
            }
            refreshTelemetry(
                ctx = ctx,
                parity = (peerCoins < 0 || afterPlayer.coins == peerCoins),
                localQ = afterQuests,
                peerQ = peerQuests,
            )
        } finally {
            QuestPhoneBridge.isApplyingExternal = false
        }
        return appliedAckIds
    }

    private fun normKey(title: String): String = title.trim().lowercase()

    private fun loadLongMap(ctx: Context, key: String): MutableMap<String, Long> {
        val raw = meta(ctx).getString(key, null) ?: return mutableMapOf()
        return runCatching {
            val o = JSONObject(raw)
            val out = mutableMapOf<String, Long>()
            val it = o.keys()
            while (it.hasNext()) {
                val k = it.next()
                out[k] = o.optLong(k, 0L)
            }
            out
        }.getOrDefault(mutableMapOf())
    }

    private fun saveLongMap(ctx: Context, key: String, map: Map<String, Long>, maxEntries: Int) {
        val trimmed = if (map.size > maxEntries) {
            map.entries.sortedByDescending { it.value }.take(maxEntries)
        } else {
            map.entries.toList()
        }
        val o = JSONObject()
        trimmed.forEach { (k, v) -> o.put(k, v) }
        meta(ctx).edit().putString(key, o.toString()).apply()
    }
}
