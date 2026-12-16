package ru.smartschedule.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private enum class ArcadeGame(
    val title: String,
    val subtitle: String,
    val accent: Color,
    val description: String
) {
    SNAKE("Змейка", "Собирай точки и не врежься в себя", Color(0xFF43A875), "Аркада · управление свайпом"),
    TETRIS("Тетрис", "Собирай линии из падающих фигур", Color(0xFF7972DB), "Головоломка · поворот фигур"),
    BLOCK_BLAST("Блок-бласт", "Заполняй ряды и столбцы блоками", Color(0xFFE58B59), "Пазл · ход за ходом"),
    DOODLE_JUMP("Doodle Jump", "Прыгай выше по платформам", Color(0xFF2A9DB3), "верiти"),
    TIC_TAC_TOE("Крестики-нолики", "Сыграй с ботом", Color(0xFF8966D8), "Бот может ошибаться"),
    BATTLESHIP("Морской бой", "Найди и потопи весь вражеский флот", Color(0xFF328DB4), "Стратегия · поиск по вероятностной карте")
}

@Composable
internal fun GamesScreen(modifier: Modifier = Modifier) {
    var activeGame by remember { mutableStateOf<ArcadeGame?>(null) }
    AnimatedContent(
        targetState = activeGame,
        modifier = modifier,
        transitionSpec = {
            (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 6 } + fadeIn()) togetherWith
                (slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 6 } + fadeOut())
        },
        label = "arcade-catalog-navigation"
    ) { game ->
        if (game == null) GameCatalog(onPlay = { activeGame = it })
        else GameSession(game = game, onBack = { activeGame = null })
    }
}

@Composable
private fun GameCatalog(onPlay: (ArcadeGame) -> Unit) {
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface.copy(alpha = 0.93f), MaterialTheme.colorScheme.background.copy(alpha = 0.91f), MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f))))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 17.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ИГРОВАЯ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                Text("Игры", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
                Text("6 игр", modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer, fontWeight = FontWeight.Bold)
            }
        }
        Text("Небольшая перемена - время сыграть партию", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ArcadeGame.entries.forEachIndexed { index, game ->
            val corner = if (index % 2 == 0) 27.dp else 20.dp
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Surface(
                    onClick = { onPlay(game) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = corner, topEnd = 17.dp, bottomEnd = corner, bottomStart = 17.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = androidx.compose.foundation.BorderStroke(1.dp, game.accent.copy(alpha = 0.26f)),
                    shadowElevation = 1.dp
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                        GameArtwork(game, Modifier.size(76.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(game.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            Text(game.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(game.description, style = MaterialTheme.typography.labelSmall, color = game.accent, fontWeight = FontWeight.SemiBold)
                        }
                        Text("▶", style = MaterialTheme.typography.titleMedium, color = game.accent, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f), shape = RoundedCornerShape(18.dp)) {
            Text("Все игры работают без интернета и не меняют расписание.", modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
private fun GameArtwork(game: ArcadeGame, modifier: Modifier = Modifier) {
    if (game == ArcadeGame.DOODLE_JUMP) {
        DoodleJumpArtwork(modifier)
        return
    }
    Canvas(modifier.clip(RoundedCornerShape(22.dp)).background(game.accent.copy(alpha = 0.13f))) {
        val unit = size.minDimension / 7f
        when (game) {
            ArcadeGame.SNAKE -> {
                val points = listOf(1 to 4, 2 to 4, 3 to 4, 3 to 3, 4 to 3)
                points.forEachIndexed { index, (x, y) ->
                    drawRoundRect(
                        color = game.accent,
                        topLeft = Offset(x * unit, y * unit),
                        size = Size(unit * 0.88f, unit * 0.88f),
                        cornerRadius = CornerRadius(unit * 0.26f)
                    )
                    if (index == points.lastIndex) drawCircle(Color.White, unit * 0.08f, Offset(x * unit + unit * 0.62f, y * unit + unit * 0.25f))
                }
                drawCircle(Color(0xFFFF826F), unit * 0.42f, Offset(5.35f * unit, 1.6f * unit))
            }
            ArcadeGame.TETRIS -> {
                val colors = listOf(Color(0xFF70D6F2), game.accent, Color(0xFFFFC45C), Color(0xFFE96A9A))
                val cells = listOf(1 to 1, 2 to 1, 3 to 1, 3 to 2, 3 to 3, 4 to 3, 5 to 3)
                cells.forEachIndexed { index, (x, y) ->
                    drawRoundRect(colors[index % colors.size], Offset(x * unit, y * unit), Size(unit * 0.9f, unit * 0.9f), CornerRadius(unit * 0.18f))
                }
            }
            ArcadeGame.BLOCK_BLAST -> {
                val cells = listOf(1 to 1, 2 to 1, 3 to 1, 1 to 2, 2 to 2, 3 to 2, 2 to 3, 4 to 4, 5 to 4, 4 to 5)
                cells.forEachIndexed { index, (x, y) ->
                    drawRoundRect(if (index % 3 == 0) game.accent else game.accent.copy(alpha = 0.72f), Offset(x * unit, y * unit), Size(unit * 0.86f, unit * 0.86f), CornerRadius(unit * 0.2f))
                }
            }
            ArcadeGame.DOODLE_JUMP -> Unit
            ArcadeGame.TIC_TAC_TOE -> {
                for (line in 0..2) {
                    val x = (2.1f + line * 1.25f) * unit
                    val y = (2.1f + line * 1.25f) * unit
                    if (line < 2) {
                        drawLine(game.accent.copy(alpha = 0.4f), Offset((3.15f + line * 1.25f) * unit, 1.5f * unit), Offset((3.15f + line * 1.25f) * unit, 5.5f * unit), strokeWidth = unit * 0.09f)
                        drawLine(game.accent.copy(alpha = 0.4f), Offset(1.5f * unit, (3.15f + line * 1.25f) * unit), Offset(5.5f * unit, (3.15f + line * 1.25f) * unit), strokeWidth = unit * 0.09f)
                    }
                    if (line == 0) drawLine(Color(0xFFE77C8B), Offset(x, y), Offset(x + 0.72f * unit, y + 0.72f * unit), strokeWidth = unit * 0.16f)
                    if (line == 1) drawCircle(game.accent, 0.38f * unit, Offset(x + 0.35f * unit, y + 0.35f * unit), style = Stroke(width = unit * 0.15f))
                }
            }
            ArcadeGame.BATTLESHIP -> {
                for (row in 0..5) for (col in 0..5) {
                    val color = if (row == 2 && col in 1..4) game.accent else Color(0xFF85C9E5).copy(alpha = 0.28f)
                    drawRoundRect(color, Offset((0.8f + col * 0.9f) * unit, (0.8f + row * 0.9f) * unit), Size(unit * 0.72f, unit * 0.72f), CornerRadius(unit * 0.12f))
                }
                drawCircle(Color(0xFFFF8A78), unit * 0.24f, Offset(4.4f * unit, 4.2f * unit))
            }
        }
    }
}

@Composable
private fun DoodleJumpArtwork(modifier: Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(22.dp)).background(ArcadeGame.DOODLE_JUMP.accent.copy(alpha = 0.13f))) {
        val unit = size.minDimension / 7f
        drawDoodleBall(
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            diameter = unit * 3.7f
        )
    }
}

@Composable
private fun GameSession(game: ArcadeGame, onBack: () -> Unit) {
    when (game) {
        ArcadeGame.SNAKE -> SnakeGame(onBack)
        ArcadeGame.TETRIS -> TetrisGame(onBack)
        ArcadeGame.BLOCK_BLAST -> BlockBlastGame(onBack)
        ArcadeGame.DOODLE_JUMP -> DoodleJumpGame(onBack)
        ArcadeGame.TIC_TAC_TOE -> TicTacToeGame(onBack)
        ArcadeGame.BATTLESHIP -> BattleshipGame(onBack)
    }
}

@Composable
private fun GameSessionColumn(game: ArcadeGame, score: Int, onBack: () -> Unit, scoreLabel: String = "ОЧКИ", scrollEnabled: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface.copy(alpha = 0.93f), MaterialTheme.colorScheme.background.copy(alpha = 0.91f), MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f))))
            .verticalScroll(rememberScrollState(), enabled = scrollEnabled)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(onClick = onBack, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) { Text("‹", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary) }
            }
            Column(Modifier.weight(1f)) {
                Text(game.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text(game.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ScoreBadge(score, scoreLabel)
        }
        content()
    }
}

@Composable
private fun ScoreBadge(score: Int, label: String) {
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.72f), fontSize = 9.sp)
            Text(score.toString(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun GameBoardFrame(content: @Composable BoxScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 18.dp, bottomEnd = 28.dp, bottomStart = 18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f))
    ) {
        Box(Modifier.fillMaxWidth().padding(9.dp)) { content() }
    }
}

private const val SNAKE_COLS = 12
private const val SNAKE_ROWS = 16
private enum class SnakeDirection(val dx: Int, val dy: Int) { UP(0, -1), RIGHT(1, 0), DOWN(0, 1), LEFT(-1, 0) }

