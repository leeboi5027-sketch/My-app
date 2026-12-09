package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SynthAudioEngine
import com.example.audio.SynthPlaybackState
import com.example.data.health.HealthConnectAvailability
import com.example.data.health.StepSyncResult
import com.example.data.local.AiTrackEntity
import com.example.data.local.DailyQuestEntity
import com.example.data.local.HunterProfileEntity
import com.example.data.local.RivalEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.quest.QuestGenerator
import com.example.data.remote.CloudSyncUiState
import com.example.data.remote.HunterCloudProfile
import com.example.data.repository.LevelUpResult
import com.example.data.repository.SoloFitRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SoloFitViewModel"

sealed interface AiMusicUiState {
    data object Idle : AiMusicUiState
    data object Loading : AiMusicUiState
    data class Success(val track: AiTrackEntity) : AiMusicUiState
    data class Error(val message: String) : AiMusicUiState
}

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
    val aiTracks: List<AiTrackEntity> = emptyList(),
    val rivals: List<RivalEntity> = emptyList(),
    val playbackState: SynthPlaybackState = SynthPlaybackState(),
    val aiMusicState: AiMusicUiState = AiMusicUiState.Idle,
    val stepSyncState: StepSyncResult = StepSyncResult(
        availability = HealthConnectAvailability.AVAILABLE,
        hasPermission = false
    ),
    val selectedDateKey: String = QuestGenerator.todayDateKey()
)

