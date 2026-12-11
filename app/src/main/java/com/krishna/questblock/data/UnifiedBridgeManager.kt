package com.krishna.questblock.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import neth.iecal.questphone.backed.repositories.QuestRepository
import neth.iecal.questphone.data.CommonQuestInfo
import nethical.questphone.core.core.utils.QuestLinkHooks
import nethical.questphone.core.core.utils.UnifiedAttendance
import nethical.questphone.core.core.utils.UnifiedBadge
import nethical.questphone.core.core.utils.UnifiedCoinEntry
import nethical.questphone.core.core.utils.UnifiedHwItem
import nethical.questphone.core.core.utils.UnifiedIdea
import nethical.questphone.core.core.utils.UnifiedQuestItem
import nethical.questphone.core.core.utils.UnifiedRules
import nethical.questphone.core.core.utils.UnifiedSnapshot
import nethical.questphone.core.core.utils.UnifiedSubjectProgress
import nethical.questphone.core.core.utils.UnifiedUnlockedApp
import nethical.questphone.core.core.utils.UnifiedVaultApp
import nethical.questphone.core.core.utils.getCurrentDate
import nethical.questphone.data.BaseIntegrationId
import nethical.questphone.data.DayOfWeek
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Live bidirectional bridge inside :app that:
 * 1. Mirrors and syncs Quests two-way between QuestBlock (TaskEntity) and QuestPhone (CommonQuestInfo).
 * 2. Streams unified Stats, Vault, Sites, Rules, CoinLog, Badges, Ideas, Attendance, Homework,
 *    Chapters, and ShortsStats live into QuestPhone's native Ascension Hall & Tool Suite.
 */
object UnifiedBridgeManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val questSyncBusy = AtomicBoolean(false)
    private const val QB_QUEST_PREFIX = "qb_"

    private val chapterMeta = listOf(
        Triple("P", "Physics", 14),
        Triple("C", "Chemistry", 10),
        Triple("M", "Maths", 13),
        Triple("H", "Hindi", 25),
        Triple("E", "English", 22),
    )

    fun start(ctx: Context, repo: GameRepository, prefs: Prefs, qpQuestRepo: QuestRepository) {
        val appCtx = ctx.applicationContext

        QuestLinkHooks.onMarkAttendance = { slot, value ->
            scope.launch {
                runCatching {
                    markAttendanceToday(appCtx, repo, slot, value)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onToggleHomework = { id ->
            scope.launch {
                runCatching {
                    val item = Hw.get(appCtx, id)
                    if (item != null) {
                        if (item.done) Hw.reopen(appCtx, id)
                        else Hw.complete(appCtx, id)
                    }
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onAddHomework = { subj, text ->
            scope.launch {
                runCatching {
                    val clean = text.trim()
                    if (clean.isNotEmpty()) {
                        Hw.add(appCtx, subj, clean, Hw.defaultDue())
                    }
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onToggleChapterStudied = { subjId, chapterNum ->
            scope.launch {
                runCatching {
                    toggleChapter(appCtx, repo, subjId, chapterNum)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onCompleteQbQuest = { questId ->
            scope.launch {
                runCatching {
                    val task = repo.tasks.first().firstOrNull { it.id == questId && !it.done }
                    if (task != null) repo.completeTask(task)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onToggleYtGate = { enabled ->
            scope.launch {
                runCatching {
                    prefs.changeYtGate(enabled)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onToggleShortsBlock = { kind, enabled ->
            scope.launch {
                runCatching {
                    repo.changeShortPicked(kind, enabled)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onToggleFocusStrict = { enabled ->
            scope.launch {
                runCatching {
                    repo.setFocusStrict(enabled)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onBuyFunExtension = { onResult ->
            scope.launch {
                val ok = runCatching { repo.buyFunExtension() }.getOrDefault(false)
                runCatching { pushOnce(appCtx, repo, prefs) }
                withContext(Dispatchers.Main) { onResult(ok) }
            }
        }

        QuestLinkHooks.onStartFocus = { minutes ->
            scope.launch {
                runCatching {
                    repo.startFocus(minutes.coerceIn(5, 180) * 60_000L)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onRelockApp = { pkg ->
            scope.launch {
                runCatching {
                    repo.setUnlockedUntil(pkg, 0L)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onRemoveFromVault = { pkg, label ->
            scope.launch {
                runCatching {
                    repo.setBlocked(pkg, label, false)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onToggleStudyApp = { pkg, label, isStudy ->
            scope.launch {
                runCatching {
                    repo.setStudyApp(pkg, label, isStudy)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onAddBlockedSite = { domain ->
            scope.launch {
                runCatching {
                    prefs.addSite(domain)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onRemoveBlockedSite = { domain ->
            scope.launch {
                runCatching {
                    prefs.removeSite(domain)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onUpdateRules = { funLimit, studyMin, ratePer5, strict, cult ->
            scope.launch {
                runCatching {
                    if (funLimit != null) prefs.funLimitMin = funLimit.coerceIn(0, 360)
                    if (studyMin != null) prefs.studyMinPerCoin = studyMin.coerceIn(1, 30)
                    if (ratePer5 != null) prefs.ratePer5 = ratePer5.coerceIn(1, 100)
                    if (strict != null) prefs.strictMode = strict
                    if (cult != null) prefs.cultivationOn = cult
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onAddIdea = { text, tag ->
            scope.launch {
                runCatching {
                    IdeaStore.add(appCtx, text, tag)
                    pushOnce(appCtx, repo, prefs)
                }
            }
        }

        QuestLinkHooks.onRefreshUnified = {
            scope.launch {
                runCatching { pushOnce(appCtx, repo, prefs) }
            }
        }

        // Stream 1: QuestBlock -> UnifiedSnapshot + Mirror Quests into QuestPhone
        scope.launch {
            combine(
                repo.player,
                repo.tasks,
                repo.focusLogs,
                repo.blockedApps,
                repo.coinLog,
            ) { player, tasks, focusLogs, blockedApps, coinLog ->
                val achs = runCatching { repo.achievements.first() }.getOrDefault(emptyList())
                if (LauncherStore.isSyncEnabled(appCtx)) {
                    syncQuestBlockTasksToQuestPhone(tasks, qpQuestRepo)
                }
                buildSnapshot(appCtx, prefs, repo, player, tasks, focusLogs, blockedApps, coinLog, achs)
            }.collect { snap ->
                QuestLinkHooks.publishUnified(snap)
            }
        }

        // Stream 2: QuestPhone -> QuestBlock (when mirrored qb_* quests are completed in QuestPhone)
        scope.launch {
            qpQuestRepo.getAllQuests().collect { qpQuests ->
                if (LauncherStore.isSyncEnabled(appCtx)) {
                    syncQuestPhoneCompletionsToQuestBlock(qpQuests, repo)
                }
            }
        }
    }

    private suspend fun syncQuestBlockTasksToQuestPhone(
        tasks: List<TaskEntity>,
        qpQuestRepo: QuestRepository,
    ) {
        if (!questSyncBusy.compareAndSet(false, true)) return
        try {
            val today = getCurrentDate()
            val existingMirrors = qpQuestRepo.getAllQuestsAsList()
                .filter { it.id.startsWith(QB_QUEST_PREFIX) }
                .associateBy { it.id }

            val activeIds = mutableSetOf<String>()
            for (t in tasks) {
                val mirrorId = "$QB_QUEST_PREFIX${t.id}"
                activeIds.add(mirrorId)
                val existing = existingMirrors[mirrorId]
                val desiredCompleted = if (t.done) today else "0001-01-01"
                val reward = baseReward(t.difficulty)

                val needsUpsert = existing == null ||
                    existing.title != t.title ||
                    existing.reward != reward ||
                    existing.category != t.category ||
                    existing.last_completed_on != desiredCompleted ||
                    existing.is_destroyed

                if (needsUpsert) {
                    val q = (existing ?: CommonQuestInfo(
                        id = mirrorId,
                        integration_id = BaseIntegrationId.SWIFT_MARK,
                        selected_days = DayOfWeek.entries.toSet(),
                    )).copy(
                        title = t.title,
                        reward = reward,
                        category = t.category,
                        instructions = t.notes,
                        last_completed_on = desiredCompleted,
                        is_destroyed = false,
                        last_updated = System.currentTimeMillis(),
                    )
                    qpQuestRepo.upsertQuest(q)
                }
            }

            // Clean up deleted QuestBlock tasks from QuestPhone mirror
            for ((mirrorId, old) in existingMirrors) {
                if (mirrorId !in activeIds) {
                    qpQuestRepo.deleteQuest(old)
                }
            }
        } catch (_: Exception) {
        } finally {
            questSyncBusy.set(false)
        }
    }

    private suspend fun syncQuestPhoneCompletionsToQuestBlock(
        qpQuests: List<CommonQuestInfo>,
        repo: GameRepository,
    ) {
        if (!questSyncBusy.compareAndSet(false, true)) return
        try {
            val today = getCurrentDate()
            val completedMirrors = qpQuests.filter {
                it.id.startsWith(QB_QUEST_PREFIX) && it.last_completed_on == today && !it.is_destroyed
            }
            if (completedMirrors.isEmpty()) return
            val tasksById = repo.tasks.first().associateBy { it.id }
            for (m in completedMirrors) {
                val qbId = m.id.removePrefix(QB_QUEST_PREFIX).toLongOrNull() ?: continue
                val task = tasksById[qbId]
                if (task != null && !task.done) {
                    repo.completeTask(task)
                }
            }
        } catch (_: Exception) {
        } finally {
            questSyncBusy.set(false)
        }
    }

    private suspend fun pushOnce(ctx: Context, repo: GameRepository, prefs: Prefs) {
        val player = repo.player.first()
        val tasks = repo.tasks.first()
        val logs = repo.focusLogs.first()
        val apps = repo.blockedApps.first()
        val coins = repo.coinLog.first()
        val achs = repo.achievements.first()
        QuestLinkHooks.publishUnified(buildSnapshot(ctx, prefs, repo, player, tasks, logs, apps, coins, achs))
    }

    private fun dayKey(c: Calendar): String =
        String.format(Locale.US, "%04d%02d%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))

    private suspend fun toggleChapter(ctx: Context, repo: GameRepository, subjId: String, chapterNum: Int) {
        val meta = chapterMeta.firstOrNull { it.first == subjId } ?: return
        if (chapterNum !in 1..meta.third) return
        val sp = ctx.getSharedPreferences("questblock", Context.MODE_PRIVATE)
        val key = "chap_done_$subjId"
        val current = (sp.getString(key, "") ?: "")
            .split(",")
            .mapNotNull { it.toIntOrNull() }
            .filter { it in 1..meta.third }
            .toMutableSet()
        val added = if (chapterNum in current) {
            current.remove(chapterNum)
            false
        } else {
            current.add(chapterNum)
            true
        }
        val ed = sp.edit().putString(key, current.sorted().joinToString(","))
        if (added) {
            val paidKey = "chapcoin_${subjId}_$chapterNum"
            if (!sp.getBoolean(paidKey, false)) {
                ed.putBoolean(paidKey, true)
                repo.grantBonus(10, 0, "Chapter", "${meta.second} Ch.$chapterNum")
            }
        }
        ed.apply()
    }

    private suspend fun markAttendanceToday(ctx: Context, repo: GameRepository, slot: String, value: String) {
        val sp = ctx.getSharedPreferences("questblock", Context.MODE_PRIVATE)
        val today = dayKey(Calendar.getInstance())
        val e = sp.edit()
        if (value.isEmpty()) e.remove("att_${today}_$slot") else e.putString("att_${today}_$slot", value)
        val given = sp.getInt("attcoin_${today}_$slot", 0)
        val doneKey = "attdone_${today}_$slot"
        val base = if (slot == "s") 5 else 3
        val reward = if (value == "P" && (given > 0 || !sp.getBoolean(doneKey, false))) base else 0
        if (reward != given) {
            e.putBoolean(doneKey, true)
            val label = when (slot) { "s" -> "School"; "c1" -> "Coaching 1"; else -> "Coaching 2" }
            val detail = (if (reward > given) "Present: " else "Changed: ") + label + " " + today.substring(6, 8) + "/" + today.substring(4, 6)
            repo.attendanceCoins(reward - given, detail)
            if (reward == 0) e.remove("attcoin_${today}_$slot") else e.putInt("attcoin_${today}_$slot", reward)
        }
        e.apply()
    }

    private fun readAttendance(ctx: Context): UnifiedAttendance {
        val sp = ctx.getSharedPreferences("questblock", Context.MODE_PRIVATE)
        val cal = Calendar.getInstance()
        val today = dayKey(cal)
        val isSun = cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
        fun raw(d: String, s: String) = sp.getString("att_${d}_$s", "") ?: ""
        val sToday = raw(today, "s").ifEmpty { if (isSun) "L" else "" }
        val c1Today = raw(today, "c1")
        val c2Today = raw(today, "c2")

        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val maxDay = cal.get(Calendar.DAY_OF_MONTH)
        var sPres = 0; var sTot = 0
        var cPres = 0; var cTot = 0
        val tmp = Calendar.getInstance()
        for (d in 1..maxDay) {
            tmp.set(year, month, d)
            val dk = dayKey(tmp)
            when (raw(dk, "s")) { "P" -> { sPres++; sTot++ }; "A" -> sTot++ }
            when (raw(dk, "c1")) { "P" -> { cPres++; cTot++ }; "A" -> cTot++ }
            when (raw(dk, "c2")) { "P" -> { cPres++; cTot++ }; "A" -> cTot++ }
        }
        val sPct = if (sTot == 0) 0 else (sPres * 100) / sTot
        val cPct = if (cTot == 0) 0 else (cPres * 100) / cTot
        return UnifiedAttendance(
            todaySchool = sToday,
            todayC1 = c1Today,
            todayC2 = c2Today,
            monthSchoolPct = sPct,
            monthCoachingPct = cPct,
            monthPresentCount = sPres + cPres,
            monthTotalMarked = sTot + cTot,
        )
    }

    private fun readChapters(ctx: Context): Pair<List<UnifiedSubjectProgress>, Int> {
        val sp = ctx.getSharedPreferences("questblock", Context.MODE_PRIVATE)
        fun readSet(kind: String, id: String, max: Int): Set<Int> =
            (sp.getString("chap_${kind}_$id", "") ?: "")
                .split(",")
                .mapNotNull { it.toIntOrNull() }
                .filter { it in 1..max }
                .toSet()

        val list = chapterMeta.map { (id, name, total) ->
            val studiedSet = readSet("done", id, total)
            val copy = readSet("copy", id, total)
            val taught = (readSet("taught", id, total) + copy).size
            UnifiedSubjectProgress(
                id = id,
                name = name,
                studied = studiedSet.size,
                taught = taught,
                copyDone = copy.size,
                total = total,
                studiedNumbers = studiedSet,
            )
        }
        val totalAll = list.sumOf { it.total }
        val studiedAll = list.sumOf { it.studied }
        val pct = if (totalAll == 0) 0 else (studiedAll * 100) / totalAll
        return list to pct
    }

    private fun buildSnapshot(
        ctx: Context,
        prefs: Prefs,
        repo: GameRepository,
        player: Player,
        tasks: List<TaskEntity>,
        focusLogs: List<FocusLog>,
        blockedApps: List<BlockedApp>,
        coinLog: List<CoinLog>,
        achievements: List<Achievement>,
    ): UnifiedSnapshot {
        val now = System.currentTimeMillis()
        val today = dayNumber(now)
        val focusMinToday = focusLogs.filter { dayNumber(it.startedAt) == today }.sumOf { it.minutes }
        val focusTotalMin = (player.focusTotalMs / 60_000L).toInt().coerceAtLeast(focusLogs.sumOf { it.minutes })
        val focusRemMin = ((player.focusModeUntil - now).coerceAtLeast(0L) / 60_000L).toInt()
        val openList = tasks
            .filter { !it.done }
            .sortedWith(compareByDescending<TaskEntity> { it.priority }.thenBy { it.createdAt })
        val openQuestItems = openList.take(8).map {
            UnifiedQuestItem(
                id = it.id,
                title = it.title,
                category = it.category,
                rewardCoins = baseReward(it.difficulty),
                priority = it.priority,
            )
        }
        val doneToday = tasks.count { it.done && it.completedAt != null && dayNumber(it.completedAt) == today }
        val studyCount = blockedApps.count { it.isStudyApp }
        val lockedCount = blockedApps.count { !it.isStudyApp && it.unlockedUntil <= now }
        val unlockedApps = blockedApps
            .filter { !it.isStudyApp && it.unlockedUntil > now }
            .map {
                UnifiedUnlockedApp(
                    packageName = it.packageName,
                    label = it.label.ifBlank { it.packageName.substringAfterLast('.') },
                    remainingMin = ((it.unlockedUntil - now) / 60_000L).toInt().coerceAtLeast(1),
                )
            }
        val vaultApps = blockedApps
            .sortedWith(compareBy<BlockedApp> { it.isStudyApp }.thenBy { it.label.lowercase() })
            .map {
                UnifiedVaultApp(
                    packageName = it.packageName,
                    label = it.label.ifBlank { it.packageName.substringAfterLast('.') },
                    isStudyApp = it.isStudyApp,
                    unlockedRemainingMin = if (it.unlockedUntil > now) ((it.unlockedUntil - now) / 60_000L).toInt().coerceAtLeast(1) else 0,
                    ratePer5 = if (it.ratePer5 > 0) it.ratePer5 else prefs.ratePer5,
                )
            }

        val unlockedIds = achievements.map { it.id }.toSet()
        val badges = ACHIEVEMENTS_CATALOG.map {
            UnifiedBadge(
                id = it.id,
                title = it.title,
                description = it.description,
                unlocked = it.id in unlockedIds,
            )
        }

        val coinEntries = coinLog.take(40).map {
            UnifiedCoinEntry(
                amount = it.amount,
                source = it.source,
                detail = it.detail,
                timestamp = it.timestamp,
            )
        }

        val ideas = IdeaStore.all(ctx).take(30).map {
            UnifiedIdea(text = it.text, tag = it.tag, done = it.done)
        }

        val yt = ShortsStats.today(ctx, ShortsStats.YT)
        val ig = ShortsStats.today(ctx, ShortsStats.IG)

        val hwItems = Hw.all(ctx)
            .sortedWith(compareBy<HwItem> { it.done }.thenBy { it.due })
            .take(12)
            .map {
                UnifiedHwItem(
                    id = it.id,
                    subj = it.subj,
                    subjName = Hw.subjectName(it.subj),
                    text = it.text,
                    done = it.done,
                    overdue = !it.done && it.due < now,
                    dueLabel = Hw.dueLabel(it.due, now),
                )
            }

        val (subjects, syllabusPct) = readChapters(ctx)

        return UnifiedSnapshot(
            linked = true,
            coins = player.coins,
            xp = player.xp,
            streak = player.streak,
            focusMinToday = focusMinToday,
            focusTotalMin = focusTotalMin,
            focusActiveRemainingMin = focusRemMin,
            qbQuestsOpen = openList.size,
            qbQuestsDoneToday = doneToday,
            openQuestItems = openQuestItems,
            vaultLockedCount = lockedCount,
            vaultStudyCount = studyCount,
            unlockedApps = unlockedApps,
            vaultApps = vaultApps,
            blockedSites = prefs.blockedSites(),
            coinLog = coinEntries,
            badges = badges,
            ideas = ideas,
            rules = UnifiedRules(
                funLimitMin = prefs.funLimitMin,
                studyMinPerCoin = prefs.studyMinPerCoin,
                ratePer5 = prefs.ratePer5,
                strictMode = prefs.strictMode,
                cultivationOn = prefs.cultivationOn,
            ),
            ytShortsMinToday = (yt.ms / 60_000L).toInt(),
            ytShortsSwipesToday = yt.n,
            igReelsMinToday = (ig.ms / 60_000L).toInt(),
            igReelsSwipesToday = ig.n,
            ytGateOn = prefs.ytGateOn,
            ytShortsBlocked = repo.shortPicked("yt"),
            igReelsBlocked = repo.shortPicked("ig"),
            focusStrictOn = repo.focusStrict(),
            cultivationOn = prefs.cultivationOn,
            attendance = readAttendance(ctx),
            homework = hwItems,
            homeworkStreak = Hw.streak(ctx),
            subjects = subjects,
            syllabusStudiedPct = syllabusPct,
        )
    }
}
