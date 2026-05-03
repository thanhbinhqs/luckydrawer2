package vn.name.binh.luckydrawer

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import vn.name.binh.luckydrawer.data.PlayerDao
import vn.name.binh.luckydrawer.data.PlayerEntity
import vn.name.binh.luckydrawer.data.ResultDao
import vn.name.binh.luckydrawer.data.ResultEntity
import vn.name.binh.luckydrawer.model.Player
import kotlin.random.Random

class MainViewModel(
    private val playerDao: PlayerDao,
    private val resultDao: ResultDao
) : ViewModel() {

    val players: StateFlow<List<Player>> = playerDao.getAllPlayers()
        .map { entities ->
            entities.map { Player(it.id, it.name, Color(it.color)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val results: StateFlow<List<ResultEntity>> = resultDao.getAllResults()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _targetRotation = mutableStateOf(0f)
    val targetRotation: State<Float> = _targetRotation

    private val _isSpinning = mutableStateOf(false)
    val isSpinning: State<Boolean> = _isSpinning

    private val _winner = mutableStateOf<Player?>(null)
    val winner: State<Player?> = _winner

    private val _isEliminationMode = mutableStateOf(false)
    val isEliminationMode: State<Boolean> = _isEliminationMode

    fun toggleEliminationMode(enabled: Boolean) {
        _isEliminationMode.value = enabled
    }

    fun spin() {
        if (_isSpinning.value || players.value.isEmpty()) return

        _isSpinning.value = true
        _winner.value = null

        val randomDegrees = Random.nextInt(3600, 7200).toFloat()
        _targetRotation.value = _targetRotation.value + randomDegrees
    }

    fun onAnimationFinished(finalRotation: Float) {
        _isSpinning.value = false
        val winnerPlayer = calculateWinner(finalRotation % 360f)
        _winner.value = winnerPlayer
        
        winnerPlayer?.let {
            viewModelScope.launch {
                resultDao.insertResult(ResultEntity(playerName = it.name, timestamp = System.currentTimeMillis()))
                
                if (_isEliminationMode.value) {
                    kotlinx.coroutines.delay(2000)
                    deletePlayer(it)
                    _winner.value = null
                }
            }
        }
    }

    fun clearWinner() {
        _winner.value = null
    }

    private fun calculateWinner(finalAngle: Float): Player? {
        val currentPlayers = players.value
        if (currentPlayers.isEmpty()) return null
        val segmentAngle = 360f / currentPlayers.size
        // Pointer is at the top (270 degrees)
        val adjustedAngle = (360f - (finalAngle % 360f) + 270f) % 360f
        val winnerIndex = (adjustedAngle / segmentAngle).toInt() % currentPlayers.size
        return currentPlayers[winnerIndex]
    }

    fun addPlayer(name: String) {
        viewModelScope.launch {
            playerDao.insertPlayer(PlayerEntity(name = name, color = getRandomColor().toArgb()))
        }
    }

    fun deletePlayer(player: Player) {
        viewModelScope.launch {
            playerDao.deletePlayer(PlayerEntity(id = player.id, name = player.name, color = player.color.toArgb()))
        }
    }

    private fun getRandomColor(): Color {
        val colors = listOf(
            0xFFEF5350, 0xFFAB47BC, 0xFF5C6BC0, 0xFF29B6F6,
            0xFF26A69A, 0xFF9CCC65, 0xFFFFEE58, 0xFFFFA726
        )
        return Color(colors[Random.nextInt(colors.size)])
    }
}

class MainViewModelFactory(
    private val playerDao: PlayerDao,
    private val resultDao: ResultDao
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(playerDao, resultDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
