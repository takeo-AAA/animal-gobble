package com.example.animalgobble

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------
// Domain model
// ---------------------------------------------------------------------------

enum class AppScreen { TITLE, HOW_TO_PLAY, GAME }
enum class PieceSize(val order: Int) { SMALL(1), MEDIUM(2), LARGE(3) }

enum class Difficulty(val label: String) {
    EASY("かんたん"),
    NORMAL("ふつう"),
    HARD("むずかしい")
}

enum class Player(val label: String, val color: Color) {
    ONE("🐱 ネコチーム", Color(0xFFFF8F00)),
    TWO("🐶 イヌチーム", Color(0xFF1565C0))
}

data class Piece(val player: Player, val size: PieceSize)
data class GameState(
    val board: List<List<List<Piece>>> = List(3) { List(3) { emptyList() } },
    val hand: Map<Player, Map<PieceSize, Int>> = mapOf(
        Player.ONE to mapOf(PieceSize.SMALL to 2, PieceSize.MEDIUM to 2, PieceSize.LARGE to 2),
        Player.TWO to mapOf(PieceSize.SMALL to 2, PieceSize.MEDIUM to 2, PieceSize.LARGE to 2)
    ),
    val currentPlayer: Player = Player.ONE,
    val winner: Player? = null,
    val selectedHandPiece: PieceSize? = null,
    val selectedBoardPos: Pair<Int, Int>? = null
)
data class Move(
    val fromBoardPos: Pair<Int, Int>? = null,
    val fromHandSize: PieceSize? = null,
    val toRow: Int,
    val toCol: Int
)

// ---------------------------------------------------------------------------
// Cat — integrated ear+face silhouette path, almond eyes
// ---------------------------------------------------------------------------

private fun catFacePath(cx: Float, cy: Float, r: Float) = Path().apply {
    moveTo(cx, cy + r * 0.88f)
    quadraticBezierTo(cx + r*0.82f, cy + r*0.88f, cx + r,       cy + r*0.42f)
    quadraticBezierTo(cx + r*0.98f, cy - r*0.06f, cx + r*0.92f, cy - r*0.16f)
    lineTo(cx + r*0.48f, cy - r*1.14f)
    lineTo(cx + r*0.16f, cy - r*0.58f)
    quadraticBezierTo(cx, cy - r*0.66f, cx - r*0.16f, cy - r*0.58f)
    lineTo(cx - r*0.48f, cy - r*1.14f)
    lineTo(cx - r*0.92f, cy - r*0.16f)
    quadraticBezierTo(cx - r*0.98f, cy - r*0.06f, cx - r,       cy + r*0.42f)
    quadraticBezierTo(cx - r*0.82f, cy + r*0.88f, cx, cy + r*0.88f)
    close()
}

private fun catInnerEar(cx: Float, cy: Float, r: Float, sign: Float) = Path().apply {
    moveTo(cx + sign*r*0.86f, cy - r*0.20f)
    lineTo(cx + sign*r*0.48f, cy - r*0.94f)
    lineTo(cx + sign*r*0.19f, cy - r*0.54f)
    close()
}

