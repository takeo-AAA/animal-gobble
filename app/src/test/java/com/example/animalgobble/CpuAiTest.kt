package com.example.animalgobble

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CpuAiTest {
    private fun emptyBoard(): List<List<List<Piece>>> = List(3) { List(3) { emptyList() } }

    private fun boardOf(vararg cells: Pair<Pair<Int, Int>, Piece>): List<List<List<Piece>>> =
        emptyBoard().mapIndexed { r, row ->
            row.mapIndexed { c, _ -> cells.filter { it.first == r to c }.map { it.second } }
        }

    private fun opponentCanWinNext(state: GameState): Boolean {
        val human = state.copy(currentPlayer = Player.ONE, selectedHandPiece = null, selectedBoardPos = null)
        return generateMoves(human, Player.ONE).any { applyMove(human, it).winner == Player.ONE }
    }

    /**
     * ネコが上段 (0,0)(0,1) に小駒を並べ、(0,2) に大駒を置けば勝つ局面。
     * イヌの手駒は小・大のみ。(0,2) に小駒を置いても次に大駒で覆われて負けるので、
     * 大駒を (0,2) に置く（または別の手で即勝ちを消す）手を選ばなければならない。
     */
    private val threatState = GameState(
        board = boardOf(
            (0 to 0) to Piece(Player.ONE, PieceSize.SMALL),
            (0 to 1) to Piece(Player.ONE, PieceSize.SMALL),
            (2 to 0) to Piece(Player.TWO, PieceSize.MEDIUM),
        ),
        hand = mapOf(
            Player.ONE to mapOf(PieceSize.SMALL to 0, PieceSize.MEDIUM to 1, PieceSize.LARGE to 2),
            Player.TWO to mapOf(PieceSize.SMALL to 2, PieceSize.MEDIUM to 0, PieceSize.LARGE to 2),
        ),
        currentPlayer = Player.TWO,
    )

    @Test
    fun `前提 - 小駒で塞いでも相手は次の手で勝てる`() {
        val smallBlock = applyMove(threatState, Move(fromHandSize = PieceSize.SMALL, toRow = 0, toCol = 2))
        assertTrue(opponentCanWinNext(smallBlock))
    }

    @Test
    fun `ふつうのCPUは相手の即勝ちが残らない手を選ぶ`() {
        repeat(50) {
            val move = cpuBestMove(threatState, Difficulty.NORMAL)!!
            val after = applyMove(threatState, move)
            assertFalse("選んだ手 $move のあとも相手が即勝ちできる", opponentCanWinNext(after))
        }
    }

    @Test
    fun `むずかしいCPUも相手の即勝ちが残らない手を選ぶ`() {
        val move = cpuBestMove(threatState, Difficulty.HARD)!!
        assertFalse(opponentCanWinNext(applyMove(threatState, move)))
    }
}
