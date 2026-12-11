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
    val studiedNumbers: Set<Int> = emptySet(),
)

data class UnifiedQuestItem(
    val id: Long,
    val title: String,
    val category: String,
    val rewardCoins: Int,
    val priority: Int,
)

data class UnifiedUnlockedApp(
    val packageName: String,
    val label: String,
    val remainingMin: Int,
)

data class UnifiedVaultApp(
    val packageName: String,
    val label: String,
    val isStudyApp: Boolean,
    val unlockedRemainingMin: Int,
    val ratePer5: Int,
)

data class UnifiedCoinEntry(
    val amount: Int,
    val source: String,
    val detail: String,
    val timestamp: Long,
)

data class UnifiedBadge(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
)

data class UnifiedIdea(
    val text: String,
    val tag: String,
    val done: Boolean,
)

data class UnifiedRules(
    val funLimitMin: Int = 0,
    val studyMinPerCoin: Int = 3,
    val ratePer5: Int = 5,
    val strictMode: Boolean = false,
    val cultivationOn: Boolean = false,
)

data class UnifiedAllowedApp(
    val packageName: String,
    val label: String,
)

data class UnifiedQuestTemplate(
    val id: String,
    val title: String,
    val note: String,
    val subject: String,
    val difficulty: Int,
    val isChapter: Boolean = false,
)

data class UnifiedShopItem(
    val id: String,
    val name: String,
    val description: String,
    val price: Int,
    val category: String,
    val owned: Boolean,
    val equipped: Boolean,
    val isConsumable: Boolean,
)

data class UnifiedThemePalette(
    val themeId: String = "default",
    val isLight: Boolean = false,
    val bgArgb: Int = 0,
    val surfaceArgb: Int = 0,
    val surfaceHighArgb: Int = 0,
    val cardArgb: Int = 0,
    val primaryArgb: Int = 0,
    val textArgb: Int = 0,
    val mutedArgb: Int = 0,
)

data class UnifiedPermissions(
    val accessibility: Boolean = false,
    val usageAccess: Boolean = false,
    val overlay: Boolean = false,
    val batteryExempt: Boolean = false,
    val notifications: Boolean = false,
    val notificationAccess: Boolean = false,
    val deviceAdmin: Boolean = false,
    val defaultLauncher: Boolean = false,
    val secureSettings: Boolean = false,
) {
    val coreGrantedCount: Int
        get() = listOf(accessibility, usageAccess, overlay, batteryExempt, notifications, defaultLauncher).count { it }
    val allGrantedCount: Int
        get() = listOf(accessibility, usageAccess, overlay, batteryExempt, notifications, notificationAccess, deviceAdmin, defaultLauncher).count { it }
}