private fun drawCatFace(
    drawScope: androidx.compose.ui.graphics.drawscope.DrawScope,
    cx: Float, cy: Float, r: Float, full: Boolean
) {
    with(drawScope) {
        val dk = Color(0xFF2D1B00)
        val ol = Stroke(r * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val face = catFacePath(cx, cy, r)
        drawPath(face, Color(0xFFFFF0D0))
        drawPath(face, dk, style = ol)
        drawPath(catInnerEar(cx, cy, r,  1f), Color(0xFFFB8C00))
        drawPath(catInnerEar(cx, cy, r, -1f), Color(0xFFFB8C00))
        drawCircle(Color(0x88F8BBD0), r*0.22f, Offset(cx - r*0.62f, cy + r*0.38f))
        drawCircle(Color(0x88F8BBD0), r*0.22f, Offset(cx + r*0.62f, cy + r*0.38f))
        val ew = r*0.44f; val eh = r*0.28f
        drawOval(dk, topLeft=Offset(cx - r*0.52f, cy - r*0.22f), size=Size(ew, eh))
        drawOval(dk, topLeft=Offset(cx + r*0.08f, cy - r*0.22f), size=Size(ew, eh))
        drawCircle(Color.White, r*0.085f, Offset(cx - r*0.23f, cy - r*0.14f))
        drawCircle(Color.White, r*0.085f, Offset(cx + r*0.37f, cy - r*0.14f))
        drawPath(Path().apply {
            moveTo(cx, cy + r*0.16f); lineTo(cx - r*0.12f, cy + r*0.04f); lineTo(cx + r*0.12f, cy + r*0.04f); close()
        }, Color(0xFFFF80AB))
        drawPath(Path().apply {
            moveTo(cx - r*0.40f, cy + r*0.28f)
            quadraticBezierTo(cx - r*0.18f, cy + r*0.50f, cx, cy + r*0.38f)
            quadraticBezierTo(cx + r*0.18f, cy + r*0.50f, cx + r*0.40f, cy + r*0.28f)
        }, dk, style = Stroke(r*0.07f, cap = StrokeCap.Round))
        if (full) {
            val wc = Color(0x90424242); val ws = r*0.038f
            listOf(-r*0.12f, r*0.04f, r*0.18f).forEach { yo ->
                drawLine(wc, Offset(cx - r*0.16f, cy + yo), Offset(cx - r*0.96f, cy + yo - r*0.10f), ws, StrokeCap.Round)
                drawLine(wc, Offset(cx + r*0.16f, cy + yo), Offset(cx + r*0.96f, cy + yo - r*0.10f), ws, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun CatCharacter(sizeDp: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val s = size.minDimension
        drawCatFace(this, size.width/2f, size.height/2f + s*0.06f, s*0.40f, full = true)
    }
}

@Composable
fun CatPiece(sizeDp: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val s = size.minDimension
        drawCatFace(this, size.width/2f, size.height/2f + s*0.06f, s*0.40f, full = false)
    }
}

// ---------------------------------------------------------------------------
// Dog — wide oval face, large drooping teardrop ears
// ---------------------------------------------------------------------------

private fun dogEarPath(cx: Float, cy: Float, r: Float, sign: Float) = Path().apply {
    moveTo(cx + sign*r*0.48f, cy - r*0.26f)
    quadraticBezierTo(cx + sign*r*1.28f, cy + r*0.10f, cx + sign*r*1.18f, cy + r*0.88f)
    quadraticBezierTo(cx + sign*r*1.06f, cy + r*1.36f, cx + sign*r*0.50f, cy + r*1.06f)
    quadraticBezierTo(cx + sign*r*0.14f, cy + r*0.68f, cx + sign*r*0.28f, cy + r*0.02f)
    close()
}

private fun drawDogFace(
    drawScope: androidx.compose.ui.graphics.drawscope.DrawScope,
    cx: Float, cy: Float, r: Float
) {
    with(drawScope) {
        val dk = Color(0xFF1A237E)
        val eb = Color(0xFF6D4C41)
        val ol = Stroke(r*0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        listOf(1f, -1f).forEach { sg ->
            val ep = dogEarPath(cx, cy, r, sg)
            drawPath(ep, eb)
            drawPath(ep, dk, style = ol)
        }
        val frx = r*1.02f; val fry = r*0.90f
        drawOval(Color(0xFFFFF8E1), topLeft=Offset(cx-frx, cy-fry), size=Size(frx*2, fry*2))
        drawOval(dk, topLeft=Offset(cx-frx, cy-fry), size=Size(frx*2, fry*2), style=Stroke(r*0.10f))
        drawOval(Color(0xFFFFECB3), topLeft=Offset(cx-r*0.36f, cy+r*0.06f), size=Size(r*0.72f, r*0.54f))
        drawCircle(Color(0x88F8BBD0), r*0.22f, Offset(cx - r*0.66f, cy + r*0.32f))
        drawCircle(Color(0x88F8BBD0), r*0.22f, Offset(cx + r*0.66f, cy + r*0.32f))
        drawCircle(Color(0xFF212121), r*0.22f, Offset(cx - r*0.30f, cy - r*0.24f))
        drawCircle(Color(0xFF212121), r*0.22f, Offset(cx + r*0.30f, cy - r*0.24f))
        drawCircle(Color.White, r*0.085f, Offset(cx - r*0.20f, cy - r*0.32f))
        drawCircle(Color.White, r*0.085f, Offset(cx + r*0.40f, cy - r*0.32f))
        drawOval(Color(0xFF212121), topLeft=Offset(cx-r*0.26f, cy+r*0.08f), size=Size(r*0.52f, r*0.36f))
        drawCircle(Color(0x60FFFFFF), r*0.09f, Offset(cx-r*0.10f, cy+r*0.16f))
        drawPath(Path().apply {
            moveTo(cx - r*0.42f, cy + r*0.36f)
            quadraticBezierTo(cx - r*0.18f, cy + r*0.60f, cx, cy + r*0.50f)
            quadraticBezierTo(cx + r*0.18f, cy + r*0.60f, cx + r*0.42f, cy + r*0.36f)
        }, Color(0xFF212121), style = Stroke(r*0.08f, cap = StrokeCap.Round))
        drawOval(Color(0xFFF48FB1), topLeft=Offset(cx-r*0.16f, cy+r*0.46f), size=Size(r*0.32f, r*0.26f))
        drawLine(Color(0xFFE91E63), Offset(cx, cy+r*0.46f), Offset(cx, cy+r*0.70f), r*0.04f, StrokeCap.Round)
    }
}

@Composable
fun DogCharacter(sizeDp: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val s = size.minDimension
        drawDogFace(this, size.width/2f, size.height/2f - s*0.04f, s*0.37f)
    }
}

@Composable
fun DogPiece(sizeDp: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val s = size.minDimension
        drawDogFace(this, size.width/2f, size.height/2f - s*0.04f, s*0.37f)
    }
}

// ---------------------------------------------------------------------------
// Game logic
// ---------------------------------------------------------------------------

fun checkWinner(board: List<List<List<Piece>>>): Player? {
    val lines = listOf(
        listOf(0 to 0, 0 to 1, 0 to 2), listOf(1 to 0, 1 to 1, 1 to 2), listOf(2 to 0, 2 to 1, 2 to 2),
        listOf(0 to 0, 1 to 0, 2 to 0), listOf(0 to 1, 1 to 1, 2 to 1), listOf(0 to 2, 1 to 2, 2 to 2),
        listOf(0 to 0, 1 to 1, 2 to 2), listOf(0 to 2, 1 to 1, 2 to 0)
    )
    for (line in lines) {
        val tops = line.map { (r, c) -> board[r][c].lastOrNull() }
        if (tops.all { it?.player == Player.ONE }) return Player.ONE
        if (tops.all { it?.player == Player.TWO }) return Player.TWO
    }
    return null
}

fun placePiece(state: GameState, toRow: Int, toCol: Int): GameState {
    val fromBoard    = state.selectedBoardPos
    val fromHandSize = state.selectedHandPiece
    val pieceToPlace: Piece = when {
        fromBoard    != null -> state.board[fromBoard.first][fromBoard.second].lastOrNull() ?: return state
        fromHandSize != null -> {
            if ((state.hand[state.currentPlayer]?.get(fromHandSize) ?: 0) <= 0) return state
            Piece(state.currentPlayer, fromHandSize)
        }
        else -> return state
    }
    val topOfTarget = state.board[toRow][toCol].lastOrNull()
    if (topOfTarget != null && topOfTarget.size.order >= pieceToPlace.size.order) return state
    if (fromBoard != null && fromBoard == toRow to toCol) return state
    if (fromBoard != null) {
        val boardAfterLift = state.board.mapIndexed { r, row ->
            row.mapIndexed { c, stack ->
                if (r == fromBoard.first && c == fromBoard.second) stack.dropLast(1) else stack
            }
        }
        checkWinner(boardAfterLift)?.let { revealed ->
            return state.copy(board = boardAfterLift, winner = revealed, selectedHandPiece = null, selectedBoardPos = null)
        }
    }
    val newBoard = state.board.mapIndexed { r, row ->
        row.mapIndexed { c, stack ->
            when {
                r == fromBoard?.first && c == fromBoard.second -> stack.dropLast(1)
                r == toRow && c == toCol                       -> stack + pieceToPlace
                else                                           -> stack
            }
        }
    }
    val newHand = if (fromHandSize != null) {
        state.hand.toMutableMap().also { h ->
            val ph = h[state.currentPlayer]!!.toMutableMap()
            ph[fromHandSize] = (ph[fromHandSize] ?: 0) - 1
            h[state.currentPlayer] = ph
        }
    } else state.hand
    val winner = checkWinner(newBoard)
    val next   = if (state.currentPlayer == Player.ONE) Player.TWO else Player.ONE
    return state.copy(
        board = newBoard, hand = newHand,
        currentPlayer = if (winner != null) state.currentPlayer else next,
        winner = winner, selectedHandPiece = null, selectedBoardPos = null
    )
}

// ---------------------------------------------------------------------------
// CPU AI
// ---------------------------------------------------------------------------

private val WIN_LINES = listOf(
    listOf(0 to 0, 0 to 1, 0 to 2), listOf(1 to 0, 1 to 1, 1 to 2), listOf(2 to 0, 2 to 1, 2 to 2),
    listOf(0 to 0, 1 to 0, 2 to 0), listOf(0 to 1, 1 to 1, 2 to 1), listOf(0 to 2, 1 to 2, 2 to 2),
    listOf(0 to 0, 1 to 1, 2 to 2), listOf(0 to 2, 1 to 1, 2 to 0)
)

fun generateMoves(state: GameState, player: Player): List<Move> {
    val moves = mutableListOf<Move>()
    for (size in PieceSize.entries) {
        if ((state.hand[player]?.get(size) ?: 0) <= 0) continue
        for (r in 0..2) for (c in 0..2) {
            val top = state.board[r][c].lastOrNull()
            if (top == null || top.size.order < size.order)
                moves.add(Move(fromHandSize = size, toRow = r, toCol = c))
        }
    }
    for (fr in 0..2) for (fc in 0..2) {
        val piece = state.board[fr][fc].lastOrNull() ?: continue
        if (piece.player != player) continue
        for (tr in 0..2) for (tc in 0..2) {
            if (fr == tr && fc == tc) continue
            val top = state.board[tr][tc].lastOrNull()
            if (top == null || top.size.order < piece.size.order)
                moves.add(Move(fromBoardPos = fr to fc, toRow = tr, toCol = tc))
        }
    }
    return moves
}

fun applyMove(state: GameState, move: Move): GameState =
    placePiece(state.copy(selectedHandPiece = move.fromHandSize, selectedBoardPos = move.fromBoardPos), move.toRow, move.toCol)

fun evaluateBoard(board: List<List<List<Piece>>>, cpu: Player): Int {
    val human = if (cpu == Player.ONE) Player.TWO else Player.ONE
    var score = 0
    for (line in WIN_LINES) {
        val tops = line.map { (r, c) -> board[r][c].lastOrNull() }
        val cc = tops.count { it?.player == cpu }; val hc = tops.count { it?.player == human }
        if (hc == 0) score += if (cc == 2) 4 else if (cc == 1) 1 else 0
        if (cc == 0) score -= if (hc == 2) 4 else if (hc == 1) 1 else 0
    }
    return score
}

fun minimax(state: GameState, depth: Int, alpha: Int, beta: Int, cpu: Player): Int {
    state.winner?.let { w -> return if (w == cpu) 1000 + depth else -1000 - depth }
    if (depth == 0) return evaluateBoard(state.board, cpu)
    val moves = generateMoves(state, state.currentPlayer)
    if (moves.isEmpty()) return 0
    return if (state.currentPlayer == cpu) {
        var best = -9999; var a = alpha
        for (m in moves) { best = maxOf(best, minimax(applyMove(state, m), depth - 1, a, beta, cpu)); a = maxOf(a, best); if (beta <= a) break }
        best
    } else {
        var best = 9999; var b = beta
        for (m in moves) { best = minOf(best, minimax(applyMove(state, m), depth - 1, alpha, b, cpu)); b = minOf(b, best); if (b <= alpha) break }
        best
    }
}

/** 人間（ONE）の手番だとして、次の1手で勝てるか */
fun humanHasImmediateWin(state: GameState): Boolean {
    val humanState = state.copy(currentPlayer = Player.ONE, selectedHandPiece = null, selectedBoardPos = null)
    return generateMoves(humanState, Player.ONE).any { applyMove(humanState, it).winner == Player.ONE }
}

/**
 * 相手に即勝ちがあるとき、それを実際に消せる手を返す（無ければ null、脅威が無くても null）。
 * 勝ちマスに置くだけだと、小さい駒は次の手で覆われて結局負けるので、候補手を適用したあとに
 * 相手の即勝ちが残らないかで判定する。勝ちマスを塞ぐ手を優先し、無ければ別の手で消す手を選ぶ。
 */
fun defendingMove(state: GameState, moves: List<Move>): Move? {
    if (!humanHasImmediateWin(state)) return null
    val safe = moves.filter { m ->
        val after = applyMove(state, m)
        after.winner != Player.ONE && !humanHasImmediateWin(after)
    }
    if (safe.isEmpty()) return null
    val humanState = state.copy(currentPlayer = Player.ONE, selectedHandPiece = null, selectedBoardPos = null)
    val threatCells = generateMoves(humanState, Player.ONE)
        .filter { applyMove(humanState, it).winner == Player.ONE }
        .map { it.toRow to it.toCol }.toSet()
    return safe.filter { (it.toRow to it.toCol) in threatCells }.randomOrNull() ?: safe.random()
}

fun cpuBestMove(state: GameState, difficulty: Difficulty): Move? {
    val moves = generateMoves(state, Player.TWO)
    if (moves.isEmpty()) return null
    return when (difficulty) {
        Difficulty.EASY -> moves.random()
        Difficulty.NORMAL -> {
            moves.firstOrNull { applyMove(state, it).winner == Player.TWO }
                ?: defendingMove(state, moves)
                ?: moves.random()
        }
        Difficulty.HARD -> {
            val immediateWin = moves.firstOrNull { applyMove(state, it).winner == Player.TWO }
            if (immediateWin != null) return immediateWin
            var bestScore = -9999
            val bestMoves = mutableListOf<Move>()
            for (m in moves) {
                val score = minimax(applyMove(state, m), 3, -9999, 9999, Player.TWO)
                when {
                    score > bestScore -> { bestScore = score; bestMoves.clear(); bestMoves.add(m) }
                    score == bestScore -> bestMoves.add(m)
                }
            }
            bestMoves.randomOrNull() ?: moves.random()
        }
    }
}

// ---------------------------------------------------------------------------
// Activity
// ---------------------------------------------------------------------------

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF5F0E8)) { AppHost() }
            }
        }
    }
}

