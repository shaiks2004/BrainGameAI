package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiGameDataset
import com.example.data.db.BrainDatabase
import com.example.data.db.UserStats
import com.example.data.repository.GameRepository
import com.example.utils.AudioHapticsHelper
import com.example.utils.DailyWorkoutScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface GameUiState {
    object Start : GameUiState
    object Loading : GameUiState
    data class Memory(val theme: String, val words: List<String>, val timeLeft: Int) : GameUiState
    data class Recall(
        val theme: String,
        val gridWords: List<String>,
        val selectedWords: Set<String>
    ) : GameUiState
    data class Results(
        val theme: String,
        val correctCount: Int,
        val totalTargetCount: Int,
        val isWin: Boolean,
        val tierFeedback: String,
        val canWatchAd: Boolean
    ) : GameUiState
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: GameRepository
    private val audioHapticsHelper: AudioHapticsHelper

    private val _uiState = MutableStateFlow<GameUiState>(GameUiState.Start)
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _userStats = MutableStateFlow(UserStats())
    val userStats: StateFlow<UserStats> = _userStats.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(true)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    // Game variables
    private var currentLevel = 1
    private var currentDataset: GeminiGameDataset? = null
    private var selectedWordsInRecall = mutableSetOf<String>()
    private var recallGridWords = listOf<String>()
    private var wasAdUsedThisLevel = false

    private var timerJob: Job? = null

    init {
        val database = BrainDatabase.getDatabase(application)
        repository = GameRepository(database.userStatsDao())
        audioHapticsHelper = AudioHapticsHelper(application)

        viewModelScope.launch {
            repository.userStatsFlow.collect { stats ->
                if (stats != null) {
                    _userStats.value = stats
                }
            }
        }
    }

    fun toggleNotifications(enabled: Boolean, context: Context) {
        _notificationsEnabled.value = enabled
        if (enabled) {
            DailyWorkoutScheduler.scheduleDailyReminder(context)
        } else {
            DailyWorkoutScheduler.cancelDailyReminder(context)
        }
    }

    fun startNewGame(level: Int) {
        currentLevel = level
        wasAdUsedThisLevel = false
        selectedWordsInRecall.clear()
        fetchLevelDataset()
    }

    private fun fetchLevelDataset() {
        _uiState.value = GameUiState.Loading
        viewModelScope.launch {
            try {
                val dataset = repository.fetchWordsForLevel(currentLevel)
                currentDataset = dataset
                startMemoryPhase(dataset)
            } catch (e: Exception) {
                // Return to start on error
                _uiState.value = GameUiState.Start
            }
        }
    }

    private fun startMemoryPhase(dataset: GeminiGameDataset) {
        timerJob?.cancel()
        _uiState.value = GameUiState.Memory(
            theme = dataset.theme,
            words = dataset.words,
            timeLeft = 45
        )

        timerJob = viewModelScope.launch {
            var secondsLeft = 45
            while (secondsLeft > 0) {
                delay(1000)
                secondsLeft--
                audioHapticsHelper.playTick()
                val currentState = _uiState.value
                if (currentState is GameUiState.Memory) {
                    _uiState.value = currentState.copy(timeLeft = secondsLeft)
                }
            }
            transitionToRecall()
        }
    }

    fun skipToRecall() {
        timerJob?.cancel()
        audioHapticsHelper.playClick()
        transitionToRecall()
    }

    private fun transitionToRecall() {
        val dataset = currentDataset ?: return
        // Mix targets and decoys
        val combined = (dataset.words + dataset.decoys).shuffled()
        recallGridWords = combined
        selectedWordsInRecall.clear()

        _uiState.value = GameUiState.Recall(
            theme = dataset.theme,
            gridWords = recallGridWords,
            selectedWords = emptySet()
        )
    }

    fun toggleWordSelection(word: String) {
        audioHapticsHelper.playClick()
        if (selectedWordsInRecall.contains(word)) {
            selectedWordsInRecall.remove(word)
        } else {
            selectedWordsInRecall.add(word)
        }

        val currentState = _uiState.value
        if (currentState is GameUiState.Recall) {
            _uiState.value = currentState.copy(selectedWords = selectedWordsInRecall.toSet())
        }
    }

    fun submitRecall() {
        val dataset = currentDataset ?: return
        audioHapticsHelper.playClick()

        val correctWordsSelected = selectedWordsInRecall.filter { dataset.words.contains(it) }.size
        val incorrectWordsSelected = selectedWordsInRecall.filter { dataset.decoys.contains(it) }.size

        // Net correct = correct selected - incorrect selected, clamped to >= 0
        val netCorrect = (correctWordsSelected - incorrectWordsSelected).coerceAtLeast(0)

        val passMark = when (currentLevel) {
            1 -> 5
            2 -> 15
            3 -> 40
            else -> 5
        }

        val isWin = netCorrect >= passMark

        val feedback = getTierFeedback(netCorrect)

        _uiState.value = GameUiState.Results(
            theme = dataset.theme,
            correctCount = netCorrect,
            totalTargetCount = dataset.words.size,
            isWin = isWin,
            tierFeedback = feedback,
            canWatchAd = !isWin && !wasAdUsedThisLevel
        )

        if (isWin) {
            audioHapticsHelper.playLevelUp()
            // Save streak & high score
            viewModelScope.launch {
                val currentStats = repository.getUserStats()
                val newHighScore = if (netCorrect > currentStats.highScore) netCorrect else currentStats.highScore
                val newLevel = if (currentLevel < 3) currentLevel + 1 else 3
                val newStreak = currentStats.streak + 1

                repository.updateStats(
                    currentStats.copy(
                        highScore = newHighScore,
                        currentLevel = newLevel,
                        streak = newStreak,
                        lastActiveTime = System.currentTimeMillis()
                    )
                )

                // Schedule notification reminder from last active
                DailyWorkoutScheduler.scheduleDailyReminder(getApplication())
            }
        } else {
            audioHapticsHelper.playFailure()
        }
    }

    fun handleResumeAfterRewardedAd() {
        wasAdUsedThisLevel = true
        // Resume Recall phase so they can retry, keeping their previous selections so they can improve!
        val dataset = currentDataset ?: return
        _uiState.value = GameUiState.Recall(
            theme = dataset.theme,
            gridWords = recallGridWords,
            selectedWords = selectedWordsInRecall.toSet()
        )
    }

    fun returnToStart() {
        audioHapticsHelper.playClick()
        _uiState.value = GameUiState.Start
    }

    private fun getTierFeedback(score: Int): String {
        return when (score) {
            in 0..10 -> "Rusty Gear (Bad luck, retry!)"
            in 11..20 -> "Averagely Awesome (Better try, keep it up)"
            in 21..39 -> "Mind Mechanic (Impressive)"
            in 40..50 -> "Unconscious Genius (Your brain is incredibly powerful!)"
            else -> "Mind Mechanic (Impressive)"
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioHapticsHelper.release()
    }
}
