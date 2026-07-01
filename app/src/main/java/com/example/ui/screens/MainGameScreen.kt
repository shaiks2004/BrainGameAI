package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ads.AdController
import com.example.data.ads.BannerAdPlaceholder
import com.example.viewmodel.GameUiState
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.delay

@Composable
fun MainGameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val stats by viewModel.userStats.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Background cosmic gradient
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0D0D1E), // Deep midnight blue
                        Color(0xFF15102A), // Dark purple
                        Color(0xFF080714)  // Pitch black
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Main content based on state
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (val state = uiState) {
                    is GameUiState.Start -> {
                        StartScreen(
                            highScore = stats.highScore,
                            streak = stats.streak,
                            suggestedLevel = stats.currentLevel,
                            notificationsEnabled = notificationsEnabled,
                            onToggleNotifications = { enabled ->
                                viewModel.toggleNotifications(enabled, context)
                            },
                            onStartGame = { level ->
                                viewModel.startNewGame(level)
                            }
                        )
                    }
                    is GameUiState.Loading -> {
                        LoadingScreen()
                    }
                    is GameUiState.Memory -> {
                        MemoryScreen(
                            theme = state.theme,
                            words = state.words,
                            timeLeft = state.timeLeft,
                            onSkip = { viewModel.skipToRecall() }
                        )
                    }
                    is GameUiState.Recall -> {
                        RecallScreen(
                            theme = state.theme,
                            gridWords = state.gridWords,
                            selectedWords = state.selectedWords,
                            onWordToggled = { viewModel.toggleWordSelection(it) },
                            onSubmit = { viewModel.submitRecall() }
                        )
                    }
                    is GameUiState.Results -> {
                        ResultsScreen(
                            theme = state.theme,
                            correctCount = state.correctCount,
                            totalCount = state.totalTargetCount,
                            isWin = state.isWin,
                            tierFeedback = state.tierFeedback,
                            canWatchAd = state.canWatchAd,
                            onWatchAd = {
                                AdController.showRewardedAd(context) {
                                    viewModel.handleResumeAfterRewardedAd()
                                }
                            },
                            onRetry = {
                                viewModel.startNewGame(stats.currentLevel)
                            },
                            onMainMenu = {
                                viewModel.returnToStart()
                            }
                        )
                    }
                }
            }

            // Bottom Banner Ad section
            if (uiState !is GameUiState.Loading) {
                BannerAdPlaceholder(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun StartScreen(
    highScore: Int,
    streak: Int,
    suggestedLevel: Int,
    notificationsEnabled: Boolean,
    onToggleNotifications: (Boolean) -> Unit,
    onStartGame: (Int) -> Unit
) {
    var selectedLevel by remember { mutableStateOf(suggestedLevel) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // App Title Section with custom canvas brain logo
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(16.dp))
            GlowingBrainLogo()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "BRAIN TEST AI",
                color = Color(0xFF00CEC9), // Radiant Neon Teal
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.SansSerif,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Dynamic Neural Memory Recall",
                color = Color(0xFF8190B5),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }

        // High Score & Streak panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1D1B36))
                .border(1.dp, Color(0xFF32305A), RoundedCornerShape(16.dp))
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "High Score",
                    tint = Color(0xFFFFD700),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("HIGH RECALL", color = Color(0xFF8190B5), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text("$highScore Words", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(45.dp)
                    .background(Color(0xFF32305A))
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = "Daily Streak",
                    tint = Color(0xFFFF7675),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("DAILY STREAK", color = Color(0xFF8190B5), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text("$streak Days", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Difficulty selectors
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Select Neural Calibration Level:",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            DifficultyOption(
                levelNum = 1,
                title = "Level 1: Neural Starter",
                desc = "10 Words (Pass: 5 correct)",
                isSelected = selectedLevel == 1,
                onClick = { selectedLevel = 1 }
            )
            Spacer(modifier = Modifier.height(8.dp))
            DifficultyOption(
                levelNum = 2,
                title = "Level 2: Memory Architect",
                desc = "25 Words (Pass: 15 correct)",
                isSelected = selectedLevel == 2,
                onClick = { selectedLevel = 2 }
            )
            Spacer(modifier = Modifier.height(8.dp))
            DifficultyOption(
                levelNum = 3,
                title = "Level 3: Unconscious Oracle",
                desc = "50 Words (Pass: 40 correct)",
                isSelected = selectedLevel == 3,
                onClick = { selectedLevel = 3 }
            )
        }

        // Notification Toggle & Play Button
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (notificationsEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                        contentDescription = "Notifications",
                        tint = if (notificationsEnabled) Color(0xFF00CEC9) else Color(0xFF8190B5),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Daily Workout Reminders",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp
                    )
                }
                Switch(
                    checked = notificationsEnabled,
                    onCheckedChange = onToggleNotifications,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF00CEC9),
                        checkedTrackColor = Color(0xFF0984E3)
                    )
                )
            }

            Button(
                onClick = { onStartGame(selectedLevel) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00CEC9)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(12.dp)),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
            ) {
                Text(
                    text = "START COGNITIVE RECALL",
                    color = Color(0xFF080714),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun DifficultyOption(
    levelNum: Int,
    title: String,
    desc: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) Color(0xFF00CEC9) else Color(0xFF32305A)
    val background = if (isSelected) Color(0xFF1E283F) else Color(0xFF13112E)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .border(2.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(desc, color = Color(0xFF8190B5), fontSize = 12.sp)
        }
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Selected",
                tint = Color(0xFF00CEC9),
                modifier = Modifier.size(24.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .border(1.5.dp, Color(0xFF5F5D8F), CircleShape)
            )
        }
    }
}

