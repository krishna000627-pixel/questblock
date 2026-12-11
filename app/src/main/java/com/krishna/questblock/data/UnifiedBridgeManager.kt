package com.krishna.questblock.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nethical.questphone.core.core.utils.QuestLinkHooks
import nethical.questphone.core.core.utils.UnifiedAttendance
import nethical.questphone.core.core.utils.UnifiedHwItem
import nethical.questphone.core.core.utils.UnifiedSnapshot
import nethical.questphone.core.core.utils.UnifiedSubjectProgress
import java.util.Calendar
import java.util.Locale

/**
 * Live bridge inside :app that streams QuestBlock's unified Stats, Attendance,
 * Homework, Chapters/Syllabus, ShortsStats, Vault, and Focus data to QuestPhone's
 * Ascension Hall and executes live mutations without leaving QuestPhone.
 */
object UnifiedBridgeManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val chapterMeta = listOf(
        Triple("P", "Physics", 14),
        Triple("C", "Chemistry", 10),
        Triple("M", "Maths", 13),
        Triple("H", "Hindi", 25),
        Triple("E", "English", 22),
    )

    fun start(ctx: Context, repo: GameRepository) {
        val appCtx = ctx.applicationContext

        QuestLinkHooks.onMarkAttendance = { slot, value ->
            scope.launch {
                runCatching {
                    markAttendanceToday(appCtx, repo, slot, value)
                    pushOnce(appCtx, repo)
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
                    pushOnce(appCtx, repo)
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
                    pushOnce(appCtx, repo)
                }
            }
        }

        QuestLinkHooks.onStartFocus = { minutes ->
            scope.launch {
                runCatching {
                    repo.startFocus(minutes.coerceIn(5, 180) * 60_000L)
                    pushOnce(appCtx, repo)
                }
            }
        }

        QuestLinkHooks.onRefreshUnified = {
            scope.launch {
                runCatching { pushOnce(appCtx, repo) }
            }
        }

        scope.launch {
            combine(
                repo.player,
                repo.tasks,
                repo.focusLogs,
                repo.blockedApps,
            ) { player, tasks, focusLogs, blockedApps ->
                buildSnapshot(appCtx, player, tasks, focusLogs, blockedApps)
            }.collect { snap ->
                QuestLinkHooks.publishUnified(snap)
            }
        }
    }

    private suspend fun pushOnce(ctx: Context, repo: GameRepository) {
        val player = repo.player.first()
        val tasks = repo.tasks.first()
        val logs = repo.focusLogs.first()
        val apps = repo.blockedApps.first()
        QuestLinkHooks.publishUnified(buildSnapshot(ctx, player, tasks, logs, apps))
    }

    private fun dayKey(c: Calendar): String =
        String.format(Locale.US, "%04d%02d%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))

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
            val studied = readSet("done", id, total).size
            val copy = readSet("copy", id, total)
            val taught = (readSet("taught", id, total) + copy).size
            UnifiedSubjectProgress(
                id = id,
                name = name,
                studied = studied,
                taught = taught,
                copyDone = copy.size,
                total = total,
            )
        }
        val totalAll = list.sumOf { it.total }
        val studiedAll = list.sumOf { it.studied }
        val pct = if (totalAll == 0) 0 else (studiedAll * 100) / totalAll
        return list to pct
    }

    private fun buildSnapshot(
        ctx: Context,
        player: Player,
        tasks: List<TaskEntity>,
        focusLogs: List<FocusLog>,
        blockedApps: List<BlockedApp>,
    ): UnifiedSnapshot {
        val now = System.currentTimeMillis()
        val today = dayNumber(now)
        val focusMinToday = focusLogs.filter { dayNumber(it.startedAt) == today }.sumOf { it.minutes }
        val focusTotalMin = (player.focusTotalMs / 60_000L).toInt().coerceAtLeast(focusLogs.sumOf { it.minutes })
        val focusRemMin = ((player.focusModeUntil - now).coerceAtLeast(0L) / 60_000L).toInt()
        val openQuests = tasks.count { !it.done }
        val doneToday = tasks.count { it.done && it.completedAt != null && dayNumber(it.completedAt) == today }
        val studyCount = blockedApps.count { it.isStudyApp }
        val lockedCount = blockedApps.count { !it.isStudyApp && it.unlockedUntil <= now }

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
            qbQuestsOpen = openQuests,
            qbQuestsDoneToday = doneToday,
            vaultLockedCount = lockedCount,
            vaultStudyCount = studyCount,
            ytShortsMinToday = (yt.ms / 60_000L).toInt(),
            ytShortsSwipesToday = yt.n,
            igReelsMinToday = (ig.ms / 60_000L).toInt(),
            igReelsSwipesToday = ig.n,
            attendance = readAttendance(ctx),
            homework = hwItems,
            homeworkStreak = Hw.streak(ctx),
            subjects = subjects,
            syllabusStudiedPct = syllabusPct,
        )
    }
}
