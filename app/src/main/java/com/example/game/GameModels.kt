package com.example.game

import kotlin.random.Random

enum class Direction(val dx: Int, val dy: Int, val degrees: Float) {
    UP(0, -1, 270f),
    RIGHT(1, 0, 0f),
    DOWN(0, 1, 90f),
    LEFT(-1, 0, 180f);

    fun rotateRight(): Direction = values()[(ordinal + 1) % 4]
}

data class Tile(
    val id: Int,
    val x: Int,
    val y: Int,
    val hasArrow: Boolean,
    val correctDirection: Direction = Direction.UP,
    val currentDirection: Direction = Direction.UP,
    val isStartCell: Boolean = false,
    val isActive: Boolean = false,
    val isVisited: Boolean = false,
    val isError: Boolean = false
)

data class GameState(
    val levelNumber: Int = 1,
    val grid: List<Tile> = emptyList(),
    val isPlaying: Boolean = false, // Execution is running
    val isWon: Boolean = false,
    val isFailed: Boolean = false,
    val failureReason: String = "",
    val executionIndex: Int = -1,
    val targetTilesCount: Int = 0,
    val activatedTilesCount: Int = 0
)

object LevelGenerator {
    fun generateLevel(levelNumber: Int): List<Tile> {
        val random = Random(levelNumber.toLong() * 31)
        val gridW = 5
        val gridH = 5
        val size = gridW * gridH
        
        var pathFound = false
        var bestGrid: List<Tile> = emptyList()
        // Level 1 starts with 8 tiles, scales up to 25
        val targetLen = (8 + (levelNumber / 2)).coerceAtMost(25)
        
        while(!pathFound) {
            val walk = mutableListOf<Int>()
            val visited = BooleanArray(size)
            var currId = random.nextInt(size)
            
            walk.add(currId)
            visited[currId] = true
            
            while(walk.size < targetLen) {
                val cx = currId % gridW
                val cy = currId / gridW
                
                val neighbors = mutableListOf<Pair<Int, Direction>>()
                if (cy > 0 && !visited[currId - gridW]) neighbors.add(currId - gridW to Direction.UP)
                if (cy < gridH - 1 && !visited[currId + gridW]) neighbors.add(currId + gridW to Direction.DOWN)
                if (cx > 0 && !visited[currId - 1]) neighbors.add(currId - 1 to Direction.LEFT)
                if (cx < gridW - 1 && !visited[currId + 1]) neighbors.add(currId + 1 to Direction.RIGHT)
                
                if (neighbors.isEmpty()) break
                
                val next = neighbors[random.nextInt(neighbors.size)]
                walk.add(next.first)
                visited[next.first] = true
                currId = next.first
            }
            
            // Acceptance criteria
            if (walk.size == targetLen) {
                pathFound = true
                val tiles = Array(size) { i -> Tile(i, i % gridW, i / gridW, false) }
                
                for (i in 0 until walk.size) {
                    val id = walk[i]
                    val isStart = i == 0
                    val hasArrow = true
                    
                    var correctDir = Direction.UP
                    if (i < walk.size - 1) {
                        val nextId = walk[i+1]
                        val cx = id % gridW
                        val cy = id / gridW
                        val nx = nextId % gridW
                        val ny = nextId / gridW
                        if (nx > cx) correctDir = Direction.RIGHT
                        else if (nx < cx) correctDir = Direction.LEFT
                        else if (ny > cy) correctDir = Direction.DOWN
                        else if (ny < cy) correctDir = Direction.UP
                    } else {
                        // The last one just points randomly, it's the end of chain
                        correctDir = Direction.values()[random.nextInt(4)]
                    }
                    
                    // Scramble direction to create puzzle
                    var currentDir = correctDir
                    val rotations = random.nextInt(4)
                    for(j in 0 until rotations) currentDir = currentDir.rotateRight()
                    
                    tiles[id] = Tile(id, id%gridW, id/gridW, hasArrow, correctDir, currentDir, isStart)
                }
                bestGrid = tiles.toList()
            }
        }
        return bestGrid
    }
}
