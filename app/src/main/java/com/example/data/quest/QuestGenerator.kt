package com.example.data.quest

import com.example.data.local.DailyQuestEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.random.Random

data class SubTaskItem(
    val title: String,
    val done: Boolean = false
)

data class QuestTemplate(
    val title: String,
    val description: String,
    val category: String,
    val targetValue: Int,
    val unit: String,
    val xpReward: Int,
    val coinReward: Int,
    val statType: String,
    val statReward: Int
)

data class WorkoutPreset(
    val name: String,
    val category: String,
    val sets: Int,
    val reps: Int,
    val weightLbs: Int,
    val durationMinutes: Int,
    val statType: String
)

data class HunterTitleReward(
    val title: String,
    val subtitle: String,
    val coinCost: Int,
    val minLevel: Int
)

data class CharacterClassOption(
    val key: String,
    val name: String,
    val tagline: String,
    val description: String,
    val bestFor: String,
    val defaultHairStyle: String,
    val defaultHairColor: String,
    val defaultAura: String
)

data class CharacterAuraOption(
    val key: String,
    val name: String
)

data class CharacterHairOption(
    val key: String,
    val name: String
)

data class CharacterHairColorOption(
    val key: String,
    val name: String
)

data class CharacterSkinToneOption(
    val key: String,
    val name: String
)

data class CharacterBodyTypeOption(
    val key: String,
    val name: String,
    val subtitle: String
)

data class CharacterHeadgearOption(
    val key: String,
    val name: String
)

data class EvolutionMilestone(
    val minLevel: Int,
    val title: String,
    val visualUnlock: String
)

data class WeaponGearOption(
    val key: String,
    val name: String,
    val description: String,
    val coinCost: Int,
    val minLevel: Int
)

data class LifeGoalPreset(
    val title: String,
    val category: String,
    val goalType: String,
    val motivationHint: String
)

data class LifeGoalMilestone(
    val days: Int,
    val badge: String,
    val message: String
)

data class LeaderEmoteOption(
    val key: String,
    val emoji: String,
    val label: String,
    val tauntText: String
)

enum class CompetitionMetric(
    val key: String,
    val label: String,
    val unitLabel: String,
    val description: String
) {
    MOST_STEPS(
        key = "MOST_STEPS",
        label = "Most Steps",
        unitLabel = "steps",
        description = "Whoever logs the most steps wins (syncs live with Fitbit & Samsung Health)."
    ),
    MOST_XP(
        key = "MOST_XP",
        label = "Most XP",
        unitLabel = "XP",
        description = "Earn the most XP from workouts, daily tasks, and step milestones."
    ),
    MOST_WORKOUTS(
        key = "MOST_WORKOUTS",
        label = "Most Workouts",
        unitLabel = "workouts",
        description = "Whoever logs or auto-syncs the most workouts wins."
    ),
    LONGEST_STREAK(
        key = "LONGEST_STREAK",
        label = "Longest Streak",
        unitLabel = "days",
        description = "Whoever holds the longest consecutive daily clear streak wins."
    );

    companion object {
        fun fromKey(key: String): CompetitionMetric =
            entries.firstOrNull { it.key == key } ?: MOST_STEPS
    }
}

enum class CompetitionTimeframe(
    val key: String,
    val label: String,
    val durationMs: Long
) {
    DAILY("DAILY", "Today (24h)", 24L * 60L * 60L * 1000L),
    WEEKLY("WEEKLY", "This Week", 7L * 24L * 60L * 60L * 1000L),
    MONTHLY("MONTHLY", "30 Days", 30L * 24L * 60L * 60L * 1000L);

    companion object {
        fun fromKey(key: String): CompetitionTimeframe =
            entries.firstOrNull { it.key == key } ?: WEEKLY
    }
}

object QuestGenerator {

    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = java.security.SecureRandom()

