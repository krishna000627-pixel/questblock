package com.krishna.questblock.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Shared 4-tier Hardness & Strictness system synchronized 1:1 between QuestBlock and QuestPhone.
 * Tightening applies immediately on both apps; loosening honors Commitment Lock timestamps.
 */
enum class HardnessTier(
    val id: String,
    val label: String,
    val blurb: String,
    val funLimitMin: Int,
    val weekendLimitMin: Int,
    val commitmentDelayHours: Int,
    val focusGiveUpPenalty: Int,
    val routineFirstSurchargePct: Int,
    val examMode: Boolean,
    val quietEnabled: Boolean,
    val studyBlockEnabled: Boolean,
    val strictFocus: Boolean,
) {
    CASUAL(
        id = "casual",
        label = "Casual",
        blurb = "90m fun cap, instant rule edits, 0 coin penalty",
        funLimitMin = 90,
        weekendLimitMin = 120,
        commitmentDelayHours = 0,
        focusGiveUpPenalty = 0,
        routineFirstSurchargePct = 0,
        examMode = false,
        quietEnabled = false,
        studyBlockEnabled = false,
        strictFocus = false,
    ),
    BALANCED(
        id = "balanced",
        label = "Balanced",
        blurb = "60m fun cap, 6h loosen delay, 15 coin penalty, +25% routine surcharge",
        funLimitMin = 60,
        weekendLimitMin = 90,
        commitmentDelayHours = 6,
        focusGiveUpPenalty = 15,
        routineFirstSurchargePct = 25,
        examMode = false,
        quietEnabled = true,
        studyBlockEnabled = false,
        strictFocus = false,
    ),
    STRICT(
        id = "strict",
        label = "Strict",
        blurb = "30m fun cap, midnight lock, 35 coin penalty, +50% routine surcharge, strict Focus",
        funLimitMin = 30,
        weekendLimitMin = 45,
        commitmentDelayHours = 24,
        focusGiveUpPenalty = 35,
        routineFirstSurchargePct = 50,
        examMode = false,
        quietEnabled = true,
        studyBlockEnabled = true,
        strictFocus = true,
    ),
    EXAM(
        id = "exam",
        label = "Exam / Monk",
        blurb = "15m fun cap, 08:00-20:00 lock, 75 coin penalty, +100% routine surcharge, max Focus",
        funLimitMin = 15,
        weekendLimitMin = 15,
        commitmentDelayHours = 24,
        focusGiveUpPenalty = 75,
        routineFirstSurchargePct = 100,
        examMode = true,
        quietEnabled = true,
        studyBlockEnabled = true,
        strictFocus = true,
    );

    fun toProfile(updatedAt: Long = System.currentTimeMillis(), revision: Long = 1L): UnifiedRuleProfile =
        UnifiedRuleProfile(
            hardnessId = id,
            funLimitMin = funLimitMin,
            weekendLimitMin = weekendLimitMin,
            commitmentDelayHours = commitmentDelayHours,
            focusGiveUpPenalty = focusGiveUpPenalty,
            routineFirstEnabled = routineFirstSurchargePct > 0,
            routineFirstSurchargePct = routineFirstSurchargePct,
            examMode = examMode,
            quietEnabled = quietEnabled,
            studyBlockEnabled = studyBlockEnabled,
            strictFocus = strictFocus,
            updatedAt = updatedAt,
            revision = revision,
        )

    companion object {
        fun fromId(id: String?): HardnessTier =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BALANCED
    }
}

