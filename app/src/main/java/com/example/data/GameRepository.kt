package com.example.data

import kotlinx.coroutines.flow.Flow

class GameRepository(private val playerDao: PlayerDao) {
    val playerStats: Flow<PlayerStatsEntity?> = playerDao.getPlayerStats()
    val allLevels: Flow<List<LevelEntity>> = playerDao.getAllLevels()

    suspend fun initDefaultStatsIfEmpty() {
        if (playerDao.getLevelSync(1) == null) {
            playerDao.updateLevel(LevelEntity(1, isUnlocked = true, stars = 0))
            playerDao.updatePlayerStats(PlayerStatsEntity(1, coins = 100))
        }
    }

    suspend fun unlockNextLevel(currentLevel: Int) {
        val next = currentLevel + 1
        val nextLevelData = playerDao.getLevelSync(next)
        if (nextLevelData == null) {
            playerDao.updateLevel(LevelEntity(next, isUnlocked = true, stars = 0))
        } else if (!nextLevelData.isUnlocked) {
            playerDao.updateLevel(nextLevelData.copy(isUnlocked = true))
        }
    }
    
    suspend fun completeLevel(level: Int, stars: Int) {
        val current = playerDao.getLevelSync(level)
        if (current != null) {
            val bestStars = maxOf(current.stars, stars)
            playerDao.updateLevel(current.copy(stars = bestStars))
        } else {
            playerDao.updateLevel(LevelEntity(level, isUnlocked = true, stars = stars))
        }
    }
    
    suspend fun updateCoins(coins: Int) {
        playerDao.updatePlayerStats(PlayerStatsEntity(1, coins = coins))
    }
}
