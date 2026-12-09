package com.example.data.quest

import com.example.data.local.DailyQuestEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.random.Random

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

object QuestGenerator {

    val characterClasses = listOf(
        CharacterClassOption("MONARCH", "Shadow Monarch", "Abyssal trench coat & mana wisps", "SPIKED", "MIDNIGHT", "CYAN"),
        CharacterClassOption("VALKYRIE", "Cyber Valkyrie", "Neon wing-cloak & agile visor frame", "TWINTAILS", "SILVER", "VIOLET"),
        CharacterClassOption("BERSERKER", "Iron Berserker", "Heavy Titan pauldrons & shockwave build", "SPIKED", "CRIMSON", "CRIMSON"),
        CharacterClassOption("STRIKER", "Crimson Striker", "Kinetic martial wraps & speed aura", "PONYTAIL", "CRIMSON", "GOLD"),
        CharacterClassOption("RONIN", "Neon Ronin", "Flowing scarf & cyber-samurai collar", "PONYTAIL", "EMERALD", "EMERALD"),
        CharacterClassOption("PHANTOM", "Starlight Phantom", "Hooded shadow cape & dual-glow eyes", "VISOR", "VIOLET", "VIOLET")
    )

    val characterAuras = listOf(
        CharacterAuraOption("CYAN", "System Cyan"),
        CharacterAuraOption("VIOLET", "Monarch Violet"),
        CharacterAuraOption("CRIMSON", "Boss Crimson"),
        CharacterAuraOption("GOLD", "S-Rank Gold"),
        CharacterAuraOption("EMERALD", "Dungeon Emerald")
    )

    val characterHairStyles = listOf(
        CharacterHairOption("SPIKED", "Monarch Spikes"),
        CharacterHairOption("VISOR", "Cyber Visor"),
        CharacterHairOption("TWINTAILS", "Valkyrie Twin"),
        CharacterHairOption("PONYTAIL", "Ronin Tail"),
        CharacterHairOption("BOB", "Shadow Bob")
    )

    val characterHairColors = listOf(
        CharacterHairColorOption("MIDNIGHT", "Midnight Ink"),
        CharacterHairColorOption("SILVER", "Awakened Silver"),
        CharacterHairColorOption("CRIMSON", "Flame Red"),
        CharacterHairColorOption("VIOLET", "Shadow Violet"),
        CharacterHairColorOption("GOLD", "Super Gold"),
        CharacterHairColorOption("EMERALD", "Cyber Teal")
    )

    val characterSkinTones = listOf(
        CharacterSkinToneOption("PORCELAIN", "Porcelain"),
        CharacterSkinToneOption("FAIR", "Warm Fair"),
        CharacterSkinToneOption("OLIVE", "Sunlit Tan"),
        CharacterSkinToneOption("BRONZE", "Rich Bronze"),
        CharacterSkinToneOption("DEEP", "Deep Espresso")
    )

    val evolutionMilestones = listOf(
        EvolutionMilestone(1, "Stage I: Initiate", "Base Hunter gear & starter aura pool"),
        EvolutionMilestone(3, "Stage II: Awakened", "Glowing anime eyes + rotating System rune halo"),
        EvolutionMilestone(5, "Stage III: Vanguard", "Armored shoulder pauldrons + chest core surge"),
        EvolutionMilestone(8, "Stage IV: Ascendant", "Blazing anime energy wings behind your Hunter"),
        EvolutionMilestone(10, "Stage V: Sovereign", "Golden Monarch crown + max wing span aura")
    )

    val weaponGearOptions = listOf(
        WeaponGearOption("FISTS", "Mana Knuckles", "Starter combat aura", 0, 1),
        WeaponGearOption("DAGGERS", "Kasaka Daggers", "Swift dual hunter blades", 0, 1),
        WeaponGearOption("GREATSWORD", "Titan Greatsword", "Heavy iron dungeon cleaver", 100, 2),
        WeaponGearOption("HALBERD", "Plasma Halberd", "Long-reach energy polearm", 220, 4),
        WeaponGearOption("SCYTHE", "Monarch Scythe", "Endgame S-Rank shadow relic", 450, 7)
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
        HunterTitleReward("Awakened Novice", "Default System Starter Title", 0, 1),
        HunterTitleReward("Gym Gatekeeper", "Earned through consistent morning quests", 75, 2),
        HunterTitleReward("Iron Comeback", "Awarded to hunters returning to the iron", 150, 3),
        HunterTitleReward("Wolf Slayer", "Unlocks fierce cardio & strength aura", 250, 5),
        HunterTitleReward("Shadow Commander", "Lead your party across weekly raids", 400, 8),
        HunterTitleReward("Monarch of Reps", "S-Rank mastery of discipline and grind", 750, 12)
    )

