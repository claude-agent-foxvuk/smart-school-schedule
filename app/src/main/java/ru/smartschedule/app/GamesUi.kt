package ru.smartschedule.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
    DOODLE_JUMP("Doodle Jump", "Прыгай выше по платформам", Color(0xFF2A9DB3), "Аркада · веди пальцем влево и вправо")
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
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceContainerLow)))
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
                Text("4 игры", modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer, fontWeight = FontWeight.Bold)
            }
        }
        Text("Небольшая перемена — время сыграть партию", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ArcadeGame.entries.forEachIndexed { index, game ->
            val corner by animateDpAsState(
                targetValue = if (index % 2 == 0) 27.dp else 20.dp,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                label = "game-card-shape-${game.name}"
            )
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
        Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f), shape = RoundedCornerShape(18.dp)) {
            Text("Все игры работают без интернета и не меняют расписание.", modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
private fun GameArtwork(game: ArcadeGame, modifier: Modifier = Modifier) {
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
            ArcadeGame.DOODLE_JUMP -> {
                listOf(1.2f, 2.4f, 4.0f, 5.3f).forEachIndexed { index, y ->
                    drawRoundRect(game.accent.copy(alpha = 0.7f + (index % 2) * 0.1f), Offset((1.0f + (index % 2) * 2.2f) * unit, y * unit), Size(2.1f * unit, 0.42f * unit), CornerRadius(unit * 0.2f))
                }
                drawCircle(Color(0xFFFFD66B), 0.9f * unit, Offset(3.5f * unit, 3.25f * unit))
                drawCircle(Color(0xFF243744), 0.12f * unit, Offset(3.25f * unit, 3.1f * unit))
                drawCircle(Color(0xFF243744), 0.12f * unit, Offset(3.75f * unit, 3.1f * unit))
            }
        }
    }
}

@Composable
private fun GameSession(game: ArcadeGame, onBack: () -> Unit) {
    when (game) {
        ArcadeGame.SNAKE -> SnakeGame(onBack)
        ArcadeGame.TETRIS -> TetrisGame(onBack)
        ArcadeGame.BLOCK_BLAST -> BlockBlastGame(onBack)
        ArcadeGame.DOODLE_JUMP -> DoodleJumpGame(onBack)
    }
}

@Composable
private fun GameSessionColumn(game: ArcadeGame, score: Int, onBack: () -> Unit, scrollEnabled: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceContainerLow)))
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
            ScoreBadge(score)
        }
        content()
    }
}

@Composable
private fun ScoreBadge(score: Int) {
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("ОЧКИ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.72f), fontSize = 9.sp)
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

private data class BlastPiece(val blocks: List<Pair<Int, Int>>) {
    val width: Int get() = (blocks.maxOfOrNull { it.first } ?: 0) + 1
    val height: Int get() = (blocks.maxOfOrNull { it.second } ?: 0) + 1
}
private const val BLAST_SIZE = 8
private val BLAST_SHAPES = listOf(
    BlastPiece(listOf(0 to 0)),
    BlastPiece(listOf(0 to 0, 1 to 0)),
    BlastPiece(listOf(0 to 0, 0 to 1)),
    BlastPiece(listOf(0 to 0, 1 to 0, 2 to 0)),
    BlastPiece(listOf(0 to 0, 0 to 1, 0 to 2)),
    BlastPiece(listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1)),
    BlastPiece(listOf(0 to 0, 1 to 0, 2 to 0, 1 to 1)),
    BlastPiece(listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2)),
    BlastPiece(listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1))
)
private fun randomBlastTray(): List<BlastPiece?> = List(3) { BLAST_SHAPES.random() }
private fun canFitBlast(board: List<List<Boolean>>, piece: BlastPiece, left: Int, top: Int): Boolean = piece.blocks.all { (dx, dy) ->
    val x = left + dx
    val y = top + dy
    x in 0 until BLAST_SIZE && y in 0 until BLAST_SIZE && !board[y][x]
}

