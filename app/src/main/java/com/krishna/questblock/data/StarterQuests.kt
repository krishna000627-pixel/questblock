package com.krishna.questblock.data

/** Ready-made starter quest templates (32 total, matched 1:1 with QuestPhone's built-in templates). */
data class StarterQuest(
    val emoji: String,
    val title: String,
    val note: String,
    val subject: String = "Habits",   // Physics / Chemistry / Maths / Boards / Focus / Habits
    val difficulty: Int = 1,          // 1 = Easy, 2 = Medium, 3 = Hard
)

val STARTER_QUESTS: List<StarterQuest> = listOf(
    // Physics (6)
    StarterQuest("📐", "Units & dimensions: learn the 7 base units", "Physics basics · 20 min", "Physics", 1),
    StarterQuest("🏃", "Kinematics: 3 formulas + 10 easy questions", "Physics · 30 min", "Physics", 1),
    StarterQuest("🧲", "Read NCERT Electrostatics, note 5 key points", "Physics (Boards) · 30 min", "Physics", 1),
    StarterQuest("⚡", "Current Electricity: solve 15 circuit numericals", "Physics (JEE + Boards) · 35 min", "Physics", 2),
    StarterQuest("🔭", "Optics: draw 5 ray diagrams + mirror formula drill", "Physics · 30 min", "Physics", 2),
    StarterQuest("⚛️", "Modern Physics: revise photoelectric & nuclear formulas", "Physics · 25 min", "Physics", 1),

    // Chemistry (6)
    StarterQuest("⚗️", "Mole concept: understand it, solve 10 problems", "Chemistry basics · 30 min", "Chemistry", 1),
    StarterQuest("🧪", "Periodic table: write the 3 main trends", "Chemistry · 20 min", "Chemistry", 1),
    StarterQuest("📗", "NCERT Chemistry: read one chapter, highlight 5 lines", "Chemistry (Boards) · 30 min", "Chemistry", 1),
    StarterQuest("🧬", "Organic Chemistry: revise 10 named reactions + mechanisms", "Chemistry (JEE + Boards) · 30 min", "Chemistry", 2),
    StarterQuest("🔥", "Chemical Kinetics: derive rate laws + 10 numericals", "Chemistry · 30 min", "Chemistry", 2),
    StarterQuest("💎", "Coordination Compounds: IUPAC naming drill (15 compounds)", "Chemistry · 25 min", "Chemistry", 1),

    // Maths (6)
    StarterQuest("➗", "Quadratic equations: 15 basic problems", "Maths basics · 30 min", "Maths", 1),
    StarterQuest("📏", "Trigonometry: write all identities on one sheet", "Maths · 20 min", "Maths", 1),
    StarterQuest("📈", "Functions & graphs: draw 5 basic graphs", "Maths · 25 min", "Maths", 1),
    StarterQuest("♾️", "Limits: read the idea, solve 10 easy ones", "Maths · 30 min", "Maths", 1),
    StarterQuest("🧮", "Calculus: solve 15 differentiation & integration problems", "Maths (JEE + Boards) · 40 min", "Maths", 2),
    StarterQuest("🧭", "Vectors & 3D Geometry: 12 board + JEE practice questions", "Maths · 35 min", "Maths", 2),

    // Boards (5)
    StarterQuest("✍️", "Write a 150-word letter or essay", "English (Boards) · 20 min", "Boards", 1),
    StarterQuest("📄", "Solve one section of a previous-year board paper", "Boards · 45 min", "Boards", 2),
    StarterQuest("📘", "NCERT back exercises: complete 10 questions cleanly", "Boards · 35 min", "Boards", 1),
    StarterQuest("📖", "English literature: summarize one chapter in 10 bullet points", "English (Boards) · 20 min", "Boards", 1),
    StarterQuest("🏆", "Full timed mock section: 60 min strict exam simulation", "Boards + JEE · 60 min", "Boards", 3),

    // Focus (5)
    StarterQuest("🎯", "Deep Focus sprint: 25 min phone-free study block", "Deep Focus · 25 min", "Focus", 1),
    StarterQuest("⏱️", "Pomodoro double block: 50 min deep work session", "Deep Focus · 50 min", "Focus", 2),
    StarterQuest("⚔️", "Do 20 mixed basic questions (PCM)", "JEE warm-up · 30 min", "Focus", 1),
    StarterQuest("🔒", "Morning zero-distraction study hour", "Deep Focus · 60 min", "Focus", 3),
    StarterQuest("🧠", "Evening mistake-notebook review: fix 10 wrong questions", "Deep Focus · 25 min", "Focus", 1),

    // Habits (4)
    StarterQuest("📓", "Formula notebook: write 10 formulas", "Any subject · 15 min", "Habits", 1),
    StarterQuest("🔁", "Revise yesterday's notes, no new topic", "Any subject · 15 min", "Habits", 1),
    StarterQuest("📅", "Make a simple weekly study plan", "Planning · 15 min", "Habits", 1),
    StarterQuest("💪", "Daily workout or 20-minute brisk walk", "Health & energy · 20 min", "Habits", 1),
)
