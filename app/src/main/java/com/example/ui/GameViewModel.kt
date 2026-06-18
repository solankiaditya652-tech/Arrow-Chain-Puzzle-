package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.game.Direction
import com.example.game.GameState
import com.example.game.LevelGenerator
import com.example.game.Tile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel(private val repository: GameRepository) : ViewModel() {

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()
    
    val playerStats: StateFlow<com.example.data.PlayerStatsEntity?> = repository.playerStats.stateIn(
        scope = viewModelScope,
        started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )
    
    val allLevels: StateFlow<List<com.example.data.LevelEntity>> = repository.allLevels.stateIn(
        scope = viewModelScope,
        started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList<com.example.data.LevelEntity>()
    )

    private var executionJob: Job? = null

    init {
        viewModelScope.launch {
            repository.initDefaultStatsIfEmpty()
        }
    }

    fun loadLevel(levelNumber: Int) {
        val grid = LevelGenerator.generateLevel(levelNumber)
        val numTargets = grid.count { it.hasArrow }
        _gameState.value = GameState(
            levelNumber = levelNumber,
            grid = grid,
            targetTilesCount = numTargets
        )
    }

    fun rotateTile(id: Int) {
        val state = _gameState.value
        if (state.isPlaying || state.isWon || state.isFailed) return
        
        val newGrid = state.grid.map { tile ->
            if (tile.id == id && tile.hasArrow) {
                tile.copy(currentDirection = tile.currentDirection.rotateRight())
            } else {
                tile
            }
        }
        _gameState.value = state.copy(grid = newGrid)
    }

    fun play() {
        if (_gameState.value.isPlaying) return
        _gameState.update { it.copy(isPlaying = true, isFailed = false, isWon = false, activatedTilesCount = 0) }
        
        executionJob?.cancel()
        executionJob = viewModelScope.launch {
            var state = _gameState.value
            // reset visual
            var grid = state.grid.map { it.copy(isActive = false, isVisited = false, isError = false) }
            
            var currTile = grid.find { it.isStartCell }
            var activatedCount = 0
            
            while (currTile != null && currTile.hasArrow) {
                // activate
                grid = grid.map { 
                    if (it.id == currTile!!.id) it.copy(isActive = true, isVisited = true) else it 
                }
                activatedCount++
                _gameState.update { it.copy(grid = grid, executionIndex = currTile!!.id, activatedTilesCount = activatedCount) }
                
                delay(200) // Anim pause
                
                // move to next
                val dir = currTile.currentDirection
                val nx = currTile.x + dir.dx
                val ny = currTile.y + dir.dy
                
                if (nx !in 0..4 || ny !in 0..4) {
                    // Out of bounds
                    _gameState.update { it.copy(isFailed = true, isPlaying = false, failureReason = "Chain broke (out of bounds)") }
                    return@launch
                }
                
                val nextId = ny * 5 + nx
                val nextTile = grid[nextId]
                
                if (!nextTile.hasArrow) {
                    // Hit empty space
                    grid = grid.map { if (it.id == nextId) it.copy(isError = true) else it }
                    _gameState.update { it.copy(grid = grid, isFailed = true, isPlaying = false, failureReason = "Chain broke (hit empty space)") }
                    return@launch
                }
                
                if (nextTile.isVisited) {
                    // Infinite loop / hit itself
                    grid = grid.map { if (it.id == nextId) it.copy(isError = true) else it }
                    _gameState.update { it.copy(grid = grid, isFailed = true, isPlaying = false, failureReason = "Loop detected") }
                    return@launch
                }
                
                currTile = nextTile
            }
            
            // Check if all targets visited
            if (activatedCount == state.targetTilesCount) {
                // WON!
                _gameState.update { it.copy(isWon = true, isPlaying = false) }
                repository.completeLevel(state.levelNumber, 3)
                repository.unlockNextLevel(state.levelNumber)
                val currentCoins = playerStats.value?.coins ?: 0
                repository.updateCoins(currentCoins + 10)
            } else {
                _gameState.update { it.copy(isFailed = true, isPlaying = false, failureReason = "Chain ended prematurely") }
            }
        }
    }
    
    fun useHint() {
        val state = _gameState.value
        val coins = playerStats.value?.coins ?: 0
        if (coins >= 25 && !state.isPlaying && !state.isWon) {
            viewModelScope.launch {
                repository.updateCoins(coins - 25)
                
                // Find a tile that is incorrectly rotated
                val wrongTile = state.grid.find { it.hasArrow && it.currentDirection != it.correctDirection }
                if (wrongTile != null) {
                    val newGrid = state.grid.map { 
                        if (it.id == wrongTile.id) it.copy(currentDirection = it.correctDirection) else it 
                    }
                    _gameState.value = state.copy(grid = newGrid)
                }
            }
        }
    }

    fun stop() {
        executionJob?.cancel()
        val state = _gameState.value
        val newGrid = state.grid.map { it.copy(isActive = false, isVisited = false, isError = false) }
        _gameState.update { it.copy(isPlaying = false, isWon = false, isFailed = false, grid = newGrid, activatedTilesCount = 0) }
    }
}