@Composable
fun AppHost() {
    var screen     by remember { mutableStateOf(AppScreen.TITLE) }
    var isCpuMode  by remember { mutableStateOf(false) }
    var difficulty by remember { mutableStateOf(Difficulty.NORMAL) }
    when (screen) {
        AppScreen.TITLE       -> TitleScreen(
            onStart2P   = { isCpuMode = false; screen = AppScreen.GAME },
            onStartCpu  = { diff -> isCpuMode = true; difficulty = diff; screen = AppScreen.GAME },
            onHowToPlay = { screen = AppScreen.HOW_TO_PLAY }
        )
        AppScreen.HOW_TO_PLAY -> HowToPlayScreen(onBack = { screen = AppScreen.TITLE })
        AppScreen.GAME        -> GameScreen(
            isCpuMode = isCpuMode,
            difficulty = difficulty,
            onBackToTitle = { screen = AppScreen.TITLE }
        )
    }
}

// ---------------------------------------------------------------------------
// Title screen
// ---------------------------------------------------------------------------

@Composable
fun TitleScreen(onStart2P: () -> Unit, onStartCpu: (Difficulty) -> Unit, onHowToPlay: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("ねこVSいぬ！", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF4E342E), textAlign = TextAlign.Center)
            Text("コマかくしバトル", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8D6E63))
            Spacer(Modifier.height(4.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFFEFEBE9)) {
                Text("Animal Gobble", modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    fontSize = 11.sp, color = Color(0xFF8D6E63))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CatCharacter(sizeDp = 110.dp)
                Spacer(Modifier.height(6.dp))
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFFF8F00)) {
                    Text("🐱 ネコチーム", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("✨VS✨", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF8D6E63))
                Spacer(Modifier.height(6.dp))
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFF5F0E8)) {
                    Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("おおきいこまで", fontSize = 10.sp, color = Color(0xFF8D6E63))
                        Text("かくせ！",   fontSize = 10.sp, color = Color(0xFF8D6E63))
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DogCharacter(sizeDp = 110.dp)
                Spacer(Modifier.height(6.dp))
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF1565C0)) {
                    Text("🐶 イヌチーム", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onStart2P,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8F00))
            ) { Text("👥 2人でやる！", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("🤖 CPUとたたかう", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5D4037))
                val diffColors = listOf(Color(0xFF66BB6A), Color(0xFFFFA726), Color(0xFFEF5350))
                val diffEmoji  = listOf("😊", "🤔", "😤")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Difficulty.entries.forEachIndexed { i, diff ->
                        Button(
                            onClick = { onStartCpu(diff) },
                            modifier = Modifier.weight(1f).height(62.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = diffColors[i])
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(diffEmoji[i], fontSize = 18.sp)
                                Text(diff.label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onHowToPlay,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF4E342E)),
                border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.5.dp)
            ) { Text("❓ あそびかた", fontSize = 15.sp) }
        }
        Text("スマホ1台で 2人がたのしめる！🎉", fontSize = 12.sp, color = Color(0xFF8D6E63))
    }
}

