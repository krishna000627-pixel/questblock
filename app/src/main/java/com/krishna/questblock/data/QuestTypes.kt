package com.krishna.questblock.data

import androidx.annotation.DrawableRes
import com.krishna.questblock.R

data class QuestTypeInfo(
    val id: String,
    val emoji: String,
    val name: String,
    val blurb: String,
    @DrawableRes val iconRes: Int,
)

/** Order here = order of the picker page and of the groups on the Quests tab. */
val QUEST_TYPES = listOf(
    QuestTypeInfo("daily",     "🔥", "Daily",     "Every day. Builds a streak.",                       R.drawable.ic_quest_daily),
    QuestTypeInfo("weekly",    "📅", "Weekly",    "Only on the days you pick.",                        R.drawable.ic_quest_weekly),
    QuestTypeInfo("challenge", "🏆", "Challenge", "Do it every day for N days in a row.",              R.drawable.ic_quest_challenge),
    QuestTypeInfo("routine",   "📋", "Routine",   "A checklist of steps. Tick them all to finish.",    R.drawable.ic_quest_routine),
    QuestTypeInfo("focus",     "🎯", "Focus",     "Auto-starts a hard Focus Pomodoro lockdown.",       R.drawable.ic_quest_focus),
    QuestTypeInfo("onetime",   "✅", "One-time",  "A plain to-do. Done once.",                         R.drawable.ic_quest_onetime),
)

fun questTypeInfo(id: String): QuestTypeInfo = QUEST_TYPES.firstOrNull { it.id == id } ?: QUEST_TYPES.last()