data class UnifiedRuleProfile(
    val hardnessId: String = HardnessTier.BALANCED.id,
    val funLimitMin: Int = 60,
    val weekendLimitMin: Int = 90,
    val commitmentDelayHours: Int = 6,
    val focusGiveUpPenalty: Int = 15,
    val routineFirstEnabled: Boolean = true,
    val routineFirstSurchargePct: Int = 25,
    val examMode: Boolean = false,
    val quietEnabled: Boolean = true,
    val quietStartMin: Int = 22 * 60,
    val quietEndMin: Int = 7 * 60,
    val studyBlockEnabled: Boolean = false,
    val studyStartMin: Int = 8 * 60,
    val studyEndMin: Int = 16 * 60,
    val strictFocus: Boolean = false,
    val updatedAt: Long = 0L,
    val revision: Long = 0L,
) {
    val tier: HardnessTier get() = HardnessTier.fromId(hardnessId)

    fun toJson(): String = JSONObject().apply {
        put("hardnessId", hardnessId)
        put("funLimitMin", funLimitMin)
        put("weekendLimitMin", weekendLimitMin)
        put("commitmentDelayHours", commitmentDelayHours)
        put("focusGiveUpPenalty", focusGiveUpPenalty)
        put("routineFirstEnabled", routineFirstEnabled)
        put("routineFirstSurchargePct", routineFirstSurchargePct)
        put("examMode", examMode)
        put("quietEnabled", quietEnabled)
        put("quietStartMin", quietStartMin)
        put("quietEndMin", quietEndMin)
        put("studyBlockEnabled", studyBlockEnabled)
        put("studyStartMin", studyStartMin)
        put("studyEndMin", studyEndMin)
        put("strictFocus", strictFocus)
        put("updatedAt", updatedAt)
        put("revision", revision)
    }.toString()

    companion object {
        fun fromJson(raw: String?): UnifiedRuleProfile? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val o = JSONObject(raw)
                UnifiedRuleProfile(
                    hardnessId = o.optString("hardnessId", HardnessTier.BALANCED.id),
                    funLimitMin = o.optInt("funLimitMin", 60),
                    weekendLimitMin = o.optInt("weekendLimitMin", 90),
                    commitmentDelayHours = o.optInt("commitmentDelayHours", 6),
                    focusGiveUpPenalty = o.optInt("focusGiveUpPenalty", 15),
                    routineFirstEnabled = o.optBoolean("routineFirstEnabled", true),
                    routineFirstSurchargePct = o.optInt("routineFirstSurchargePct", 25),
                    examMode = o.optBoolean("examMode", false),
                    quietEnabled = o.optBoolean("quietEnabled", true),
                    quietStartMin = o.optInt("quietStartMin", 22 * 60),
                    quietEndMin = o.optInt("quietEndMin", 7 * 60),
                    studyBlockEnabled = o.optBoolean("studyBlockEnabled", false),
                    studyStartMin = o.optInt("studyStartMin", 8 * 60),
                    studyEndMin = o.optInt("studyEndMin", 16 * 60),
                    strictFocus = o.optBoolean("strictFocus", false),
                    updatedAt = o.optLong("updatedAt", 0L),
                    revision = o.optLong("revision", 0L),
                )
            }.getOrNull()
        }
    }
}

object UnifiedRulesStore {
    private const val PREFS_NAME = "questblock_unified_rules"
    private const val KEY_PROFILE = "profile_json"
    private const val KEY_FOCUS_UNTIL = "shared_focus_until"
    private const val KEY_FOCUS_TITLE = "shared_focus_title"
    private const val KEY_FOCUS_STRICT = "shared_focus_strict"
    private const val KEY_ROUTINE_DONE_DAY = "shared_routine_done_day"

    private val _profile = MutableStateFlow(UnifiedRuleProfile())
    val profile: StateFlow<UnifiedRuleProfile> = _profile.asStateFlow()