@Composable
fun LoadingScreen() {
    val infiniteTransition = rememberInfiniteTransition(label = "rotating_brain")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Rotating outer ring
            Canvas(
                modifier = Modifier
                    .size(100.dp)
                    .rotate(rotation)
            ) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color(0xFF00CEC9), Color(0xFF6C5CE7), Color(0xFF00CEC9))
                    ),
                    startAngle = 0f,
                    sweepAngle = 280f,
                    useCenter = false,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Central icon
            Icon(
                imageVector = Icons.Default.Psychology,
                contentDescription = "AI Brain Core",
                tint = Color(0xFF00CEC9),
                modifier = Modifier.size(50.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "SYNTHESIZING COGNITIVE WORDS",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.5.sp
        )
        Text(
            text = "Gemini AI is generating thematic test patterns...",
            color = Color(0xFF8190B5),
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
fun MemoryScreen(
    theme: String,
    words: List<String>,
    timeLeft: Int,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Theme Panel
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "ACTIVE TESTING THEME",
                color = Color(0xFF00CEC9),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = theme,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
        }

        // Circular Progress Clock
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(140.dp)
        ) {
            val progress = timeLeft / 45f
            val animatedProgress by animateFloatAsState(
                targetValue = progress,
                animationSpec = tween(500, easing = LinearOutSlowInEasing),
                label = "timer_progress"
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Background Track
                drawCircle(
                    color = Color(0xFF222045),
                    radius = size.minDimension / 2,
                    style = Stroke(width = 8.dp.toPx())
                )
                // Glowing Arc
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color(0xFFFF7675), Color(0xFF6C5CE7), Color(0xFFFF7675))
                    ),
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$timeLeft",
                    color = if (timeLeft <= 5) Color(0xFFFF7675) else Color.White,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "SECONDS",
                    color = Color(0xFF8190B5),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Memorization Grid
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 16.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(words) { word ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1C1B36))
                            .border(1.dp, Color(0xFF32305A), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = word,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Ready to recall button
        Button(
            onClick = onSkip,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C5CE7)),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(12.dp))
        ) {
            Icon(Icons.Default.FlashOn, contentDescription = "Ready", tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text("I'VE MEMORIZED THEM ALL!", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun RecallScreen(
    theme: String,
    gridWords: List<String>,
    selectedWords: Set<String>,
    onWordToggled: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Theme & Recall banner
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "RECALL PHASE",
                color = Color(0xFFFF7675),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Select all words from: $theme",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Selected: ${selectedWords.size} words",
                color = Color(0xFF00CEC9),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Selection recall Grid
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 12.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(gridWords) { word ->
                    val isSelected = selectedWords.contains(word)
                    val background = if (isSelected) Color(0xFF00CEC9) else Color(0xFF13112E)
                    val textColor = if (isSelected) Color(0xFF080714) else Color.White
                    val borderColor = if (isSelected) Color(0xFF00CEC9) else Color(0xFF32305A)

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(background)
                            .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable { onWordToggled(word) }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = word,
                            color = textColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Submit Button
        Button(
            onClick = onSubmit,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00CEC9)),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(12.dp))
        ) {
            Text(
                text = "SUBMIT NEURAL RECALL",
                color = Color(0xFF080714),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
fun ResultsScreen(
    theme: String,
    correctCount: Int,
    totalCount: Int,
    isWin: Boolean,
    tierFeedback: String,
    canWatchAd: Boolean,
    onWatchAd: () -> Unit,
    onRetry: () -> Unit,
    onMainMenu: () -> Unit
) {
    var isSimulatingAd by remember { mutableStateOf(false) }

    if (isSimulatingAd) {
        MockRewardedAdOverlay(
            onAdFinished = {
                isSimulatingAd = false
                onWatchAd()
            }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(12.dp))
                Icon(
                    imageVector = if (isWin) Icons.Default.CheckCircle else Icons.Default.Cancel,
                    contentDescription = if (isWin) "Victory" else "Try Again",
                    tint = if (isWin) Color(0xFF00CEC9) else Color(0xFFFF7675),
                    modifier = Modifier.size(60.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isWin) "NEURAL LEVEL CLEARED!" else "CALIBRATION FAILED",
                    color = if (isWin) Color(0xFF00CEC9) else Color(0xFFFF7675),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Text(
                    text = theme,
                    color = Color(0xFF8190B5),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Central Ring Scoreboard
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(160.dp)
            ) {
                val percentage = if (totalCount > 0) correctCount.toFloat() / totalCount else 0f

                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color(0xFF1E1C38),
                        radius = size.minDimension / 2,
                        style = Stroke(width = 12.dp.toPx())
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = if (isWin) {
                                listOf(Color(0xFF00CEC9), Color(0xFF6C5CE7), Color(0xFF00CEC9))
                            } else {
                                listOf(Color(0xFFFF7675), Color(0xFFE84393), Color(0xFFFF7675))
                            }
                        ),
                        startAngle = -90f,
                        sweepAngle = percentage * 360f,
                        useCenter = false,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$correctCount",
                            color = Color.White,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "/$totalCount",
                            color = Color(0xFF8190B5),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Text(
                        text = "CORRECT WORDS",
                        color = Color(0xFF8190B5),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Tier Evaluation Feedback Panel
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1D1B36))
                    .border(1.dp, Color(0xFF32305A), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "NEURAL COGNITION RATING",
                    color = Color(0xFF8190B5),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = tierFeedback,
                    color = if (isWin) Color(0xFF00CEC9) else Color(0xFFFF7675),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
            }

            // Navigation Buttons
            Column(modifier = Modifier.fillMaxWidth()) {
                if (canWatchAd) {
                    Button(
                        onClick = { isSimulatingAd = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF7675)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.PlayCircle, contentDescription = "Watch Ad")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "RESUME LEVEL (WATCH MOCK AD)",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = if (isWin) Color(0xFF00CEC9) else Color(0xFF6C5CE7)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = if (isWin) Icons.Default.NavigateNext else Icons.Default.Replay,
                        contentDescription = "Retry Action"
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isWin) "PROCEED TO NEXT NEURAL LEVEL" else "TRY COGNITIVE TEST AGAIN",
                        color = if (isWin) Color(0xFF080714) else Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onMainMenu,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF8190B5)),
                    border = BorderStroke(1.dp, Color(0xFF32305A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Text("EXIT TO NEURAL DASHBOARD", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MockRewardedAdOverlay(onAdFinished: () -> Unit) {
    var countSeconds by remember { mutableStateOf(3) }

    LaunchedEffect(Unit) {
        while (countSeconds > 0) {
            delay(1000)
            countSeconds--
        }
        onAdFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.PlayCircleFilled,
                contentDescription = "AdMob Play",
                tint = Color(0xFF00CEC9),
                modifier = Modifier.size(80.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Simulating Rewarded Ad Video...",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Earning extra cognitive retry in: $countSeconds seconds",
                color = Color(0xFF8190B5),
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
            Spacer(modifier = Modifier.height(32.dp))
            LinearProgressIndicator(
                progress = { (3 - countSeconds) / 3f },
                color = Color(0xFF00CEC9),
                trackColor = Color(0xFF1E1C38),
                modifier = Modifier
                    .width(200.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
fun GlowingBrainLogo() {
    Canvas(
        modifier = Modifier
            .size(100.dp)
            .padding(8.dp)
    ) {
        // Draw deep cosmic brain lines using Canvas
        val center = Offset(size.width / 2, size.height / 2)
        val radiusLeft = size.width / 3
        val radiusRight = size.width / 3

        // Draw Left hemisphere
        drawArc(
            color = Color(0xFF00CEC9),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - radiusLeft * 1.2f, center.y - radiusLeft),
            size = androidx.compose.ui.geometry.Size(radiusLeft * 2, radiusLeft * 2),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )

        // Draw Right hemisphere
        drawArc(
            color = Color(0xFF6C5CE7),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - radiusRight * 0.8f, center.y - radiusRight),
            size = androidx.compose.ui.geometry.Size(radiusRight * 2, radiusRight * 2),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )

        // Draw core brain stem/hologram connector nodes
        drawCircle(
            color = Color.White,
            radius = 5.dp.toPx(),
            center = Offset(center.x, center.y - radiusLeft * 0.4f)
        )

        drawCircle(
            color = Color(0xFF00CEC9),
            radius = 4.dp.toPx(),
            center = Offset(center.x - radiusLeft * 0.6f, center.y)
        )

        drawCircle(
            color = Color(0xFF6C5CE7),
            radius = 4.dp.toPx(),
            center = Offset(center.x + radiusRight * 0.6f, center.y)
        )

        // Draw neon circuitry bridge lines
        drawLine(
            color = Color(0xFF00CEC9),
            start = Offset(center.x - radiusLeft * 0.6f, center.y),
            end = Offset(center.x, center.y - radiusLeft * 0.4f),
            strokeWidth = 2.dp.toPx()
        )

        drawLine(
            color = Color(0xFF6C5CE7),
            start = Offset(center.x + radiusRight * 0.6f, center.y),
            end = Offset(center.x, center.y - radiusLeft * 0.4f),
            strokeWidth = 2.dp.toPx()
        )

        drawLine(
            color = Color.White,
            start = Offset(center.x, center.y - radiusLeft * 0.4f),
            end = Offset(center.x, center.y + radiusLeft * 0.8f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