// ---------------------------------------------------------------------------
// How to play screen
// ---------------------------------------------------------------------------

@Composable
fun HowToPlayScreen(onBack: () -> Unit) {
    val scrollState = rememberScrollState()
    Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "もどる", tint = Color(0xFF4E342E))
            }
            Text("あそびかた", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4E342E))
        }
        HorizontalDivider(color = Color(0xFFD7CCC8))
        Column(
            modifier = Modifier.verticalScroll(scrollState).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            RuleSection("🎯", "どうやって かつの？",
                "ネコチーム ― イヌチームの２人対戦ゲームだよ！\n3×3のマスにこまをならべて、たて・よこ・ななめに3つならべたら 🏆 かち！")
            RuleSection("🐱", "こまのせつめい",
                "それぞれのチームに小・中・大のこまが2まいずつあるよ。\n\n小：ちびこま\n中：ふつうこま\n大：おおきいこま")
            RuleSection("💪", "おおきいこまはつよい！",
                "おおきいこまはちいさいこまにかぶせてかくせるよ！\n大 > 中 > 小 のじゅん。おなじおおきさや小さいこまはかぶせられないよ。")
            RuleSection("🔄", "じぶんのばんでできること",
                "1かいのばんでどちらかひとつをやるよ。\n\n▶ てもちのこまをマスにおく\n▶ ばんのじぶんのこまをもちあげてべつのマスにうごかす")
            RuleSection("⚠️", "とくべつのルール！",
                "ばんのこまをもちあげたとき、かくれていたあいてのこまがでてきてあいての3つなぎができたら → あいてのかち！\nこまをうごかすまえによーくかんがえてね！",
                highlight = true)
            RuleSection("📱", "おもたのまわりプレイ",
                "スマホ1台でテーブルをはさんで 2人でたたかえるよ。\n画面の上があいてのエリア（さかさま）、下が自分のエリアだよ。")
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8F00))
            ) { Text("タイトルにもどる", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun RuleSection(emoji: String, title: String, body: String, highlight: Boolean = false) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = if (highlight) Color(0xFFFFF8E1) else Color.White),
        border = CardDefaults.outlinedCardBorder().copy(width = if (highlight) 1.5.dp else 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape)
                    .background(if (highlight) Color(0xFFFFECB3) else Color(0xFFF5F0E8)),
                contentAlignment = Alignment.Center
            ) { Text(emoji, fontSize = 20.sp) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    color = if (highlight) Color(0xFFE65100) else Color(0xFF4E342E))
                Text(body,  fontSize = 13.sp, color = Color(0xFF5D4037), lineHeight = 20.sp)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Game screen
