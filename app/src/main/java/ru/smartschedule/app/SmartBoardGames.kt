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

internal fun ticTacToeBestMove(board: List<Int>): Int {
    if (board.size != 9 || ticTacToeWinner(board) != null) return -1
    val memo = HashMap<Long, Int>(6_000)
    val working = board.toMutableList()
    val moveOrder = listOf(4, 0, 2, 6, 8, 1, 3, 5, 7)
    var bestMove = -1
    var bestScore = Int.MIN_VALUE
    for (cell in moveOrder) {
        if (working[cell] != TIC_EMPTY) continue
        working[cell] = TIC_BOT
        val score = ticMinimax(working, TIC_HUMAN, depth = 1, memo = memo)
        working[cell] = TIC_EMPTY
        if (score > bestScore) {
            bestScore = score
            bestMove = cell
        }
    }
    return bestMove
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
internal val NAVAL_SHIP_TYPES = listOf(
    NavalShipType(0, "Авианосец", 5),
    NavalShipType(1, "Линкор", 4),
    NavalShipType(2, "Крейсер", 3),
    NavalShipType(3, "Подлодка", 3),
    NavalShipType(4, "Эсминец", 2)
)

internal data class NavalShip(val typeId: Int, val cells: List<Int>)
internal enum class NavalMark { MISS, HIT, SUNK }
internal data class NavalShotResult(val marks: Map<Int, NavalMark>, val sunkShipId: Int?)

internal fun navalPlacement(anchor: Int, length: Int, horizontal: Boolean): List<Int>? {
    if (anchor !in 0 until NAVAL_CELLS || length <= 0) return null
    val row = anchor / NAVAL_SIZE
    val col = anchor % NAVAL_SIZE
    if (horizontal && col + length > NAVAL_SIZE) return null
    if (!horizontal && row + length > NAVAL_SIZE) return null
    return List(length) { offset -> if (horizontal) row * NAVAL_SIZE + col + offset else (row + offset) * NAVAL_SIZE + col }
}

internal fun randomNavalFleet(random: Random = Random.Default): List<NavalShip> {
    val occupied = BooleanArray(NAVAL_CELLS)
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
            if (cells.any { occupied[it] }) continue
            cells.forEach { occupied[it] = true }
            placed += NavalShip(type.id, cells)
            if (placeShip(index + 1)) return true
            placed.removeAt(placed.lastIndex)
            cells.forEach { occupied[it] = false }
        }
        return false
    }

    check(placeShip(0)) { "Could not place the standard fleet" }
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
    for (length in remainingLengths) {
        for (horizontal in listOf(true, false)) {
            for (anchor in 0 until NAVAL_CELLS) {
                val cells = navalPlacement(anchor, length, horizontal) ?: continue
                if (cells.any { observed[it] == NavalMark.MISS || observed[it] == NavalMark.SUNK }) continue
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

    val openHits = observed.filterValues { it == NavalMark.HIT }.keys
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