@Composable
private fun BlockBlastGame(onBack: () -> Unit) {
    var board by remember { mutableStateOf(List(BLAST_SIZE) { List(BLAST_SIZE) { false } }) }
    var tray by remember { mutableStateOf(randomBlastTray()) }
    var selected by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf("Зажми блок внизу и перетащи его на поле") }
    var dragPosition by remember { mutableStateOf<Offset?>(null) }
    var dragPieceIndex by remember { mutableIntStateOf(-1) }

    val boardColors = MaterialTheme.colorScheme
    fun anyMoves(nextBoard: List<List<Boolean>>, nextTray: List<BlastPiece?>): Boolean = nextTray.filterNotNull().any { candidate ->
        (0 until BLAST_SIZE).any { row -> (0 until BLAST_SIZE).any { col -> canFitBlast(nextBoard, candidate, col, row) } }
    }

    fun placeAt(row: Int, col: Int) {
        if (gameOver) return
        val piece = tray.getOrNull(selected) ?: return
        val left = col - (piece.width - 1) / 2
        val top = row - (piece.height - 1) / 2
        if (!canFitBlast(board, piece, left, top)) {
            hint = "Сюда фигура не помещается"
            return
        }
        val placed = board.map { it.toMutableList() }
        piece.blocks.forEach { (dx, dy) -> placed[top + dy][left + dx] = true }
        val fullRows = (0 until BLAST_SIZE).filter { y -> placed[y].all { it } }.toSet()
        val fullCols = (0 until BLAST_SIZE).filter { x -> (0 until BLAST_SIZE).all { y -> placed[y][x] } }.toSet()
        fullRows.forEach { y -> for (x in 0 until BLAST_SIZE) placed[y][x] = false }
        fullCols.forEach { x -> for (y in 0 until BLAST_SIZE) placed[y][x] = false }
        board = placed.map { it.toList() }
        score += piece.blocks.size * 10 + (fullRows.size + fullCols.size) * 50
        val leftOver = tray.toMutableList().also { it[selected] = null }
        if (leftOver.all { it == null }) {
            tray = randomBlastTray()
            selected = 0
            hint = if (fullRows.isNotEmpty() || fullCols.isNotEmpty()) "Отличная серия! Ряды очищены" else "Новая тройка фигур готова"
        } else {
            tray = leftOver
            selected = leftOver.indexOfFirst { it != null }.coerceAtLeast(0)
            hint = when {
                fullRows.isNotEmpty() || fullCols.isNotEmpty() -> "Комбо! Ряды и столбцы очищены"
                else -> "Хороший ход — выбери следующую фигуру"
            }
            if (!anyMoves(board, tray)) {
                gameOver = true
                hint = "Ходы закончились · попробуй новую партию"
            }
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
                                val left = (size.width - cell * BLAST_SIZE) / 2f
                                val top = (boardHeightPx - cell * BLAST_SIZE) / 2f
                                val col = floor((to.x - left) / cell).toInt()
                                val row = floor((to.y - top) / cell).toInt()
                                if (tray.getOrNull(pieceIndex) != null && col in 0 until BLAST_SIZE && row in 0 until BLAST_SIZE) {
                                    selected = pieceIndex
                                    placeAt(row, col)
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
                    ) {
                        val cell = min(size.width / BLAST_SIZE, size.height / BLAST_SIZE)
                        val left = (size.width - cell * BLAST_SIZE) / 2f
                        val top = (size.height - cell * BLAST_SIZE) / 2f
                        for (row in 0 until BLAST_SIZE) for (col in 0 until BLAST_SIZE) {
                            val inset = cell * 0.07f
                            val color = if (board[row][col]) ArcadeGame.BLOCK_BLAST.accent else boardColors.outlineVariant.copy(alpha = 0.18f)
                            drawRoundRect(color, Offset(left + col * cell + inset, top + row * cell + inset), Size(cell - inset * 2, cell - inset * 2), CornerRadius(cell * 0.18f))
                            if (board[row][col]) drawRoundRect(Color.White.copy(alpha = 0.22f), Offset(left + col * cell + inset * 1.5f, top + row * cell + inset * 1.5f), Size(cell - inset * 3, cell * 0.15f), CornerRadius(cell * 0.1f))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tray.forEachIndexed { index, piece ->
                            val isSelected = index == selected && piece != null
                            val selectedColor by animateColorAsState(
                                if (isSelected) ArcadeGame.BLOCK_BLAST.accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                label = "blast-piece-selection-$index"
                            )
                            Surface(
                                onClick = { if (piece != null && !gameOver) selected = index },
                                modifier = Modifier.weight(1f).height(96.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = selectedColor,
                                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, ArcadeGame.BLOCK_BLAST.accent) else null
                            ) {
                                if (piece == null) Box(contentAlignment = Alignment.Center) { Text("✓", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                else Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                                    val cell = min(size.width / 4f, size.height / 4f)
                                    val width = piece.width * cell
                                    val height = piece.height * cell
                                    val left = (size.width - width) / 2f
                                    val top = (size.height - height) / 2f
                                    piece.blocks.forEach { (x, y) ->
                                        drawRoundRect(ArcadeGame.BLOCK_BLAST.accent, Offset(left + x * cell, top + y * cell), Size(cell * 0.86f, cell * 0.86f), CornerRadius(cell * 0.2f))
                                    }
                                }
                            }
                        }
                    }
                }
                val previewPoint = dragPosition
                val previewPiece = tray.getOrNull(dragPieceIndex)
                if (previewPoint != null && previewPiece != null && previewPoint.y <= boardHeightPx) {
                    Canvas(Modifier.matchParentSize()) {
                        val cell = min(size.width / BLAST_SIZE, boardHeightPx / BLAST_SIZE)
                        val left = (size.width - cell * BLAST_SIZE) / 2f
                        val top = (boardHeightPx - cell * BLAST_SIZE) / 2f
                        val anchorCol = floor((previewPoint.x - left) / cell).toInt()
                        val anchorRow = floor((previewPoint.y - top) / cell).toInt()
                        val originCol = anchorCol - (previewPiece.width - 1) / 2
                        val originRow = anchorRow - (previewPiece.height - 1) / 2
                        val valid = previewPiece.blocks.all { (dx, dy) ->
                            val col = originCol + dx
                            val row = originRow + dy
                            col in 0 until BLAST_SIZE && row in 0 until BLAST_SIZE && !board[row][col]
                        }
                        val ghostColor = if (valid) ArcadeGame.BLOCK_BLAST.accent.copy(alpha = 0.58f) else Color(0xFFE65B61).copy(alpha = 0.58f)
                        previewPiece.blocks.forEach { (dx, dy) ->
                            val col = originCol + dx
                            val row = originRow + dy
                            if (col in 0 until BLAST_SIZE && row in 0 until BLAST_SIZE) {
                                val inset = cell * 0.12f
                                drawRoundRect(ghostColor, Offset(left + col * cell + inset, top + row * cell + inset), Size(cell - 2 * inset, cell - 2 * inset), CornerRadius(cell * 0.22f))
                            }
                        }
                    }
                }
            }
        }
        Text(hint, style = MaterialTheme.typography.bodySmall, color = if (gameOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
        if (gameOver) Button(onClick = {
            board = List(BLAST_SIZE) { List(BLAST_SIZE) { false } }
            tray = randomBlastTray()
            selected = 0
            score = 0
            gameOver = false
            hint = "Перетащи фигуру на поле"
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ArcadeGame.BLOCK_BLAST.accent)) { Text("Новая партия", color = Color.White) }
        else Text("Зажми фигуру внизу и перетащи её на поле", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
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

@Composable
private fun DoodleJumpGame(onBack: () -> Unit) {
    var reset by remember { mutableIntStateOf(0) }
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
                val oldFoot = playerY + 0.035f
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
                            powerMessage = "Щит готов — спасёт от одного падения"
                        }
                    }
                }

                if (velocityY > 0f) {
                    val landed = platforms.firstOrNull { platform ->
                        oldFoot <= platform.y && playerY + 0.035f >= platform.y && abs(playerX - platform.x) < 0.15f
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
                for (index in 0 until 13) {
                    val starX = ((index * 73 + 29) % 101) / 100f * width
                    val starY = ((index * 47 + 13) % 97) / 100f * height
                    drawCircle(boardColors.primary.copy(alpha = 0.14f), radius = 2.2f, center = Offset(starX, starY))
                }
                platforms.forEachIndexed { index, platform ->
                    val screenY = platform.y - cameraY
                    if (screenY in -0.06f..1.06f) {
                        val platformWidth = width * 0.23f
                        val platformHeight = max(7f, height * 0.022f)
                        val left = platform.x * width - platformWidth / 2f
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
                powerups.forEach { item ->
                    val y = item.y - cameraY
                    if (y in -0.08f..1.08f) {
                        val center = Offset(item.x * width, y * height)
                        val radius = min(width, height) * 0.032f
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
                val radius = min(width, height) * 0.045f
                if (shieldReady) drawCircle(Color(0xFF9886F2).copy(alpha = 0.8f), radius * 1.48f, center, style = Stroke(width = 3.4f))
                if (jetpackFrames > 0) {
                    drawRoundRect(Color(0xFFFFA452), Offset(center.x + radius * 0.55f, center.y - radius * 0.38f), Size(radius * 0.42f, radius * 0.8f), CornerRadius(radius * 0.12f))
                    drawCircle(Color(0xFFFF7043), radius * 0.18f, Offset(center.x + radius * 0.76f, center.y + radius * 0.58f))
                }
                drawCircle(Color(0xFFFFD66B), radius, center)
                drawCircle(Color.White, radius * 0.22f, Offset(center.x - radius * 0.28f, center.y - radius * 0.12f))
                drawCircle(Color.White, radius * 0.22f, Offset(center.x + radius * 0.28f, center.y - radius * 0.12f))
                drawCircle(Color(0xFF263642), radius * 0.095f, Offset(center.x - radius * 0.25f, center.y - radius * 0.1f))
                drawCircle(Color(0xFF263642), radius * 0.095f, Offset(center.x + radius * 0.31f, center.y - radius * 0.1f))
                val legColor = if (springFrames > 0) Color(0xFF62D7AA) else Color(0xFFED8C53)
                drawRoundRect(legColor, Offset(center.x - radius * 0.62f, center.y + radius * 0.73f), Size(radius * 0.58f, radius * 0.28f), CornerRadius(radius * 0.12f))
                drawRoundRect(legColor, Offset(center.x + radius * 0.08f, center.y + radius * 0.73f), Size(radius * 0.58f, radius * 0.28f), CornerRadius(radius * 0.12f))
            }
        }
        if (gameOver) Text("Прыжок окончен · $score очков", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.CenterHorizontally))
        val activePowerText = when {
            jetpackFrames > 0 -> "Реактивный ранец активен!"
            shieldReady -> "Щит заряжен и спасёт от падения"
            else -> powerMessage
        }
        Text(activePowerText, style = MaterialTheme.typography.bodySmall, color = ArcadeGame.DOODLE_JUMP.accent, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text("Веди пальцем по полю — кнопки управления не нужны", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
        if (gameOver) Button(
            onClick = { reset++ },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = ArcadeGame.DOODLE_JUMP.accent)
        ) { Text("Прыгнуть снова", color = Color.White) }
    }
}