// ---------------------------------------------------------------------------

@Composable
fun GameScreen(
    onBackToTitle: () -> Unit = {},
    isCpuMode: Boolean = false,
    difficulty: Difficulty = Difficulty.NORMAL
) {
    val cpuPlayer = if (isCpuMode) Player.TWO else null
    var gameState       by remember { mutableStateOf(GameState()) }
    var cpuThinking     by remember { mutableStateOf(false) }
    var showQuitConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(gameState.currentPlayer, gameState.winner) {
        if (cpuPlayer != null && gameState.winner == null && gameState.currentPlayer == cpuPlayer) {
            cpuThinking = true
            delay(500)
            val move = withContext(Dispatchers.Default) { cpuBestMove(gameState, difficulty) }
            move?.let { gameState = applyMove(gameState, it) }
            cpuThinking = false
        }
    }

    if (gameState.winner != null) {
        WinnerDialog(
            winner = gameState.winner!!,
            isCpuMode = isCpuMode,
            onReset = { gameState = GameState() },
            onBackToTitle = onBackToTitle
        )
    }

    if (showQuitConfirm) {
        Dialog(onDismissRequest = { showQuitConfirm = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.padding(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("🏠", fontSize = 36.sp)
                    Text("ほんとうにやめる？", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4E342E))
                    Text(
                        "タイトルにもどります。\nゲームのけっかはきえます。",
                        fontSize = 13.sp, color = Color(0xFF8D6E63), textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showQuitConfirm = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("つづける", fontSize = 15.sp) }
                        Button(
                            onClick = onBackToTitle,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE57373))
                        ) { Text("やめる", fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (gameState.winner == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCpuMode) {
                        Text(
                            text = "CPU: ${difficulty.label}",
                            color = Player.TWO.color,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    TextButton(
                        onClick = { showQuitConfirm = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF8D6E63))
                    ) { Text("🏠 やめる", fontSize = 12.sp) }
                }
            }
            Column(
                modifier = if (isCpuMode) Modifier else Modifier.rotate(180f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (cpuThinking) Text("🤖 かんがえてる…", color = Player.TWO.color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                PlayerArea(Player.TWO, gameState, gameState.currentPlayer == Player.TWO, !isCpuMode) { size ->
                    if (!isCpuMode && gameState.currentPlayer == Player.TWO) {
                        gameState = gameState.copy(
                            selectedHandPiece = if (gameState.selectedHandPiece == size) null else size,
                            selectedBoardPos  = null
                        )
                    }
                }
            }
        }
        BoardGrid(gameState) { row, col ->
            if (gameState.winner != null || cpuThinking) return@BoardGrid
            if (isCpuMode && gameState.currentPlayer == cpuPlayer) return@BoardGrid
            val topPiece = gameState.board[row][col].lastOrNull()
            when {
                topPiece != null && topPiece.player == gameState.currentPlayer
                    && gameState.selectedHandPiece == null && gameState.selectedBoardPos == null ->
                    gameState = gameState.copy(selectedBoardPos = row to col)
                gameState.selectedBoardPos == row to col ->
                    gameState = gameState.copy(selectedBoardPos = null)
                gameState.selectedHandPiece != null || gameState.selectedBoardPos != null ->
                    gameState = placePiece(gameState, row, col)
            }
        }
        PlayerArea(Player.ONE, gameState, gameState.currentPlayer == Player.ONE, !cpuThinking) { size ->
            if (gameState.currentPlayer == Player.ONE && !cpuThinking) {
                gameState = gameState.copy(
                    selectedHandPiece = if (gameState.selectedHandPiece == size) null else size,
                    selectedBoardPos  = null
                )
            }
        }
    }
}

@Composable
fun PlayerArea(
    player: Player, gameState: GameState, isCurrentPlayer: Boolean,
    interactionEnabled: Boolean = true, onHandPieceSelected: (PieceSize) -> Unit
) {
    val bgColor by animateColorAsState(
        if (isCurrentPlayer) player.color.copy(alpha = 0.15f) else Color.Transparent,
        tween(300), label = "playerBg"
    )
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bgColor).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            if (isCurrentPlayer) "あなたのばんだよ！" else "",
            color = player.color, fontSize = 13.sp, fontWeight = FontWeight.Bold
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (player == Player.ONE) CatCharacter(36.dp) else DogCharacter(36.dp)
            Text(player.label, color = player.color, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PieceSize.entries.forEach { size ->
                HandPieceButton(
                    player, size, gameState.hand[player]?.get(size) ?: 0,
                    isCurrentPlayer && gameState.selectedHandPiece == size,
                    interactionEnabled && isCurrentPlayer && (gameState.hand[player]?.get(size) ?: 0) > 0 && gameState.winner == null
                ) { onHandPieceSelected(size) }
            }
        }
    }
}

