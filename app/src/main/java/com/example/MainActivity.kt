package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import com.example.data.AppDatabase
import com.example.data.GameRepository
import com.example.data.LevelEntity
import com.example.game.Tile
import com.example.ui.GameViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java, "arrow_chain_db"
        ).build()

        val repository = GameRepository(database.playerDao())

        setContent {
            MyApplicationTheme {
                val viewModel: GameViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return GameViewModel(repository) as T
                        }
                    }
                )

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    GameApp(viewModel = viewModel, modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

enum class Screen { HOME, LEVEL_SELECT, GAME }

@Composable
fun GameApp(viewModel: GameViewModel, modifier: Modifier = Modifier) {
    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    var selectedLevel by remember { mutableStateOf(1) }
    
    val allLevels by viewModel.allLevels.collectAsStateWithLifecycle(initialValue = emptyList())
    val playerStats by viewModel.playerStats.collectAsStateWithLifecycle(initialValue = null)
    
    Crossfade(targetState = currentScreen, label = "screen", modifier = modifier) { screen ->
        when (screen) {
            Screen.HOME -> {
                HomeScreen(
                    onPlay = {
                        val highest = allLevels.lastOrNull { it.isUnlocked }?.levelNumber ?: 1
                        selectedLevel = highest
                        viewModel.loadLevel(highest)
                        currentScreen = Screen.GAME
                    },
                    onLevelSelect = { currentScreen = Screen.LEVEL_SELECT },
                    coins = playerStats?.coins ?: 0
                )
            }
            Screen.LEVEL_SELECT -> {
                 LevelSelectScreen(
                     levels = allLevels,
                     onLevelClick = { lvl ->
                         selectedLevel = lvl
                         viewModel.loadLevel(lvl)
                         currentScreen = Screen.GAME
                     },
                     onBack = { currentScreen = Screen.HOME }
                 )
            }
            Screen.GAME -> {
                GameScreen(
                    viewModel = viewModel,
                    onBack = { 
                        viewModel.stop()
                        currentScreen = Screen.LEVEL_SELECT 
                    },
                    onNextLevel = {
                        val next = selectedLevel + 1
                        selectedLevel = next
                        viewModel.loadLevel(next)
                    }
                )
            }
        }
    }
}

@Composable
fun HomeScreen(onPlay: () -> Unit, onLevelSelect: () -> Unit, coins: Int) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(32.dp))
                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Filled.TrendingFlat,
                contentDescription = null,
                modifier = Modifier.size(60.dp).rotate(-45f),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(32.dp))
        Text(
            "Arrow Chain",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            "Reaction puzzle",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 4.dp)
        )
        
        Spacer(Modifier.height(48.dp))
        
        Row(
            modifier = Modifier.background(MaterialTheme.colorScheme.secondaryContainer, CircleShape).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape).padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.MonetizationOn, "Coins", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(coins.toString(), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        
        Spacer(Modifier.height(64.dp))
        
        Button(
            onClick = onPlay,
            modifier = Modifier.fillMaxWidth().height(60.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("RESUME", fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        
        Spacer(Modifier.height(16.dp))
        
        OutlinedButton(
            onClick = onLevelSelect,
            modifier = Modifier.fillMaxWidth().height(60.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Text("LEVELS", fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
    }
}

@Composable
fun LevelSelectScreen(levels: List<LevelEntity>, onLevelClick: (Int) -> Unit, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(16.dp))
            Text("Select Level", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
        }
        
        LazyVerticalGrid(
            columns = GridCells.Adaptive(72.dp),
            contentPadding = PaddingValues(24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(50) { index ->
                val levelNum = index + 1
                val levelData = levels.find { it.levelNumber == levelNum }
                val isUnlocked = levelData?.isUnlocked ?: (levelNum == 1) // strictly for safety
                
                Box(
                    modifier = Modifier.aspectRatio(1f)
                        .background(if (isUnlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                        .border(1.dp, if (isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = isUnlocked) { onLevelClick(levelNum) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isUnlocked) {
                        Text(levelNum.toString(), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    } else {
                        Icon(Icons.Default.Lock, "Locked", tint = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}

@Composable
fun GameScreen(viewModel: GameViewModel, onBack: () -> Unit, onNextLevel: () -> Unit) {
    val state by viewModel.gameState.collectAsStateWithLifecycle()
    val stats by viewModel.playerStats.collectAsStateWithLifecycle(null)
    
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Header Section
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Level ${state.levelNumber}", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp, color = MaterialTheme.colorScheme.onBackground)
                    Text("Expert • 5x5 Grid", fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.background(MaterialTheme.colorScheme.secondaryContainer, CircleShape).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.MonetizationOn, "Coins", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("${stats?.coins ?: 0}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        
        // Game Goals/Stats
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text("OBJECTIVES", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(bottom = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Star, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    Icon(Icons.Default.Star, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    Icon(Icons.Default.Star, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.outline) // 3rd unfilled
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("TARGETS", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(bottom = 4.dp))
                Text("${state.activatedTilesCount}/${state.targetTilesCount}", fontSize = 24.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
            }
        }
        
        Spacer(Modifier.weight(1f))
        
        // Main Gameplay Grid Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .aspectRatio(1f)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(32.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(32.dp))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                userScrollEnabled = false,
                modifier = Modifier.fillMaxSize()
            ) {
                items(state.grid, key = { it.id }) { tile ->
                    TileView(tile = tile, onClick = { viewModel.rotateTile(tile.id) })
                }
            }
        }
        
        Spacer(Modifier.height(16.dp))
        
        Box(modifier = Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.Center) {
            if (state.isFailed) {
                Text(state.failureReason, color = MaterialTheme.colorScheme.error, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            } else if (state.isWon) {
                Text("Chain Complete!", color = Color(0xFF4CAF50), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        
        Spacer(Modifier.weight(1f))
        
        // Bottom Controls Section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
                .padding(horizontal = 32.dp, vertical = 32.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!state.isWon) {
                        // Undo/Reset
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { viewModel.stop() }) {
                            Box(modifier = Modifier.size(width = 64.dp, height = 48.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Refresh, "Reset", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("RESET", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                        
                        // Play/Stop
                        if (state.isPlaying) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { viewModel.stop() }) {
                                Box(modifier = Modifier.size(width = 96.dp, height = 64.dp).background(MaterialTheme.colorScheme.error, RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Stop, "Stop", tint = MaterialTheme.colorScheme.onError, modifier = Modifier.size(36.dp))
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("STOP", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.error)
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { viewModel.play() }) {
                                Box(modifier = Modifier.size(width = 96.dp, height = 64.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.PlayArrow, "Play", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(36.dp))
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("START CHAIN", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        
                        // Hint
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(enabled = (stats?.coins ?: 0) >= 25 && !state.isPlaying) { viewModel.useHint() }) {
                            val hintEnabled = (stats?.coins ?: 0) >= 25 && !state.isPlaying
                            Box(modifier = Modifier.size(width = 64.dp, height = 48.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Lightbulb, "Hint", tint = if (hintEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("HINT (-25)", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = if (hintEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline)
                        }
                    } else {
                        Button(onClick = onNextLevel, modifier = Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(24.dp)) {
                            Text("NEXT LEVEL", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                
                // Tip
                Row(
                    modifier = Modifier.fillMaxWidth().background(Color(0xFFF3EDF7), RoundedCornerShape(16.dp)).border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tap an arrow to start the chain reaction!", fontSize = 12.sp, fontWeight = FontWeight.Medium, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
fun TileView(tile: Tile, onClick: () -> Unit) {
    val bgColor = when {
        tile.isError -> Color(0xFFFFD8E4) // error container
        tile.isActive || tile.isStartCell -> MaterialTheme.colorScheme.primaryContainer
        tile.hasArrow -> com.example.ui.theme.TileNormalBg
        else -> Color.Transparent
    }
    
    val contentColor = when {
        tile.isError -> Color(0xFF31111D) // on error container
        tile.isActive || tile.isStartCell -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> com.example.ui.theme.TileNormalIcon
    }
    
    val borderColor = when {
        tile.isActive || tile.isStartCell -> MaterialTheme.colorScheme.primary
        tile.hasArrow -> com.example.ui.theme.TileNormalBorder
        else -> Color.Transparent
    }
    
    val borderWidth = when {
        tile.isActive || tile.isStartCell -> 2.dp
        tile.hasArrow -> 1.dp
        else -> 0.dp
    }
    
    val rotation by animateFloatAsState(targetValue = tile.currentDirection.degrees, label = "rotation")
    
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, RoundedCornerShape(16.dp))
                else Modifier
            )
            .clickable(enabled = tile.hasArrow) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (tile.hasArrow) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.rotate(rotation).size(28.dp)
            )
        }
    }
}