@Composable
private fun SnakeGame(onBack: () -> Unit) {
    var reset by remember { mutableIntStateOf(0) }
    var snake by remember { mutableStateOf(listOf(7 * SNAKE_COLS + 5, 7 * SNAKE_COLS + 4, 7 * SNAKE_COLS + 3)) }
    var food by remember { mutableIntStateOf(3 * SNAKE_COLS + 8) }
    var direction by remember { mutableStateOf(SnakeDirection.RIGHT) }
    var score by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }

    LaunchedEffect(reset) {
        snake = listOf(7 * SNAKE_COLS + 5, 7 * SNAKE_COLS + 4, 7 * SNAKE_COLS + 3)
        food = 3 * SNAKE_COLS + 8
        direction = SnakeDirection.RIGHT
        score = 0
        gameOver = false
        while (true) {
            delay(175)
            if (!gameOver) {
                val head = snake.first()
                val x = head % SNAKE_COLS + direction.dx
                val y = head / SNAKE_COLS + direction.dy
                val next = y * SNAKE_COLS + x
                val eating = next == food
                val body = if (eating) snake else snake.dropLast(1)
                if (x !in 0 until SNAKE_COLS || y !in 0 until SNAKE_ROWS || next in body) {
                    gameOver = true
                } else {
                    snake = listOf(next) + body
                    if (eating) {
                        score += 10
                        if (snake.size == SNAKE_COLS * SNAKE_ROWS) gameOver = true
                        else {
                            var candidate = Random.nextInt(SNAKE_COLS * SNAKE_ROWS)
                            while (candidate in snake) candidate = Random.nextInt(SNAKE_COLS * SNAKE_ROWS)
                            food = candidate
                        }
                    }
                }
            }
        }
    }

    val boardColors = MaterialTheme.colorScheme
    fun turn(next: SnakeDirection) {
        val reverse = (direction == SnakeDirection.UP && next == SnakeDirection.DOWN) ||
            (direction == SnakeDirection.DOWN && next == SnakeDirection.UP) ||
            (direction == SnakeDirection.LEFT && next == SnakeDirection.RIGHT) ||
            (direction == SnakeDirection.RIGHT && next == SnakeDirection.LEFT)
        if (!reverse) direction = next
    }

    GameSessionColumn(ArcadeGame.SNAKE, score, onBack, scrollEnabled = false) {
        GameBoardFrame {
            Box(
                Modifier.fillMaxWidth().height(326.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .pointerInput(gameOver) {
                        var accumulated = Offset.Zero
                        var directionChosen = false
                        detectDragGestures(onDragStart = { accumulated = Offset.Zero; directionChosen = false }) { _, delta ->
                            if (!directionChosen && !gameOver) {
                                accumulated += delta
                                if (abs(accumulated.x) + abs(accumulated.y) > 26f) {
                                    turn(if (abs(accumulated.x) > abs(accumulated.y)) {
                                        if (accumulated.x > 0f) SnakeDirection.RIGHT else SnakeDirection.LEFT
                                    } else {
                                        if (accumulated.y > 0f) SnakeDirection.DOWN else SnakeDirection.UP
                                    })
                                    directionChosen = true
                                }
                            }
                        }
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val cell = min(size.width / SNAKE_COLS, size.height / SNAKE_ROWS)
                    val left = (size.width - cell * SNAKE_COLS) / 2f
                    val top = (size.height - cell * SNAKE_ROWS) / 2f
                    for (y in 0 until SNAKE_ROWS) for (x in 0 until SNAKE_COLS) {
                        val inset = cell * 0.06f
                        drawRoundRect(boardColors.outlineVariant.copy(alpha = 0.14f), Offset(left + x * cell + inset, top + y * cell + inset), Size(cell - inset * 2, cell - inset * 2), CornerRadius(cell * 0.18f))
                    }
                    val fruitInset = cell * 0.17f
                    drawRoundRect(Color(0xFFFF826F), Offset(left + (food % SNAKE_COLS) * cell + fruitInset, top + (food / SNAKE_COLS) * cell + fruitInset), Size(cell - fruitInset * 2, cell - fruitInset * 2), CornerRadius(cell * 0.4f))
                    snake.forEachIndexed { index, point ->
                        val inset = cell * 0.09f
                        val color = if (index == 0) Color(0xFF58D58E) else Color(0xFF43A875).copy(alpha = 1f - (index.coerceAtMost(12) * 0.018f))
                        drawRoundRect(color, Offset(left + (point % SNAKE_COLS) * cell + inset, top + (point / SNAKE_COLS) * cell + inset), Size(cell - inset * 2, cell - inset * 2), CornerRadius(cell * 0.3f))
                    }
                }
            }
        }
        if (gameOver) Text("Игра окончена · результат $score", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text("Проводи пальцем по полю в нужную сторону", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
        if (gameOver) FilledTonalButton(onClick = { reset++ }, modifier = Modifier.fillMaxWidth()) { Text("Играть ещё") }
    }
}

private data class FallingPiece(val id: Int, val cells: List<Pair<Int, Int>>)
private val TETRIS_SHAPES = listOf(
    listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0),
    listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1),
    listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1),
    listOf(1 to 0, 2 to 0, 0 to 1, 1 to 1),
    listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1),
    listOf(0 to 0, 0 to 1, 1 to 1, 2 to 1),
    listOf(2 to 0, 0 to 1, 1 to 1, 2 to 1)
)
private const val TETRIS_COLS = 10
private const val TETRIS_ROWS = 18

private fun rotatePiece(cells: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
    val rotated = cells.map { (x, y) -> y to -x }
    val minX = rotated.minOf { it.first }
    val minY = rotated.minOf { it.second }
    return rotated.map { (x, y) -> (x - minX) to (y - minY) }
}

private fun canPlacePiece(board: List<List<Int>>, piece: FallingPiece, x: Int, y: Int): Boolean = piece.cells.all { (dx, dy) ->
    val px = x + dx
    val py = y + dy
    px in 0 until TETRIS_COLS && py < TETRIS_ROWS && (py < 0 || board[py][px] == 0)
}

private fun nextFallingPiece(): FallingPiece {
    val id = Random.nextInt(TETRIS_SHAPES.size) + 1
    return FallingPiece(id, TETRIS_SHAPES[id - 1])
}

private fun tetrisColor(id: Int): Color = when (id) {
    1 -> Color(0xFF66D8ED)
    2 -> Color(0xFFF5D15B)
    3 -> Color(0xFFB178E6)
    4 -> Color(0xFF62CE9A)
    5 -> Color(0xFFE87878)
    6 -> Color(0xFF718DE8)
    else -> Color(0xFFEC9B54)
}

@Composable
private fun TetrisGame(onBack: () -> Unit) {
    var reset by remember { mutableIntStateOf(0) }
    var board by remember { mutableStateOf(List(TETRIS_ROWS) { List(TETRIS_COLS) { 0 } }) }
    var piece by remember { mutableStateOf(nextFallingPiece()) }
    var x by remember { mutableIntStateOf(3) }
    var y by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }

    val boardColors = MaterialTheme.colorScheme

    fun lockPiece() {
        val locked = board.map { it.toMutableList() }
        piece.cells.forEach { (dx, dy) ->
            val px = x + dx
            val py = y + dy
            if (py in 0 until TETRIS_ROWS && px in 0 until TETRIS_COLS) locked[py][px] = piece.id
        }
        val cleared = locked.count { row -> row.all { it != 0 } }
        val remaining = locked.filterNot { row -> row.all { it != 0 } }
        board = List(cleared) { List(TETRIS_COLS) { 0 } } + remaining
        score += when (cleared) { 1 -> 100; 2 -> 300; 3 -> 500; 4 -> 800; else -> 10 }
        piece = nextFallingPiece()
        x = 3
        y = 0
        if (!canPlacePiece(board, piece, x, y)) gameOver = true
    }

    LaunchedEffect(reset) {
        board = List(TETRIS_ROWS) { List(TETRIS_COLS) { 0 } }
        piece = nextFallingPiece()
        x = 3
        y = 0
        score = 0
        gameOver = false
        while (true) {
            delay(520)
            if (!gameOver) {
                if (canPlacePiece(board, piece, x, y + 1)) y++ else lockPiece()
            }
        }
    }

    fun move(dx: Int) { if (!gameOver && canPlacePiece(board, piece, x + dx, y)) x += dx }
    fun rotate() {
        val turned = piece.copy(cells = rotatePiece(piece.cells))
        if (!gameOver && canPlacePiece(board, turned, x, y)) piece = turned
    }
    fun hardDrop() {
        if (gameOver) return
        var dropped = 0
        while (canPlacePiece(board, piece, x, y + 1)) { y++; dropped++ }
        score += dropped * 2
        lockPiece()
    }

    GameSessionColumn(ArcadeGame.TETRIS, score, onBack) {
        GameBoardFrame {
            Canvas(Modifier.fillMaxWidth().height(350.dp).clip(RoundedCornerShape(20.dp)).background(boardColors.surfaceContainer)) {
                val cell = min(size.width / TETRIS_COLS, size.height / TETRIS_ROWS)
                val left = (size.width - cell * TETRIS_COLS) / 2f
                val top = (size.height - cell * TETRIS_ROWS) / 2f
                drawRoundRect(boardColors.surfaceContainer, Offset(left, top), Size(cell * TETRIS_COLS, cell * TETRIS_ROWS), CornerRadius(cell * 0.35f))
                for (row in 0 until TETRIS_ROWS) for (col in 0 until TETRIS_COLS) {
                    val id = board[row][col]
                    val inset = cell * 0.07f
                    if (id == 0) drawRoundRect(boardColors.outlineVariant.copy(alpha = 0.18f), Offset(left + col * cell + inset, top + row * cell + inset), Size(cell - 2 * inset, cell - 2 * inset), CornerRadius(cell * 0.15f))
                    else drawBlockCell(tetrisColor(id), left + col * cell, top + row * cell, cell)
                }
                if (!gameOver) piece.cells.forEach { (dx, dy) ->
                    val px = x + dx
                    val py = y + dy
                    if (py in 0 until TETRIS_ROWS) drawBlockCell(tetrisColor(piece.id), left + px * cell, top + py * cell, cell)
                }
            }
        }
        if (gameOver) Text("Стоп! Попробуй ещё раз", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.CenterHorizontally))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { move(-1) }, modifier = Modifier.weight(1f)) { Text("←") }
            FilledTonalButton(onClick = { rotate() }, modifier = Modifier.weight(1f)) { Text("Повернуть") }
            FilledTonalButton(onClick = { move(1) }, modifier = Modifier.weight(1f)) { Text("→") }
        }
        Button(onClick = { hardDrop() }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ArcadeGame.TETRIS.accent)) { Text("Сбросить фигуру", color = Color.White) }
        FilledTonalButton(onClick = { reset++ }, modifier = Modifier.fillMaxWidth()) { Text("Начать заново") }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBlockCell(color: Color, x: Float, y: Float, cell: Float) {
    val inset = cell * 0.07f
    drawRoundRect(color, Offset(x + inset, y + inset), Size(cell - 2 * inset, cell - 2 * inset), CornerRadius(cell * 0.2f))
    drawRoundRect(Color.White.copy(alpha = 0.2f), Offset(x + inset * 1.5f, y + inset * 1.5f), Size(cell - inset * 3, cell * 0.18f), CornerRadius(cell * 0.1f))
}