    fun generateShortCode(prefix: String, length: Int = 7): String {
        val sb = StringBuilder(prefix.length + 1 + length)
        sb.append(prefix.uppercase(Locale.US)).append('-')
        repeat(length) {
            sb.append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)])
        }
        return sb.toString()
    }

    fun parseSubTasks(json: String): List<SubTaskItem> {
        if (json.isBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = obj.optString("t", "").trim()
                if (title.isEmpty()) null else SubTaskItem(title = title, done = obj.optBoolean("d", false))
            }
        }.getOrDefault(emptyList())
    }

    fun serializeSubTasks(items: List<SubTaskItem>): String {
        if (items.isEmpty()) return "[]"
        val arr = JSONArray()
        items.forEach { item ->
            val clean = item.title.trim()
            if (clean.isNotEmpty()) {
                arr.put(JSONObject().apply {
                    put("t", clean.take(60))
                    put("d", item.done)
                })
            }
        }
        return arr.toString()
    }

    const val CLASS_CHANGE_COOLDOWN_MS: Long = 30L * 24L * 60L * 60L * 1000L

    fun canChangeClass(lastClassChangeAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (lastClassChangeAtMs <= 0L) return true
        return (nowMs - lastClassChangeAtMs) >= CLASS_CHANGE_COOLDOWN_MS
    }

    fun classChangeRemainingText(lastClassChangeAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (canChangeClass(lastClassChangeAtMs, nowMs)) return "Available now (1 change / month)"
        val remainingMs = (CLASS_CHANGE_COOLDOWN_MS - (nowMs - lastClassChangeAtMs)).coerceAtLeast(0L)
        val totalHours = (remainingMs + 3_599_999L) / 3_600_000L
        val days = totalHours / 24L
        val hours = totalHours % 24L
        return if (days > 0L) "Next change in ${days}d ${hours}h" else "Next change in ${hours}h"
    }

    val characterClasses = listOf(
        CharacterClassOption(
            key = "MONARCH",
            name = "Shadow Monarch",
            tagline = "Supreme all-around dungeon raid leader",
            description = "Balanced dark tactical hunter in an obsidian trench coat. Ideal if you mix strength lifting, daily tasks, and steady all-around fitness.",
            bestFor = "Balanced • All Workouts",
            defaultHairStyle = "SPIKED",
            defaultHairColor = "MIDNIGHT",
            defaultAura = "CYAN"
        ),
        CharacterClassOption(
            key = "VALKYRIE",
            name = "Cyber Valkyrie",
            tagline = "High-speed aerial striker built for agility",
            description = "Sleek armored duelist engineered for speed and stamina. Best for cardio, running, HIIT intervals, and athletic bodyweight circuits.",
            bestFor = "Cardio • Speed & HIIT",
            defaultHairStyle = "TWINTAILS",
            defaultHairColor = "SILVER",
            defaultAura = "VIOLET"
        ),
        CharacterClassOption(
            key = "BERSERKER",
            name = "Iron Berserker",
            tagline = "Unstoppable heavy-iron powerhouse",
            description = "Heavily armored titan forged for maximum strength. Ideal for lifting weights, heavy compound barbell/dumbbell days, and breaking PRs.",
            bestFor = "Strength • Heavy Lifting",
            defaultHairStyle = "SPIKED",
            defaultHairColor = "CRIMSON",
            defaultAura = "CRIMSON"
        ),
        CharacterClassOption(
            key = "STRIKER",
            name = "Crimson Striker",
            tagline = "Explosive martial artist & combo brawler",
            description = "Fierce close-combat fighter in battle wraps. Great for boxing, high-rep conditioning, leg power, and explosive gym circuits.",
            bestFor = "Power • Conditioning",
            defaultHairStyle = "PONYTAIL",
            defaultHairColor = "CRIMSON",
            defaultAura = "GOLD"
        ),
        CharacterClassOption(
            key = "RONIN",
            name = "Neon Ronin",
            tagline = "Disciplined cyber-samurai of daily streaks",
            description = "Focused blade master driven by form and consistency. Perfect for daily gym streaks, core stability, mobility, and clean technique.",
            bestFor = "Streaks • Core & Form",
            defaultHairStyle = "PONYTAIL",
            defaultHairColor = "EMERALD",
            defaultAura = "EMERALD"
        ),
        CharacterClassOption(
            key = "PHANTOM",
            name = "Starlight Phantom",
            tagline = "Relentless shadow assassin of endurance",
            description = "Hooded night hunter fueled by nonstop movement. Made for crushing daily step targets, Fitbit/Samsung Health walks, and endurance grinds.",
            bestFor = "Steps • Endurance",
            defaultHairStyle = "BOB",
            defaultHairColor = "VIOLET",
            defaultAura = "VIOLET"
        )
    )

    val characterAuras = listOf(
        CharacterAuraOption("CYAN", "System Cyan"),
        CharacterAuraOption("VIOLET", "Monarch Violet"),
        CharacterAuraOption("CRIMSON", "Boss Crimson"),
        CharacterAuraOption("GOLD", "S-Rank Gold"),
        CharacterAuraOption("EMERALD", "Dungeon Emerald")
    )

    val characterBodyTypes = listOf(
        CharacterBodyTypeOption("BOY", "Male Hero", "Realistic anime warrior stance"),
        CharacterBodyTypeOption("GIRL", "Female Hero", "Realistic anime duelist stance")
    )

    val characterHeadgearOptions = listOf(
        CharacterHeadgearOption("NONE", "None"),
        CharacterHeadgearOption("VISOR", "Cyber Visor"),
        CharacterHeadgearOption("HEADBAND", "Battle Band"),
        CharacterHeadgearOption("MASK", "Shadow Mask")
    )

    val characterHairStyles = listOf(
        CharacterHairOption("SPIKED", "Spiked"),
        CharacterHairOption("TWINTAILS", "Twin Tails"),
        CharacterHairOption("PONYTAIL", "Ponytail"),
        CharacterHairOption("BOB", "Sleek Bob"),
        CharacterHairOption("FLOWING", "Long Flowing")
    )

    val characterHairColors = listOf(
        CharacterHairColorOption("MIDNIGHT", "Original Dark"),
        CharacterHairColorOption("SILVER", "Awakened Silver"),
        CharacterHairColorOption("CRIMSON", "Flame Red"),
        CharacterHairColorOption("VIOLET", "Shadow Violet"),
        CharacterHairColorOption("GOLD", "Super Gold"),
        CharacterHairColorOption("EMERALD", "Cyber Teal")
    )

    val characterSkinTones = listOf(
        CharacterSkinToneOption("PORCELAIN", "Cool Light"),
        CharacterSkinToneOption("FAIR", "Natural"),
        CharacterSkinToneOption("OLIVE", "Warm Sunlit"),
        CharacterSkinToneOption("BRONZE", "Rich Bronze"),
        CharacterSkinToneOption("DEEP", "Deep Espresso")
    )

    val evolutionMilestones = listOf(
        EvolutionMilestone(1, "Stage I: Initiate", "Full-body realistic anime hero stance & starter aura"),
        EvolutionMilestone(3, "Stage II: Awakened", "Glowing iris flare & rotating arcane rune halo"),
        EvolutionMilestone(5, "Stage III: Vanguard", "Glowing chest reactor core & heightened aura"),
        EvolutionMilestone(8, "Stage IV: Ascendant", "Blazing feathered energy wings behind your hero"),
        EvolutionMilestone(10, "Stage V: Sovereign", "Golden Sovereign crown & gold-trimmed aura wings")
    )

    val weaponGearOptions = listOf(
        WeaponGearOption("FISTS", "Mana Knuckles", "Glowing combat aura spheres at your fists — free starter gear", 0, 1),
        WeaponGearOption("DAGGERS", "Kasaka Daggers", "Twin swift hunter blades forged with razor aura edges", 0, 1),
        WeaponGearOption("GREATSWORD", "Titan Greatsword", "Heavy iron dungeon cleaver built for strength raids", 100, 2),
        WeaponGearOption("HALBERD", "Plasma Halberd", "Long-reach energy polearm crackling with aura light", 220, 4),
        WeaponGearOption("SCYTHE", "Monarch Scythe", "S-Rank crescent shadow relic for veteran hunters", 450, 7)
    )

    val lifeGoalPresets = listOf(
        LifeGoalPreset("Quit Drinking (Alcohol-Free)", "Sobriety", "ABSTINENCE", "Clear mornings, stronger mind, zero hangovers"),
        LifeGoalPreset("Nicotine / Vape Free", "Sobriety", "ABSTINENCE", "Clean lungs, better stamina & cardio recovery"),
        LifeGoalPreset("Zero Added Sugar", "Nutrition", "ABSTINENCE", "Steady clean energy without afternoon crashes"),
        LifeGoalPreset("Cold Shower / Mental Grit", "Mental Strength", "DAILY_DISCIPLINE", "Do one uncomfortable thing first thing every day"),
        LifeGoalPreset("10 Pages Deep Reading", "Mindset", "DAILY_DISCIPLINE", "Train focus and build knowledge every night")
    )

    val lifeGoalMilestones = listOf(
        LifeGoalMilestone(1, "Day 1 Spark", "Decision locked in. Day one is the hardest wall."),
        LifeGoalMilestone(3, "72-Hour Reset", "Cravings start fading and clarity returns."),
        LifeGoalMilestone(7, "1 Week Iron Will", "7 full days of self-mastery!"),
        LifeGoalMilestone(14, "2 Weeks Unbroken", "New neural habits taking over."),
        LifeGoalMilestone(30, "30-Day Monarch", "One full month free and mentally sharper."),
        LifeGoalMilestone(90, "90-Day Transformation", "S-Rank discipline. You rewired your lifestyle."),
        LifeGoalMilestone(365, "1 Year Sovereign", "365 days of unstoppable strength.")
    )

    val leaderEmotes = listOf(
        LeaderEmoteOption("CROWN", "👑", "Crown Flex", "👑 Holds #1! Come take the crown if you can!"),
        LeaderEmoteOption("FIRE", "🔥", "Blaze", "🔥 On fire this week — can you keep up?!"),
        LeaderEmoteOption("BOLT", "⚡", "Speedblitz", "⚡ Just pulled ahead! Catch my dust!"),
        LeaderEmoteOption("FLEX", "💪", "Iron Flex", "💪 Leading the board — time to work!")
    )

    val motivationChips = listOf(
        "You got this today — stay locked in! 💪",
        "Proud of your streak, keep pushing! 🔥",
        "Let's crush our steps & workouts today! ⚡"
    )

    val trashTalkChips = listOf(
        "Check the scoreboard — I'm coming for #1! 😈",
        "Don't take a rest day yet, I'm catching up! 🏃",
        "Too easy this week... wake me up when you pass me! 👑"
    )

    val statLabels = mapOf(
        "STR" to "Strength",
        "AGI" to "Agility",
        "VIT" to "Vitality",
        "END" to "Endurance",
        "PER" to "Focus"
    )

    val workoutCategories = listOf(
        "Strength (Push)" to "STR",
        "Strength (Pull)" to "STR",
        "Legs & Power" to "END",
        "Cardio & HIIT" to "AGI",
        "Core & Mobility" to "VIT",
        "Full Body Gym" to "PER"
    )

    val comebackWorkoutPresets = listOf(
        WorkoutPreset("Comeback Push-Ups & Bench", "Strength (Push)", sets = 3, reps = 12, weightLbs = 95, durationMinutes = 25, statType = "STR"),
        WorkoutPreset("Dungeon Row & Lat Pulldown", "Strength (Pull)", sets = 3, reps = 10, weightLbs = 105, durationMinutes = 25, statType = "STR"),
        WorkoutPreset("Goblet Squats & Leg Press", "Legs & Power", sets = 3, reps = 12, weightLbs = 135, durationMinutes = 30, statType = "END"),
        WorkoutPreset("Gate Sprint Treadmill / Bike", "Cardio & HIIT", sets = 1, reps = 20, weightLbs = 0, durationMinutes = 20, statType = "AGI"),
        WorkoutPreset("Shadow Core & Mobility Flow", "Core & Mobility", sets = 3, reps = 15, weightLbs = 0, durationMinutes = 15, statType = "VIT"),
        WorkoutPreset("30-Min Gym Return Circuit", "Full Body Gym", sets = 4, reps = 10, weightLbs = 65, durationMinutes = 30, statType = "PER")
    )

    val freeTitles = listOf(
        HunterTitleReward("Awakened Novice", "Default starter title for newly awakened hunters", 0, 1),
        HunterTitleReward("Gym Gatekeeper", "Earned by clearing daily tasks consistently", 75, 2),
        HunterTitleReward("Iron Comeback", "Awarded to hunters returning strong to the gym", 150, 3),
        HunterTitleReward("Wolf Slayer", "Unlocked by hunters dominating cardio & strength", 250, 5),
        HunterTitleReward("Shadow Commander", "Lead your rivals and party across weekly raids", 400, 8),
        HunterTitleReward("Monarch of Reps", "S-Rank mastery of daily discipline and grit", 750, 12)
    )

    private val questPool = listOf(
        QuestTemplate("Iron Awakening", "Complete push-ups (wall, knee, or full)", "Strength", 25, "reps", 80, 35, "STR", 1),
        QuestTemplate("Titan Upper Push", "Complete overhead or bench press reps", "Strength", 30, "reps", 95, 40, "STR", 2),
        QuestTemplate("Shadow Pull Protocol", "Complete dumbbell rows or pull-ups", "Strength", 24, "reps", 90, 40, "STR", 2),
        QuestTemplate("Dagger Curl Trial", "Perform bicep curls or hammer curls", "Strength", 30, "reps", 75, 30, "STR", 1),
        QuestTemplate("Heavy Hinge Gate", "Complete deadlifts or kettlebell swings", "Strength", 20, "reps", 100, 45, "STR", 2),

        QuestTemplate("Dungeon Dash", "Log brisk walking, jogging, or cycling", "Cardio", 20, "min", 90, 40, "AGI", 2),
        QuestTemplate("Step Counter Raid", "Hit your daily morning/day step burst", "Cardio", 6000, "steps", 85, 35, "AGI", 1),
        QuestTemplate("Shadow Jump Interval", "Perform jumping jacks or jump rope", "Cardio", 100, "jumps", 80, 35, "AGI", 1),
        QuestTemplate("Incline Trek", "Climb stairs or incline treadmill walk", "Cardio", 15, "min", 95, 45, "AGI", 2),
        QuestTemplate("Agility Burpee Blitz", "Complete controlled burpees or step-backs", "Cardio", 15, "reps", 85, 35, "AGI", 1),

        QuestTemplate("Goblet Squat Trial", "Complete bodyweight or weighted squats", "Legs & Core", 40, "reps", 90, 40, "END", 2),
        QuestTemplate("Iron Plank Fortress", "Hold a front plank (cumulative time)", "Legs & Core", 120, "sec", 80, 35, "END", 1),
        QuestTemplate("Lunge Corridor", "Complete alternating lunges (total reps)", "Legs & Core", 30, "reps", 85, 35, "END", 1),
        QuestTemplate("Calf & Ankle Armor", "Perform standing calf raises", "Legs & Core", 50, "reps", 70, 30, "END", 1),
        QuestTemplate("Glute Bridge Mana", "Complete glute bridges with 2s pause", "Legs & Core", 35, "reps", 80, 35, "END", 1),

        QuestTemplate("Elixir of Hydration", "Drink full glasses of water today", "Recovery", 8, "glasses", 70, 30, "VIT", 1),
        QuestTemplate("Gate Mobility Flow", "Stretch hips, shoulders, and hamstrings", "Recovery", 10, "min", 75, 30, "VIT", 1),
        QuestTemplate("Post-Gym Cool Down", "Foam roll or slow recovery walk", "Recovery", 12, "min", 80, 35, "VIT", 1),
        QuestTemplate("Morning Sunlight Buff", "Get outdoor daylight movement", "Recovery", 15, "min", 75, 30, "VIT", 1),

        QuestTemplate("Gym Check-In Ritual", "Step inside the gym or home workout zone", "Discipline", 1, "session", 110, 50, "PER", 2),
        QuestTemplate("Zero-Skip Warmup", "Complete 5 min dynamic warmup before lifts", "Discipline", 5, "min", 70, 30, "PER", 1),
        QuestTemplate("Mindful Breath Reset", "Controlled nasal breathing between sets", "Discipline", 5, "min", 65, 25, "PER", 1)
    )

    fun generateDailyQuests(dateKey: String, seedOffset: Int = 0): List<DailyQuestEntity> {
        val seed = dateKey.hashCode().toLong() + seedOffset * 9973L +
            if (seedOffset == 0) 0L else System.currentTimeMillis()
        val rng = Random(seed)
        val grouped = questPool.groupBy { it.category }.values.toMutableList()
        grouped.shuffle(rng)
        val selected = grouped.take(3).mapIndexed { index, categoryList ->
            val template = categoryList[rng.nextInt(categoryList.size)]
            val defaultSubTasks = listOf(
                SubTaskItem("Warm up & prepare", false),
                SubTaskItem("Finish ${template.targetValue} ${template.unit}", false)
            )
            DailyQuestEntity(
                questDate = dateKey,
                slotIndex = index,
                title = template.title,
                description = template.description,
                category = template.category,
                targetValue = template.targetValue,
                currentValue = 0,
                unit = template.unit,
                xpReward = template.xpReward,
                coinReward = template.coinReward,
                statType = template.statType,
                statReward = template.statReward,
                isCompleted = false,
                isCustom = false,
                isRecurringDaily = false,
                subTasksJson = serializeSubTasks(defaultSubTasks)
            )
        }
        return selected
    }

    fun xpRequiredForLevel(level: Int): Int {
        return 120 + (level - 1) * 80
    }

    fun rankForLevel(level: Int): String {
        return when {
            level >= 25 -> "NATIONAL"
            level >= 18 -> "S"
            level >= 13 -> "A"
            level >= 9 -> "B"
            level >= 5 -> "C"
            level >= 3 -> "D"
            else -> "E"
        }
    }

    fun todayDateKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Calendar.getInstance().time)
    }

    fun currentWeekKey(): String {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    fun currentWeekDays(): List<Pair<String, String>> {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return dayNames.map { label ->
            val key = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            label to key
        }
    }
}
