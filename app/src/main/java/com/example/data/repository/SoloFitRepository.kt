package com.example.data.repository

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.health.HealthConnectStepManager
import com.example.data.health.StepSyncResult
import com.example.data.local.DailyQuestEntity
import com.example.data.local.HunterProfileEntity
import com.example.data.local.LifeGoalEntity
import com.example.data.local.RivalEntity
import com.example.data.local.SoloFitDao
import com.example.data.local.WorkoutLogEntity
import com.example.data.quest.CharacterClassOption
import com.example.data.quest.CompetitionMetric
import com.example.data.quest.CompetitionTimeframe
import com.example.data.quest.QuestGenerator
import com.example.data.quest.SubTaskItem
import com.example.data.remote.CloudCompetition
import com.example.data.remote.CloudDuelChannel
import com.example.data.remote.CloudFriendRequest
import com.example.data.remote.CloudHunterGroup
import com.example.data.remote.CloudSocialMessage
import com.example.data.remote.FirestoreCloudRepository
import com.example.data.remote.HunterCloudProfile
import com.example.data.remote.PublicHunterCard
import com.example.widget.HunterCharacterWidgetProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.Locale

private val Context.soloFitDataStore by preferencesDataStore(name = "solofit_prefs")

data class LevelUpResult(
    val newLevel: Int,
    val newRank: String,
    val statPointsGained: Int,
    val bonusCoins: Int
)

data class StepRewardSyncOutcome(
    val syncResult: StepSyncResult,
    val xpGained: Int,
    val coinsGained: Int,
    val importedWorkoutsCount: Int,
    val importedWorkoutNames: List<String>,
    val levelUp: LevelUpResult?
)

data class DecodedHunterProfile(
    val name: String,
    val level: Int,
    val rank: String,
    val weeklyXp: Int,
    val totalXp: Int,
    val streakDays: Int,
    val weeklyWorkouts: Int,
    val questsCompleted: Int,
    val characterClass: String,
    val auraKey: String,
    val hairStyle: String,
    val hairColorKey: String,
    val skinToneKey: String,
    val weaponKey: String,
    val uid: String = ""
)

