package ru.smartschedule.app

import kotlin.random.Random

internal const val TIC_EMPTY = 0
internal const val TIC_HUMAN = 1
internal const val TIC_BOT = 2

private val TIC_LINES = listOf(
    intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
    intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
    intArrayOf(0, 4, 8), intArrayOf(2, 4, 6)
)

internal fun ticTacToeWinningLine(board: List<Int>): List<Int>? = TIC_LINES.firstOrNull { line ->
    val mark = board[line[0]]
    mark != TIC_EMPTY && mark == board[line[1]] && mark == board[line[2]]
}?.toList()

internal fun ticTacToeWinner(board: List<Int>): Int? = ticTacToeWinningLine(board)?.firstOrNull()?.let { board[it] }

internal const val TIC_BOT_BLUNDER_PROBABILITY = 0.06

private data class TicMoveScore(val cell: Int, val score: Int)
private val TIC_MOVE_ORDER = listOf(4, 0, 2, 6, 8, 1, 3, 5, 7)

private fun ticTacToeMoveScores(board: List<Int>): List<TicMoveScore> {
    if (board.size != 9 || ticTacToeWinner(board) != null) return emptyList()
    val memo = HashMap<Long, Int>(6_000)
    val working = board.toMutableList()
    return TIC_MOVE_ORDER.mapNotNull { cell ->
        if (working[cell] != TIC_EMPTY) return@mapNotNull null
        working[cell] = TIC_BOT
        val score = ticMinimax(working, TIC_HUMAN, depth = 1, memo = memo)
        working[cell] = TIC_EMPTY
        TicMoveScore(cell, score)
    }
}

internal fun ticTacToeBestMove(board: List<Int>): Int =
    ticTacToeMoveScores(board).maxByOrNull { it.score }?.cell ?: -1

/** Usually chooses an optimal move, with a small chance of selecting a weaker legal move. */
internal fun ticTacToeChooseMove(board: List<Int>, random: Random = Random.Default): Int {
    val moves = ticTacToeMoveScores(board)
    if (moves.isEmpty()) return -1
    val bestScore = moves.maxOf { it.score }
    val bestMove = moves.first { it.score == bestScore }.cell
    // Never trade a forced win for a draw or loss; mistakes only apply when winning is impossible.
    if (bestScore > 0) return bestMove
    val roll = random.nextDouble()
    if (roll >= TIC_BOT_BLUNDER_PROBABILITY) return bestMove
    val suboptimalMoves = moves.filter { it.score < bestScore }
    if (suboptimalMoves.isEmpty()) return bestMove
    val choice = (roll / TIC_BOT_BLUNDER_PROBABILITY * suboptimalMoves.size).toInt()
        .coerceIn(0, suboptimalMoves.lastIndex)
    return suboptimalMoves[choice].cell
}

private fun ticMinimax(board: MutableList<Int>, turn: Int, depth: Int, memo: MutableMap<Long, Int>): Int {
    when (ticTacToeWinner(board)) {
        TIC_BOT -> return 10 - depth
        TIC_HUMAN -> return depth - 10
    }
    if (board.none { it == TIC_EMPTY }) return 0

    var key = 0L
    board.forEach { key = key * 3L + it }
    key = key * 2L + if (turn == TIC_BOT) 1L else 0L
    memo[key]?.let { return it }

    val maximizing = turn == TIC_BOT
    var best = if (maximizing) Int.MIN_VALUE else Int.MAX_VALUE
    val nextTurn = if (maximizing) TIC_HUMAN else TIC_BOT
    for (cell in listOf(4, 0, 2, 6, 8, 1, 3, 5, 7)) {
        if (board[cell] != TIC_EMPTY) continue
        board[cell] = turn
        val score = ticMinimax(board, nextTurn, depth + 1, memo)
        board[cell] = TIC_EMPTY
        best = if (maximizing) maxOf(best, score) else minOf(best, score)
    }
    memo[key] = best
    return best
}