    private fun sp(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(ctx: Context): UnifiedRuleProfile {
        val loaded = UnifiedRuleProfile.fromJson(sp(ctx).getString(KEY_PROFILE, null))
            ?: UnifiedRuleProfile()
        _profile.value = loaded
        return loaded
    }

    fun saveLocal(ctx: Context, profile: UnifiedRuleProfile, broadcast: Boolean = true): UnifiedRuleProfile {
        val current = load(ctx)
        val stamped = profile.copy(
            updatedAt = System.currentTimeMillis(),
            revision = maxOf(current.revision + 1L, profile.revision),
        )
        sp(ctx).edit().putString(KEY_PROFILE, stamped.toJson()).apply()
        _profile.value = stamped
        if (broadcast) {
            QuestPhoneBridge.broadcastRules(ctx, stamped)
            AutoMirrorEngine.notifyLocalChange(ctx)
        }
        return stamped
    }

    fun applyRemote(ctx: Context, remote: UnifiedRuleProfile, prefs: Prefs? = null): Boolean {
        val current = load(ctx)
        if (remote.updatedAt > 0L && current.updatedAt > remote.updatedAt) return false
        sp(ctx).edit().putString(KEY_PROFILE, remote.toJson()).apply()
        _profile.value = remote
        if (prefs != null) {
            applyToPrefs(remote, prefs)
        }
        return true
    }

    fun applyTier(ctx: Context, tier: HardnessTier, prefs: Prefs, broadcast: Boolean = true): UnifiedRuleProfile {
        val base = load(ctx)
        val next = tier.toProfile(
            updatedAt = System.currentTimeMillis(),
            revision = base.revision + 1L,
        ).copy(
            quietStartMin = prefs.quietStartMin,
            quietEndMin = prefs.quietEndMin,
            studyStartMin = prefs.studyStartMin,
            studyEndMin = prefs.studyEndMin,
        )
        applyToPrefs(next, prefs)
        return saveLocal(ctx, next, broadcast = broadcast)
    }

    fun captureFromPrefs(ctx: Context, prefs: Prefs, broadcast: Boolean = true): UnifiedRuleProfile {
        val cur = load(ctx)
        val next = cur.copy(
            funLimitMin = prefs.funLimitMin,
            weekendLimitMin = prefs.weekendFunLimitMin,
            focusGiveUpPenalty = prefs.focusExitPenalty,
            routineFirstEnabled = prefs.routineFirst,
            examMode = prefs.examMode,
            quietEnabled = prefs.quietEnabled,
            quietStartMin = prefs.quietStartMin,
            quietEndMin = prefs.quietEndMin,
            studyBlockEnabled = prefs.studyBlockEnabled,
            studyStartMin = prefs.studyStartMin,
            studyEndMin = prefs.studyEndMin,
            strictFocus = prefs.focusStrict,
        )
        return saveLocal(ctx, next, broadcast = broadcast)
    }

    fun applyToPrefs(p: UnifiedRuleProfile, prefs: Prefs) {
        prefs.funLimitMin = p.funLimitMin.coerceIn(0, 360)
        prefs.weekendFunLimitMin = p.weekendLimitMin.coerceIn(0, 360)
        prefs.focusExitPenalty = p.focusGiveUpPenalty.coerceAtLeast(0)
        prefs.routineFirst = p.routineFirstEnabled
        prefs.examMode = p.examMode
        prefs.quietEnabled = p.quietEnabled
        prefs.quietStartMin = p.quietStartMin
        prefs.quietEndMin = p.quietEndMin
        prefs.studyBlockEnabled = p.studyBlockEnabled
        prefs.studyStartMin = p.studyStartMin
        prefs.studyEndMin = p.studyEndMin
        prefs.focusStrict = p.strictFocus
    }

    fun saveSharedFocus(ctx: Context, untilMs: Long, title: String, strict: Boolean) {
        sp(ctx).edit()
            .putLong(KEY_FOCUS_UNTIL, untilMs)
            .putString(KEY_FOCUS_TITLE, title)
            .putBoolean(KEY_FOCUS_STRICT, strict)
            .apply()
    }

    fun sharedFocusUntil(ctx: Context): Long = sp(ctx).getLong(KEY_FOCUS_UNTIL, 0L)
    fun sharedFocusTitle(ctx: Context): String = sp(ctx).getString(KEY_FOCUS_TITLE, "").orEmpty()
    fun sharedFocusStrict(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_FOCUS_STRICT, false)

    fun markRoutineDoneToday(ctx: Context, dayNum: Long) {
        sp(ctx).edit().putLong(KEY_ROUTINE_DONE_DAY, dayNum).apply()
    }

    fun isRoutineDoneDay(ctx: Context, dayNum: Long): Boolean =
        sp(ctx).getLong(KEY_ROUTINE_DONE_DAY, -1L) == dayNum
}
