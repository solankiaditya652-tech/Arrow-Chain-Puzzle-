package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "levels")
data class LevelEntity(
    @PrimaryKey val levelNumber: Int,
    val isUnlocked: Boolean = false,
    val stars: Int = 0
)

@Entity(tableName = "player_stats")
data class PlayerStatsEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 0
)