@Composable
fun HandPieceButton(
    player: Player, size: PieceSize, count: Int,
    isSelected: Boolean, enabled: Boolean, onClick: () -> Unit
) {
    val boxSize   = when (size) { PieceSize.SMALL -> 52.dp; PieceSize.MEDIUM -> 62.dp; PieceSize.LARGE -> 72.dp }
    val pieceSize = when (size) { PieceSize.SMALL -> 26.dp; PieceSize.MEDIUM -> 34.dp; PieceSize.LARGE -> 44.dp }
    Box(
        modifier = Modifier.size(boxSize).clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) player.color.copy(0.3f) else Color.White.copy(alpha = if (enabled) 1f else 0.4f))
            .border(if (isSelected) 2.dp else 1.dp,
                if (isSelected) player.color else Color.Gray.copy(0.4f), RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (player == Player.ONE) CatPiece(pieceSize) else DogPiece(pieceSize)
            Text("×$count", fontSize = 11.sp, color = if (enabled) Color.DarkGray else Color.LightGray)
        }
    }
}

@Composable
fun BoardGrid(gameState: GameState, onCellClick: (Int, Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        for (row in 0..2) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (col in 0..2) {
                    BoardCell(
                        gameState.board[row][col],
                        gameState.selectedBoardPos == row to col
                    ) { onCellClick(row, col) }
                }
            }
        }
    }
}

