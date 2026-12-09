package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.health.HealthConnectAvailability
import com.example.data.health.StepSyncResult
import com.example.data.local.DailyQuestEntity
import com.example.data.local.HunterProfileEntity
import com.example.data.local.LifeGoalEntity
import com.example.data.local.RivalEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.quest.CompetitionMetric
import com.example.data.quest.CompetitionTimeframe
import com.example.data.quest.LeaderEmoteOption
import com.example.data.quest.QuestGenerator
import com.example.data.quest.SubTaskItem
import com.example.data.remote.CloudCompetition
import com.example.data.remote.CloudFriendRequest
import com.example.data.remote.CloudHunterGroup
import com.example.data.remote.CloudSocialMessage
import com.example.data.remote.CloudSyncUiState
import com.example.data.remote.CompetitionStanding
import com.example.data.remote.CompetitionWithStandings
import com.example.data.remote.GroupWithMembers
import com.example.data.remote.HunterCloudProfile
import com.example.data.remote.PublicHunterCard
import com.example.data.repository.LevelUpResult
import com.example.data.repository.SoloFitRepository
import com.example.util.NotificationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "SoloFitViewModel"

data class FloatingRewardEvent(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val accentColorKey: String = "CYAN"
)

data class SoloFitUiState(
    val isReady: Boolean = false,
    val profile: HunterProfileEntity = HunterProfileEntity(),
    val todayQuests: List<DailyQuestEntity> = emptyList(),
    val weekWorkouts: List<WorkoutLogEntity> = emptyList(),
    val lifeGoals: List<LifeGoalEntity> = emptyList(),
    val rivals: List<RivalEntity> = emptyList(),
    val stepSyncState: StepSyncResult = StepSyncResult(
        availability = HealthConnectAvailability.AVAILABLE,
        hasPermission = false
    ),
    val selectedDateKey: String = QuestGenerator.todayDateKey(),
    val notificationsEnabled: Boolean = true,
    val autoHealthSync: Boolean = true,
    val customUpdateUrl: String = SoloFitRepository.DEFAULT_RELEASES_URL
)