class SoloFitViewModel(
    private val repository: SoloFitRepository,
    private val audioEngine: SynthAudioEngine
) : ViewModel() {

    private val _aiMusicState = MutableStateFlow<AiMusicUiState>(AiMusicUiState.Idle)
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

    val uiState: StateFlow<SoloFitUiState> = combine(
        repository.profileFlow,
        repository.todayQuestsFlow,
        repository.weekWorkoutsFlow,
        repository.aiTracksFlow,
        repository.rivalsFlow,
        audioEngine.playbackState,
        _aiMusicState,
        _selectedDateKey,
        _isReady,
        _stepSyncState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        SoloFitUiState(
            isReady = values[8] as Boolean,
            profile = values[0] as HunterProfileEntity,
            todayQuests = values[1] as List<DailyQuestEntity>,
            weekWorkouts = values[2] as List<WorkoutLogEntity>,
            aiTracks = values[3] as List<AiTrackEntity>,
            rivals = values[4] as List<RivalEntity>,
            playbackState = values[5] as SynthPlaybackState,
            aiMusicState = values[6] as AiMusicUiState,
            stepSyncState = values[9] as StepSyncResult,
            selectedDateKey = values[7] as String
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SoloFitUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDailyInitialization()
            syncHealthConnectSteps(silent = true)
            repository.refreshLiveRivalsFromCloud()
            _mySyncCode.value = repository.generateMyHunterSyncCode()
            _isReady.value = true
        }
    }

    fun syncHealthConnectSteps(silent: Boolean = false) {
        viewModelScope.launch {
            val outcome = repository.syncHealthConnectSteps()
            _stepSyncState.value = outcome.syncResult
            if (!silent) {
                when {
                    outcome.syncResult.errorMessage != null -> {
                        _systemMessage.value = outcome.syncResult.errorMessage
                    }
                    !outcome.syncResult.hasPermission -> {
                        _systemMessage.value = "Grant Health Connect step access to sync Fitbit & Samsung Health."
                    }
                    outcome.xpGained > 0 -> {
                        emitFloatingReward("+${outcome.xpGained} XP • +${outcome.coinsGained} COINS (STEPS!)", "EMERALD")
                        _systemMessage.value = "Synced ${outcome.syncResult.todaySteps} steps! +${outcome.xpGained} XP & +${outcome.coinsGained} Coins"
                    }
                    else -> {
                        _systemMessage.value = "Synced ${outcome.syncResult.todaySteps} steps today from Health Connect."
                    }
                }
            } else if (outcome.xpGained > 0) {
                emitFloatingReward("+${outcome.xpGained} XP FROM STEPS!", "EMERALD")
            }
            if (outcome.levelUp != null) {
                _levelUpEvent.value = outcome.levelUp
            }
            refreshSyncCode()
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
        auraKey: String,
        hairStyle: String,
        hairColorKey: String,
        skinToneKey: String
    ) {
        viewModelScope.launch {
            repository.updateCharacterAppearance(characterClass, auraKey, hairStyle, hairColorKey, skinToneKey)
            refreshSyncCode()
            emitFloatingReward("HUNTER FORM EVOLVED!", "VIOLET")
        }
    }

    fun selectStarterHero(classKey: String) {
        val option = QuestGenerator.characterClasses.firstOrNull { it.key == classKey } ?: return
        viewModelScope.launch {
            repository.selectStarterHero(option)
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

    fun incrementQuest(quest: DailyQuestEntity, delta: Int) {
        viewModelScope.launch {
            val wasCompleted = quest.isCompleted
            val levelUp = repository.incrementQuestProgress(quest, delta)
            if (!wasCompleted && (quest.currentValue + delta >= quest.targetValue)) {
                emitFloatingReward("QUEST CLEARED! +${quest.xpReward} XP • +${quest.coinReward} COINS", "GOLD")
                _systemMessage.value = "Quest Cleared! +${quest.xpReward} XP • +${quest.coinReward} Coins • +${quest.statReward} ${quest.statType}"
            } else if (!wasCompleted) {
                emitFloatingReward("+PROGRESS!", "CYAN")
            }
            if (levelUp != null) {
                _levelUpEvent.value = levelUp
            }
            refreshSyncCode()
        }
    }

    fun rerollQuests() {
        viewModelScope.launch {
            repository.rerollMorningQuests()
            _systemMessage.value = "System assigned 3 fresh morning quests!"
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
            emitFloatingReward("DUNGEON CLEARED! +XP & STATS!", "CYAN")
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

    fun generateAiMusic(moodPrompt: String, targetBpm: Int) {
        if (moodPrompt.isBlank()) {
            _aiMusicState.value = AiMusicUiState.Error("Enter a workout vibe or choose a preset first.")
            return
        }
        viewModelScope.launch {
            _aiMusicState.value = AiMusicUiState.Loading
            try {
                val track = repository.generateAndSaveAiTrack(moodPrompt.trim(), targetBpm)
                _aiMusicState.value = AiMusicUiState.Success(track)
                audioEngine.play(track)
                emitFloatingReward("AI ANTHEM SUMMONED!", "VIOLET")
                _systemMessage.value = "AI Track \"${track.title}\" synthesized & playing!"
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI music generation timed out", e)
                _aiMusicState.value = AiMusicUiState.Error("AI composition timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI music generation failed", e)
                _aiMusicState.value = AiMusicUiState.Error(
                    e.localizedMessage ?: "Failed to generate AI music."
                )
            }
        }
    }

    fun toggleTrackPlayback(track: AiTrackEntity) {
        audioEngine.toggleTrack(track)
    }

    fun stopPlayback() {
        audioEngine.stop()
    }

    fun deleteAiTrack(trackId: Long) {
        viewModelScope.launch {
            if (uiState.value.playbackState.activeTrackId == trackId) {
                audioEngine.stop()
            }
            repository.deleteAiTrack(trackId)
        }
    }

    fun addRivalFromSyncCode(code: String, tag: String, pin: Boolean) {
        viewModelScope.launch {
            val result = repository.addOrUpdateRivalFromCode(code, tag, pin)
            _systemMessage.value = result.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "Invalid Hunter Sync Code." }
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
            _systemMessage.value = "Please enter your friend or wife's name."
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
            _systemMessage.value = "$name added to your Rival Arena!"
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
            _systemMessage.value = "Updated ${rival.name}'s weekly duel stats!"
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
            _systemMessage.value = if (count > 0) {
                "Updated $count live rival(s) from the cloud!"
            } else {
                "Rivals synced. Ask your wife/friends to share an updated code to link live cloud stats!"
            }
        }
    }

    fun refreshSyncCode() {
        viewModelScope.launch {
            _mySyncCode.value = repository.generateMyHunterSyncCode()
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stop()
    }
}
