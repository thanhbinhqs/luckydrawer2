package vn.name.binh.luckydrawer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.name.binh.luckydrawer.ui.components.LuckyWheel
import vn.name.binh.luckydrawer.ui.theme.LuckyDrawerTheme
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            LuckyDrawerTheme {
                val context = LocalContext.current
                val app = context.applicationContext as LuckyDrawerApplication
                val viewModel: MainViewModel = viewModel(
                    factory = MainViewModelFactory(app.database.playerDao(), app.database.resultDao())
                )
                LuckyDrawerApp(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LuckyDrawerApp(viewModel: MainViewModel) {
    val players by viewModel.players.collectAsState()
    val results by viewModel.results.collectAsState()
    val isSpinning by viewModel.isSpinning
    val winner by viewModel.winner
    val isEliminationMode by viewModel.isEliminationMode
    val targetRotation by viewModel.targetRotation
    
    val rotationAnimatable = remember { Animatable(0f) }
    val sheetState = rememberModalBottomSheetState()
    var showPlayerSheet by remember { mutableStateOf(false) }
    var showAddPlayerDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showWinnerDialog by remember { mutableStateOf(false) }

    LaunchedEffect(targetRotation) {
        if (targetRotation > 0f) {
            rotationAnimatable.animateTo(
                targetValue = targetRotation,
                animationSpec = tween(
                    durationMillis = 5000,
                    easing = FastOutSlowInEasing
                )
            )
            viewModel.onAnimationFinished(rotationAnimatable.value)
            showWinnerDialog = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Top Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showHistoryDialog = true }) {
                    Icon(Icons.Default.History, contentDescription = "History", tint = MaterialTheme.colorScheme.primary)
                }
                
                Surface(
                    onClick = { viewModel.toggleEliminationMode(!isEliminationMode) },
                    color = if (isEliminationMode) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape
                ) {
                    Text(
                        text = if (isEliminationMode) "Elimination" else "Normal",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = if (isEliminationMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = { showPlayerSheet = true }) {
                    Icon(Icons.Default.People, contentDescription = "Players", tint = MaterialTheme.colorScheme.primary)
                }
            }

            // Center Wheel
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(360.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LuckyWheel(
                        players = players,
                        rotationAngle = rotationAnimatable.value,
                        modifier = Modifier.fillMaxSize()
                    )
                    
                    Text(
                        "▼",
                        fontSize = 32.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-20).dp)
                    )

                    Surface(
                        onClick = { viewModel.spin() },
                        enabled = !isSpinning && players.isNotEmpty(),
                        shape = CircleShape,
                        color = if (isSpinning) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                        tonalElevation = 8.dp,
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSpinning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 3.dp
                                )
                            } else {
                                Text(
                                    "SPIN",
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    // Winner Dialog
    if (showWinnerDialog && winner != null) {
        WinnerDialog(
            playerName = winner?.name ?: "",
            onDismiss = {
                showWinnerDialog = false
                viewModel.clearWinner()
            }
        )
    }

    // Players Sheet
    if (showPlayerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPlayerSheet = false },
            sheetState = sheetState
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Players (${players.size})", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showAddPlayerDialog = true }) {
                        Icon(Icons.Default.AddCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                    items(players) { player ->
                        ListItem(
                            headlineContent = { Text(player.name) },
                            trailingContent = {
                                IconButton(onClick = { viewModel.deletePlayer(player) }, enabled = !isSpinning) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Other Dialogs...
    if (showAddPlayerDialog) {
        var playerName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPlayerDialog = false },
            title = { Text("New Player") },
            text = {
                OutlinedTextField(
                    value = playerName,
                    onValueChange = { playerName = it },
                    placeholder = { Text("Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (playerName.isNotBlank()) {
                        viewModel.addPlayer(playerName.trim())
                        showAddPlayerDialog = false
                        playerName = ""
                    }
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddPlayerDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("History") },
            text = {
                if (results.isEmpty()) {
                    Text("No records.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                        items(results) { result ->
                            ListItem(
                                headlineContent = { Text(result.playerName) },
                                supportingContent = { 
                                    Text(java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault()).format(result.timestamp))
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
fun WinnerDialog(playerName: String, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            ConfettiEffect()
            
            val scale by animateFloatAsState(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "scale"
            )

            Card(
                modifier = Modifier
                    .padding(32.dp)
                    .scale(scale),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp),
                        tint = Color(0xFFFFD700)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "CONGRATULATIONS!",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 2.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = playerName,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape
                    ) {
                        Text("AWESOME!")
                    }
                }
            }
        }
    }
}

@Composable
fun ConfettiEffect() {
    val particles = remember { List(150) { ConfettiParticle() } }
    val infiniteTransition = rememberInfiniteTransition(label = "confetti")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "progress"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        particles.forEach { particle ->
            val p = (progress + particle.delay) % 1f
            val y = p * size.height
            val x = particle.x * size.width + kotlin.math.sin(p * 15f + particle.delay * 10f) * 30.dp.toPx()
            val rotation = p * 720f + particle.rotationOffset
            
            drawContext.canvas.save()
            drawContext.canvas.translate(x, y)
            drawContext.canvas.rotate(rotation)
            
            val sizePx = particle.size.dp.toPx()
            when (particle.shape) {
                0 -> drawRect(color = particle.color, size = androidx.compose.ui.geometry.Size(sizePx, sizePx / 2), alpha = 1f - p)
                1 -> drawCircle(color = particle.color, radius = sizePx / 2, alpha = 1f - p)
                else -> {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(0f, -sizePx / 2)
                        lineTo(sizePx / 2, sizePx / 2)
                        lineTo(-sizePx / 2, sizePx / 2)
                        close()
                    }
                    drawPath(path = path, color = particle.color, alpha = 1f - p)
                }
            }
            drawContext.canvas.restore()
        }
    }
}

class ConfettiParticle {
    val x = Random.nextFloat()
    val delay = Random.nextFloat()
    val rotationOffset = Random.nextFloat() * 360f
    val size = Random.nextInt(8, 16)
    val shape = Random.nextInt(3) // 0: Rect, 1: Circle, 2: Triangle
    val color = Color(
        Random.nextInt(100, 256),
        Random.nextInt(100, 256),
        Random.nextInt(100, 256)
    )
}