class SoloFitViewModel(
    private val appContext: Context,
    private val repository: SoloFitRepository
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(QuestGenerator.todayDateKey())
    private val _isReady = MutableStateFlow(false)
    private val _stepSyncState = MutableStateFlow(
        StepSyncResult(
            availability = repository.healthConnectManager.checkAvailability(),
            hasPermission = false,
            fitbitInstalled = repository.healthConnectManager.isPackageInstalled("com.fitbit.FitbitMobile"),
            samsungHealthInstalled = repository.healthConnectManager.isPackageInstalled("com.sec.android.app.shealth")
        )
    )

    private val _levelUpEvent = MutableStateFlow<LevelUpResult?>(null)
    val levelUpEvent: StateFlow<LevelUpResult?> = _levelUpEvent.asStateFlow()

    private val _systemMessage = MutableStateFlow<String?>(null)
    val systemMessage: StateFlow<String?> = _systemMessage.asStateFlow()

    private val _floatingReward = MutableStateFlow<FloatingRewardEvent?>(null)
    val floatingReward: StateFlow<FloatingRewardEvent?> = _floatingReward.asStateFlow()

    private val _mySyncCode = MutableStateFlow("")
    val mySyncCode: StateFlow<String> = _mySyncCode.asStateFlow()

    val currentUserId: String = repository.currentUserId

    private val _memberCards = MutableStateFlow<Map<String, PublicHunterCard>>(emptyMap())
    private val seenChannelUpdates = mutableMapOf<String, Long>()
    private var initialChannelsLoaded = false

    val incomingFriendRequests: StateFlow<List<CloudFriendRequest>> =
        repository.incomingFriendRequestsFlow
            .map { list -> list.filter { it.status == "PENDING" } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val requiredHealthPermissions: Set<String> = repository.healthConnectManager.requiredPermissions

    val cloudSyncState: StateFlow<CloudSyncUiState<HunterCloudProfile?>> =
        repository.cloudProfileFlow
            .map<HunterCloudProfile?, CloudSyncUiState<HunterCloudProfile?>> { CloudSyncUiState.Success(it) }
            .catch { exception ->
                val root = generateSequence(exception) { it.cause }
                    .firstOrNull { it is FirebaseFirestoreException }
                    ?: exception
                if (root is CancellationException) throw root
                Log.e(TAG, "Cloud sync stream error", root)
                emit(CloudSyncUiState.Error(root.localizedMessage ?: "Cloud sync unavailable"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudSyncUiState.Loading
            )

    private val settingsTupleFlow = combine(
        repository.notificationsEnabledFlow,
        repository.autoHealthSyncFlow,
        repository.customUpdateUrlFlow
    ) { notif, autoSync, updateUrl -> Triple(notif, autoSync, updateUrl) }

    val uiState: StateFlow<SoloFitUiState> = combine(
        repository.profileFlow,
        repository.todayQuestsFlow,
        repository.weekWorkoutsFlow,
        repository.lifeGoalsFlow,
        repository.rivalsFlow,
        _selectedDateKey,
        _isReady,
        _stepSyncState,
        settingsTupleFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val settings = values[8] as Triple<Boolean, Boolean, String>
        SoloFitUiState(
            isReady = values[6] as Boolean,
            profile = values[0] as HunterProfileEntity,
            todayQuests = values[1] as List<DailyQuestEntity>,
            weekWorkouts = values[2] as List<WorkoutLogEntity>,
            lifeGoals = values[3] as List<LifeGoalEntity>,
            rivals = values[4] as List<RivalEntity>,
            stepSyncState = values[7] as StepSyncResult,
            selectedDateKey = values[5] as String,
            notificationsEnabled = settings.first,
            autoHealthSync = settings.second,
            customUpdateUrl = settings.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SoloFitUiState()
    )

    val groupsWithMembers: StateFlow<List<GroupWithMembers>> = combine(
        repository.groupsFlow,
        repository.profileFlow,
        repository.weekWorkoutsFlow,
        _memberCards
    ) { groups, profile, weekWorkouts, cards ->
        val selfCard = buildSelfCard(profile, weekWorkouts.size)
        groups.map { group ->
            val members = group.memberUids.mapNotNull { uid ->
                if (uid == currentUserId) selfCard else cards[uid]
            }.sortedByDescending { it.weeklyXp }
            GroupWithMembers(group = group, members = members)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val competitionsWithStandings: StateFlow<List<CompetitionWithStandings>> = combine(
        repository.competitionsFlow,
        repository.profileFlow,
        repository.weekWorkoutsFlow,
        _memberCards
    ) { comps, profile, weekWorkouts, cards ->
        val selfCard = buildSelfCard(profile, weekWorkouts.size)
        comps.map { comp ->
            val metric = CompetitionMetric.fromKey(comp.metricType)
            val timeframe = CompetitionTimeframe.fromKey(comp.timeframe)
            val standings = comp.memberUids.mapNotNull { uid ->
                val card = if (uid == currentUserId) selfCard else cards[uid]
                card?.let { c ->
                    val score = when (metric) {
                        CompetitionMetric.MOST_STEPS -> when (timeframe) {
                            CompetitionTimeframe.DAILY -> c.todaySteps
                            CompetitionTimeframe.WEEKLY, CompetitionTimeframe.MONTHLY -> maxOf(c.weeklySteps, c.todaySteps)
                        }
                        CompetitionMetric.MOST_XP -> when (timeframe) {
                            CompetitionTimeframe.MONTHLY -> c.totalXp
                            CompetitionTimeframe.DAILY, CompetitionTimeframe.WEEKLY -> c.weeklyXp
                        }
                        CompetitionMetric.MOST_WORKOUTS -> c.weeklyWorkouts
                        CompetitionMetric.LONGEST_STREAK -> c.streakDays
                    }
                    CompetitionStanding(
                        userId = uid,
                        hunterName = if (uid == currentUserId) "${c.hunterName} (You)" else c.hunterName,
                        level = c.level.toInt().coerceAtLeast(1),
                        rank = c.rank.ifBlank { QuestGenerator.rankForLevel(c.level.toInt().coerceAtLeast(1)) },
                        score = score,
                        characterClass = c.characterClass,
                        bodyType = c.bodyType,
                        headgearKey = c.headgearKey,
                        auraKey = c.auraKey,
                        hairStyle = c.hairStyle,
                        hairColorKey = c.hairColorKey,
                        skinToneKey = c.skinToneKey,
                        weaponKey = c.weaponKey,
                        isSelf = uid == currentUserId
                    )
                }
            }.sortedByDescending { it.score }
            CompetitionWithStandings(competition = comp, standings = standings)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.ensureDailyInitialization()
            }
            if (repository.autoHealthSyncFlow.first()) {
                syncHealthConnectSteps(silent = true)
            }
            withContext(Dispatchers.IO) {
                repository.refreshLiveRivalsFromCloud()
                _mySyncCode.value = repository.generateMyHunterSyncCode()
            }
            _isReady.value = true
        }

        viewModelScope.launch {
            combine(repository.groupsFlow, repository.competitionsFlow) { groups, comps ->
                (groups.flatMap { it.memberUids } + comps.flatMap { it.memberUids })
                    .filter { it.isNotBlank() && it != currentUserId }
                    .distinct()
            }.collectLatest { uids ->
                if (uids.isNotEmpty()) {
                    val fetched = repository.fetchCardsForUids(uids)
                    _memberCards.value = _memberCards.value + fetched
                }
            }
        }

        // Real-time listener for incoming Duel Chat & Leader Emotes -> system notification!
        viewModelScope.launch {
            repository.incomingDuelChannelsFlow.collectLatest { channels ->
                val notificationsEnabled = repository.notificationsEnabledFlow.first()
                if (!initialChannelsLoaded) {
                    channels.forEach { ch ->
                        seenChannelUpdates[ch.id] = ch.updatedAt?.seconds ?: 0L
                    }
                    initialChannelsLoaded = true
                } else {
                    channels.forEach { ch ->
                        val ts = ch.updatedAt?.seconds ?: 0L
                        val prevTs = seenChannelUpdates[ch.id] ?: 0L
                        if (ts > prevTs && ch.lastSenderUid.isNotBlank() && ch.lastSenderUid != currentUserId) {
                            seenChannelUpdates[ch.id] = ts
                            if (notificationsEnabled) {
                                val title = when (ch.lastType) {
                                    "EMOTE" -> "${ch.lastSenderName} flexed the Lead!"
                                    "TRASH_TALK" -> "${ch.lastSenderName} called you out!"
                                    "MOTIVATE" -> "${ch.lastSenderName} sent hype!"
                                    else -> "Message from ${ch.lastSenderName}"
                                }
                                NotificationHelper.showSocialAlert(
                                    context = appContext,
                                    title = title,
                                    body = ch.lastMessage,
                                    notificationId = ch.id.hashCode()
                                )
                            }
                            emitFloatingReward("${ch.lastSenderName}: ${ch.lastMessage}", "GOLD")
                        }
                    }
                }
            }
        }
    }

    private fun buildSelfCard(profile: HunterProfileEntity, weeklyWorkouts: Int): PublicHunterCard {
        return PublicHunterCard(
            userId = currentUserId,
            hunterName = profile.hunterName,
            level = profile.level.toLong(),
            rank = QuestGenerator.rankForLevel(profile.level),
            weeklyXp = profile.weeklyXp.toLong(),
            totalXp = profile.totalXp.toLong(),
            streakDays = profile.streakDays.toLong(),
            weeklyWorkouts = weeklyWorkouts.toLong(),
            todaySteps = profile.todaySteps.toLong(),
            weeklySteps = maxOf(profile.weeklySteps, profile.todaySteps).toLong(),
            friendCode = profile.myFriendCode,
            characterClass = profile.characterClass,
            bodyType = profile.bodyType,
            headgearKey = profile.headgearKey,
            auraKey = profile.auraKey,
            hairStyle = profile.hairStyle,
            hairColorKey = profile.hairColorKey,
            skinToneKey = profile.skinToneKey,
            weaponKey = profile.weaponKey
        )
    }

    fun syncHealthConnectSteps(silent: Boolean = false) {
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                repository.syncHealthConnectAll()
            }
            _stepSyncState.value = outcome.syncResult
            if (outcome.importedWorkoutsCount > 0 && uiState.value.notificationsEnabled) {
                NotificationHelper.showHealthSyncAlert(
                    context = appContext,
                    title = "Synced ${outcome.importedWorkoutsCount} Watch Workout(s)!",
                    body = outcome.importedWorkoutNames.joinToString(", ")
                )
            }
            if (!silent) {
                when {
                    outcome.syncResult.errorMessage != null -> {
                        _systemMessage.value = outcome.syncResult.errorMessage
                    }
                    !outcome.syncResult.hasPermission -> {
                        _systemMessage.value = "Grant Health Connect access to auto-sync Fitbit & Samsung Health."
                    }
                    outcome.importedWorkoutsCount > 0 -> {
                        emitFloatingReward("+${outcome.importedWorkoutsCount} WATCH WORKOUT SYNCED!", "EMERALD")
                        _systemMessage.value = "Synced ${outcome.syncResult.todaySteps} steps & imported ${outcome.importedWorkoutsCount} workout(s): ${outcome.importedWorkoutNames.first()}"
                    }
                    outcome.xpGained > 0 -> {
                        emitFloatingReward("+${outcome.xpGained} XP • +${outcome.coinsGained} COINS (STEPS!)", "EMERALD")
                        _systemMessage.value = "Synced ${outcome.syncResult.todaySteps} steps! +${outcome.xpGained} XP & +${outcome.coinsGained} Coins"
                    }
                    else -> {
                        _systemMessage.value = "Synced ${outcome.syncResult.todaySteps} steps & health metrics."
                    }
                }
            } else if (outcome.importedWorkoutsCount > 0) {
                emitFloatingReward("+${outcome.importedWorkoutsCount} WATCH WORKOUT AUTO-SYNCED!", "EMERALD")
            } else if (outcome.xpGained > 0) {
                emitFloatingReward("+${outcome.xpGained} XP FROM STEPS!", "EMERALD")
            }
            if (outcome.levelUp != null) {
                _levelUpEvent.value = outcome.levelUp
            }
            refreshSyncCode()
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    fun setAutoHealthSync(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoHealthSync(enabled) }
    }

    fun setCustomUpdateUrl(url: String) {
        viewModelScope.launch {
            repository.setCustomUpdateUrl(url)
            _systemMessage.value = "Update link saved!"
        }
    }

    fun openHealthConnectSettings() {
        repository.healthConnectManager.openHealthConnectSettings()
    }

    fun openHealthConnectStore() {
        repository.healthConnectManager.openHealthConnectStoreListing()
    }

    fun dismissLevelUp() {
        _levelUpEvent.value = null
    }

    fun clearSystemMessage() {
        _systemMessage.value = null
    }

    fun clearFloatingReward() {
        _floatingReward.value = null
    }

    fun showMessage(message: String) {
        _systemMessage.value = message
    }

    private fun emitFloatingReward(text: String, accentColorKey: String = "CYAN") {
        _floatingReward.value = FloatingRewardEvent(
            id = System.nanoTime(),
            text = text,
            accentColorKey = accentColorKey
        )
    }

    fun selectWeekDay(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun updateHunterName(name: String) {
        viewModelScope.launch {
            repository.updateHunterName(name)
            refreshSyncCode()
            _systemMessage.value = "Hunter profile updated."
        }
    }

    fun updateCharacterAppearance(
        characterClass: String,
        bodyType: String,
        headgearKey: String,
        auraKey: String,
        hairStyle: String,
        hairColorKey: String,
        skinToneKey: String
    ) {
        viewModelScope.launch {
            val result = repository.updateCharacterAppearance(
                characterClass = characterClass,
                bodyType = bodyType,
                headgearKey = headgearKey,
                auraKey = auraKey,
                hairStyle = hairStyle,
                hairColorKey = hairColorKey,
                skinToneKey = skinToneKey
            )
            result.fold(
                onSuccess = { msg ->
                    refreshSyncCode()
                    emitFloatingReward("HERO STYLE SAVED!", auraKey)
                    _systemMessage.value = msg
                },
                onFailure = { err ->
                    _systemMessage.value = err.message ?: "Class change is on monthly cooldown."
                }
            )
        }
    }

    fun changeHunterClass(classKey: String) {
        viewModelScope.launch {
            val result = repository.changeHunterClass(classKey)
            result.fold(
                onSuccess = { msg ->
                    val option = QuestGenerator.characterClasses.firstOrNull { it.key == classKey }
                    refreshSyncCode()
                    emitFloatingReward("${option?.name?.uppercase() ?: classKey} EQUIPPED!", option?.defaultAura ?: "CYAN")
                    _systemMessage.value = msg
                },
                onFailure = { err ->
                    _systemMessage.value = err.message ?: "Class change is on monthly cooldown."
                }
            )
        }
    }

    fun selectStarterHero(classKey: String, bodyType: String = "BOY") {
        val option = QuestGenerator.characterClasses.firstOrNull { it.key == classKey } ?: return
        viewModelScope.launch {
            repository.selectStarterHero(option, bodyType)
            refreshSyncCode()
            emitFloatingReward("${option.name.uppercase()} AWAKENED!", option.defaultAura)
        }
    }

    fun unlockOrEquipWeapon(weaponKey: String, coinCost: Int, minLevel: Int) {
        viewModelScope.launch {
            val result = repository.unlockOrEquipWeapon(weaponKey, coinCost, minLevel)
            refreshSyncCode()
            _systemMessage.value = result
        }
    }

    fun updateWeeklyGoalDays(days: Int) {
        viewModelScope.launch {
            repository.updateWeeklyGoalDays(days)
        }
    }

    fun allocateStatPoint(statType: String) {
        viewModelScope.launch {
            repository.allocateStatPoint(statType)
            emitFloatingReward("+1 $statType POWER UP!", "CYAN")
        }
    }

    fun unlockOrEquipTitle(title: String, coinCost: Int, minLevel: Int) {
        viewModelScope.launch {
            val result = repository.unlockOrEquipTitle(title, coinCost, minLevel)
            _systemMessage.value = result
        }
    }

    // Tasks & Daily Goals (System + Custom + Undo + Dropdowns)
    fun incrementQuest(quest: DailyQuestEntity, delta: Int) {
        viewModelScope.launch {
            val wasCompleted = quest.isCompleted
            val levelUp = repository.incrementQuestProgress(quest, delta)
            if (!wasCompleted && (quest.currentValue + delta >= quest.targetValue)) {
                emitFloatingReward("TASK COMPLETED! +${quest.xpReward} XP • +${quest.coinReward} COINS", "GOLD")
                _systemMessage.value = "Task Completed! +${quest.xpReward} XP • +${quest.coinReward} Coins"
            } else if (!wasCompleted) {
                emitFloatingReward("+PROGRESS!", "CYAN")
            }
            if (levelUp != null) {
                _levelUpEvent.value = levelUp
            }
            refreshSyncCode()
        }
    }

    fun undoQuest(quest: DailyQuestEntity) {
        viewModelScope.launch {
            repository.undoQuestCompletion(quest)
            _systemMessage.value = if (quest.isCompleted) {
                "Undid \"${quest.title}\" completion & reverted rewards."
            } else {
                "Stepped back \"${quest.title}\"."
            }
        }
    }

    fun createCustomQuest(
        title: String,
        description: String,
        category: String,
        targetValue: Int,
        unit: String,
        statType: String,
        isRecurringDaily: Boolean,
        subTasks: List<String>
    ) {
        if (title.isBlank()) {
            _systemMessage.value = "Enter a task name."
            return
        }
        viewModelScope.launch {
            repository.createCustomQuest(
                title = title,
                description = description,
                category = category,
                targetValue = targetValue,
                unit = unit,
                statType = statType,
                isRecurringDaily = isRecurringDaily,
                subTasks = subTasks
            )
            _systemMessage.value = "Added custom goal \"$title\"!"
        }
    }

    fun updateCustomQuest(
        quest: DailyQuestEntity,
        title: String,
        description: String,
        targetValue: Int,
        unit: String,
        isRecurringDaily: Boolean,
        subTasks: List<SubTaskItem>
    ) {
        viewModelScope.launch {
            repository.updateCustomQuest(quest, title, description, targetValue, unit, isRecurringDaily, subTasks)
            _systemMessage.value = "Updated \"$title\"."
        }
    }

    fun deleteCustomQuest(quest: DailyQuestEntity) {
        viewModelScope.launch {
            repository.deleteCustomQuest(quest)
            _systemMessage.value = "Removed \"${quest.title}\"."
        }
    }

    fun toggleQuestSubTask(quest: DailyQuestEntity, index: Int) {
        viewModelScope.launch {
            repository.toggleQuestSubTask(quest, index)
        }
    }

    fun addQuestSubTask(quest: DailyQuestEntity, subTitle: String) {
        viewModelScope.launch {
            repository.addQuestSubTask(quest, subTitle)
        }
    }

    fun rerollQuests() {
        viewModelScope.launch {
            repository.rerollMorningQuests()
            _systemMessage.value = "Assigned 3 fresh System daily tasks!"
        }
    }

    fun logWorkout(
        exerciseName: String,
        category: String,
        sets: Int,
        reps: Int,
        weightLbs: Int,
        durationMinutes: Int,
        notes: String,
        dateKey: String
    ) {
        if (exerciseName.isBlank()) {
            _systemMessage.value = "Enter an exercise name to log your workout."
            return
        }
        viewModelScope.launch {
            val levelUp = repository.logWorkout(
                exerciseName = exerciseName,
                category = category,
                sets = sets,
                reps = reps,
                weightLbs = weightLbs,
                durationMinutes = durationMinutes,
                notes = notes,
                dateKey = dateKey
            )
            emitFloatingReward("WORKOUT LOGGED! +XP & STATS!", "CYAN")
            _systemMessage.value = "Workout logged! Earned XP, Coins & Stat growth."
            if (levelUp != null) {
                _levelUpEvent.value = levelUp
            }
            refreshSyncCode()
        }
    }

    fun deleteWorkout(workoutId: Long) {
        viewModelScope.launch {
            repository.deleteWorkout(workoutId)
            _systemMessage.value = "Workout entry removed."
        }
    }

    // Life Goals (Quit Drinking / Sobriety & Mental Strength)
    fun createLifeGoal(
        title: String,
        category: String,
        goalType: String,
        motivationNote: String,
        startingDays: Int
    ) {
        if (title.isBlank()) {
            _systemMessage.value = "Enter a life goal title."
            return
        }
        viewModelScope.launch {
            repository.createLifeGoal(title, category, goalType, motivationNote, startingDays)
            emitFloatingReward("LIFE GOAL LOCKED IN!", "EMERALD")
            _systemMessage.value = "Tracking \"$title\"!"
        }
    }

    fun checkInLifeGoal(goal: LifeGoalEntity) {
        viewModelScope.launch {
            val levelUp = repository.checkInLifeGoal(goal)
            emitFloatingReward("+1 CLEAN DAY! +60 XP • +1 FOCUS", "EMERALD")
            _systemMessage.value = "Day ${goal.streakDays + 1} clean on \"${goal.title}\"! Stay strong."
            if (levelUp != null) _levelUpEvent.value = levelUp
        }
    }

    fun undoLifeGoalCheckIn(goal: LifeGoalEntity) {
        viewModelScope.launch {
            repository.undoLifeGoalCheckIn(goal)
            _systemMessage.value = "Undid today's check-in for \"${goal.title}\"."
        }
    }

    fun resistUrge(goal: LifeGoalEntity) {
        viewModelScope.launch {
            val levelUp = repository.resistUrge(goal)
            emitFloatingReward("URGE DEFEATED! +35 WILLPOWER XP", "GOLD")
            _systemMessage.value = "Mental strength +1! You beat that craving (${goal.cravingsResisted + 1} resisted)."
            if (levelUp != null) _levelUpEvent.value = levelUp
        }
    }

    fun resetLifeGoalStreak(goal: LifeGoalEntity) {
        viewModelScope.launch {
            repository.resetLifeGoalStreak(goal)
            _systemMessage.value = "Compassionate reset — every day back on track builds resilience."
        }
    }

    fun deleteLifeGoal(goalId: Long) {
        viewModelScope.launch {
            repository.deleteLifeGoal(goalId)
            _systemMessage.value = "Life goal removed."
        }
    }

    // Duel & Group Chat + Emotes
    fun observeDuelMessages(rivalUid: String): Flow<List<CloudSocialMessage>> =
        repository.observeDuelMessages(rivalUid)

    fun observeGroupMessages(groupId: String): Flow<List<CloudSocialMessage>> =
        repository.observeGroupMessages(groupId)

    fun sendDuelMessage(recipientUid: String, text: String, messageType: String, emoteKey: String = "") {
        viewModelScope.launch {
            val res = repository.sendDuelMessage(recipientUid, text, messageType, emoteKey)
            res.onFailure { err ->
                _systemMessage.value = err.message ?: "Could not send message."
            }
        }
    }

    fun sendLeaderEmote(recipientUid: String, recipientName: String, emote: LeaderEmoteOption) {
        viewModelScope.launch {
            val res = repository.sendDuelMessage(
                recipientUid = recipientUid,
                text = emote.tauntText,
                messageType = "EMOTE",
                emoteKey = emote.key
            )
            res.fold(
                onSuccess = {
                    emitFloatingReward("${emote.emoji} SENT TO $recipientName!", "GOLD")
                    _systemMessage.value = "${emote.emoji} Emote sent! $recipientName will be notified."
                },
                onFailure = { err ->
                    _systemMessage.value = err.message ?: "Friend must be cloud-linked via Friend Code to receive emotes."
                }
            )
        }
    }

    fun sendGroupMessage(group: CloudHunterGroup, text: String, messageType: String = "CHAT", emoteKey: String = "") {
        viewModelScope.launch {
            val res = repository.sendGroupMessage(group, text, messageType, emoteKey)
            res.onFailure { err ->
                _systemMessage.value = err.message ?: "Could not send group message."
            }
        }
    }

    fun addRivalFromSyncCode(code: String, tag: String, pin: Boolean) {
        viewModelScope.launch {
            val result = repository.addOrUpdateRivalFromCode(code, tag, pin)
            _systemMessage.value = result.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "Invalid Friend Code." }
            )
        }
    }

    fun acceptFriendRequest(request: CloudFriendRequest) {
        viewModelScope.launch {
            val result = repository.acceptFriendRequest(request)
            result.fold(
                onSuccess = { msg ->
                    emitFloatingReward("FRIEND CONNECTED!", "EMERALD")
                    _systemMessage.value = msg
                },
                onFailure = { err ->
                    _systemMessage.value = err.message ?: "Failed to accept friend request."
                }
            )
        }
    }

    fun declineFriendRequest(request: CloudFriendRequest) {
        viewModelScope.launch {
            repository.declineFriendRequest(request)
            _systemMessage.value = "Declined friend request from ${request.senderName}."
        }
    }

    fun createGroup(name: String, description: String, invitedFriendUids: List<String>) {
        viewModelScope.launch {
            val result = repository.createGroup(name, description, invitedFriendUids)
            result.fold(
                onSuccess = { group ->
                    emitFloatingReward("SQUAD CREATED!", "CYAN")
                    _systemMessage.value = "Created group \"${group.name}\" (Code: ${group.inviteCode})!"
                },
                onFailure = { err ->
                    _systemMessage.value = err.message ?: "Could not create group."
                }
            )
        }
    }

    fun joinGroupByCode(code: String) {
        viewModelScope.launch {
            val result = repository.joinGroupByCode(code)
            result.fold(
                onSuccess = { msg ->
                    emitFloatingReward("SQUAD JOINED!", "EMERALD")
                    _systemMessage.value = msg
                },
                onFailure = { err ->
                    _systemMessage.value = err.message ?: "Could not join group."
                }
            )
        }
    }

    fun leaveGroup(group: CloudHunterGroup) {
        viewModelScope.launch {
            val result = repository.leaveGroup(group)
            _systemMessage.value = result.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "Could not update group." }
            )
        }
    }

    fun createCompetition(
        title: String,
        metric: CompetitionMetric,
        timeframe: CompetitionTimeframe,
        targetValue: Long,
        groupId: String,
        groupName: String,
        invitedMemberUids: List<String>
    ) {
        viewModelScope.launch {
            val result = repository.createCompetition(
                title = title,
                metric = metric,
                timeframe = timeframe,
                targetValue = targetValue,
                groupId = groupId,
                groupName = groupName,
                invitedMemberUids = invitedMemberUids
            )
            result.fold(
                onSuccess = { comp ->
                    emitFloatingReward("CHALLENGE LAUNCHED!", "GOLD")
                    _systemMessage.value = "Created \"${comp.title}\" (Code: ${comp.inviteCode})!"
                },
                onFailure = { err ->
                    _systemMessage.value = err.message ?: "Could not create competition."
                }
            )
        }
    }

    fun joinCompetitionByCode(code: String) {
        viewModelScope.launch {
            val result = repository.joinCompetitionByCode(code)
            result.fold(
                onSuccess = { msg ->
                    emitFloatingReward("CHALLENGE JOINED!", "GOLD")
                    _systemMessage.value = msg
                },
                onFailure = { err ->
                    _systemMessage.value = err.message ?: "Could not join competition."
                }
            )
        }
    }

    fun completeOrLeaveCompetition(comp: CloudCompetition) {
        viewModelScope.launch {
            val result = repository.completeOrLeaveCompetition(comp)
            _systemMessage.value = result.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "Could not update competition." }
            )
        }
    }

    fun addManualRival(
        name: String,
        tag: String,
        level: Int,
        weeklyXp: Int,
        weeklyWorkouts: Int,
        streakDays: Int,
        challengeGoalXp: Int,
        pin: Boolean,
        characterClass: String = "VALKYRIE",
        auraKey: String = "VIOLET",
        hairStyle: String = "TWINTAILS",
        hairColorKey: String = "SILVER"
    ) {
        if (name.isBlank()) {
            _systemMessage.value = "Please enter your friend's name."
            return
        }
        viewModelScope.launch {
            repository.addManualRival(
                name = name,
                relationshipTag = tag,
                level = level,
                weeklyXp = weeklyXp,
                weeklyWorkouts = weeklyWorkouts,
                streakDays = streakDays,
                challengeGoalXp = challengeGoalXp,
                pinAsMainRival = pin,
                characterClass = characterClass,
                auraKey = auraKey,
                hairStyle = hairStyle,
                hairColorKey = hairColorKey
            )
            _systemMessage.value = "$name added to your Friends Arena!"
        }
    }

    fun updateRivalStats(
        rival: RivalEntity,
        weeklyXp: Int,
        weeklyWorkouts: Int,
        streakDays: Int,
        challengeGoalXp: Int
    ) {
        viewModelScope.launch {
            repository.updateRivalProgress(rival, weeklyXp, weeklyWorkouts, streakDays, challengeGoalXp)
            _systemMessage.value = "Updated ${rival.name}'s weekly stats!"
        }
    }

    fun pinRival(rivalId: Long) {
        viewModelScope.launch {
            repository.pinRival(rivalId)
        }
    }

    fun deleteRival(rivalId: Long) {
        viewModelScope.launch {
            repository.deleteRival(rivalId)
        }
    }

    fun refreshLiveRivals() {
        viewModelScope.launch {
            val count = repository.refreshLiveRivalsFromCloud()
            val extraUids = (groupsWithMembers.value.flatMap { it.group.memberUids } +
                competitionsWithStandings.value.flatMap { it.competition.memberUids })
                .filter { it.isNotBlank() && it != currentUserId }
                .distinct()
            if (extraUids.isNotEmpty()) {
                val cards = repository.fetchCardsForUids(extraUids)
                _memberCards.value = _memberCards.value + cards
            }
            _systemMessage.value = if (count > 0 || extraUids.isNotEmpty()) {
                "Synced live cloud stats for friends, groups & competitions!"
            } else {
                "Friends synced. Share your Friend Code in Settings to link live cloud stats!"
            }
        }
    }

    fun refreshSyncCode() {
        viewModelScope.launch {
            _mySyncCode.value = repository.generateMyHunterSyncCode()
        }
    }
}