private data class BlastShape(val id: Int, val blocks: List<Pair<Int, Int>>) {
    val width: Int get() = (blocks.maxOfOrNull { it.first } ?: 0) + 1
    val height: Int get() = (blocks.maxOfOrNull { it.second } ?: 0) + 1
}
private data class BlastPiece(val shape: BlastShape, val color: Color) {
    val blocks: List<Pair<Int, Int>> get() = shape.blocks
    val width: Int get() = shape.width
    val height: Int get() = shape.height
}
private const val BLAST_SIZE = 8
private val BLAST_SHAPE_TEMPLATES = listOf(
    listOf(0 to 0),
    listOf(0 to 0, 1 to 0), listOf(0 to 0, 0 to 1),
    listOf(0 to 0, 1 to 0, 2 to 0), listOf(0 to 0, 0 to 1, 0 to 2),
    listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0), listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3),
    listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0), listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3, 0 to 4),
    listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1),
    listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1),
    listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1, 0 to 2, 1 to 2),
    listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1),
    listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1, 0 to 2, 1 to 2, 2 to 2),
    listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1, 0 to 2, 1 to 2, 2 to 2),
    listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1, 2 to 1, 2 to 2),
    listOf(0 to 0, 1 to 0, 2 to 0, 1 to 1, 1 to 2),
    listOf(0 to 0, 0 to 1, 1 to 1), listOf(1 to 0, 0 to 1, 1 to 1),
    listOf(0 to 0, 1 to 0, 1 to 1), listOf(1 to 0, 0 to 1, 1 to 1),
    listOf(0 to 0, 0 to 1, 0 to 2, 1 to 2), listOf(1 to 0, 1 to 1, 0 to 2, 1 to 2),
    listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 0 to 2), listOf(0 to 0, 1 to 0, 1 to 1, 1 to 2),
    listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1, 2 to 2), listOf(0 to 0, 0 to 1, 0 to 2, 1 to 0),
    listOf(1 to 0, 2 to 0, 0 to 1, 1 to 1), listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2),
    listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1), listOf(1 to 0, 0 to 1, 1 to 1, 0 to 2),
    listOf(0 to 0, 1 to 0, 2 to 0, 1 to 1), listOf(0 to 0, 0 to 1, 1 to 1, 0 to 2),
    listOf(0 to 0, 1 to 0, 1 to 1, 1 to 2), listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1),
    listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2), listOf(1 to 0, 1 to 1, 0 to 1, 0 to 2),
    listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1), listOf(1 to 0, 0 to 1, 1 to 1, 0 to 2)
).distinct().mapIndexed { index, cells -> BlastShape(index, cells) }
private val BLAST_PIECE_COLORS = listOf(
    Color(0xFF39A9DB), Color(0xFFEC8B52), Color(0xFF4FB68B),
    Color(0xFF9873D2), Color(0xFFE16C83), Color(0xFFD3AD48)
)

private fun canFitBlast(board: List<List<Boolean>>, piece: BlastShape, left: Int, top: Int): Boolean = piece.blocks.all { (dx, dy) ->
    val x = left + dx
    val y = top + dy
    x in 0 until BLAST_SIZE && y in 0 until BLAST_SIZE && !board[y][x]
}

private fun canFitBlast(board: List<List<Boolean>>, piece: BlastPiece, left: Int, top: Int): Boolean =
    canFitBlast(board, piece.shape, left, top)

private fun blastHasAnyFit(board: List<List<Boolean>>, shape: BlastShape): Boolean =
    (0 until BLAST_SIZE).any { row -> (0 until BLAST_SIZE).any { col -> canFitBlast(board, shape, col, row) } }

private enum class BlastDirectorMode { PURE_RANDOM, HELPFUL, CHALLENGE, SUDDEN_DEATH }
private data class BlastMaskResult(val board: Long, val rows: Set<Int>, val cols: Set<Int>)

private val BLAST_ROW_MASKS = List(BLAST_SIZE) { row -> 0xFFL shl (row * BLAST_SIZE) }
private val BLAST_COL_MASKS = List(BLAST_SIZE) { col ->
    (0 until BLAST_SIZE).fold(0L) { mask, row -> mask or (1L shl (row * BLAST_SIZE + col)) }
}
private val BLAST_PLACEMENT_MASKS: Map<Int, List<Long>> = BLAST_SHAPE_TEMPLATES.associate { shape ->
    shape.id to buildList {
        for (top in 0..(BLAST_SIZE - shape.height)) for (left in 0..(BLAST_SIZE - shape.width)) {
            var mask = 0L
            shape.blocks.forEach { (dx, dy) -> mask = mask or (1L shl ((top + dy) * BLAST_SIZE + left + dx)) }
            add(mask)
        }
    }
}

private fun blastBoardMask(board: List<List<Boolean>>): Long {
    var mask = 0L
    for (row in 0 until BLAST_SIZE) for (col in 0 until BLAST_SIZE) {
        if (board[row][col]) mask = mask or (1L shl (row * BLAST_SIZE + col))
    }
    return mask
}

private fun resolveBlastMask(board: Long, pieceMask: Long): BlastMaskResult {
    var next = board or pieceMask
    val rows = BLAST_ROW_MASKS.indices.filter { (next and BLAST_ROW_MASKS[it]) == BLAST_ROW_MASKS[it] }.toSet()
    val cols = BLAST_COL_MASKS.indices.filter { (next and BLAST_COL_MASKS[it]) == BLAST_COL_MASKS[it] }.toSet()
    rows.forEach { next = next and BLAST_ROW_MASKS[it].inv() }
    cols.forEach { next = next and BLAST_COL_MASKS[it].inv() }
    return BlastMaskResult(next, rows, cols)
}

private fun canPlayBlastTray(board: Long, shapes: List<BlastShape>): Boolean {
    val memo = HashMap<Pair<Long, List<Int>>, Boolean>()
    fun search(currentBoard: Long, remaining: List<BlastShape>): Boolean {
        if (remaining.isEmpty()) return true
        val key = currentBoard to remaining.map { it.id }.sorted()
        memo[key]?.let { return it }
        for (index in remaining.indices) {
            val shape = remaining[index]
            val nextPieces = remaining.filterIndexed { pieceIndex, _ -> pieceIndex != index }
            for (placement in BLAST_PLACEMENT_MASKS[shape.id].orEmpty()) {
                if ((currentBoard and placement) == 0L && search(resolveBlastMask(currentBoard, placement).board, nextPieces)) {
                    memo[key] = true
                    return true
                }
            }
        }
        memo[key] = false
        return false
    }
    return search(board, shapes)
}

private fun blastMoveCount(board: Long, shape: BlastShape): Int =
    BLAST_PLACEMENT_MASKS[shape.id].orEmpty().count { (board and it) == 0L }

private fun blastBestClear(board: Long, shape: BlastShape): Int =
    BLAST_PLACEMENT_MASKS[shape.id].orEmpty().asSequence()
        .filter { (board and it) == 0L }
        .map { placement ->
            val resolved = resolveBlastMask(board, placement)
            resolved.rows.size + resolved.cols.size
        }
        .maxOrNull() ?: 0