class SoloFitRepository(
    private val context: Context,
    private val dao: SoloFitDao,
    val healthConnectManager: HealthConnectStepManager,
    private val cloudRepo: FirestoreCloudRepository,
    val currentUserId: String
) {
    private val lastMorningCheckKey = stringPreferencesKey("last_morning_check_date")
    private val lastSignedInUidKey = stringPreferencesKey("last_signed_in_uid")
    private val notificationsEnabledKey = booleanPreferencesKey("notifications_enabled")
    private val autoHealthSyncKey = booleanPreferencesKey("auto_health_sync")
    private val customUpdateUrlKey = stringPreferencesKey("custom_update_url")

    val profileFlow: Flow<HunterProfileEntity> = dao.observeProfile().map { it ?: HunterProfileEntity() }
    val todayQuestsFlow: Flow<List<DailyQuestEntity>> = dao.observeQuestsForDate(QuestGenerator.todayDateKey())
    val weekWorkoutsFlow: Flow<List<WorkoutLogEntity>> = dao.observeWorkoutsForWeek(QuestGenerator.currentWeekKey())
    val lifeGoalsFlow: Flow<List<LifeGoalEntity>> = dao.observeLifeGoals()
    val rivalsFlow: Flow<List<RivalEntity>> = dao.observeRivals()
    val cloudProfileFlow: Flow<HunterCloudProfile?> = cloudRepo.observeCloudProfile(currentUserId)
    val incomingFriendRequestsFlow: Flow<List<CloudFriendRequest>> = cloudRepo.observeIncomingFriendRequests(currentUserId)
    val groupsFlow: Flow<List<CloudHunterGroup>> = cloudRepo.observeGroups(currentUserId)
    val competitionsFlow: Flow<List<CloudCompetition>> = cloudRepo.observeCompetitions(currentUserId)
    val incomingDuelChannelsFlow: Flow<List<CloudDuelChannel>> = cloudRepo.observeIncomingDuelChannels(currentUserId)

    val notificationsEnabledFlow: Flow<Boolean> = context.soloFitDataStore.data.map { it[notificationsEnabledKey] ?: true }
    val autoHealthSyncFlow: Flow<Boolean> = context.soloFitDataStore.data.map { it[autoHealthSyncKey] ?: true }
    val customUpdateUrlFlow: Flow<String> = context.soloFitDataStore.data.map {
        it[customUpdateUrlKey] ?: DEFAULT_RELEASES_URL
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.soloFitDataStore.edit { it[notificationsEnabledKey] = enabled }
    }

    suspend fun setAutoHealthSync(enabled: Boolean) {
        context.soloFitDataStore.edit { it[autoHealthSyncKey] = enabled }
    }

    suspend fun setCustomUpdateUrl(url: String) {
        val clean = url.trim().ifBlank { DEFAULT_RELEASES_URL }
        context.soloFitDataStore.edit { it[customUpdateUrlKey] = clean }
    }

    suspend fun ensureDailyInitialization(): LevelUpResult? {
        val today = QuestGenerator.todayDateKey()
        val weekKey = QuestGenerator.currentWeekKey()

        val prefs = context.soloFitDataStore.data.first()
        val previousUid = prefs[lastSignedInUidKey].orEmpty()
        val accountSwitched = previousUid.isNotEmpty() && previousUid != currentUserId
        if (accountSwitched) {
            dao.clearProfile()
            dao.clearAllQuests()
            dao.clearAllWorkouts()
            dao.clearAllLifeGoals()
            dao.clearAllRivals()
        }
        context.soloFitDataStore.edit { editable ->
            editable[lastSignedInUidKey] = currentUserId
        }

        val restoreResult = cloudRepo.pullCloudRestore(currentUserId)
        val localBeforeRestore = dao.getProfileOnce()
        val bundle = restoreResult.getOrNull()

        if (bundle?.profile != null && (accountSwitched || localBeforeRestore == null || bundle.profile.totalXp >= localBeforeRestore.totalXp)) {
            val cp = bundle.profile
            val base = localBeforeRestore ?: HunterProfileEntity()
            val merged = base.copy(
                id = 1,
                hunterName = cp.hunterName,
                level = cp.level.toInt().coerceAtLeast(1),
                currentXp = cp.currentXp.toInt().coerceAtLeast(0),
                totalXp = cp.totalXp.toInt().coerceAtLeast(0),
                weeklyXp = cp.weeklyXp.toInt().coerceAtLeast(0),
                coins = cp.coins.toInt().coerceAtLeast(0),
                streakDays = cp.streakDays.toInt().coerceAtLeast(0),
                strength = cp.strength.toInt().coerceAtLeast(1),
                agility = cp.agility.toInt().coerceAtLeast(1),
                vitality = cp.vitality.toInt().coerceAtLeast(1),
                endurance = cp.endurance.toInt().coerceAtLeast(1),
                perception = cp.perception.toInt().coerceAtLeast(1),
                availableStatPoints = cp.availableStatPoints.toInt().coerceAtLeast(0),
                equippedTitle = cp.equippedTitle,
                unlockedTitlesCsv = cp.unlockedTitlesCsv,
                weeklyGoalDays = cp.weeklyGoalDays.toInt().coerceIn(1, 7),
                todaySteps = maxOf(base.todaySteps, cp.todaySteps.toInt().coerceAtLeast(0)),
                weeklySteps = maxOf(base.weeklySteps, cp.weeklySteps.toInt().coerceAtLeast(0)),
                characterClass = cp.characterClass,
                bodyType = cp.bodyType.ifBlank { base.bodyType },
                headgearKey = cp.headgearKey.ifBlank { base.headgearKey },
                auraKey = cp.auraKey,
                hairStyle = cp.hairStyle,
                hairColorKey = cp.hairColorKey,
                skinToneKey = cp.skinToneKey,
                weaponKey = cp.weaponKey,
                unlockedGearCsv = cp.unlockedGearCsv,
                hasChosenHero = cp.hasChosenHero,
                lastClassChangeAtMs = maxOf(base.lastClassChangeAtMs, cp.lastClassChangeAtMs.coerceAtLeast(0L)),
                myFriendCode = cp.myFriendCode.ifBlank { base.myFriendCode }
            )
            dao.upsertProfile(merged)

            if (dao.getAllWorkoutsOnce().isEmpty() && bundle.workouts.isNotEmpty()) {
                bundle.workouts.forEach { cw ->
                    val parsedId = cw.id.removePrefix("w_").toLongOrNull() ?: 0L
                    dao.insertWorkout(
                        WorkoutLogEntity(
                            id = parsedId,
                            exerciseName = cw.exerciseName,
                            category = cw.category,
                            sets = cw.sets.toInt().coerceAtLeast(1),
                            reps = cw.reps.toInt().coerceAtLeast(1),
                            weightLbs = cw.weightLbs.toInt().coerceAtLeast(0),
                            durationMinutes = cw.durationMinutes.toInt().coerceAtLeast(1),
                            notes = cw.notes,
                            xpEarned = cw.xpEarned.toInt().coerceAtLeast(0),
                            coinsEarned = cw.coinsEarned.toInt().coerceAtLeast(0),
                            statType = cw.statType,
                            statGain = cw.statGain.toInt().coerceAtLeast(0),
                            dateKey = cw.dateKey,
                            weekKey = cw.weekKey,
                            externalRecordId = cw.externalRecordId,
                            sourceApp = cw.sourceApp,
                            caloriesBurned = cw.caloriesBurned.toInt().coerceAtLeast(0),
                            distanceMeters = cw.distanceMeters.toInt().coerceAtLeast(0),
                            avgHeartRate = cw.avgHeartRate.toInt().coerceAtLeast(0),
                            createdAt = cw.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    )
                }
            }

            if (dao.getAllLifeGoalsOnce().isEmpty() && bundle.lifeGoals.isNotEmpty()) {
                bundle.lifeGoals.forEach { clg ->
                    val parsedId = clg.id.removePrefix("lg_").toLongOrNull() ?: 0L
                    dao.upsertLifeGoal(
                        LifeGoalEntity(
                            id = parsedId,
                            title = clg.title,
                            category = clg.category,
                            goalType = clg.goalType,
                            motivationNote = clg.motivationNote,
                            streakDays = clg.streakDays.toInt().coerceAtLeast(0),
                            bestStreakDays = clg.bestStreakDays.toInt().coerceAtLeast(0),
                            totalCleanDays = clg.totalCleanDays.toInt().coerceAtLeast(0),
                            cravingsResisted = clg.cravingsResisted.toInt().coerceAtLeast(0),
                            lastCheckInDateKey = clg.lastCheckInDateKey,
                            lastSlipDateKey = clg.lastSlipDateKey,
                            createdAt = clg.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    )
                }
            }

            if (dao.getAllRivalsOnce().isEmpty() && bundle.rivals.isNotEmpty()) {
                bundle.rivals.forEach { cr ->
                    val parsedId = cr.id.removePrefix("r_").toLongOrNull() ?: 0L
                    dao.upsertRival(
                        RivalEntity(
                            id = parsedId,
                            name = cr.name,
                            relationshipTag = cr.relationshipTag,
                            hunterCode = cr.hunterCode,
                            rivalUid = cr.rivalUid,
                            level = cr.level.toInt().coerceAtLeast(1),
                            rank = cr.rank,
                            weeklyXp = cr.weeklyXp.toInt().coerceAtLeast(0),
                            totalXp = cr.totalXp.toInt().coerceAtLeast(0),
                            streakDays = cr.streakDays.toInt().coerceAtLeast(0),
                            weeklyWorkouts = cr.weeklyWorkouts.toInt().coerceAtLeast(0),
                            todaySteps = cr.todaySteps.toInt().coerceAtLeast(0),
                            weeklySteps = cr.weeklySteps.toInt().coerceAtLeast(0),
                            questsCompleted = cr.questsCompleted.toInt().coerceAtLeast(0),
                            challengeGoalXp = cr.challengeGoalXp.toInt().coerceIn(100, 100_000),
                            isPinned = cr.pinned,
                            characterClass = cr.characterClass,
                            bodyType = cr.bodyType.ifBlank { "GIRL" },
                            headgearKey = cr.headgearKey.ifBlank { "NONE" },
                            auraKey = cr.auraKey,
                            hairStyle = cr.hairStyle,
                            hairColorKey = cr.hairColorKey,
                            skinToneKey = cr.skinToneKey,
                            weaponKey = cr.weaponKey,
                            updatedAt = cr.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    )
                }
            }
        }

        var profile = dao.getProfileOnce() ?: HunterProfileEntity().also {
            dao.upsertProfile(it)
        }

        if (profile.myFriendCode.isBlank()) {
            profile = profile.copy(myFriendCode = QuestGenerator.generateShortCode("SF", 7))
            dao.upsertProfile(profile)
        }

        if (profile.lastWeekKey != weekKey) {
            profile = profile.copy(
                weeklyXp = 0,
                lastWeekKey = weekKey
            )
            dao.upsertProfile(profile)
        }

        if (profile.lastStepDateKey != today) {
            profile = profile.copy(
                todaySteps = 0,
                awardedStepThousandsToday = 0,
                lastStepDateKey = today
            )
            dao.upsertProfile(profile)
        }

        val existingQuests = dao.getQuestsForDateOnce(today)
        if (existingQuests.none { !it.isCustom }) {
            val generated = QuestGenerator.generateDailyQuests(today, seedOffset = 0)
            dao.insertQuests(generated)
            dao.upsertProfile(profile.copy(lastQuestDate = today))
            context.soloFitDataStore.edit { editable ->
                editable[lastMorningCheckKey] = today
            }
        }

        // Carry over recurring custom daily tasks onto today if not yet present today
        val todayTitles = dao.getQuestsForDateOnce(today).map { it.title.lowercase(Locale.US) }.toSet()
        val recurringTemplates = dao.getRecurringCustomQuestsOnce()
            .distinctBy { it.title.lowercase(Locale.US) }
        recurringTemplates.forEachIndexed { idx, template ->
            if (template.questDate != today && template.title.lowercase(Locale.US) !in todayTitles) {
                val resetSubs = QuestGenerator.parseSubTasks(template.subTasksJson).map { it.copy(done = false) }
                dao.insertQuest(
                    template.copy(
                        id = 0L,
                        questDate = today,
                        slotIndex = 100 + idx,
                        currentValue = 0,
                        isCompleted = false,
                        subTasksJson = QuestGenerator.serializeSubTasks(resetSubs)
                    )
                )
            }
        }

        if (bundle?.profile == null) {
            syncProfileToCloud()
            dao.getAllWorkoutsOnce().forEach { cloudRepo.pushWorkout(currentUserId, it) }
            dao.getAllLifeGoalsOnce().forEach { cloudRepo.pushLifeGoal(currentUserId, it) }
            dao.getAllRivalsOnce().forEach { cloudRepo.pushRival(currentUserId, it) }
        } else {
            syncProfileToCloud()
        }

        HunterCharacterWidgetProvider.requestUpdate(context)
        return null
    }

    private suspend fun syncProfileToCloud() {
        val profile = dao.getProfileOnce() ?: return
        val weekWorkouts = dao.getWorkoutsForWeekOnce(QuestGenerator.currentWeekKey())
        cloudRepo.syncProfileAndCard(currentUserId, profile, weekWorkouts.size)
    }

    suspend fun syncHealthConnectAll(): StepRewardSyncOutcome {
        val syncResult = healthConnectManager.syncTodayAndWeeklyHealth()
        if (!syncResult.hasPermission) {
            return StepRewardSyncOutcome(syncResult, 0, 0, 0, emptyList(), null)
        }

        val today = QuestGenerator.todayDateKey()
        var profile = dao.getProfileOnce() ?: HunterProfileEntity()
        val alreadyAwardedThousands = if (profile.lastStepDateKey == today) {
            profile.awardedStepThousandsToday
        } else {
            0
        }

        val currentThousands = syncResult.todaySteps / 1000
        val newThousands = (currentThousands - alreadyAwardedThousands).coerceAtLeast(0)
        var totalXpGained = newThousands * 15
        var totalCoinsGained = newThousands * 5
        val agiFromSteps = if (newThousands > 0 && currentThousands / 3 > alreadyAwardedThousands / 3) 1 else 0

        profile = profile.copy(
            todaySteps = syncResult.todaySteps,
            weeklySteps = syncResult.weeklySteps,
            stepSourcesCsv = syncResult.activeSources.joinToString(", "),
            awardedStepThousandsToday = maxOf(alreadyAwardedThousands, currentThousands),
            lastStepDateKey = today
        )
        dao.upsertProfile(profile)

        var levelUp: LevelUpResult? = null
        if (totalXpGained > 0 || totalCoinsGained > 0) {
            levelUp = grantRewards(
                xpGain = totalXpGained,
                coinGain = totalCoinsGained,
                statType = "AGI",
                statGain = agiFromSteps
            )
        }

        // Auto-import external workouts from Samsung Health / Samsung Watch / Fitbit ONCE (deduped by externalRecordId)
        val importedNames = mutableListOf<String>()
        for (ext in syncResult.externalWorkouts) {
            val existing = dao.getWorkoutByExternalId(ext.externalRecordId)
            if (existing == null) {
                val xpEarned = (45 + ext.durationMinutes * 3 + ext.caloriesBurned / 15).coerceIn(50, 300)
                val coinsEarned = (20 + ext.durationMinutes / 2).coerceIn(20, 100)
                val statGain = if (ext.durationMinutes >= 25) 2 else 1
                val entity = WorkoutLogEntity(
                    exerciseName = ext.title,
                    category = ext.category,
                    sets = 1,
                    reps = ext.durationMinutes,
                    weightLbs = 0,
                    durationMinutes = ext.durationMinutes,
                    notes = "Auto-synced from ${ext.sourceApp}",
                    xpEarned = xpEarned,
                    coinsEarned = coinsEarned,
                    statType = ext.statType,
                    statGain = statGain,
                    dateKey = ext.dateKey,
                    weekKey = ext.weekKey,
                    externalRecordId = ext.externalRecordId,
                    sourceApp = ext.sourceApp,
                    caloriesBurned = ext.caloriesBurned,
                    distanceMeters = ext.distanceMeters,
                    avgHeartRate = ext.avgHeartRate,
                    createdAt = ext.startTimeMs
                )
                val insertedId = dao.insertWorkout(entity)
                cloudRepo.pushWorkout(currentUserId, entity.copy(id = insertedId))
                importedNames.add("${ext.title} (${ext.sourceApp})")
                totalXpGained += xpEarned
                totalCoinsGained += coinsEarned
                val wLvUp = grantRewards(
                    xpGain = xpEarned,
                    coinGain = coinsEarned,
                    statType = ext.statType,
                    statGain = statGain
                )
                if (wLvUp != null) {
                    levelUp = wLvUp
                }
            }
        }

        // Auto-sync any active "steps" quest for today
        val todayQuests = dao.getQuestsForDateOnce(today)
        todayQuests.filter { it.unit == "steps" && !it.isCompleted }.forEach { stepQuest ->
            val delta = (syncResult.todaySteps - stepQuest.currentValue).coerceAtLeast(0)
            if (delta > 0) {
                val questLevelUp = incrementQuestProgress(stepQuest, delta)
                if (questLevelUp != null) {
                    levelUp = questLevelUp
                }
            }
        }

        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()
        return StepRewardSyncOutcome(
            syncResult = syncResult,
            xpGained = totalXpGained,
            coinsGained = totalCoinsGained,
            importedWorkoutsCount = importedNames.size,
            importedWorkoutNames = importedNames,
            levelUp = levelUp
        )
    }

    suspend fun rerollMorningQuests() {
        val today = QuestGenerator.todayDateKey()
        dao.deleteSystemQuestsForDate(today)
        val generated = QuestGenerator.generateDailyQuests(today, seedOffset = (1..999).random())
        dao.insertQuests(generated)
    }

    suspend fun createCustomQuest(
        title: String,
        description: String,
        category: String,
        targetValue: Int,
        unit: String,
        statType: String,
        isRecurringDaily: Boolean,
        subTasks: List<String>
    ) {
        val today = QuestGenerator.todayDateKey()
        val existingCount = dao.getQuestsForDateOnce(today).size
        val cleanSubs = subTasks.map { it.trim() }.filter { it.isNotEmpty() }.map { SubTaskItem(it, false) }
        val quest = DailyQuestEntity(
            questDate = today,
            slotIndex = 100 + existingCount,
            title = title.trim().take(50),
            description = description.trim().ifBlank { "Custom daily goal" }.take(140),
            category = category.ifBlank { "Personal Goal" },
            targetValue = targetValue.coerceIn(1, 50_000),
            currentValue = 0,
            unit = unit.trim().ifBlank { "time" }.take(16),
            xpReward = 75,
            coinReward = 35,
            statType = statType.ifBlank { "PER" },
            statReward = 1,
            isCompleted = false,
            isCustom = true,
            isRecurringDaily = isRecurringDaily,
            subTasksJson = QuestGenerator.serializeSubTasks(cleanSubs)
        )
        dao.insertQuest(quest)
    }

    suspend fun updateCustomQuest(
        quest: DailyQuestEntity,
        title: String,
        description: String,
        targetValue: Int,
        unit: String,
        isRecurringDaily: Boolean,
        subTasks: List<SubTaskItem>
    ) {
        val safeTarget = targetValue.coerceIn(1, 50_000)
        val safeCurrent = quest.currentValue.coerceIn(0, safeTarget)
        val updated = quest.copy(
            title = title.trim().take(50),
            description = description.trim().take(140),
            targetValue = safeTarget,
            currentValue = safeCurrent,
            isCompleted = safeCurrent >= safeTarget,
            unit = unit.trim().ifBlank { "time" }.take(16),
            isRecurringDaily = isRecurringDaily,
            subTasksJson = QuestGenerator.serializeSubTasks(subTasks)
        )
        dao.updateQuest(updated)
    }

    suspend fun deleteCustomQuest(quest: DailyQuestEntity) {
        if (quest.isCompleted) {
            undoQuestCompletion(quest)
        }
        dao.deleteQuestById(quest.id)
    }

    suspend fun toggleQuestSubTask(quest: DailyQuestEntity, index: Int) {
        val items = QuestGenerator.parseSubTasks(quest.subTasksJson).toMutableList()
        if (index !in items.indices) return
        items[index] = items[index].copy(done = !items[index].done)
        dao.updateQuest(quest.copy(subTasksJson = QuestGenerator.serializeSubTasks(items)))
    }

    suspend fun addQuestSubTask(quest: DailyQuestEntity, subTitle: String) {
        val clean = subTitle.trim().take(60)
        if (clean.isEmpty()) return
        val items = QuestGenerator.parseSubTasks(quest.subTasksJson).toMutableList()
        items.add(SubTaskItem(clean, false))
        dao.updateQuest(quest.copy(subTasksJson = QuestGenerator.serializeSubTasks(items)))
    }

    suspend fun updateHunterName(newName: String) {
        val trimmed = newName.trim().take(24)
        if (trimmed.isEmpty()) return
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        dao.upsertProfile(profile.copy(hunterName = trimmed))
        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()
    }

    suspend fun updateCharacterAppearance(
        characterClass: String,
        bodyType: String,
        headgearKey: String,
        auraKey: String,
        hairStyle: String,
        hairColorKey: String,
        skinToneKey: String
    ): Result<String> {
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        val now = System.currentTimeMillis()
        val classChanged = characterClass != profile.characterClass
        if (classChanged && !QuestGenerator.canChangeClass(profile.lastClassChangeAtMs, now)) {
            return Result.failure(
                IllegalStateException(
                    "Class change is limited to once per month (${QuestGenerator.classChangeRemainingText(profile.lastClassChangeAtMs, now)})."
                )
            )
        }
        dao.upsertProfile(
            profile.copy(
                characterClass = characterClass,
                bodyType = bodyType.ifBlank { "BOY" },
                headgearKey = headgearKey.ifBlank { "NONE" },
                auraKey = auraKey,
                hairStyle = hairStyle,
                hairColorKey = hairColorKey,
                skinToneKey = skinToneKey,
                hasChosenHero = true,
                lastClassChangeAtMs = if (classChanged) now else profile.lastClassChangeAtMs
            )
        )
        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()
        val msg = if (classChanged) {
            val className = QuestGenerator.characterClasses.firstOrNull { it.key == characterClass }?.name ?: characterClass
            "Class switched to $className! Next class change unlocks in 30 days."
        } else {
            "Hero look updated!"
        }
        return Result.success(msg)
    }

    suspend fun changeHunterClass(newClassKey: String): Result<String> {
        val option = QuestGenerator.characterClasses.firstOrNull { it.key == newClassKey }
            ?: return Result.failure(IllegalArgumentException("Unknown Hunter class."))
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        if (profile.characterClass == option.key) {
            return Result.success("You are already ${option.name}.")
        }
        val now = System.currentTimeMillis()
        if (!QuestGenerator.canChangeClass(profile.lastClassChangeAtMs, now)) {
            return Result.failure(
                IllegalStateException(
                    "You can only change classes once every 30 days (${QuestGenerator.classChangeRemainingText(profile.lastClassChangeAtMs, now)})."
                )
            )
        }
        dao.upsertProfile(
            profile.copy(
                characterClass = option.key,
                hasChosenHero = true,
                lastClassChangeAtMs = now
            )
        )
        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()
        return Result.success("Switched class to ${option.name}! Next change unlocks in 30 days.")
    }

    suspend fun selectStarterHero(classOption: CharacterClassOption, bodyType: String = "BOY") {
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        dao.upsertProfile(
            profile.copy(
                characterClass = classOption.key,
                bodyType = bodyType.ifBlank { profile.bodyType },
                auraKey = classOption.defaultAura,
                hairStyle = classOption.defaultHairStyle,
                hairColorKey = classOption.defaultHairColor,
                hasChosenHero = true
            )
        )
        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()
    }

    suspend fun unlockOrEquipWeapon(weaponKey: String, coinCost: Int, minLevel: Int): String {
        val profile = dao.getProfileOnce() ?: return "Profile not ready"
        val unlocked = profile.unlockedGearCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()

        if (weaponKey in unlocked) {
            dao.upsertProfile(profile.copy(weaponKey = weaponKey))
            HunterCharacterWidgetProvider.requestUpdate(context)
            syncProfileToCloud()
            return "Equipped $weaponKey!"
        }
        if (profile.level < minLevel) {
            return "Reach Level $minLevel to forge this weapon."
        }
        if (profile.coins < coinCost) {
            return "Need ${coinCost - profile.coins} more Coins."
        }
        unlocked.add(weaponKey)
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins - coinCost,
                weaponKey = weaponKey,
                unlockedGearCsv = unlocked.joinToString(",")
            )
        )
        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()
        return "Forged & equipped $weaponKey!"
    }

    suspend fun updateWeeklyGoalDays(days: Int) {
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        dao.upsertProfile(profile.copy(weeklyGoalDays = days.coerceIn(1, 7)))
        syncProfileToCloud()
    }

    suspend fun allocateStatPoint(statType: String) {
        val profile = dao.getProfileOnce() ?: return
        if (profile.availableStatPoints <= 0) return
        val updated = when (statType) {
            "STR" -> profile.copy(strength = profile.strength + 1, availableStatPoints = profile.availableStatPoints - 1)
            "AGI" -> profile.copy(agility = profile.agility + 1, availableStatPoints = profile.availableStatPoints - 1)
            "VIT" -> profile.copy(vitality = profile.vitality + 1, availableStatPoints = profile.availableStatPoints - 1)
            "END" -> profile.copy(endurance = profile.endurance + 1, availableStatPoints = profile.availableStatPoints - 1)
            "PER" -> profile.copy(perception = profile.perception + 1, availableStatPoints = profile.availableStatPoints - 1)
            else -> profile
        }
        dao.upsertProfile(updated)
        syncProfileToCloud()
    }

    suspend fun unlockOrEquipTitle(title: String, coinCost: Int, minLevel: Int): String {
        val profile = dao.getProfileOnce() ?: return "Profile not ready"
        val unlocked = profile.unlockedTitlesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        if (title in unlocked) {
            dao.upsertProfile(profile.copy(equippedTitle = title))
            syncProfileToCloud()
            return "Equipped \"$title\"!"
        }
        if (profile.level < minLevel) {
            return "Requires Level $minLevel to unlock."
        }
        if (profile.coins < coinCost) {
            return "Need ${coinCost - profile.coins} more Coins."
        }
        unlocked.add(title)
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins - coinCost,
                equippedTitle = title,
                unlockedTitlesCsv = unlocked.joinToString(",")
            )
        )
        syncProfileToCloud()
        return "Unlocked & equipped \"$title\"!"
    }

    suspend fun incrementQuestProgress(quest: DailyQuestEntity, delta: Int): LevelUpResult? {
        if (quest.isCompleted) return null
        val newValue = (quest.currentValue + delta).coerceIn(0, quest.targetValue)
        val nowCompleted = newValue >= quest.targetValue
        dao.updateQuest(quest.copy(currentValue = newValue, isCompleted = nowCompleted))

        if (!nowCompleted) return null

        var levelUpResult = grantRewards(
            xpGain = quest.xpReward,
            coinGain = quest.coinReward,
            statType = quest.statType,
            statGain = quest.statReward
        )

        val today = QuestGenerator.todayDateKey()
        val systemQuests = dao.getQuestsForDateOnce(today).filter { !it.isCustom }
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        if (systemQuests.size >= 3 && systemQuests.all { it.isCompleted } && profile.lastBonusDate != today) {
            dao.upsertProfile(
                profile.copy(
                    streakDays = profile.streakDays + 1,
                    lastBonusDate = today
                )
            )
            val bonusLevelUp = grantRewards(
                xpGain = 100,
                coinGain = 50,
                statType = "PER",
                statGain = 1
            )
            if (bonusLevelUp != null) {
                levelUpResult = bonusLevelUp
            }
        }
        return levelUpResult
    }

    suspend fun undoQuestCompletion(quest: DailyQuestEntity) {
        val today = QuestGenerator.todayDateKey()
        if (quest.isCompleted) {
            dao.updateQuest(quest.copy(currentValue = 0, isCompleted = false))
            deductRewards(
                xpLoss = quest.xpReward,
                coinLoss = quest.coinReward,
                statType = quest.statType,
                statLoss = quest.statReward
            )
            val profile = dao.getProfileOnce() ?: HunterProfileEntity()
            if (!quest.isCustom && profile.lastBonusDate == today) {
                dao.upsertProfile(
                    profile.copy(
                        streakDays = (profile.streakDays - 1).coerceAtLeast(0),
                        lastBonusDate = ""
                    )
                )
                deductRewards(
                    xpLoss = 100,
                    coinLoss = 50,
                    statType = "PER",
                    statLoss = 1
                )
            }
        } else if (quest.currentValue > 0) {
            val stepSize = if (quest.unit == "steps") 1000 else 1
            val reverted = (quest.currentValue - stepSize).coerceAtLeast(0)
            dao.updateQuest(quest.copy(currentValue = reverted, isCompleted = false))
        }
    }

    suspend fun logWorkout(
        exerciseName: String,
        category: String,
        sets: Int,
        reps: Int,
        weightLbs: Int,
        durationMinutes: Int,
        notes: String,
        dateKey: String = QuestGenerator.todayDateKey()
    ): LevelUpResult? {
        val statType = QuestGenerator.workoutCategories.firstOrNull { it.first == category }?.second ?: "STR"
        val xpEarned = (50 + sets * 12 + durationMinutes * 2).coerceIn(50, 260)
        val coinsEarned = (20 + sets * 4 + durationMinutes / 3).coerceIn(20, 95)
        val statGain = if (durationMinutes >= 25 || sets >= 4) 2 else 1
        val weekKey = QuestGenerator.currentWeekKey()
        val estCalories = (durationMinutes * if ("Cardio" in category) 9 else 6)

        val entity = WorkoutLogEntity(
            exerciseName = exerciseName.trim(),
            category = category,
            sets = sets.coerceAtLeast(1),
            reps = reps.coerceAtLeast(1),
            weightLbs = weightLbs.coerceAtLeast(0),
            durationMinutes = durationMinutes.coerceAtLeast(5),
            notes = notes.trim(),
            xpEarned = xpEarned,
            coinsEarned = coinsEarned,
            statType = statType,
            statGain = statGain,
            dateKey = dateKey,
            weekKey = weekKey,
            sourceApp = "Manual Log",
            caloriesBurned = estCalories
        )
        val newId = dao.insertWorkout(entity)
        cloudRepo.pushWorkout(currentUserId, entity.copy(id = newId))

        return grantRewards(
            xpGain = xpEarned,
            coinGain = coinsEarned,
            statType = statType,
            statGain = statGain
        )
    }

    suspend fun deleteWorkout(workoutId: Long) {
        dao.deleteWorkoutById(workoutId)
        cloudRepo.deleteWorkout(currentUserId, workoutId)
        syncProfileToCloud()
    }

    // Life Goals (Quit Drinking / Sobriety & Mental Strength)
    suspend fun createLifeGoal(
        title: String,
        category: String,
        goalType: String,
        motivationNote: String,
        startingCleanDays: Int = 0
    ) {
        val days = startingCleanDays.coerceIn(0, 3650)
        val goal = LifeGoalEntity(
            title = title.trim().take(60),
            category = category.trim().ifBlank { "Sobriety" }.take(40),
            goalType = goalType.trim().ifBlank { "ABSTINENCE" }.take(30),
            motivationNote = motivationNote.trim().take(300),
            streakDays = days,
            bestStreakDays = days,
            totalCleanDays = days
        )
        val id = dao.upsertLifeGoal(goal)
        cloudRepo.pushLifeGoal(currentUserId, goal.copy(id = id))
    }

    suspend fun checkInLifeGoal(goal: LifeGoalEntity): LevelUpResult? {
        val today = QuestGenerator.todayDateKey()
        if (goal.lastCheckInDateKey == today) return null
        val newStreak = goal.streakDays + 1
        val updated = goal.copy(
            streakDays = newStreak,
            bestStreakDays = maxOf(goal.bestStreakDays, newStreak),
            totalCleanDays = goal.totalCleanDays + 1,
            lastCheckInDateKey = today
        )
        dao.upsertLifeGoal(updated)
        cloudRepo.pushLifeGoal(currentUserId, updated)
        return grantRewards(xpGain = 60, coinGain = 25, statType = "PER", statGain = 1)
    }

    suspend fun undoLifeGoalCheckIn(goal: LifeGoalEntity) {
        val today = QuestGenerator.todayDateKey()
        if (goal.lastCheckInDateKey != today) return
        val newStreak = (goal.streakDays - 1).coerceAtLeast(0)
        val updated = goal.copy(
            streakDays = newStreak,
            totalCleanDays = (goal.totalCleanDays - 1).coerceAtLeast(0),
            lastCheckInDateKey = ""
        )
        dao.upsertLifeGoal(updated)
        cloudRepo.pushLifeGoal(currentUserId, updated)
        deductRewards(xpLoss = 60, coinLoss = 25, statType = "PER", statLoss = 1)
    }

    suspend fun resistUrge(goal: LifeGoalEntity): LevelUpResult? {
        val updated = goal.copy(cravingsResisted = goal.cravingsResisted + 1)
        dao.upsertLifeGoal(updated)
        cloudRepo.pushLifeGoal(currentUserId, updated)
        return grantRewards(xpGain = 35, coinGain = 15, statType = "PER", statGain = 1)
    }

    suspend fun resetLifeGoalStreak(goal: LifeGoalEntity) {
        val today = QuestGenerator.todayDateKey()
        val updated = goal.copy(
            streakDays = 0,
            lastSlipDateKey = today,
            lastCheckInDateKey = ""
        )
        dao.upsertLifeGoal(updated)
        cloudRepo.pushLifeGoal(currentUserId, updated)
    }

    suspend fun deleteLifeGoal(goalId: Long) {
        dao.deleteLifeGoalById(goalId)
        cloudRepo.deleteLifeGoal(currentUserId, goalId)
    }

    private suspend fun grantRewards(
        xpGain: Int,
        coinGain: Int,
        statType: String,
        statGain: Int
    ): LevelUpResult? {
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        var level = profile.level
        var currentXp = profile.currentXp + xpGain
        var statPointsEarned = 0
        var bonusCoins = 0

        while (currentXp >= QuestGenerator.xpRequiredForLevel(level)) {
            currentXp -= QuestGenerator.xpRequiredForLevel(level)
            level += 1
            statPointsEarned += 3
            bonusCoins += 25
        }

        val updated = profile.copy(
            level = level,
            currentXp = currentXp,
            totalXp = profile.totalXp + xpGain,
            weeklyXp = profile.weeklyXp + xpGain,
            coins = profile.coins + coinGain + bonusCoins,
            availableStatPoints = profile.availableStatPoints + statPointsEarned,
            strength = profile.strength + if (statType == "STR") statGain else 0,
            agility = profile.agility + if (statType == "AGI") statGain else 0,
            vitality = profile.vitality + if (statType == "VIT") statGain else 0,
            endurance = profile.endurance + if (statType == "END") statGain else 0,
            perception = profile.perception + if (statType == "PER") statGain else 0
        )
        dao.upsertProfile(updated)
        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()

        return if (statPointsEarned > 0) {
            LevelUpResult(
                newLevel = level,
                newRank = QuestGenerator.rankForLevel(level),
                statPointsGained = statPointsEarned,
                bonusCoins = bonusCoins
            )
        } else {
            null
        }
    }

    private suspend fun deductRewards(
        xpLoss: Int,
        coinLoss: Int,
        statType: String,
        statLoss: Int
    ) {
        val profile = dao.getProfileOnce() ?: return
        var level = profile.level
        var currentXp = profile.currentXp - xpLoss
        var statPointsRefund = 0
        var bonusCoinsRefund = 0

        while (currentXp < 0 && level > 1) {
            level -= 1
            currentXp += QuestGenerator.xpRequiredForLevel(level)
            statPointsRefund += 3
            bonusCoinsRefund += 25
        }

        val updated = profile.copy(
            level = level.coerceAtLeast(1),
            currentXp = currentXp.coerceAtLeast(0),
            totalXp = (profile.totalXp - xpLoss).coerceAtLeast(0),
            weeklyXp = (profile.weeklyXp - xpLoss).coerceAtLeast(0),
            coins = (profile.coins - coinLoss - bonusCoinsRefund).coerceAtLeast(0),
            availableStatPoints = (profile.availableStatPoints - statPointsRefund).coerceAtLeast(0),
            strength = (profile.strength - if (statType == "STR") statLoss else 0).coerceAtLeast(1),
            agility = (profile.agility - if (statType == "AGI") statLoss else 0).coerceAtLeast(1),
            vitality = (profile.vitality - if (statType == "VIT") statLoss else 0).coerceAtLeast(1),
            endurance = (profile.endurance - if (statType == "END") statLoss else 0).coerceAtLeast(1),
            perception = (profile.perception - if (statType == "PER") statLoss else 0).coerceAtLeast(1)
        )
        dao.upsertProfile(updated)
        HunterCharacterWidgetProvider.requestUpdate(context)
        syncProfileToCloud()
    }

    // Duel & Group Chat + Emotes
    fun canonicalDuelChannelId(otherUid: String): String =
        cloudRepo.canonicalDuelChannelId(currentUserId, otherUid)

    fun observeDuelMessages(otherUid: String): Flow<List<CloudSocialMessage>> {
        if (otherUid.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return cloudRepo.observeDuelMessages(canonicalDuelChannelId(otherUid), currentUserId)
    }

    suspend fun sendDuelMessage(
        recipientUid: String,
        text: String,
        messageType: String,
        emoteKey: String = ""
    ): Result<Unit> {
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        return cloudRepo.sendDuelMessageOrEmote(
            senderUid = currentUserId,
            senderName = profile.hunterName,
            recipientUid = recipientUid,
            text = text,
            messageType = messageType,
            emoteKey = emoteKey
        )
    }

    fun observeGroupMessages(groupId: String): Flow<List<CloudSocialMessage>> =
        cloudRepo.observeGroupMessages(groupId, currentUserId)

    suspend fun sendGroupMessage(
        group: CloudHunterGroup,
        text: String,
        messageType: String,
        emoteKey: String = ""
    ): Result<Unit> {
        val profile = dao.getProfileOnce() ?: HunterProfileEntity()
        return cloudRepo.sendGroupMessage(
            group = group,
            senderUid = currentUserId,
            senderName = profile.hunterName,
            text = text,
            messageType = messageType,
            emoteKey = emoteKey
        )
    }

    // Friends, Mutual Invites, Groups & Competitions
    suspend fun generateMyHunterSyncCode(): String {
        var profile = dao.getProfileOnce() ?: HunterProfileEntity()
        if (profile.myFriendCode.isBlank()) {
            val generated = QuestGenerator.generateShortCode("SF", 7)
            profile = profile.copy(myFriendCode = generated)
            dao.upsertProfile(profile)
            syncProfileToCloud()
        }
        return profile.myFriendCode
    }

    fun decodeHunterSyncCode(rawCode: String): DecodedHunterProfile? {
        return try {
            val cleaned = rawCode.trim()
            val payload = if (cleaned.startsWith("SOLOFIT1:")) cleaned.removePrefix("SOLOFIT1:") else cleaned
            val jsonStr = String(Base64.decode(payload, Base64.DEFAULT), Charsets.UTF_8)
            val json = JSONObject(jsonStr)
            DecodedHunterProfile(
                name = json.optString("n", "Friend Hunter").take(24),
                level = json.optInt("l", 1).coerceAtLeast(1),
                rank = json.optString("r", "E"),
                weeklyXp = json.optInt("w", 0).coerceAtLeast(0),
                totalXp = json.optInt("t", 0).coerceAtLeast(0),
                streakDays = json.optInt("s", 0).coerceAtLeast(0),
                weeklyWorkouts = json.optInt("wk", 0).coerceAtLeast(0),
                questsCompleted = json.optInt("q", 0).coerceAtLeast(0),
                characterClass = json.optString("cc", "VALKYRIE"),
                auraKey = json.optString("ak", "VIOLET"),
                hairStyle = json.optString("hs", "TWINTAILS"),
                hairColorKey = json.optString("hc", "SILVER"),
                skinToneKey = json.optString("st", "FAIR"),
                weaponKey = json.optString("wp", "DAGGERS"),
                uid = json.optString("u", "").trim()
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun addOrUpdateRivalFromCode(rawCode: String, relationshipTag: String, pinAsMainRival: Boolean): Result<String> {
        val cleaned = rawCode.trim()
        if (cleaned.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your friend's code first."))
        }

        val normalizedShortCode = cleaned.uppercase(Locale.US)
        val isShortCode = !cleaned.startsWith("SOLOFIT1:") && normalizedShortCode.matches(Regex("^[A-Z0-9_\\-]+$"))

        var decoded: DecodedHunterProfile? = null
        var targetUid = ""

        if (isShortCode) {
            val uidResult = cloudRepo.lookupUidByFriendCode(normalizedShortCode)
            if (uidResult.isFailure) {
                return Result.failure(IllegalStateException("Could not verify friend code right now. Check connection and try again."))
            }
            targetUid = uidResult.getOrNull().orEmpty()
            if (targetUid.isBlank()) {
                return Result.failure(IllegalArgumentException("Friend code \"$normalizedShortCode\" not found. Ask your friend to copy their code from Settings."))
            }
        } else {
            decoded = decodeHunterSyncCode(cleaned)
                ?: return Result.failure(IllegalArgumentException("Invalid Friend Code. Ask your friend to tap 'Copy My Code' in Settings."))
            targetUid = decoded.uid
        }

        if (targetUid == currentUserId) {
            return Result.failure(IllegalArgumentException("That is your own Friend Code!"))
        }

        val liveCard = if (targetUid.isNotBlank()) {
            cloudRepo.fetchLiveHunterCard(targetUid).getOrNull()
        } else {
            null
        }

        if (isShortCode && liveCard == null) {
            return Result.failure(IllegalArgumentException("Friend profile is not synced yet. Ask your friend to open SoloFit once."))
        }

        val effectiveName = liveCard?.hunterName?.ifBlank { decoded?.name ?: "Friend" } ?: (decoded?.name ?: "Friend")
        val effectiveLevel = liveCard?.level?.toInt()?.coerceAtLeast(1) ?: (decoded?.level ?: 1)
        val effectiveRank = liveCard?.rank?.ifBlank { QuestGenerator.rankForLevel(effectiveLevel) }
            ?: (decoded?.rank ?: QuestGenerator.rankForLevel(effectiveLevel))
        val effectiveWeeklyXp = liveCard?.weeklyXp?.toInt()?.coerceAtLeast(0) ?: (decoded?.weeklyXp ?: 0)
        val effectiveTotalXp = liveCard?.totalXp?.toInt()?.coerceAtLeast(0) ?: (decoded?.totalXp ?: 0)
        val effectiveStreak = liveCard?.streakDays?.toInt()?.coerceAtLeast(0) ?: (decoded?.streakDays ?: 0)
        val effectiveWorkouts = liveCard?.weeklyWorkouts?.toInt()?.coerceAtLeast(0) ?: (decoded?.weeklyWorkouts ?: 0)
        val effectiveTodaySteps = liveCard?.todaySteps?.toInt()?.coerceAtLeast(0) ?: 0
        val effectiveWeeklySteps = liveCard?.weeklySteps?.toInt()?.coerceAtLeast(0) ?: effectiveTodaySteps

        val existingRival = if (targetUid.isNotBlank()) {
            dao.getAllRivalsOnce().firstOrNull { it.rivalUid == targetUid }
        } else {
            null
        }

        val rival = RivalEntity(
            id = existingRival?.id ?: 0L,
            name = effectiveName,
            relationshipTag = relationshipTag.ifBlank { "Friend" },
            hunterCode = if (isShortCode) normalizedShortCode else cleaned,
            rivalUid = targetUid,
            level = effectiveLevel,
            rank = effectiveRank,
            weeklyXp = effectiveWeeklyXp,
            totalXp = effectiveTotalXp,
            streakDays = effectiveStreak,
            weeklyWorkouts = effectiveWorkouts,
            todaySteps = effectiveTodaySteps,
            weeklySteps = effectiveWeeklySteps,
            questsCompleted = decoded?.questsCompleted ?: (existingRival?.questsCompleted ?: 0),
            challengeGoalXp = ((effectiveWeeklyXp / 500) + 2) * 500,
            isPinned = pinAsMainRival || (existingRival?.isPinned == true),
            characterClass = liveCard?.characterClass?.ifBlank { decoded?.characterClass ?: "VALKYRIE" }
                ?: (decoded?.characterClass ?: "VALKYRIE"),
            bodyType = liveCard?.bodyType?.ifBlank { "GIRL" } ?: "GIRL",
            headgearKey = liveCard?.headgearKey?.ifBlank { "NONE" } ?: "NONE",
            auraKey = liveCard?.auraKey?.ifBlank { decoded?.auraKey ?: "VIOLET" } ?: (decoded?.auraKey ?: "VIOLET"),
            hairStyle = liveCard?.hairStyle?.ifBlank { decoded?.hairStyle ?: "TWINTAILS" }
                ?: (decoded?.hairStyle ?: "TWINTAILS"),
            hairColorKey = liveCard?.hairColorKey?.ifBlank { decoded?.hairColorKey ?: "SILVER" }
                ?: (decoded?.hairColorKey ?: "SILVER"),
            skinToneKey = liveCard?.skinToneKey?.ifBlank { decoded?.skinToneKey ?: "FAIR" }
                ?: (decoded?.skinToneKey ?: "FAIR"),
            weaponKey = liveCard?.weaponKey?.ifBlank { decoded?.weaponKey ?: "DAGGERS" }
                ?: (decoded?.weaponKey ?: "DAGGERS")
        )

        val insertedId = dao.upsertRival(rival)
        val finalId = if (rival.id > 0L) rival.id else insertedId
        val savedRival = rival.copy(id = finalId)
        if (pinAsMainRival) {
            dao.setPinnedRival(finalId)
        }
        cloudRepo.pushRival(currentUserId, savedRival)

        var mutualNotice = ""
        if (targetUid.isNotBlank()) {
            val myProfile = dao.getProfileOnce() ?: HunterProfileEntity()
            val reqResult = cloudRepo.sendFriendRequest(currentUserId, targetUid, myProfile)
            if (reqResult.isSuccess) {
                mutualNotice = " & sent friend invite to their account!"
            }
        }
        return Result.success("Added $effectiveName (Lv.$effectiveLevel Rank $effectiveRank)$mutualNotice")
    }

    suspend fun acceptFriendRequest(request: CloudFriendRequest): Result<String> {
        val respondResult = cloudRepo.respondToFriendRequest(request.id, accept = true)
        if (respondResult.isFailure) {
            return Result.failure(respondResult.exceptionOrNull() ?: IllegalStateException("Failed to accept request."))
        }

        val card = cloudRepo.fetchLiveHunterCard(request.senderUid).getOrNull()
        val effectiveName = card?.hunterName?.ifBlank { request.senderName } ?: request.senderName
        val effectiveLevel = card?.level?.toInt()?.coerceAtLeast(1) ?: request.senderLevel.toInt().coerceAtLeast(1)
        val effectiveRank = card?.rank?.ifBlank { request.senderRank } ?: request.senderRank
        val existingRival = dao.getAllRivalsOnce().firstOrNull { it.rivalUid == request.senderUid }

        val rival = RivalEntity(
            id = existingRival?.id ?: 0L,
            name = effectiveName,
            relationshipTag = "Friend",
            hunterCode = card?.friendCode?.ifBlank { request.senderFriendCode } ?: request.senderFriendCode,
            rivalUid = request.senderUid,
            level = effectiveLevel,
            rank = effectiveRank,
            weeklyXp = card?.weeklyXp?.toInt()?.coerceAtLeast(0) ?: 0,
            totalXp = card?.totalXp?.toInt()?.coerceAtLeast(0) ?: 0,
            streakDays = card?.streakDays?.toInt()?.coerceAtLeast(0) ?: 0,
            weeklyWorkouts = card?.weeklyWorkouts?.toInt()?.coerceAtLeast(0) ?: 0,
            todaySteps = card?.todaySteps?.toInt()?.coerceAtLeast(0) ?: 0,
            weeklySteps = card?.weeklySteps?.toInt()?.coerceAtLeast(0) ?: 0,
            challengeGoalXp = (((card?.weeklyXp?.toInt() ?: 0) / 500) + 2) * 500,
            isPinned = existingRival?.isPinned ?: (dao.getAllRivalsOnce().isEmpty()),
            characterClass = card?.characterClass?.ifBlank { request.senderCharacterClass } ?: request.senderCharacterClass,
            bodyType = card?.bodyType?.ifBlank { "BOY" } ?: "BOY",
            headgearKey = card?.headgearKey?.ifBlank { "NONE" } ?: "NONE",
            auraKey = card?.auraKey?.ifBlank { request.senderAuraKey } ?: request.senderAuraKey,
            hairStyle = card?.hairStyle ?: "SPIKED",
            hairColorKey = card?.hairColorKey ?: "MIDNIGHT",
            skinToneKey = card?.skinToneKey ?: "FAIR",
            weaponKey = card?.weaponKey ?: "FISTS"
        )
        val insertedId = dao.upsertRival(rival)
        val finalId = if (rival.id > 0L) rival.id else insertedId
        cloudRepo.pushRival(currentUserId, rival.copy(id = finalId))
        return Result.success("Connected with $effectiveName! Both accounts are now linked.")
    }

    suspend fun declineFriendRequest(request: CloudFriendRequest): Result<Unit> {
        return cloudRepo.respondToFriendRequest(request.id, accept = false)
    }

    suspend fun createGroup(
        name: String,
        description: String,
        invitedFriendUids: List<String>
    ): Result<CloudHunterGroup> {
        return cloudRepo.createGroup(currentUserId, name, description, invitedFriendUids)
    }

    suspend fun joinGroupByCode(code: String): Result<String> {
        return cloudRepo.joinGroupByInviteCode(currentUserId, code)
    }

    suspend fun leaveGroup(group: CloudHunterGroup): Result<String> {
        return cloudRepo.leaveGroup(currentUserId, group)
    }

    suspend fun createCompetition(
        title: String,
        metric: CompetitionMetric,
        timeframe: CompetitionTimeframe,
        targetValue: Long,
        groupId: String,
        groupName: String,
        invitedMemberUids: List<String>
    ): Result<CloudCompetition> {
        return cloudRepo.createCompetition(
            creatorUid = currentUserId,
            title = title,
            metric = metric,
            timeframe = timeframe,
            targetValue = targetValue,
            groupId = groupId,
            groupName = groupName,
            invitedMemberUids = invitedMemberUids
        )
    }

    suspend fun joinCompetitionByCode(code: String): Result<String> {
        return cloudRepo.joinCompetitionByInviteCode(currentUserId, code)
    }

    suspend fun completeOrLeaveCompetition(comp: CloudCompetition): Result<String> {
        return cloudRepo.completeOrLeaveCompetition(currentUserId, comp)
    }

    suspend fun fetchCardsForUids(uids: List<String>): Map<String, PublicHunterCard> {
        return cloudRepo.fetchCardsForUids(uids)
    }

    suspend fun addManualRival(
        name: String,
        relationshipTag: String,
        level: Int,
        weeklyXp: Int,
        weeklyWorkouts: Int,
        streakDays: Int,
        challengeGoalXp: Int,
        pinAsMainRival: Boolean,
        characterClass: String = "VALKYRIE",
        auraKey: String = "VIOLET",
        hairStyle: String = "TWINTAILS",
        hairColorKey: String = "SILVER"
    ) {
        val safeLevel = level.coerceAtLeast(1)
        val rival = RivalEntity(
            name = name.trim().take(24),
            relationshipTag = relationshipTag.trim().ifBlank { "Friend" },
            level = safeLevel,
            rank = QuestGenerator.rankForLevel(safeLevel),
            weeklyXp = weeklyXp.coerceAtLeast(0),
            totalXp = weeklyXp.coerceAtLeast(0) + safeLevel * 120,
            streakDays = streakDays.coerceAtLeast(0),
            weeklyWorkouts = weeklyWorkouts.coerceAtLeast(0),
            questsCompleted = 0,
            challengeGoalXp = challengeGoalXp.coerceIn(300, 10000),
            isPinned = pinAsMainRival,
            characterClass = characterClass,
            auraKey = auraKey,
            hairStyle = hairStyle,
            hairColorKey = hairColorKey
        )
        val rivalId = dao.upsertRival(rival)
        val saved = rival.copy(id = rivalId)
        if (pinAsMainRival) {
            dao.setPinnedRival(rivalId)
        }
        cloudRepo.pushRival(currentUserId, saved)
    }

    suspend fun updateRivalProgress(rival: RivalEntity, weeklyXp: Int, weeklyWorkouts: Int, streakDays: Int, challengeGoalXp: Int) {
        val updated = rival.copy(
            weeklyXp = weeklyXp.coerceAtLeast(0),
            weeklyWorkouts = weeklyWorkouts.coerceAtLeast(0),
            streakDays = streakDays.coerceAtLeast(0),
            challengeGoalXp = challengeGoalXp.coerceIn(300, 10000),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertRival(updated)
        cloudRepo.pushRival(currentUserId, updated)
    }

    suspend fun refreshLiveRivalsFromCloud(): Int {
        val rivals = dao.getAllRivalsOnce()
        var refreshed = 0
        for (rival in rivals) {
            if (rival.rivalUid.isBlank()) continue
            val card = cloudRepo.fetchLiveHunterCard(rival.rivalUid).getOrNull() ?: continue
            val updated = rival.copy(
                name = card.hunterName.ifBlank { rival.name },
                level = card.level.toInt().coerceAtLeast(1),
                rank = card.rank.ifBlank { QuestGenerator.rankForLevel(card.level.toInt().coerceAtLeast(1)) },
                weeklyXp = card.weeklyXp.toInt().coerceAtLeast(0),
                totalXp = card.totalXp.toInt().coerceAtLeast(0),
                streakDays = card.streakDays.toInt().coerceAtLeast(0),
                weeklyWorkouts = card.weeklyWorkouts.toInt().coerceAtLeast(0),
                todaySteps = card.todaySteps.toInt().coerceAtLeast(0),
                weeklySteps = card.weeklySteps.toInt().coerceAtLeast(0),
                characterClass = card.characterClass.ifBlank { rival.characterClass },
                bodyType = card.bodyType.ifBlank { rival.bodyType },
                headgearKey = card.headgearKey.ifBlank { rival.headgearKey },
                auraKey = card.auraKey.ifBlank { rival.auraKey },
                hairStyle = card.hairStyle.ifBlank { rival.hairStyle },
                hairColorKey = card.hairColorKey.ifBlank { rival.hairColorKey },
                skinToneKey = card.skinToneKey.ifBlank { rival.skinToneKey },
                weaponKey = card.weaponKey.ifBlank { rival.weaponKey },
                updatedAt = System.currentTimeMillis()
            )
            dao.upsertRival(updated)
            cloudRepo.pushRival(currentUserId, updated)
            refreshed++
        }
        return refreshed
    }

    suspend fun pinRival(rivalId: Long) {
        dao.setPinnedRival(rivalId)
        dao.getAllRivalsOnce().forEach { cloudRepo.pushRival(currentUserId, it) }
    }

    suspend fun deleteRival(rivalId: Long) {
        dao.deleteRivalById(rivalId)
        cloudRepo.deleteRival(currentUserId, rivalId)
    }

    companion object {
        const val DEFAULT_RELEASES_URL = "https://aistudio.google.com"
    }
}