data class UnifiedSnapshot(
    val linked: Boolean = false,
    val theme: UnifiedThemePalette = UnifiedThemePalette(),
    val permissions: UnifiedPermissions = UnifiedPermissions(),
    val coins: Int = 0,
    val xp: Int = 0,
    val level: Int = 1,
    val streak: Int = 0,
    val playerName: String = "",
    val playerGoal: String = "",
    val playerDob: String = "",
    val xpBoostUntil: Long = 0L,
    val coinMultUntil: Long = 0L,
    val streakShieldUntil: Long = 0L,
    val equippedFrame: String = "",
    val equippedTheme: String = "default",
    val equippedBadge: String = "",
    val focusMinToday: Int = 0,
    val focusTotalMin: Int = 0,
    val focusActiveRemainingMin: Int = 0,
    val focusModeUntil: Long = 0L,
    val focusDurationMs: Long = 0L,
    val focusBonusCoins: Int = 0,
    val focusAllowedApps: List<UnifiedAllowedApp> = emptyList(),
    val qbQuestsOpen: Int = 0,
    val qbQuestsDoneToday: Int = 0,
    val openQuestItems: List<UnifiedQuestItem> = emptyList(),
    val starterTemplates: List<UnifiedQuestTemplate> = emptyList(),
    val qbShopItems: List<UnifiedShopItem> = emptyList(),
    val vaultLockedCount: Int = 0,
    val vaultStudyCount: Int = 0,
    val unlockedApps: List<UnifiedUnlockedApp> = emptyList(),
    val vaultApps: List<UnifiedVaultApp> = emptyList(),
    val blockedSites: List<String> = emptyList(),
    val coinLog: List<UnifiedCoinEntry> = emptyList(),
    val badges: List<UnifiedBadge> = emptyList(),
    val ideas: List<UnifiedIdea> = emptyList(),
    val rules: UnifiedRules = UnifiedRules(),
    val ytShortsMinToday: Int = 0,
    val ytShortsSwipesToday: Int = 0,
    val igReelsMinToday: Int = 0,
    val igReelsSwipesToday: Int = 0,
    val ytGateOn: Boolean = false,
    val ytShortsBlocked: Boolean = false,
    val igReelsBlocked: Boolean = false,
    val focusStrictOn: Boolean = false,
    val cultivationOn: Boolean = false,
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
    var onOpenQuestBlock: ((ctx: Context, route: String, singlePage: Boolean) -> Unit)? = null

    @Volatile
    var onMarkAttendance: ((slot: String, value: String) -> Unit)? = null

    @Volatile
    var onToggleHomework: ((id: Long) -> Unit)? = null

    @Volatile
    var onAddHomework: ((subj: String, text: String) -> Unit)? = null

    @Volatile
    var onToggleChapterStudied: ((subjId: String, chapterNum: Int) -> Unit)? = null

    @Volatile
    var onCompleteQbQuest: ((questId: Long) -> Unit)? = null

    @Volatile
    var onToggleYtGate: ((enabled: Boolean) -> Unit)? = null

    @Volatile
    var onToggleShortsBlock: ((kind: String, enabled: Boolean) -> Unit)? = null

    @Volatile
    var onToggleFocusStrict: ((enabled: Boolean) -> Unit)? = null

    @Volatile
    var onBuyFunExtension: ((onResult: (Boolean) -> Unit) -> Unit)? = null

    @Volatile
    var onStartFocus: ((minutes: Int) -> Unit)? = null

    @Volatile
    var onStartFocusWithApps: ((durationMs: Long, allowedPkgs: Set<String>, strict: Boolean) -> Unit)? = null

    @Volatile
    var onAbandonFocus: (() -> Unit)? = null

    @Volatile
    var onSetFocusAllowedApps: ((allowedPkgs: Set<String>) -> Unit)? = null

    @Volatile
    var onAddTemplateQuest: ((title: String, note: String, subject: String, difficulty: Int) -> Unit)? = null

    @Volatile
    var onBuyQbShopItem: ((itemId: String, onResult: (Boolean) -> Unit) -> Unit)? = null

    @Volatile
    var onEquipQbShopItem: ((itemId: String, onResult: (Boolean) -> Unit) -> Unit)? = null

    @Volatile
    var onUpdateProfile: ((name: String, goal: String, dob: String) -> Unit)? = null

    @Volatile
    var onRelockApp: ((pkg: String) -> Unit)? = null

    @Volatile
    var onRemoveFromVault: ((pkg: String, label: String) -> Unit)? = null

    @Volatile
    var onToggleStudyApp: ((pkg: String, label: String, isStudy: Boolean) -> Unit)? = null

    @Volatile
    var onAddBlockedSite: ((domain: String) -> Unit)? = null

    @Volatile
    var onRemoveBlockedSite: ((domain: String) -> Unit)? = null

    @Volatile
    var onUpdateRules: ((funLimitMin: Int?, studyMinPerCoin: Int?, ratePer5: Int?, strictMode: Boolean?, cultivationOn: Boolean?) -> Unit)? = null

    @Volatile
    var onAddIdea: ((text: String, tag: String) -> Unit)? = null

    @Volatile
    var onRequestPermission: ((ctx: Context, permKey: String) -> Unit)? = null

    @Volatile
    var onRefreshUnified: (() -> Unit)? = null

    private val _unifiedState = MutableStateFlow(UnifiedSnapshot())
    val unifiedState: StateFlow<UnifiedSnapshot> = _unifiedState.asStateFlow()

    fun publishUnified(snapshot: UnifiedSnapshot) {
        _unifiedState.value = snapshot
    }

    fun openQuestBlock(ctx: Context, route: String = "home", singlePage: Boolean = (route != "home")) {
        onOpenQuestBlock?.invoke(ctx, route, singlePage)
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

    fun toggleChapterStudied(subjId: String, chapterNum: Int) {
        onToggleChapterStudied?.invoke(subjId, chapterNum)
    }

    fun completeQbQuest(questId: Long) {
        onCompleteQbQuest?.invoke(questId)
    }

    fun toggleYtGate(enabled: Boolean) {
        onToggleYtGate?.invoke(enabled)
    }

    fun toggleShortsBlock(kind: String, enabled: Boolean) {
        onToggleShortsBlock?.invoke(kind, enabled)
    }

    fun toggleFocusStrict(enabled: Boolean) {
        onToggleFocusStrict?.invoke(enabled)
    }

    fun buyFunExtension(onResult: (Boolean) -> Unit = {}) {
        onBuyFunExtension?.invoke(onResult)
    }

    fun startFocus(minutes: Int) {
        onStartFocus?.invoke(minutes)
    }

    fun startFocusWithApps(durationMs: Long, allowedPkgs: Set<String>, strict: Boolean = true) {
        onStartFocusWithApps?.invoke(durationMs, allowedPkgs, strict)
    }

    fun abandonFocus() {
        onAbandonFocus?.invoke()
    }

    fun setFocusAllowedApps(allowedPkgs: Set<String>) {
        onSetFocusAllowedApps?.invoke(allowedPkgs)
    }

    fun addTemplateQuest(title: String, note: String, subject: String, difficulty: Int = 1) {
        onAddTemplateQuest?.invoke(title, note, subject, difficulty)
    }

    fun buyQbShopItem(itemId: String, onResult: (Boolean) -> Unit = {}) {
        onBuyQbShopItem?.invoke(itemId, onResult)
    }

    fun equipQbShopItem(itemId: String, onResult: (Boolean) -> Unit = {}) {
        onEquipQbShopItem?.invoke(itemId, onResult)
    }

    fun updateProfile(name: String, goal: String, dob: String) {
        onUpdateProfile?.invoke(name, goal, dob)
    }

    fun relockApp(pkg: String) {
        onRelockApp?.invoke(pkg)
    }

    fun removeFromVault(pkg: String, label: String) {
        onRemoveFromVault?.invoke(pkg, label)
    }

    fun toggleStudyApp(pkg: String, label: String, isStudy: Boolean) {
        onToggleStudyApp?.invoke(pkg, label, isStudy)
    }

    fun addBlockedSite(domain: String) {
        onAddBlockedSite?.invoke(domain)
    }

    fun removeBlockedSite(domain: String) {
        onRemoveBlockedSite?.invoke(domain)
    }

    fun updateRules(
        funLimitMin: Int? = null,
        studyMinPerCoin: Int? = null,
        ratePer5: Int? = null,
        strictMode: Boolean? = null,
        cultivationOn: Boolean? = null,
    ) {
        onUpdateRules?.invoke(funLimitMin, studyMinPerCoin, ratePer5, strictMode, cultivationOn)
    }

    fun addIdea(text: String, tag: String = "idea") {
        onAddIdea?.invoke(text, tag)
    }

    fun requestPermission(ctx: Context, permKey: String) {
        onRequestPermission?.invoke(ctx, permKey)
    }

    fun refreshUnified() {
        onRefreshUnified?.invoke()
    }
}
