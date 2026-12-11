package ru.smartschedule.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SmartBoardGamesTest {
    @Test
    fun ticTacToeBotTakesWinAndBlocksLoss() {
        val winningBoard = listOf(TIC_BOT, TIC_BOT, TIC_EMPTY, TIC_HUMAN, TIC_HUMAN, TIC_EMPTY, TIC_EMPTY, TIC_EMPTY, TIC_EMPTY)
        assertEquals(2, ticTacToeBestMove(winningBoard))

        val blockingBoard = listOf(TIC_HUMAN, TIC_HUMAN, TIC_EMPTY, TIC_BOT, TIC_EMPTY, TIC_EMPTY, TIC_EMPTY, TIC_BOT, TIC_EMPTY)
        assertEquals(2, ticTacToeBestMove(blockingBoard))
    }

    @Test
    fun ticTacToeBotNeverLosesAcrossEveryHumanContinuation() {
        val visited = mutableSetOf<Pair<List<Int>, Int>>()
        fun visit(board: List<Int>, humanTurn: Boolean) {
            if (!visited.add(board to if (humanTurn) TIC_HUMAN else TIC_BOT)) return
            if (ticTacToeWinner(board) != null || board.none { it == TIC_EMPTY }) return

            if (humanTurn) {
                board.indices.filter { board[it] == TIC_EMPTY }.forEach { cell ->
                    val next = board.toMutableList().also { it[cell] = TIC_HUMAN }
                    visit(next, humanTurn = false)
                }
            } else {
                val move = ticTacToeBestMove(board)
                assertTrue("Bot must return an empty cell", move in board.indices && board[move] == TIC_EMPTY)
                val next = board.toMutableList().also { it[move] = TIC_BOT }
                assertNotEquals("Bot must never allow a human win", TIC_HUMAN, ticTacToeWinner(next))
                visit(next, humanTurn = true)
            }
        }

        visit(List(9) { TIC_EMPTY }, humanTurn = true)
        assertTrue("Expected exhaustive exploration of human choices", visited.size >= 500)
    }

    @Test
    fun generatedFleetsHaveCorrectLengthsAndNoOverlaps() {
        repeat(40) { seed ->
            val fleet = randomNavalFleet(Random(seed))
            assertEquals(NAVAL_SHIP_TYPES.map { it.length }.sorted(), fleet.map { it.cells.size }.sorted())
            val allCells = fleet.flatMap { it.cells }
            assertEquals(17, allCells.size)
            assertEquals("Fleet cells must not overlap", allCells.size, allCells.toSet().size)
            fleet.forEach { ship ->
                assertTrue(ship.typeId in NAVAL_SHIP_TYPES.indices)
                val rows = ship.cells.map { it / NAVAL_SIZE }.distinct()
                val cols = ship.cells.map { it % NAVAL_SIZE }.distinct()
                assertTrue("Ship must be straight", rows.size == 1 || cols.size == 1)
                val ordered = ship.cells.sorted()
                if (rows.size == 1) assertEquals(ordered.last() - ordered.first() + 1, ordered.size)
                else assertEquals(NAVAL_SIZE * (ordered.size - 1), ordered.last() - ordered.first())
            }
        }
    }

    @Test
    fun navalShotsMarkHitsMissesAndSunkShips() {
        val ship = NavalShip(typeId = 4, cells = listOf(0, 1))
        val fleet = listOf(ship)
        val first = fireNavalShot(fleet, emptyMap(), 0)
        assertEquals(NavalMark.HIT, first.marks[0])
        assertNull(first.sunkShipId)

        val second = fireNavalShot(fleet, first.marks, 1)
        assertEquals(4, second.sunkShipId)
        assertEquals(NavalMark.SUNK, second.marks[0])
        assertEquals(NavalMark.SUNK, second.marks[1])

        val miss = fireNavalShot(fleet, emptyMap(), 2)
        assertEquals(NavalMark.MISS, miss.marks[2])
        assertNull(miss.sunkShipId)
    }

    @Test
    fun probabilityAiNeverRepeatsAShotAndReturnsAValidCell() {
        val observed = mapOf(0 to NavalMark.MISS, 1 to NavalMark.HIT, 2 to NavalMark.HIT)
        repeat(100) { seed ->
            val shot = chooseNavalShot(observed, emptySet(), Random(seed))
            assertTrue(shot in 0 until NAVAL_CELLS)
            assertFalse(shot in observed)
        }
    }

    @Test
    fun probabilityAiStopsWhenEveryShipIsSunk() {
        val allSunk = NAVAL_SHIP_TYPES.map { it.id }.toSet()
        assertEquals(-1, chooseNavalShot(emptyMap(), allSunk, Random(1)))
        assertNotNull(ticTacToeWinningLine(listOf(TIC_HUMAN, TIC_HUMAN, TIC_HUMAN, 0, 0, 0, 0, 0, 0)))
    }
}
