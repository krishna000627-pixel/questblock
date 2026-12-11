package nethical.questphone.core.core.utils

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UnifiedAttendance(
    val todaySchool: String = "",
    val todayC1: String = "",
    val todayC2: String = "",
    val monthSchoolPct: Int = 0,
    val monthCoachingPct: Int = 0,
    val monthPresentCount: Int = 0,
    val monthTotalMarked: Int = 0,
)

data class UnifiedHwItem(
    val id: Long,
    val subj: String,
    val subjName: String,
    val text: String,
    val done: Boolean,
    val overdue: Boolean,
    val dueLabel: String,
)

data class UnifiedSubjectProgress(
    val id: String,
    val name: String,
    val studied: Int,
    val taught: Int,
    val copyDone: Int,
    val total: Int,
)

data class UnifiedSnapshot(
    val linked: Boolean = false,
    val coins: Int = 0,
    val xp: Int = 0,
    val streak: Int = 0,
    val focusMinToday: Int = 0,
    val focusTotalMin: Int = 0,
    val focusActiveRemainingMin: Int = 0,
    val qbQuestsOpen: Int = 0,
    val qbQuestsDoneToday: Int = 0,
    val vaultLockedCount: Int = 0,
    val vaultStudyCount: Int = 0,
    val ytShortsMinToday: Int = 0,
    val ytShortsSwipesToday: Int = 0,
    val igReelsMinToday: Int = 0,
    val igReelsSwipesToday: Int = 0,
    val attendance: UnifiedAttendance = UnifiedAttendance(),
    val homework: List<UnifiedHwItem> = emptyList(),
    val homeworkStreak: Int = 0,
    val subjects: List<UnifiedSubjectProgress> = emptyList(),
    val syllabusStudiedPct: Int = 0,
)

/**
 * Lightweight bridge linking QuestPhone (:questphone) and QuestBlock (:app)
 * without circular Gradle module dependencies.
 */
object QuestLinkHooks {
    @Volatile
    var isSyncingFromQuestBlock: Boolean = false

    @Volatile
    var onQuestPhoneCoinsDelta: ((delta: Int, reason: String) -> Unit)? = null

    @Volatile
    var onOpenQuestBlock: ((ctx: Context, route: String) -> Unit)? = null

    @Volatile
    var onMarkAttendance: ((slot: String, value: String) -> Unit)? = null

    @Volatile
    var onToggleHomework: ((id: Long) -> Unit)? = null

    @Volatile
    var onAddHomework: ((subj: String, text: String) -> Unit)? = null

    @Volatile
    var onStartFocus: ((minutes: Int) -> Unit)? = null

    @Volatile
    var onRefreshUnified: (() -> Unit)? = null

    private val _unifiedState = MutableStateFlow(UnifiedSnapshot())
    val unifiedState: StateFlow<UnifiedSnapshot> = _unifiedState.asStateFlow()

    fun publishUnified(snapshot: UnifiedSnapshot) {
        _unifiedState.value = snapshot
    }

    fun openQuestBlock(ctx: Context, route: String = "home") {
        onOpenQuestBlock?.invoke(ctx, route)
    }

    fun markAttendance(slot: String, value: String) {
        onMarkAttendance?.invoke(slot, value)
    }

    fun toggleHomework(id: Long) {
        onToggleHomework?.invoke(id)
    }

    fun addHomework(subj: String, text: String) {
        onAddHomework?.invoke(subj, text)
    }

    fun startFocus(minutes: Int) {
        onStartFocus?.invoke(minutes)
    }

    fun refreshUnified() {
        onRefreshUnified?.invoke()
    }
}