    private val questPool = listOf(
        // STR
        QuestTemplate("Iron Awakening", "Complete push-ups (wall, knee, or full)", "Strength", 25, "reps", 80, 35, "STR", 1),
        QuestTemplate("Titan Upper Push", "Complete overhead or bench press reps", "Strength", 30, "reps", 95, 40, "STR", 2),
        QuestTemplate("Shadow Pull Protocol", "Complete dumbbell rows or pull-ups", "Strength", 24, "reps", 90, 40, "STR", 2),
        QuestTemplate("Dagger Curl Trial", "Perform bicep curls or hammer curls", "Strength", 30, "reps", 75, 30, "STR", 1),
        QuestTemplate("Heavy Hinge Gate", "Complete deadlifts or kettlebell swings", "Strength", 20, "reps", 100, 45, "STR", 2),

        // AGI
        QuestTemplate("Dungeon Dash", "Log brisk walking, jogging, or cycling", "Cardio", 20, "min", 90, 40, "AGI", 2),
        QuestTemplate("Step Counter Raid", "Hit your daily morning/day step burst", "Cardio", 6000, "steps", 85, 35, "AGI", 1),
        QuestTemplate("Shadow Jump Interval", "Perform jumping jacks or jump rope", "Cardio", 100, "jumps", 80, 35, "AGI", 1),
        QuestTemplate("Incline Trek", "Climb stairs or incline treadmill walk", "Cardio", 15, "min", 95, 45, "AGI", 2),
        QuestTemplate("Agility Burpee Blitz", "Complete controlled burpees or step-backs", "Cardio", 15, "reps", 85, 35, "AGI", 1),

        // END
        QuestTemplate("Goblet Squat Trial", "Complete bodyweight or weighted squats", "Legs & Core", 40, "reps", 90, 40, "END", 2),
        QuestTemplate("Iron Plank Fortress", "Hold a front plank (cumulative time)", "Legs & Core", 120, "sec", 80, 35, "END", 1),
        QuestTemplate("Lunge Corridor", "Complete alternating lunges (total reps)", "Legs & Core", 30, "reps", 85, 35, "END", 1),
        QuestTemplate("Calf & Ankle Armor", "Perform standing calf raises", "Legs & Core", 50, "reps", 70, 30, "END", 1),
        QuestTemplate("Glute Bridge Mana", "Complete glute bridges with 2s pause", "Legs & Core", 35, "reps", 80, 35, "END", 1),

        // VIT
        QuestTemplate("Elixir of Hydration", "Drink full glasses of water today", "Recovery", 8, "glasses", 70, 30, "VIT", 1),
        QuestTemplate("Gate Mobility Flow", "Stretch hips, shoulders, and hamstrings", "Recovery", 10, "min", 75, 30, "VIT", 1),
        QuestTemplate("Post-Gym Cool Down", "Foam roll or slow recovery walk", "Recovery", 12, "min", 80, 35, "VIT", 1),
        QuestTemplate("Morning Sunlight Buff", "Get outdoor daylight movement", "Recovery", 15, "min", 75, 30, "VIT", 1),

        // PER
        QuestTemplate("Gym Check-In Ritual", "Step inside the gym or home workout zone", "Discipline", 1, "session", 110, 50, "PER", 2),
        QuestTemplate("Zero-Skip Warmup", "Complete 5 min dynamic warmup before lifts", "Discipline", 5, "min", 70, 30, "PER", 1),
        QuestTemplate("Rhythm Raid", "Train while playing an AI Workout Track", "Discipline", 1, "track", 80, 35, "PER", 1),
        QuestTemplate("Mindful Breath Reset", "Controlled nasal breathing between sets", "Discipline", 5, "min", 65, 25, "PER", 1)
    )

    fun generateDailyQuests(dateKey: String, seedOffset: Int = 0): List<DailyQuestEntity> {
        val seed = dateKey.hashCode().toLong() + seedOffset * 9973L + System.nanoTime() * 0L +
            if (seedOffset == 0) 0L else System.currentTimeMillis()
        val rng = Random(seed)
        val grouped = questPool.groupBy { it.category }.values.toMutableList()
        grouped.shuffle(rng)
        val selected = grouped.take(3).mapIndexed { index, categoryList ->
            val template = categoryList[rng.nextInt(categoryList.size)]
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
                isCompleted = false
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

    /**
     * Returns 7 pairs of (dayShortLabel, yyyy-MM-dd dateKey) from Monday to Sunday of the current week.
     */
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