internal const val NAVAL_SIZE = 10
internal const val NAVAL_CELLS = NAVAL_SIZE * NAVAL_SIZE

internal data class NavalShipType(val id: Int, val name: String, val length: Int)

// Russian paper Battleship fleet: 1×4, 2×3, 3×2, 4×1 (10 ships, 20 cells).
internal val NAVAL_SHIP_TYPES = listOf(
    NavalShipType(0, "Линкор", 4),
    NavalShipType(1, "Крейсер 1", 3), NavalShipType(2, "Крейсер 2", 3),
    NavalShipType(3, "Эсминец 1", 2), NavalShipType(4, "Эсминец 2", 2), NavalShipType(5, "Эсминец 3", 2),
    NavalShipType(6, "Катер 1", 1), NavalShipType(7, "Катер 2", 1),
    NavalShipType(8, "Катер 3", 1), NavalShipType(9, "Катер 4", 1)
)

internal data class NavalShip(val typeId: Int, val cells: List<Int>)
internal enum class NavalMark { MISS, HIT, SUNK }
internal fun navalShooterKeepsTurn(mark: NavalMark): Boolean = mark != NavalMark.MISS
internal data class NavalShotResult(val marks: Map<Int, NavalMark>, val sunkShipId: Int?)

internal fun navalPlacement(anchor: Int, length: Int, horizontal: Boolean): List<Int>? {
    if (anchor !in 0 until NAVAL_CELLS || length <= 0) return null
    val row = anchor / NAVAL_SIZE
    val col = anchor % NAVAL_SIZE
    if (horizontal && col + length > NAVAL_SIZE) return null
    if (!horizontal && row + length > NAVAL_SIZE) return null
    return List(length) { offset -> if (horizontal) row * NAVAL_SIZE + col + offset else (row + offset) * NAVAL_SIZE + col }
}

internal fun navalShipsTouch(first: List<Int>, second: List<Int>): Boolean = first.any { a ->
    val rowA = a / NAVAL_SIZE
    val colA = a % NAVAL_SIZE
    second.any { b ->
        kotlin.math.abs(rowA - b / NAVAL_SIZE) <= 1 && kotlin.math.abs(colA - b % NAVAL_SIZE) <= 1
    }
}

internal fun canPlaceNavalShip(fleet: List<NavalShip>, cells: List<Int>): Boolean =
    cells.isNotEmpty() && cells.all { it in 0 until NAVAL_CELLS } && fleet.none { navalShipsTouch(it.cells, cells) }

private fun navalNeighbors(cells: List<Int>): Set<Int> = buildSet {
    cells.forEach { cell ->
        val row = cell / NAVAL_SIZE
        val col = cell % NAVAL_SIZE
        for (dy in -1..1) for (dx in -1..1) {
            val y = row + dy
            val x = col + dx
            if (y in 0 until NAVAL_SIZE && x in 0 until NAVAL_SIZE) add(y * NAVAL_SIZE + x)
        }
    }
}

internal fun randomNavalFleet(random: Random = Random.Default): List<NavalShip> {
    val forbidden = IntArray(NAVAL_CELLS)
    val placed = mutableListOf<NavalShip>()
    val placementOrder = NAVAL_SHIP_TYPES.sortedByDescending { it.length }

    fun placeShip(index: Int): Boolean {
        if (index == placementOrder.size) return true
        val type = placementOrder[index]
        val candidates = buildList {
            for (anchor in 0 until NAVAL_CELLS) {
                val horizontal = navalPlacement(anchor, type.length, horizontal = true)
                val vertical = navalPlacement(anchor, type.length, horizontal = false)
                horizontal?.let { add(it) }
                if (vertical != null && vertical != horizontal) add(vertical)
            }
        }.shuffled(random)
        for (cells in candidates) {
            if (cells.any { forbidden[it] > 0 }) continue
            val halo = navalNeighbors(cells)
            halo.forEach { forbidden[it]++ }
            placed += NavalShip(type.id, cells)
            if (placeShip(index + 1)) return true
            placed.removeAt(placed.lastIndex)
            halo.forEach { forbidden[it]-- }
        }
        return false
    }

    check(placeShip(0)) { "Could not place the standard no-touch fleet" }
    return placed.sortedBy { it.typeId }
}