@Composable
fun BoardCell(stack: List<Piece>, isSelected: Boolean, onClick: () -> Unit) {
    val topPiece = stack.lastOrNull()
    Box(
        modifier = Modifier.size(100.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
            .border(
                if (isSelected) 3.dp else 1.5.dp,
                when { isSelected -> Color(0xFFFFC107); topPiece != null -> topPiece.player.color.copy(0.6f); else -> Color.Gray.copy(0.3f) },
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (topPiece != null) {
            val pieceDp = when (topPiece.size) { PieceSize.SMALL -> 36.dp; PieceSize.MEDIUM -> 52.dp; PieceSize.LARGE -> 70.dp }
            if (topPiece.player == Player.ONE) CatPiece(pieceDp) else DogPiece(pieceDp)
        }
        if (stack.size > 1) {
            Text("${stack.size}", fontSize = 10.sp, color = Color.Gray,
                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp))
        }
    }
}

@Composable
fun WinnerDialog(
    winner: Player,
    isCpuMode: Boolean,
    onReset: () -> Unit,
    onBackToTitle: () -> Unit
) {
    val isCpuWon = isCpuMode && winner == Player.TWO
    Dialog(onDismissRequest = {}) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (winner == Player.ONE) CatCharacter(72.dp) else DogCharacter(72.dp)
                Text(
                    if (isCpuWon) "🤖 CPUのかち！" else "🏆 ゲームおわり！",
                    fontSize = 22.sp, fontWeight = FontWeight.Bold
                )
                Text(
                    if (isCpuWon) "もういっかいちゃれんじしよう！"
                    else "${winner.label}\nのかち！",
                    fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    color = winner.color, textAlign = TextAlign.Center
                )
                Button(
                    onClick = onReset,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = winner.color)
                ) { Text("もういっかい！", fontSize = 16.sp) }
                OutlinedButton(
                    onClick = onBackToTitle,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("タイトルにもどる", fontSize = 14.sp) }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TitleScreenPreview() { MaterialTheme { TitleScreen({}, {}, {}) } }

@Preview(showBackground = true)
@Composable
fun CharacterPreview() {
    MaterialTheme {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CatCharacter(120.dp); DogCharacter(120.dp)
            CatPiece(80.dp);     DogPiece(80.dp)
        }
    }
}