private fun chooseBlastDirectorMode(board: List<List<Boolean>>, elapsedSeconds: Int, deathThresholdSeconds: Int): BlastDirectorMode {
    val occupied = board.sumOf { row -> row.count { it } } / (BLAST_SIZE * BLAST_SIZE.toFloat())
    val fittingKinds = BLAST_SHAPE_TEMPLATES.count { blastHasAnyFit(board, it) }
    val scarcity = 1f - fittingKinds / BLAST_SHAPE_TEMPLATES.size.toFloat()
    val timePressure = (elapsedSeconds.toFloat() / deathThresholdSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val pressure = maxOf(timePressure, scarcity, occupied * 0.72f).coerceIn(0f, 1f)
    val helpfulChance = (0.34f - 0.24f * pressure).coerceIn(0.08f, 0.34f)
    val challengeChance = 0.28f + 0.34f * pressure
    val roll = kotlin.random.Random.nextFloat()
    return when {
        roll < helpfulChance -> BlastDirectorMode.HELPFUL
        roll < helpfulChance + (1f - helpfulChance - challengeChance) -> BlastDirectorMode.PURE_RANDOM
        else -> BlastDirectorMode.CHALLENGE
    }
}

/** Deals a hidden-mode tray with at least one fully playable order whenever the board allows it. */
private fun randomBlastTray(board: List<List<Boolean>>, mode: BlastDirectorMode): List<BlastPiece?>? {
    val boardMask = blastBoardMask(board)
    val fittingShapes = BLAST_SHAPE_TEMPLATES.filter { shape -> blastMoveCount(boardMask, shape) > 0 }
    if (fittingShapes.isEmpty()) return null

    var bestShapes: List<BlastShape>? = null
    var bestScore = if (mode == BlastDirectorMode.HELPFUL) Int.MIN_VALUE else Int.MAX_VALUE

    for (attempt in 0 until 96) {
        val candidate = List(3) { fittingShapes.random() }
        if (!canPlayBlastTray(boardMask, candidate)) continue
        if (mode == BlastDirectorMode.PURE_RANDOM) {
            bestShapes = candidate
            break
        }
        val moves = candidate.sumOf { blastMoveCount(boardMask, it) }
        val clears = candidate.sumOf { blastBestClear(boardMask, it) }
        val area = candidate.sumOf { it.blocks.size }
        val score = when (mode) {
            BlastDirectorMode.HELPFUL -> clears * 10_000 - moves + area
            BlastDirectorMode.CHALLENGE -> moves * 100 + clears * 5_000 - area
            BlastDirectorMode.SUDDEN_DEATH -> moves * 1_000 + clears * 50_000 - area * 10
            BlastDirectorMode.PURE_RANDOM -> 0
        }
        val better = if (mode == BlastDirectorMode.HELPFUL) score > bestScore else score < bestScore
        if (bestShapes == null || better) {
            bestShapes = candidate
            bestScore = score
        }
    }

    if (bestShapes == null) {
        search@ for (pieceCount in 2 downTo 1) {
            for (attempt in 0 until 160) {
                val candidate = List(pieceCount) { fittingShapes.random() }
                if (canPlayBlastTray(boardMask, candidate)) {
                    bestShapes = candidate
                    break@search
                }
            }
        }
    }
    val chosen = bestShapes ?: listOf(fittingShapes.random())
    val colors = BLAST_PIECE_COLORS.shuffled().take(3)
    return List(3) { index -> chosen.getOrNull(index)?.let { BlastPiece(it, colors[index]) } }
}

/** Occasionally deals a deliberately unplayable piece during the hidden endgame pressure. */
private fun randomBlastFailureTray(board: List<List<Boolean>>, failureChance: Float): List<BlastPiece?>? {
    if (kotlin.random.Random.nextFloat() >= failureChance) return null
    val mask = blastBoardMask(board)
    val playable = BLAST_SHAPE_TEMPLATES.filter { blastMoveCount(mask, it) > 0 }
    val impossible = BLAST_SHAPE_TEMPLATES.filter { blastMoveCount(mask, it) == 0 }
    if (playable.isEmpty() || impossible.isEmpty()) return null
    val shapes = listOf(playable.random(), impossible.random(), BLAST_SHAPE_TEMPLATES.random()).shuffled()
    val colors = BLAST_PIECE_COLORS.shuffled().take(3)
    return shapes.mapIndexed { index, shape -> BlastPiece(shape, colors[index]) }
}

private fun blastOrigin(anchorCol: Int, anchorRow: Int, piece: BlastPiece): Pair<Int, Int> =
    (anchorCol - piece.width / 2).coerceIn(0, BLAST_SIZE - piece.width) to
        (anchorRow - piece.height / 2).coerceIn(0, BLAST_SIZE - piece.height)

@Composable
private fun BlockBlastGame(onBack: () -> Unit) {
    val emptyBoard = remember { List(BLAST_SIZE) { List(BLAST_SIZE) { false } } }
    var board by remember { mutableStateOf(emptyBoard) }
    var gameOver by remember { mutableStateOf(false) }
    var playSeconds by remember { mutableIntStateOf(0) }
    var deathThresholdSeconds by remember { mutableIntStateOf(kotlin.random.Random.nextInt(600, 901)) }
    var suddenDeathActive by remember { mutableStateOf(false) }
    var suddenDeathTraysSurvived by remember { mutableIntStateOf(0) }
    var trayIsSuddenDeath by remember { mutableStateOf(false) }
    var gameSessionId by remember { mutableIntStateOf(0) }
    var tray by remember {
        mutableStateOf<List<BlastPiece?>>(
            randomBlastTray(emptyBoard, chooseBlastDirectorMode(emptyBoard, 0, deathThresholdSeconds)).orEmpty()
        )
    }
    var selected by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var turnsWithoutClear by remember { mutableIntStateOf(0) }
    var linesCleared by remember { mutableIntStateOf(0) }
    var hint by remember { mutableStateOf("Зажми фигуру внизу и перетащи на поле") }
    var dragPosition by remember { mutableStateOf<Offset?>(null) }
    var dragPieceIndex by remember { mutableIntStateOf(-1) }
    var flashRows by remember { mutableStateOf(emptySet<Int>()) }
    var flashCols by remember { mutableStateOf(emptySet<Int>()) }

    val boardColors = MaterialTheme.colorScheme
    fun anyMoves(nextBoard: List<List<Boolean>>, pieces: List<BlastPiece?>): Boolean = pieces.filterNotNull().any { piece ->
        (0 until BLAST_SIZE).any { row -> (0 until BLAST_SIZE).any { col -> canFitBlast(nextBoard, piece, col, row) } }
    }

    fun dealTray(nextBoard: List<List<Boolean>>, isSuddenDeath: Boolean): List<BlastPiece?>? {
        if (isSuddenDeath) {
            val failureChance = (0.15f + suddenDeathTraysSurvived * 0.20f).coerceAtMost(1f)
            val failureTray = randomBlastFailureTray(nextBoard, failureChance)
            if (failureTray != null) return failureTray
            return randomBlastTray(nextBoard, BlastDirectorMode.SUDDEN_DEATH)
        }
        return randomBlastTray(nextBoard, chooseBlastDirectorMode(nextBoard, playSeconds, deathThresholdSeconds))
    }

    LaunchedEffect(gameSessionId, gameOver) {
        if (gameOver) return@LaunchedEffect
        while (true) {
            delay(1_000)
            playSeconds++
            if (!suddenDeathActive && playSeconds >= deathThresholdSeconds) {
                suddenDeathActive = true
                suddenDeathTraysSurvived = 0
            }
        }
    }

    fun finishBlastGame(message: String) {
        gameOver = true
        playSeconds = 0
        deathThresholdSeconds = kotlin.random.Random.nextInt(600, 901)
        suddenDeathActive = false
        suddenDeathTraysSurvived = 0
        trayIsSuddenDeath = false
        hint = message
    }

    fun placeAt(anchorRow: Int, anchorCol: Int, pieceIndex: Int = selected) {
        if (gameOver) return
        val piece = tray.getOrNull(pieceIndex) ?: return
        val (left, top) = blastOrigin(anchorCol, anchorRow, piece)
        if (!canFitBlast(board, piece, left, top)) {
            hint = "Здесь фигура пересекается с блоками"
            return
        }
        val placed = board.map { it.toMutableList() }
        piece.blocks.forEach { (dx, dy) -> placed[top + dy][left + dx] = true }
        val fullRows = (0 until BLAST_SIZE).filter { row -> placed[row].all { it } }.toSet()
        val fullCols = (0 until BLAST_SIZE).filter { col -> (0 until BLAST_SIZE).all { row -> placed[row][col] } }.toSet()
        fullRows.forEach { row -> for (col in 0 until BLAST_SIZE) placed[row][col] = false }
        fullCols.forEach { col -> for (row in 0 until BLAST_SIZE) placed[row][col] = false }
        val nextBoard = placed.map { it.toList() }
        val remaining = tray.toMutableList().also { it[pieceIndex] = null }
        val remainingShapes = remaining.filterNotNull().map { it.shape }
        if (!trayIsSuddenDeath && !canPlayBlastTray(blastBoardMask(nextBoard), remainingShapes)) {
            hint = "Этот ход перекроет оставшиеся фигуры. Попробуй другую позицию"
            return
        }
        board = nextBoard

        val clearCount = fullRows.size + fullCols.size
        score += piece.blocks.size
        if (clearCount > 0) {
            combo = if (combo > 0 && turnsWithoutClear <= 2) combo + 1 else 1
            score += 10 * clearCount * clearCount * combo
            linesCleared += clearCount
            turnsWithoutClear = 0
            flashRows = fullRows
            flashCols = fullCols
            hint = if (combo > 1) "Комбо ×$combo · очищено линий: $clearCount" else "Линия очищена · отлично!"
        } else {
            turnsWithoutClear++
            if (turnsWithoutClear >= 3) combo = 0
            flashRows = emptySet()
            flashCols = emptySet()
            hint = if (combo > 0) "Комбо ×$combo · успей очистить линию за 2 хода" else "Хороший ход · заполняй ряды или столбцы"
        }

        if (remaining.all { it == null }) {
            if (trayIsSuddenDeath) suddenDeathTraysSurvived++
            val nextIsSuddenDeath = suddenDeathActive
            val nextTray = dealTray(board, nextIsSuddenDeath)
            if (nextTray == null) {
                tray = remaining
                finishBlastGame("Ходов больше нет · счёт $score")
            } else {
                tray = nextTray
                trayIsSuddenDeath = nextIsSuddenDeath
                selected = 0
                hint = if (clearCount > 0) "Новая тройка готова · комбо ×$combo" else "Новая тройка фигур готова"
            }
        } else {
            tray = remaining
            selected = remaining.indexOfFirst { it != null }.coerceAtLeast(0)
            if (!anyMoves(board, remaining)) {
                finishBlastGame("Ни одна оставшаяся фигура не помещается · счёт $score")
            }
        }
    }

    LaunchedEffect(flashRows, flashCols) {
        if (flashRows.isNotEmpty() || flashCols.isNotEmpty()) {
            delay(180)
            flashRows = emptySet()
            flashCols = emptySet()
        }
    }

    val density = LocalDensity.current
    val boardHeightPx = with(density) { 318.dp.toPx() }
    val trayGapPx = with(density) { 8.dp.toPx() }

    GameSessionColumn(ArcadeGame.BLOCK_BLAST, score, onBack, scrollEnabled = false) {
        GameBoardFrame {
            Box(
                Modifier.fillMaxWidth().pointerInput(board, tray, selected, gameOver) {
                    var dragStart: Offset? = null
                    var dragEnd: Offset? = null
                    detectDragGestures(
                        onDragStart = {
                            dragStart = it
                            dragEnd = it
                            dragPieceIndex = if (it.y >= boardHeightPx + trayGapPx) {
                                val gap = with(density) { 8.dp.toPx() }
                                val slotWidth = (size.width.toFloat() - gap * 2f) / 3f
                                floor(it.x / (slotWidth + gap)).toInt().coerceIn(0, 2)
                            } else -1
                            dragPosition = it
                        },
                        onDragEnd = {
                            val from = dragStart
                            val to = dragEnd
                            if (!gameOver && from != null && to != null && from.y >= boardHeightPx + trayGapPx && to.y <= boardHeightPx) {
                                val gap = with(density) { 8.dp.toPx() }
                                val slotWidth = (size.width.toFloat() - gap * 2f) / 3f
                                val pieceIndex = dragPieceIndex.takeIf { it in 0..2 }
                                    ?: floor(from.x / (slotWidth + gap)).toInt().coerceIn(0, 2)
                                val cell = min(size.width.toFloat() / BLAST_SIZE, boardHeightPx / BLAST_SIZE)
                                val left = (size.width.toFloat() - cell * BLAST_SIZE) / 2f
                                val top = (boardHeightPx - cell * BLAST_SIZE) / 2f
                                val col = floor((to.x - left) / cell).toInt()
                                val row = floor((to.y - top) / cell).toInt()
                                if (tray.getOrNull(pieceIndex) != null && col in 0 until BLAST_SIZE && row in 0 until BLAST_SIZE) {
                                    placeAt(row, col, pieceIndex)
                                }
                            }
                            dragStart = null
                            dragEnd = null
                            dragPosition = null
                            dragPieceIndex = -1
                        },
                        onDragCancel = {
                            dragStart = null
                            dragEnd = null
                            dragPosition = null
                            dragPieceIndex = -1
                        }
                    ) { change, dragAmount ->
                        dragEnd = (dragEnd ?: change.position) + dragAmount
                        dragPosition = dragEnd
                    }
                }
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Canvas(
                        Modifier.fillMaxWidth().height(318.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(boardColors.surfaceContainer)
                            .pointerInput(board, tray, selected, gameOver) {
                                detectTapGestures { tap ->
                                    val cell = min(size.width.toFloat() / BLAST_SIZE, size.height.toFloat() / BLAST_SIZE)
                                    val left = (size.width - cell * BLAST_SIZE) / 2f
                                    val top = (size.height - cell * BLAST_SIZE) / 2f
                                    val col = floor((tap.x - left) / cell).toInt()
                                    val row = floor((tap.y - top) / cell).toInt()
                                    if (col in 0 until BLAST_SIZE && row in 0 until BLAST_SIZE) placeAt(row, col)
                                }
                            }
                    ) {
                        val cell = min(size.width / BLAST_SIZE, size.height / BLAST_SIZE)
                        val left = (size.width - cell * BLAST_SIZE) / 2f
                        val top = (size.height - cell * BLAST_SIZE) / 2f
                        for (row in 0 until BLAST_SIZE) for (col in 0 until BLAST_SIZE) {
                            val inset = cell * 0.07f
                            val color = if (board[row][col]) ArcadeGame.BLOCK_BLAST.accent else boardColors.outlineVariant.copy(alpha = 0.18f)
                            drawRoundRect(color, Offset(left + col * cell + inset, top + row * cell + inset), Size(cell - inset * 2, cell - inset * 2), CornerRadius(cell * 0.18f))
                            if (board[row][col]) drawRoundRect(Color.White.copy(alpha = 0.22f), Offset(left + col * cell + inset * 1.5f, top + row * cell + inset * 1.5f), Size(cell - inset * 3, cell * 0.15f), CornerRadius(cell * 0.1f))
                            if (row in flashRows || col in flashCols) {
                                drawRoundRect(Color.White.copy(alpha = 0.58f), Offset(left + col * cell + inset, top + row * cell + inset), Size(cell - inset * 2, cell - inset * 2), CornerRadius(cell * 0.18f))
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tray.forEachIndexed { index, piece ->
                            val isSelected = index == selected && piece != null
                            val selectedColor by animateColorAsState(
                                if (isSelected) piece?.color?.copy(alpha = 0.22f) ?: MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerHigh,
                                label = "blast-piece-selection-$index"
                            )
                            Surface(
                                onClick = { if (piece != null && !gameOver) selected = index },
                                modifier = Modifier.weight(1f).height(96.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = selectedColor,
                                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, piece!!.color) else null
                            ) {
                                if (piece == null) Box(contentAlignment = Alignment.Center) { Text("✓", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                else Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                                    val cell = min(size.width / 4f, size.height / 4f)
                                    val width = piece.width * cell
                                    val height = piece.height * cell
                                    val left = (size.width - width) / 2f
                                    val top = (size.height - height) / 2f
                                    piece.blocks.forEach { (x, y) ->
                                        drawRoundRect(piece.color, Offset(left + x * cell, top + y * cell), Size(cell * 0.86f, cell * 0.86f), CornerRadius(cell * 0.2f))
                                    }
                                }
                            }
                        }
                    }
                }
                val previewPoint = dragPosition
                val previewPiece = tray.getOrNull(dragPieceIndex)
                if (previewPoint != null && previewPiece != null && previewPoint.y <= boardHeightPx) {
                    Canvas(Modifier.fillMaxWidth().height(318.dp)) {
                        val cell = min(size.width / BLAST_SIZE, boardHeightPx / BLAST_SIZE)
                        val left = (size.width - cell * BLAST_SIZE) / 2f
                        val top = (boardHeightPx - cell * BLAST_SIZE) / 2f
                        val anchorCol = floor((previewPoint.x - left) / cell).toInt()
                        val anchorRow = floor((previewPoint.y - top) / cell).toInt()
                        val (originCol, originRow) = blastOrigin(anchorCol, anchorRow, previewPiece)
                        val valid = canFitBlast(board, previewPiece, originCol, originRow)
                        val ghostColor = if (valid) previewPiece.color.copy(alpha = 0.58f) else Color(0xFFE65B61).copy(alpha = 0.58f)
                        if (valid) {
                            val simulated = board.map { it.toMutableList() }
                            previewPiece.blocks.forEach { (dx, dy) -> simulated[originRow + dy][originCol + dx] = true }
                            val completedRows = (0 until BLAST_SIZE).filter { simulated[it].all { cell -> cell } }
                            val completedCols = (0 until BLAST_SIZE).filter { col -> (0 until BLAST_SIZE).all { row -> simulated[row][col] } }
                            completedRows.forEach { row -> drawRoundRect(Color(0xFF75E0A5).copy(alpha = 0.22f), Offset(left, top + row * cell), Size(cell * BLAST_SIZE, cell), CornerRadius(cell * 0.18f)) }
                            completedCols.forEach { col -> drawRoundRect(Color(0xFF75E0A5).copy(alpha = 0.22f), Offset(left + col * cell, top), Size(cell, cell * BLAST_SIZE), CornerRadius(cell * 0.18f)) }
                        }
                        previewPiece.blocks.forEach { (dx, dy) ->
                            val inset = cell * 0.12f
                            drawRoundRect(ghostColor, Offset(left + (originCol + dx) * cell + inset, top + (originRow + dy) * cell + inset), Size(cell - 2 * inset, cell - 2 * inset), CornerRadius(cell * 0.22f))
                        }
                    }
                }
            }
        }
        Text(hint, style = MaterialTheme.typography.bodySmall, color = if (gameOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Линий очищено: $linesCleared", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (combo > 0) Text("КОМБО ×$combo", style = MaterialTheme.typography.labelMedium, color = ArcadeGame.BLOCK_BLAST.accent, fontWeight = FontWeight.Bold)
        }
        if (gameOver) Button(onClick = {
            board = List(BLAST_SIZE) { List(BLAST_SIZE) { false } }
            playSeconds = 0
            deathThresholdSeconds = kotlin.random.Random.nextInt(600, 901)
            suddenDeathActive = false
            suddenDeathTraysSurvived = 0
            trayIsSuddenDeath = false
            gameSessionId++
            tray = randomBlastTray(board, chooseBlastDirectorMode(board, playSeconds, deathThresholdSeconds)).orEmpty()
            selected = 0
            score = 0
            combo = 0
            turnsWithoutClear = 0
            linesCleared = 0
            gameOver = false
            hint = "Зажми фигуру внизу и перетащи на поле"
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ArcadeGame.BLOCK_BLAST.accent)) { Text("Новая партия", color = Color.White) }
        else Text("Можно перетащить или выбрать фигуру и коснуться клетки-позиции", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}


private data class DoodlePlatform(val x: Float, val y: Float)
private enum class DoodlePowerType { SPRING, JETPACK, SHIELD }
private data class DoodlePowerup(val x: Float, val y: Float, val type: DoodlePowerType)

private fun initialDoodlePlatforms() = listOf(
    DoodlePlatform(0.50f, 0.80f),
    DoodlePlatform(0.43f, 0.64f),
    DoodlePlatform(0.58f, 0.48f),
    DoodlePlatform(0.39f, 0.32f),
    DoodlePlatform(0.55f, 0.16f),
    DoodlePlatform(0.45f, 0.00f),
    DoodlePlatform(0.60f, -0.16f)
)

private fun initialDoodlePowerups() = listOf(
    DoodlePowerup(0.43f, 0.59f, DoodlePowerType.SPRING),
    DoodlePowerup(0.39f, 0.27f, DoodlePowerType.SHIELD),
    DoodlePowerup(0.55f, 0.11f, DoodlePowerType.JETPACK)
)

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDoodleBall(
    center: Offset,
    diameter: Float
) {
    val radius = diameter * 0.5f

    drawCircle(Color(0xFFFFD34E), radius, center)

    val eyeWidth = radius * 0.22f
    val eyeHeight = radius * 0.34f
    val eyeY = center.y - radius * 0.22f - eyeHeight / 2f
    val eyeOffset = radius * 0.32f
    drawOval(Color(0xFF20252D), Offset(center.x - eyeOffset - eyeWidth / 2f, eyeY), Size(eyeWidth, eyeHeight))
    drawOval(Color(0xFF20252D), Offset(center.x + eyeOffset - eyeWidth / 2f, eyeY), Size(eyeWidth, eyeHeight))

    val smile = Path().apply {
        moveTo(center.x - radius * 0.30f, center.y + radius * 0.24f)
        quadraticTo(center.x, center.y + radius * 0.57f, center.x + radius * 0.30f, center.y + radius * 0.24f)
    }
    drawPath(smile, Color(0xFF20252D), style = Stroke(width = radius * 0.075f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
}

@Composable
private fun DoodleJumpGame(onBack: () -> Unit) {
    var reset by remember { mutableIntStateOf(0) }
    var doodleAnimTime by remember { mutableFloatStateOf(0f) }
    var playerX by remember { mutableFloatStateOf(0.50f) }
    var targetX by remember { mutableFloatStateOf(0.50f) }
    var playerY by remember { mutableFloatStateOf(0.67f) }
    var velocityY by remember { mutableFloatStateOf(-1.15f) }
    var cameraY by remember { mutableFloatStateOf(0f) }
    var platforms by remember { mutableStateOf(initialDoodlePlatforms()) }
    var powerups by remember { mutableStateOf(initialDoodlePowerups()) }
    var jetpackFrames by remember { mutableIntStateOf(0) }
    var springFrames by remember { mutableIntStateOf(0) }
    var shieldReady by remember { mutableStateOf(false) }
    var powerMessage by remember { mutableStateOf("Лови бонусы: пружина · ранец · щит") }
    var score by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }
    val boardColors = MaterialTheme.colorScheme

    LaunchedEffect(reset) {
        doodleAnimTime = 0f
        playerX = 0.50f
        targetX = 0.50f
        playerY = 0.67f
        velocityY = -1.15f
        cameraY = 0f
        platforms = initialDoodlePlatforms()
        powerups = initialDoodlePowerups()
        jetpackFrames = 0
        springFrames = 0
        shieldReady = false
        powerMessage = "Лови бонусы: пружина · ранец · щит"
        score = 0
        gameOver = false
        while (true) {
            delay(16)
            if (!gameOver) {
                val step = 0.016f
                doodleAnimTime += step
                val oldFoot = playerY + 0.086f
                playerX += (targetX - playerX) * 0.16f
                if (jetpackFrames > 0) {
                    jetpackFrames--
                    velocityY = -1.45f
                } else {
                    velocityY += 2.9f * step
                }
                if (springFrames > 0) springFrames--
                playerY += velocityY * step

                val pickup = powerups.firstOrNull { item ->
                    abs(playerX - item.x) < 0.075f && abs(playerY - item.y) < 0.075f
                }
                if (pickup != null) {
                    powerups = powerups - pickup
                    when (pickup.type) {
                        DoodlePowerType.SPRING -> {
                            velocityY = -1.9f
                            springFrames = 24
                            score += 50
                            powerMessage = "Пружина! Прыжок выше обычного"
                        }
                        DoodlePowerType.JETPACK -> {
                            jetpackFrames = 105
                            velocityY = -1.45f
                            score += 100
                            powerMessage = "Реактивный ранец! Лети вверх"
                        }
                        DoodlePowerType.SHIELD -> {
                            shieldReady = true
                            score += 50
                            powerMessage = "Щит готов - спасёт от одного падения"
                        }
                    }
                }

                if (velocityY > 0f) {
                    val landed = platforms.firstOrNull { platform ->
                        oldFoot <= platform.y && playerY + 0.086f >= platform.y && abs(playerX - platform.x) < 0.15f
                    }
                    if (landed != null) {
                        velocityY = -1.15f
                        score += 20
                    }
                }
                if (playerY - cameraY < 0.34f) cameraY = playerY - 0.34f
                score = max(score, ((0.67f - playerY) * 1_000f).toInt().coerceAtLeast(0))
                if (playerY - cameraY > 1.08f) {
                    if (shieldReady) {
                        shieldReady = false
                        playerY = cameraY + 0.96f
                        velocityY = -1.2f
                        powerMessage = "Щит поймал тебя! Продолжай прыгать"
                    } else gameOver = true
                }

                val kept = platforms.filter { it.y - cameraY < 1.15f }.toMutableList()
                val keptPowerups = powerups.filter { it.y - cameraY < 1.15f }.toMutableList()
                var highestY = kept.minOfOrNull { it.y } ?: playerY
                var previousX = kept.minByOrNull { it.y }?.x ?: playerX
                while (highestY - cameraY > -0.18f) {
                    highestY -= 0.155f
                    previousX = (previousX + Random.nextFloat() * 0.38f - 0.19f).coerceIn(0.14f, 0.86f)
                    kept += DoodlePlatform(previousX, highestY)
                    if (Random.nextFloat() < 0.22f) {
                        val type = DoodlePowerType.entries.random()
                        keptPowerups += DoodlePowerup(previousX, highestY - 0.045f, type)
                    }
                }
                platforms = kept
                powerups = keptPowerups
            }
        }
    }

    GameSessionColumn(ArcadeGame.DOODLE_JUMP, score, onBack, scrollEnabled = false) {
        GameBoardFrame {
            Canvas(
                Modifier.fillMaxWidth().height(340.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(boardColors.surfaceContainer)
                    .pointerInput(gameOver) {
                        detectDragGestures { change, _ ->
                            targetX = (change.position.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                        }
                    }
            ) {
                val width = size.width
                val height = size.height
                for (index in 0 until 19) {
                    val baseX = ((index * 73 + 29) % 101) / 100f * width
                    val baseY = ((index * 47 + 13) % 97) / 100f * height
                    val phase = doodleAnimTime * (0.65f + index % 3 * 0.22f) + index * 1.4f
                    val particleX = baseX + sin(phase) * width * 0.012f
                    val particleY = baseY + sin(phase * 0.8f + 1f) * height * 0.009f
                    val pulse = 0.5f + 0.5f * sin(phase * 1.3f)
                    val radius = 1.2f + pulse * 1.6f
                    val tint = if (index % 2 == 0) boardColors.primary else ArcadeGame.DOODLE_JUMP.accent
                    val center = Offset(particleX, particleY)
                    drawCircle(tint.copy(alpha = 0.035f + pulse * 0.055f), radius * 3f, center)
                    drawCircle(tint.copy(alpha = 0.09f + pulse * 0.1f), radius, center)
                    if (index % 4 == 0) {
                        drawLine(tint.copy(alpha = 0.08f), Offset(particleX - radius * 2.8f, particleY + radius), center, strokeWidth = radius * 0.45f)
                    }
                }
                platforms.forEachIndexed { index, platform ->
                    val screenY = platform.y - cameraY
                    if (screenY in -0.06f..1.06f) {
                        val platformWidth = width * 0.23f
                        val platformHeight = max(7f, height * 0.022f)
                        val left = platform.x * width - platformWidth / 2f
                        drawRoundRect(
                            color = Color(0xFF1D3E4B).copy(alpha = 0.11f),
                            topLeft = Offset(left, screenY * height + platformHeight * 0.38f),
                            size = Size(platformWidth, platformHeight * 0.8f),
                            cornerRadius = CornerRadius(platformHeight / 2f)
                        )
                        drawRoundRect(
                            color = if (index % 4 == 0) Color(0xFF55C794) else ArcadeGame.DOODLE_JUMP.accent,
                            topLeft = Offset(left, screenY * height),
                            size = Size(platformWidth, platformHeight),
                            cornerRadius = CornerRadius(platformHeight / 2f)
                        )
                        drawRoundRect(
                            Color.White.copy(alpha = 0.3f),
                            topLeft = Offset(left + platformWidth * 0.12f, screenY * height + platformHeight * 0.16f),
                            size = Size(platformWidth * 0.76f, platformHeight * 0.2f),
                            cornerRadius = CornerRadius(platformHeight / 4f)
                        )
                    }
                }
                powerups.forEachIndexed { index, item ->
                    val y = item.y - cameraY + sin(doodleAnimTime * 3f + index * 1.4f) * 0.007f
                    if (y in -0.08f..1.08f) {
                        val center = Offset(item.x * width, y * height)
                        val radius = min(width, height) * (0.032f + 0.002f * sin(doodleAnimTime * 5f + index))
                        drawCircle(ArcadeGame.DOODLE_JUMP.accent.copy(alpha = 0.09f + 0.06f * abs(sin(doodleAnimTime * 3f + index))), radius * 1.75f, center)
                        when (item.type) {
                            DoodlePowerType.SPRING -> {
                                drawCircle(Color(0xFF62D7AA), radius, center)
                                drawLine(Color.White, Offset(center.x - radius * 0.5f, center.y), Offset(center.x - radius * 0.15f, center.y - radius * 0.42f), strokeWidth = 2.5f)
                                drawLine(Color.White, Offset(center.x - radius * 0.15f, center.y - radius * 0.42f), Offset(center.x + radius * 0.18f, center.y + radius * 0.42f), strokeWidth = 2.5f)
                                drawLine(Color.White, Offset(center.x + radius * 0.18f, center.y + radius * 0.42f), Offset(center.x + radius * 0.5f, center.y), strokeWidth = 2.5f)
                            }
                            DoodlePowerType.JETPACK -> {
                                drawRoundRect(Color(0xFFFFA452), Offset(center.x - radius * 0.55f, center.y - radius * 0.7f), Size(radius * 1.1f, radius * 1.4f), CornerRadius(radius * 0.2f))
                                drawCircle(Color(0xFFFFE082), radius * 0.23f, Offset(center.x, center.y + radius * 0.8f))
                                drawCircle(Color(0xFFFF7043), radius * 0.14f, Offset(center.x, center.y + radius * 1.02f))
                            }
                            DoodlePowerType.SHIELD -> {
                                drawCircle(Color(0xFF9886F2), radius, center)
                                drawCircle(Color.White, radius * 0.66f, center, style = Stroke(width = 2.6f))
                            }
                        }
                    }
                }
                val center = Offset(playerX * width, (playerY - cameraY) * height)
                val heroWidth = min(width, height) * 0.15f
                val heroHeight = min(width, height) * 0.16f
                val glowPulse = 0.92f + 0.08f * (0.5f + 0.5f * sin(doodleAnimTime * 5f))
                if (shieldReady) {
                    drawCircle(Color(0xFF9886F2).copy(alpha = 0.12f), heroWidth * 0.72f * glowPulse, center)
                    drawCircle(Color(0xFF9886F2).copy(alpha = 0.72f), heroWidth * 0.66f * glowPulse, center, style = Stroke(width = 3.4f))
                }
                drawDoodleBall(
                    center = center,
                    diameter = min(heroWidth, heroHeight)
                )
            }
        }
        if (gameOver) Text("Прыжок окончен · $score очков", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.CenterHorizontally))
        val activePowerText = when {
            jetpackFrames > 0 -> "Реактивный ранец активен!"
            shieldReady -> "Щит заряжен и спасёт от падения"
            else -> powerMessage
        }
        Text(activePowerText, style = MaterialTheme.typography.bodySmall, color = ArcadeGame.DOODLE_JUMP.accent, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text("Веди пальцем по полю - кнопки управления не нужны", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
        if (gameOver) Button(
            onClick = { reset++ },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = ArcadeGame.DOODLE_JUMP.accent)
        ) { Text("Прыгнуть снова", color = Color.White) }
    }
}

@Composable
private fun TicTacToeGame(onBack: () -> Unit) {
    var board by remember { mutableStateOf(List(9) { TIC_EMPTY }) }
    var botTurn by remember { mutableStateOf(false) }
    var humanWins by remember { mutableIntStateOf(0) }
    var botWins by remember { mutableIntStateOf(0) }
    var draws by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Ты ходишь первым · X") }
    val winner = ticTacToeWinner(board)
    val draw = winner == null && board.none { it == TIC_EMPTY }
    val roundOver = winner != null || draw
    val winningCells = ticTacToeWinningLine(board)?.toSet().orEmpty()

    LaunchedEffect(board, botTurn) {
        if (botTurn && winner == null && board.any { it == TIC_EMPTY }) {
            delay(360)
            val move = ticTacToeChooseMove(board)
            if (move >= 0) {
                val next = board.toMutableList().also { it[move] = TIC_BOT }
                board = next
                when {
                    ticTacToeWinner(next) == TIC_BOT -> { botWins++; status = "Бот нашёл победную комбинацию" }
                    next.none { it == TIC_EMPTY } -> { draws++; status = "Ничья · партия завершилась без победителя" }
                    else -> status = "Твой ход · найди способ не проиграть"
                }
            }
            botTurn = false
        }
    }

    fun play(cell: Int) {
        if (botTurn || board[cell] != TIC_EMPTY || roundOver) return
        val next = board.toMutableList().also { it[cell] = TIC_HUMAN }
        board = next
        when {
            ticTacToeWinner(next) == TIC_HUMAN -> { humanWins++; status = "Ты победил! Бот ошибся" }
            next.none { it == TIC_EMPTY } -> { draws++; status = "Ничья · партия завершилась без победителя" }
            else -> { botTurn = true; status = "Бот просчитывает все продолжения…" }
        }
    }

    GameSessionColumn(ArcadeGame.TIC_TAC_TOE, humanWins, onBack, scoreLabel = "ПОБЕДЫ", scrollEnabled = false) {
        Surface(color = ArcadeGame.TIC_TAC_TOE.accent.copy(alpha = 0.1f), shape = RoundedCornerShape(18.dp)) {
            Text(status, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            for (row in 0..2) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    for (col in 0..2) {
                        val cell = row * 3 + col
                        val mark = board[cell]
                        val highlighted = cell in winningCells
                        val container by animateColorAsState(
                            when {
                                highlighted -> ArcadeGame.TIC_TAC_TOE.accent.copy(alpha = 0.24f)
                                mark == TIC_HUMAN -> MaterialTheme.colorScheme.secondaryContainer
                                mark == TIC_BOT -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            label = "tic-cell-$cell"
                        )
                        Surface(
                            onClick = { play(cell) },
                            enabled = mark == TIC_EMPTY && !botTurn && !roundOver,
                            modifier = Modifier.weight(1f).aspectRatio(1f),
                            shape = RoundedCornerShape(if (highlighted) 27.dp else 20.dp),
                            color = container,
                            border = androidx.compose.foundation.BorderStroke(1.dp, ArcadeGame.TIC_TAC_TOE.accent.copy(alpha = if (mark == TIC_EMPTY) 0.12f else 0.32f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimatedContent(targetState = mark, label = "tic-mark-$cell") { visibleMark ->
                                    Text(
                                        when (visibleMark) { TIC_HUMAN -> "×"; TIC_BOT -> "○"; else -> "" },
                                        style = MaterialTheme.typography.displayLarge,
                                        color = if (visibleMark == TIC_HUMAN) MaterialTheme.colorScheme.secondary else ArcadeGame.TIC_TAC_TOE.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniStat("ТЫ · X", humanWins, MaterialTheme.colorScheme.secondaryContainer)
            MiniStat("БОТ · O", botWins, MaterialTheme.colorScheme.primaryContainer)
            MiniStat("НИЧЬИ", draws, MaterialTheme.colorScheme.tertiaryContainer)
        }
        Text("Бот стремится выиграть, а если это невозможно - добиться ничьей. Он может ошибаться.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (roundOver) FilledTonalButton(
            onClick = { board = List(9) { TIC_EMPTY }; botTurn = false; status = "Ты ходишь первым · X" },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Новая партия") }
    }
}

@Composable
private fun RowScope.MiniStat(label: String, value: Int, color: Color) {
    Surface(modifier = Modifier.weight(1f), color = color, shape = RoundedCornerShape(15.dp)) {
        Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
            Text(value.toString(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        }
    }
}

private enum class SeaBattlePhase { SETUP, HUMAN_TURN, BOT_TURN, HUMAN_WON, BOT_WON }

@Composable
private fun BattleshipGame(onBack: () -> Unit) {
    var phase by remember { mutableStateOf(SeaBattlePhase.SETUP) }
    var playerFleet by remember { mutableStateOf<List<NavalShip>>(emptyList()) }
    var botFleet by remember { mutableStateOf<List<NavalShip>>(emptyList()) }
    var playerShots by remember { mutableStateOf<Map<Int, NavalMark>>(emptyMap()) }
    var botShots by remember { mutableStateOf<Map<Int, NavalMark>>(emptyMap()) }
    var playerSunk by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var botSunk by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var selectedShipId by remember { mutableIntStateOf(0) }
    var horizontal by remember { mutableStateOf(true) }
    var showOwnFleet by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Расставь корабли на сетке или выбери случайную расстановку") }
    var totalShots by remember { mutableIntStateOf(0) }
    val remainingToPlace = NAVAL_SHIP_TYPES.filterNot { type -> playerFleet.any { it.typeId == type.id } }
    val remainingLengths = remainingToPlace.map { it.length }.distinct().sortedDescending()
    val selectedShip = NAVAL_SHIP_TYPES.firstOrNull { it.id == selectedShipId && remainingToPlace.any { pending -> pending.id == it.id } }
    val gameFinished = phase == SeaBattlePhase.HUMAN_WON || phase == SeaBattlePhase.BOT_WON

    fun randomizeFleet() {
        playerFleet = randomNavalFleet()
        selectedShipId = -1
        message = "Флот расставлен по правилам · корабли не соприкасаются"
    }

    fun placeShip(anchor: Int) {
        if (phase != SeaBattlePhase.SETUP) return
        val type = selectedShip ?: return
        val cells = navalPlacement(anchor, type.length, horizontal)
        if (cells == null) {
            message = "Корабль не помещается в этом направлении"
            return
        }
        if (!canPlaceNavalShip(playerFleet, cells)) {
            message = "Нужен зазор в одну клетку - даже по диагонали"
            return
        }
        playerFleet = playerFleet + NavalShip(type.id, cells)
        val nextType = NAVAL_SHIP_TYPES.firstOrNull { candidate -> playerFleet.none { it.typeId == candidate.id } }
        selectedShipId = nextType?.id ?: -1
        message = if (nextType == null) "Флот готов · начинай бой" else "${type.name} размещён · выбери следующий корабль"
    }

    fun beginBattle() {
        if (playerFleet.size != NAVAL_SHIP_TYPES.size) return
        botFleet = randomNavalFleet()
        playerShots = emptyMap()
        botShots = emptyMap()
        playerSunk = emptySet()
        botSunk = emptySet()
        totalShots = 0
        showOwnFleet = false
        message = "Твой ход · выбери клетку на карте целей"
        phase = SeaBattlePhase.HUMAN_TURN
    }

    fun fireAt(cell: Int) {
        if (phase != SeaBattlePhase.HUMAN_TURN || showOwnFleet || cell in playerShots) return
        val result = fireNavalShot(botFleet, playerShots, cell)
        playerShots = result.marks
        totalShots++
        val hit = navalShooterKeepsTurn(result.marks.getValue(cell))
        if (result.sunkShipId != null) playerSunk = playerSunk + result.sunkShipId
        when {
            playerSunk.size == NAVAL_SHIP_TYPES.size -> {
                phase = SeaBattlePhase.HUMAN_WON
                message = "Победа! Весь вражеский флот потоплен за $totalShots выстрелов"
            }
            hit -> {
                phase = SeaBattlePhase.HUMAN_TURN
                message = if (result.sunkShipId != null) "Потопил ${NAVAL_SHIP_TYPES[result.sunkShipId].name} · стреляй ещё" else "Попадание · твой ход продолжается"
            }
            else -> {
                message = "Мимо · теперь ход бота"
                phase = SeaBattlePhase.BOT_TURN
            }
        }
    }

    LaunchedEffect(phase) {
        if (phase == SeaBattlePhase.BOT_TURN) {
            var botKeepsTurn = true
            var observedShots = botShots
            var sunkShips = botSunk
            while (botKeepsTurn) {
                delay(520)
                val cell = chooseNavalShot(observedShots, sunkShips)
                if (cell < 0) {
                    message = "Все клетки проверены · твой ход"
                    phase = SeaBattlePhase.HUMAN_TURN
                    botKeepsTurn = false
                    continue
                }
                val result = fireNavalShot(playerFleet, observedShots, cell)
                observedShots = result.marks
                botShots = observedShots
                totalShots++
                val hit = navalShooterKeepsTurn(result.marks.getValue(cell))
                val nextSunk = result.sunkShipId?.let { sunkShips + it } ?: sunkShips
                if (result.sunkShipId != null) {
                    sunkShips = nextSunk
                    botSunk = sunkShips
                }

                if (nextSunk.size == NAVAL_SHIP_TYPES.size) {
                    phase = SeaBattlePhase.BOT_WON
                    message = "Флот потоплен · бот победил за $totalShots выстрелов"
                    botKeepsTurn = false
                } else if (hit) {
                    phase = SeaBattlePhase.BOT_TURN
                    message = if (result.sunkShipId != null) "Бот потопил ${NAVAL_SHIP_TYPES[result.sunkShipId].name} и стреляет снова" else "Бот попал и стреляет ещё раз"
                } else {
                    phase = SeaBattlePhase.HUMAN_TURN
                    message = "Бот промахнулся · твой ход"
                    botKeepsTurn = false
                }
            }
        }
    }

    val statusColor = when (phase) {
        SeaBattlePhase.HUMAN_WON -> MaterialTheme.colorScheme.secondaryContainer
        SeaBattlePhase.BOT_WON -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val sunkForBadge = playerSunk.size
    GameSessionColumn(ArcadeGame.BATTLESHIP, sunkForBadge, onBack, scoreLabel = "ПОТОПЛЕНО") {
        Surface(color = statusColor, shape = RoundedCornerShape(18.dp)) {
            Text(message, modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
        }

        if (phase == SeaBattlePhase.SETUP) {
            Text("Твой флот · 10 кораблей · 20 клеток", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            if (remainingToPlace.isEmpty()) {
                Text("Все корабли стоят · можно начинать", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            } else {
                Text("Выбери корабль и коснись клетки, где будет его нос", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    remainingLengths.forEach { length ->
                        val nextShip = remainingToPlace.first { it.length == length }
                        FilterChip(
                            selected = selectedShip?.length == length,
                            onClick = { selectedShipId = nextShip.id },
                            label = { Text("${length}-палубный ×${remainingToPlace.count { it.length == length }}", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ArcadeGame.BATTLESHIP.accent.copy(alpha = 0.22f))
                        )
                    }
                }
                FilledTonalButton(onClick = { horizontal = !horizontal }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (horizontal) "Положение: горизонтально · повернуть" else "Положение: вертикально · повернуть")
                }
            }
            NavalBoard(fleet = playerFleet, marks = emptyMap(), revealFleet = true, enabled = selectedShip != null, onCell = ::placeShip)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { if (playerFleet.isNotEmpty()) { val undone = playerFleet.last(); playerFleet = playerFleet.dropLast(1); selectedShipId = undone.typeId; message = "${NAVAL_SHIP_TYPES[undone.typeId].name} снят" } }, modifier = Modifier.weight(1f), enabled = playerFleet.isNotEmpty()) { Text("Отменить последний") }
                FilledTonalButton(onClick = ::randomizeFleet, modifier = Modifier.weight(1f)) { Text("Случайно") }
            }
            Text("Корабли нельзя ставить вплотную - зазор обязателен и по диагонали. Попадание даёт ещё один выстрел.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (playerFleet.size == NAVAL_SHIP_TYPES.size) Button(onClick = ::beginBattle, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ArcadeGame.BATTLESHIP.accent)) { Text("Начать бой", color = Color.White) }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showOwnFleet,
                    onClick = { showOwnFleet = false },
                    label = { Text("Цели") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ArcadeGame.BATTLESHIP.accent.copy(alpha = 0.22f))
                )
                FilterChip(
                    selected = showOwnFleet,
                    onClick = { showOwnFleet = true },
                    label = { Text("Мой флот · ${botSunk.size}/${NAVAL_SHIP_TYPES.size}") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ArcadeGame.BATTLESHIP.accent.copy(alpha = 0.22f))
                )
            }
            Text(if (showOwnFleet) "Твой флот · входящие выстрелы" else "Карта целей · потопленные корабли отмечены", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            NavalBoard(
                fleet = if (showOwnFleet) playerFleet else botFleet,
                marks = if (showOwnFleet) botShots else playerShots,
                revealFleet = showOwnFleet || gameFinished,
                enabled = !showOwnFleet && phase == SeaBattlePhase.HUMAN_TURN,
                onCell = ::fireAt
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MiniStat("ТВОИ ПОПАДАНИЯ", playerShots.values.count { it != NavalMark.MISS }, MaterialTheme.colorScheme.secondaryContainer)
                MiniStat("ВЫСТРЕЛЫ", totalShots, MaterialTheme.colorScheme.tertiaryContainer)
            }
            Text("Бот считает вероятности размещения оставшихся кораблей по своим промахам и попаданиям; он не видит твои клетки заранее.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (phase == SeaBattlePhase.BOT_TURN) LinearProgressIndicator(Modifier.fillMaxWidth(), color = ArcadeGame.BATTLESHIP.accent)
            if (gameFinished) Button(onClick = {
                phase = SeaBattlePhase.SETUP
                playerFleet = emptyList()
                botFleet = emptyList()
                playerShots = emptyMap()
                botShots = emptyMap()
                playerSunk = emptySet()
                botSunk = emptySet()
                selectedShipId = 0
                horizontal = true
                message = "Расставь корабли на сетке или выбери случайную расстановку"
            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ArcadeGame.BATTLESHIP.accent)) { Text("Новая партия", color = Color.White) }
        }
    }
}

@Composable
private fun NavalBoard(
    fleet: List<NavalShip>,
    marks: Map<Int, NavalMark>,
    revealFleet: Boolean,
    enabled: Boolean,
    onCell: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(19.dp))
            ('A'..'J').forEach { letter ->
                Text(letter.toString(), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 9.sp)
            }
        }
        for (row in 0 until NAVAL_SIZE) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text((row + 1).toString(), modifier = Modifier.width(19.dp), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 9.sp)
                for (col in 0 until NAVAL_SIZE) {
                    val cell = row * NAVAL_SIZE + col
                    val mark = marks[cell]
                    val isShip = revealFleet && fleet.any { cell in it.cells }
                    val fill = when {
                        mark == NavalMark.SUNK -> colors.errorContainer
                        mark == NavalMark.HIT -> colors.errorContainer.copy(alpha = 0.72f)
                        mark == NavalMark.MISS -> colors.surfaceContainerHigh
                        isShip -> ArcadeGame.BATTLESHIP.accent.copy(alpha = 0.68f)
                        else -> colors.surfaceContainerLow
                    }
                    val glyph = when {
                        mark == NavalMark.SUNK -> "×"
                        mark == NavalMark.HIT -> "×"
                        mark == NavalMark.MISS -> "·"
                        isShip -> "■"
                        else -> ""
                    }
                    Surface(
                        onClick = { onCell(cell) },
                        enabled = enabled,
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                        shape = RoundedCornerShape(5.dp),
                        color = fill,
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, colors.outlineVariant.copy(alpha = 0.35f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(glyph, style = MaterialTheme.typography.labelMedium, color = when (mark) {
                                NavalMark.HIT, NavalMark.SUNK -> colors.onErrorContainer
                                NavalMark.MISS -> colors.onSurfaceVariant
                                else -> Color.White
                            }, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}