internal fun fireNavalShot(
    fleet: List<NavalShip>,
    previousMarks: Map<Int, NavalMark>,
    cell: Int
): NavalShotResult {
    require(cell in 0 until NAVAL_CELLS && cell !in previousMarks)
    val ship = fleet.firstOrNull { cell in it.cells }
    if (ship == null) return NavalShotResult(previousMarks + (cell to NavalMark.MISS), null)

    var marks = previousMarks + (cell to NavalMark.HIT)
    val sunk = ship.cells.all { marks[it] == NavalMark.HIT || marks[it] == NavalMark.SUNK }
    if (sunk) {
        marks = marks + ship.cells.associateWith { NavalMark.SUNK }
        navalNeighbors(ship.cells).forEach { neighbor ->
            if (marks[neighbor] == null) marks = marks + (neighbor to NavalMark.MISS)
        }
        return NavalShotResult(marks, ship.typeId)
    }
    return NavalShotResult(marks, null)
}

/** Probability-density hunt/target: only past hit/miss/sunk feedback and announced sunk ship IDs are used. */
internal fun chooseNavalShot(
    observed: Map<Int, NavalMark>,
    sunkShipIds: Set<Int>,
    random: Random = Random.Default
): Int {
    val remainingLengths = NAVAL_SHIP_TYPES.filterNot { it.id in sunkShipIds }.map { it.length }
    val unknown = (0 until NAVAL_CELLS).filter { it !in observed }
    if (unknown.isEmpty() || remainingLengths.isEmpty()) return -1

    val density = IntArray(NAVAL_CELLS)
    val openHits = observed.filterValues { it == NavalMark.HIT }.keys
    for (length in remainingLengths) {
        for (horizontal in listOf(true, false)) {
            for (anchor in 0 until NAVAL_CELLS) {
                val cells = navalPlacement(anchor, length, horizontal) ?: continue
                if (cells.any { observed[it] == NavalMark.MISS || observed[it] == NavalMark.SUNK }) continue
                if (openHits.any { hit -> hit !in cells && navalShipsTouch(cells, listOf(hit)) }) continue
                val hitsCovered = cells.count { observed[it] == NavalMark.HIT }
                val weight = when (hitsCovered) {
                    0 -> 1
                    1 -> 24
                    2 -> 24 * 24
                    3 -> 24 * 24 * 24
                    else -> 24 * 24 * 24 * 24
                }
                cells.forEach { if (observed[it] == null) density[it] += weight }
            }
        }
    }

    if (openHits.isNotEmpty()) {
        openHits.forEach { hit ->
            val row = hit / NAVAL_SIZE
            val col = hit % NAVAL_SIZE
            val neighbors = listOf(
                if (row > 0) hit - NAVAL_SIZE else -1,
                if (row < NAVAL_SIZE - 1) hit + NAVAL_SIZE else -1,
                if (col > 0) hit - 1 else -1,
                if (col < NAVAL_SIZE - 1) hit + 1 else -1
            )
            neighbors.filter { it >= 0 && observed[it] == null }.forEach { density[it] += 80 }
        }
    }

    val huntingParity = openHits.isEmpty()
    val parityCandidates = if (huntingParity) unknown.filter { ((it / NAVAL_SIZE) + (it % NAVAL_SIZE)) % 2 == 0 } else emptyList()
    val candidatePool = if (parityCandidates.any { density[it] > 0 }) parityCandidates else unknown
    val best = candidatePool.maxOfOrNull { density[it] } ?: return unknown.random(random)
    val bestCells = candidatePool.filter { density[it] == best }
    return bestCells.random(random)
}
