package com.krishna.questblock.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.SmarterPrefs
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun SmarterGameHostScreen(
    gameId: String,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    SmarterPrefs.ensureLoaded(ctx)
    val colors = SmarterPrefs.resolveColors()
    when (gameId) {
        "snake" -> SnakeKeypadGame(colors = colors, onBack = onBack)
        "mines" -> MinesLcdGame(colors = colors, onBack = onBack)
        "pairs" -> PairsLcdGame(colors = colors, onBack = onBack)
        "bricks" -> BricksLcdGame(colors = colors, onBack = onBack)
        "raiders" -> RaidersLcdGame(colors = colors, onBack = onBack)
        "solitaire" -> SolitaireLcdGame(colors = colors, onBack = onBack)
        "chess" -> ChessCheckersLcdGame(isChess = true, colors = colors, onBack = onBack)
        "checkers" -> ChessCheckersLcdGame(isChess = false, colors = colors, onBack = onBack)
        else -> SnakeKeypadGame(colors = colors, onBack = onBack)
    }
}

// ── 1. SNAKE (Exact SmarterPhone T9 Keypad Layout: 2 UP, 4 LEFT, 5 START, 6 RIGHT, 8 DOWN) ──
@Composable
private fun SnakeKeypadGame(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val grid = 18
    var snake by remember { mutableStateOf(listOf(9 to 7, 9 to 6, 9 to 5)) }
    var dir by remember { mutableStateOf(0 to 1) } // moving down initially
    var food by remember { mutableStateOf(6 to 14) }
    var paused by remember { mutableStateOf(true) }
    var gameOver by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }

    fun spawnFood(body: List<Pair<Int, Int>>): Pair<Int, Int> {
        var f = Random.nextInt(grid) to Random.nextInt(grid)
        var tries = 0
        while (f in body && tries < 100) {
            f = Random.nextInt(grid) to Random.nextInt(grid)
            tries++
        }
        return f
    }

    fun reset() {
        snake = listOf(9 to 7, 9 to 6, 9 to 5)
        dir = 0 to 1
        food = spawnFood(snake)
        score = 0
        gameOver = false
        paused = false
    }

    LaunchedEffect(paused, gameOver) {
        while (!paused && !gameOver) {
            delay((155L - score * 2L).coerceAtLeast(75L))
            val head = snake.first()
            val next = (head.first + dir.first) to (head.second + dir.second)
            if (next.first !in 0 until grid || next.second !in 0 until grid || next in snake) {
                gameOver = true
                SmarterPrefs.recordSnakeScore(ctx, score)
            } else if (next == food) {
                val grown = listOf(next) + snake
                snake = grown
                score++
                SmarterPrefs.recordSnakeScore(ctx, score)
                food = spawnFood(grown)
            } else {
                snake = listOf(next) + snake.dropLast(1)
            }
        }
    }

    fun setDir(nx: Int, ny: Int) {
        if (gameOver) return
        if (dir.first + nx == 0 && dir.second + ny == 0) return
        dir = nx to ny
        if (paused) paused = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(
            title = "Snake",
            colors = colors,
            onBack = onBack,
            trailing = {
                Text(
                    text = "$score",
                    color = colors.ink,
                    fontFamily = LcdMono,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
            },
        )

        // Square LCD arena
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(1.dp, colors.border)
                .padding(6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cell = size.minDimension / grid
                // Draw diamond food
                val fx = food.first * cell + cell / 2f
                val fy = food.second * cell + cell / 2f
                val r = cell * 0.38f
                val diamond = Path().apply {
                    moveTo(fx, fy - r)
                    lineTo(fx + r, fy)
                    lineTo(fx, fy + r)
                    lineTo(fx - r, fy)
                    close()
                }
                drawPath(diamond, colors.ink)

                // Draw snake segments
                snake.forEach { (sx, sy) ->
                    drawRect(
                        color = colors.ink,
                        topLeft = Offset(sx * cell + 1.5f, sy * cell + 1.5f),
                        size = Size(cell - 3f, cell - 3f),
                    )
                }
            }

            if (paused || gameOver) {
                Box(
                    modifier = Modifier
                        .background(colors.pillBg)
                        .clickable { if (gameOver) reset() else paused = false }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (gameOver) "Game over · 5 to restart" else "Paused · 5 to go on",
                        color = colors.pillFg,
                        fontFamily = LcdMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Exact T9 keypad with directional labels
        val padRows = listOf(
            listOf("1" to "", "2" to "UP", "3" to ""),
            listOf("4" to "LEFT", "5" to "START", "6" to "RIGHT"),
            listOf("7" to "", "8" to "DOWN", "9" to ""),
            listOf("*" to "", "0" to "BEST:${SmarterPrefs.snakeHighScore}", "#" to ""),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            padRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { (k, label) ->
                        val activeKey = k in listOf("2", "4", "5", "6", "8")
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .border(1.dp, if (activeKey) colors.ink else colors.border)
                                .clickable(enabled = activeKey) {
                                    when (k) {
                                        "2" -> setDir(0, -1)
                                        "8" -> setDir(0, 1)
                                        "4" -> setDir(-1, 0)
                                        "6" -> setDir(1, 0)
                                        "5" -> if (gameOver) reset() else paused = !paused
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = k,
                                    color = if (activeKey) colors.ink else colors.muted,
                                    fontFamily = LcdMono,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (label.isNotEmpty()) {
                                    Text(
                                        text = label,
                                        color = colors.muted,
                                        fontFamily = LcdMono,
                                        fontSize = 8.sp,
                                        letterSpacing = 0.8.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── 2. MINES (Clear the 6x6 board) ──
@Composable
private fun MinesLcdGame(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val sizeN = 6
    val mineCount = 6
    var mines by remember { mutableStateOf(generateMines(sizeN, mineCount)) }
    var revealed by remember { mutableStateOf(emptySet<Int>()) }
    var flagged by remember { mutableStateOf(emptySet<Int>()) }
    var flagMode by remember { mutableStateOf(false) }
    var lost by remember { mutableStateOf(false) }
    val won = !lost && revealed.size == sizeN * sizeN - mineCount

    fun adjCount(idx: Int): Int {
        val r = idx / sizeN; val c = idx % sizeN
        var n = 0
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val nr = r + dr; val nc = c + dc
            if (nr in 0 until sizeN && nc in 0 until sizeN && (nr * sizeN + nc) in mines) n++
        }
        return n
    }

    fun restart() {
        mines = generateMines(sizeN, mineCount)
        revealed = emptySet()
        flagged = emptySet()
        lost = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(
            title = "Mines",
            colors = colors,
            onBack = onBack,
            trailing = {
                Text("${mineCount - flagged.size} LEFT", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
            },
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (r in 0 until sizeN) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until sizeN) {
                        val idx = r * sizeN + c
                        val isRev = idx in revealed
                        val isMine = idx in mines
                        val isFlag = idx in flagged
                        val txt = when {
                            (lost && isMine) -> "X"
                            isRev -> adjCount(idx).let { if (it == 0) "." else it.toString() }
                            isFlag -> "F"
                            else -> ""
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .border(1.dp, colors.border)
                                .background(if (isRev || (lost && isMine)) colors.surface else colors.bg)
                                .clickable(enabled = !lost && !won) {
                                    if (flagMode) {
                                        if (!isRev) flagged = if (isFlag) flagged - idx else flagged + idx
                                    } else if (!isFlag) {
                                        if (isMine) lost = true else revealed = revealed + idx
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(txt, color = colors.ink, fontFamily = LcdMono, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LcdToggleBadge(
                label = if (flagMode) "MODE: FLAG" else "MODE: DIG",
                active = flagMode,
                colors = colors,
                onClick = { flagMode = !flagMode },
                modifier = Modifier.weight(1f).height(42.dp),
            )
            LcdToggleBadge(
                label = when {
                    won -> "CLEARED · NEW"
                    lost -> "BOOM · RETRY"
                    else -> "NEW BOARD"
                },
                active = won || lost,
                colors = colors,
                onClick = { restart() },
                modifier = Modifier.weight(1f).height(42.dp),
            )
        }
    }
}

private fun generateMines(n: Int, count: Int): Set<Int> {
    val out = HashSet<Int>()
    while (out.size < count) out.add(Random.nextInt(n * n))
    return out
}

// ── 3. PAIRS (Find 8 pairs) ──
@Composable
private fun PairsLcdGame(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val symbols = remember { listOf("A", "B", "C", "D", "E", "F", "G", "H") }
    var deck by remember { mutableStateOf((symbols + symbols).shuffled()) }
    var matched by remember { mutableStateOf(emptySet<Int>()) }
    var open by remember { mutableStateOf<List<Int>>(emptyList()) }
    var moves by remember { mutableIntStateOf(0) }

    LaunchedEffect(open) {
        if (open.size == 2) {
            moves++
            if (deck[open[0]] == deck[open[1]]) {
                matched = matched + open[0] + open[1]
                open = emptyList()
            } else {
                delay(550)
                open = emptyList()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(
            title = "Pairs",
            colors = colors,
            onBack = onBack,
            trailing = { Text("$moves MOVES", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp) },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0 until 4) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0 until 4) {
                        val idx = r * 4 + c
                        val visible = idx in matched || idx in open
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .border(1.dp, colors.border)
                                .background(if (idx in matched) colors.pillBg else colors.bg)
                                .clickable(enabled = !visible && open.size < 2) {
                                    open = open + idx
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (visible) deck[idx] else "?",
                                color = if (idx in matched) colors.pillFg else colors.ink,
                                fontFamily = LcdMono,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        LcdToggleBadge(
            label = if (matched.size == deck.size) "ALL PAIRED · PLAY AGAIN" else "SHUFFLE",
            active = matched.size == deck.size,
            colors = colors,
            onClick = {
                deck = (symbols + symbols).shuffled()
                matched = emptySet()
                open = emptyList()
                moves = 0
            },
            modifier = Modifier.fillMaxWidth().height(42.dp),
        )
    }
}

// ── 4. BRICKS (Compact LCD Paddle & Bricks) ──
@Composable
private fun BricksLcdGame(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    var paddleX by remember { mutableStateOf(0.5f) }
    var ballX by remember { mutableStateOf(0.5f) }
    var ballY by remember { mutableStateOf(0.76f) }
    var vx by remember { mutableStateOf(0.016f) }
    var vy by remember { mutableStateOf(-0.02f) }
    var bricks by remember { mutableStateOf((0 until 18).toSet()) }
    var running by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }

    fun reset() {
        paddleX = 0.5f; ballX = 0.5f; ballY = 0.76f; vx = 0.016f; vy = -0.02f
        bricks = (0 until 18).toSet(); score = 0; lives = 3; running = true
    }

    LaunchedEffect(running) {
        while (running) {
            delay(28)
            var nx = ballX + vx
            var ny = ballY + vy
            if (nx < 0.04f || nx > 0.96f) vx = -vx
            if (ny < 0.04f) vy = -vy
            // Paddle bounce
            if (ny in 0.84f..0.89f && kotlin.math.abs(nx - paddleX) < 0.14f && vy > 0) {
                vy = -vy
                vx = ((nx - paddleX) * 0.16f).coerceIn(-0.03f, 0.03f)
            }
            // Brick hit (3 rows x 6 cols)
            val row = ((ny - 0.10f) / 0.08f).toInt()
            val col = (nx * 6f).toInt()
            if (row in 0..2 && col in 0..5) {
                val bi = row * 6 + col
                if (bi in bricks) {
                    bricks = bricks - bi
                    vy = -vy
                    score += 10
                    SmarterPrefs.recordBricksScore(ctx, score)
                    if (bricks.isEmpty()) bricks = (0 until 18).toSet()
                }
            }
            if (ny > 0.98f) {
                lives--
                if (lives <= 0) {
                    running = false
                } else {
                    ballX = paddleX; ballY = 0.76f; vy = -0.02f
                }
            } else {
                ballX = nx.coerceIn(0.03f, 0.97f)
                ballY = ny.coerceIn(0.03f, 0.98f)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(
            title = "Bricks",
            colors = colors,
            onBack = onBack,
            trailing = { Text("$score · L:$lives", color = colors.ink, fontFamily = LcdMono, fontSize = 13.sp) },
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.9f)
                .border(1.dp, colors.border),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height
                val bw = w / 6f; val bh = h * 0.06f
                bricks.forEach { idx ->
                    val r = idx / 6; val c = idx % 6
                    drawRect(
                        color = colors.ink,
                        topLeft = Offset(c * bw + 4f, h * 0.10f + r * (h * 0.08f)),
                        size = Size(bw - 8f, bh),
                    )
                }
                drawRect(
                    color = colors.ink,
                    topLeft = Offset((paddleX - 0.12f) * w, h * 0.86f),
                    size = Size(w * 0.24f, h * 0.028f),
                )
                drawCircle(colors.ink, radius = w * 0.022f, center = Offset(ballX * w, ballY * h))
            }
            if (!running) {
                Box(
                    modifier = Modifier
                        .background(colors.pillBg)
                        .clickable { if (lives <= 0) reset() else running = true }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (lives <= 0) "GAME OVER · TAP TO RETRY" else "TAP TO START",
                        color = colors.pillFg,
                        fontFamily = LcdMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LcdToggleBadge("4 LEFT", false, colors, { paddleX = (paddleX - 0.12f).coerceAtLeast(0.14f) }, Modifier.weight(1f).height(48.dp))
            LcdToggleBadge(if (running) "5 PAUSE" else "5 PLAY", running, colors, { if (lives <= 0) reset() else running = !running }, Modifier.weight(1f).height(48.dp))
            LcdToggleBadge("6 RIGHT", false, colors, { paddleX = (paddleX + 0.12f).coerceAtMost(0.86f) }, Modifier.weight(1f).height(48.dp))
        }
    }
}


// ── 5. RAIDERS (10 waves, 3 lives) ──
@Composable
private fun RaidersLcdGame(colors: SmarterLcdColors, onBack: () -> Unit) {
    var shipX by remember { mutableIntStateOf(4) }
    var bullet by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var wave by remember { mutableIntStateOf(1) }
    var lives by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var invaders by remember {
        mutableStateOf((0..2).flatMap { r -> (1..7).map { c -> c to r } })
    }
    var invDir by remember { mutableIntStateOf(1) }
    var gameOver by remember { mutableStateOf(false) }

    LaunchedEffect(wave, gameOver) {
        var tick = 0
        while (!gameOver) {
            delay(110L)
            tick++
            bullet = bullet?.let { (bx, by) ->
                val ny = by - 1
                if (ny < 0) null
                else if ((bx to ny) in invaders) {
                    invaders = invaders - (bx to ny)
                    score += 10
                    null
                } else bx to ny
            }
            if (invaders.isEmpty()) {
                wave++
                invaders = (0..2).flatMap { r -> (1..7).map { c -> c to r } }
            } else if (tick % 6 == 0) {
                val maxX = invaders.maxOf { it.first }
                val minX = invaders.minOf { it.first }
                if ((invDir > 0 && maxX >= 8) || (invDir < 0 && minX <= 0)) {
                    invDir = -invDir
                    invaders = invaders.map { (x, y) -> x to (y + 1) }
                    if (invaders.any { it.second >= 9 }) {
                        lives--
                        if (lives <= 0) gameOver = true
                        else invaders = (0..2).flatMap { r -> (1..7).map { c -> c to r } }
                    }
                } else {
                    invaders = invaders.map { (x, y) -> (x + invDir) to y }
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(title = "Raiders · W$wave · L$lives · $score", colors = colors, onBack = onBack)
        Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 8.dp).border(1.dp, colors.border)) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val cw = size.width / 9f
                val ch = size.height / 10f
                invaders.forEach { (x, y) ->
                    drawRect(colors.ink, Offset(x * cw + 3f, y * ch + 3f), Size(cw - 6f, ch - 6f))
                }
                bullet?.let { (bx, by) ->
                    drawRect(colors.ink, Offset(bx * cw + cw * 0.4f, by * ch), Size(cw * 0.2f, ch * 0.7f))
                }
                drawRect(colors.ink, Offset(shipX * cw + 2f, 9 * ch + 4f), Size(cw - 4f, ch - 6f))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LcdToggleBadge("LEFT", false, colors, { shipX = (shipX - 1).coerceAtLeast(0) }, Modifier.weight(1f).height(44.dp))
            LcdToggleBadge(if (gameOver) "RETRY" else "FIRE", false, colors, {
                if (gameOver) {
                    wave = 1; lives = 3; score = 0; gameOver = false
                    invaders = (0..2).flatMap { r -> (1..7).map { c -> c to r } }
                } else if (bullet == null) {
                    bullet = shipX to 8
                }
            }, Modifier.weight(1f).height(44.dp))
            LcdToggleBadge("RIGHT", false, colors, { shipX = (shipX + 1).coerceAtMost(8) }, Modifier.weight(1f).height(44.dp))
        }
    }
}

// ── 6. SOLITAIRE (Classic LCD Card Pyramid / Foundations) ──
@Composable
private fun SolitaireLcdGame(colors: SmarterLcdColors, onBack: () -> Unit) {
    val suits = listOf("S", "H", "D", "C")
    val ranks = listOf("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K")
    var deck by remember {
        mutableStateOf((0 until 52).shuffled())
    }
    var stockIdx by remember { mutableIntStateOf(0) }
    var foundations by remember { mutableStateOf(listOf(0, 0, 0, 0)) }
    var moves by remember { mutableIntStateOf(0) }

    val topCard = deck.getOrNull(stockIdx)
    fun cardStr(c: Int): String = "${ranks[c % 13]}${suits[c / 13]}"

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(title = "Solitaire · Moves $moves", colors = colors, onBack = onBack)
        LcdFrameBox(colors = colors) {
            Text("FOUNDATIONS (BUILD A -> K)", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                foundations.forEachIndexed { sIdx, count ->
                    Box(
                        modifier = Modifier.weight(1f).height(64.dp).border(1.dp, colors.border),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (count == 0) suits[sIdx] else "${ranks[count - 1]}${suits[sIdx]}",
                            color = if (count == 0) colors.muted else colors.ink,
                            fontFamily = LcdMono,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        LcdFrameBox(colors = colors) {
            Text("DRAW PILE (${deck.size - stockIdx} LEFT)", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.border(1.dp, colors.ink).padding(horizontal = 20.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (topCard != null) cardStr(topCard) else "EMPTY",
                        color = colors.ink,
                        fontFamily = LcdMono,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LcdToggleBadge("PLACE TO FDN", false, colors, onClick = {
                        if (topCard != null) {
                            val s = topCard / 13
                            val r = topCard % 13
                            if (foundations[s] == r) {
                                foundations = foundations.toMutableList().also { it[s] = r + 1 }
                                deck = deck.toMutableList().also { it.removeAt(stockIdx) }
                                if (stockIdx >= deck.size) stockIdx = 0
                                moves++
                            }
                        }
                    })
                    LcdToggleBadge("NEXT CARD", false, colors, onClick = {
                        if (deck.isNotEmpty()) {
                            stockIdx = (stockIdx + 1) % deck.size
                            moves++
                        }
                    })
                }
            }
        }
        LcdToggleBadge(label = "NEW SHUFFLE", active = true, colors = colors, onClick = {
            deck = (0 until 52).shuffled()
            stockIdx = 0
            foundations = listOf(0, 0, 0, 0)
            moves = 0
        }, modifier = Modifier.fillMaxWidth().height(42.dp))
    }
}

// ── 7 & 8. CHESS & CHECKERS (8x8 LCD Board, Pass & Play) ──
@Composable
private fun ChessCheckersLcdGame(isChess: Boolean, colors: SmarterLcdColors, onBack: () -> Unit) {
    fun initBoard(): List<List<String>> {
        if (isChess) {
            return listOf(
                listOf("r", "n", "b", "q", "k", "b", "n", "r"),
                List(8) { "p" },
                List(8) { "" }, List(8) { "" }, List(8) { "" }, List(8) { "" },
                List(8) { "P" },
                listOf("R", "N", "B", "Q", "K", "B", "N", "R"),
            )
        }
        return List(8) { r ->
            List(8) { c ->
                when {
                    (r + c) % 2 == 1 && r < 3 -> "b"
                    (r + c) % 2 == 1 && r > 4 -> "W"
                    else -> ""
                }
            }
        }
    }

    var board by remember { mutableStateOf(initBoard()) }
    var sel by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var whiteTurn by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(
            title = (if (isChess) "Chess" else "Checkers") + if (whiteTurn) " · WHITE" else " · BLACK",
            colors = colors,
            onBack = onBack,
        )
        Column(modifier = Modifier.fillMaxWidth().aspectRatio(1f).border(1.dp, colors.border)) {
            for (r in 0..7) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..7) {
                        val piece = board[r][c]
                        val isSel = sel == (r to c)
                        val darkSq = (r + c) % 2 == 1
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(if (isSel) colors.pillBg else if (darkSq) colors.border.copy(alpha = 0.25f) else colors.bg)
                                .clickable {
                                    val cur = sel
                                    if (cur == null) {
                                        if (piece.isNotEmpty()) sel = r to c
                                    } else if (cur == (r to c)) {
                                        sel = null
                                    } else {
                                        val next = board.map { it.toMutableList() }.toMutableList()
                                        next[r][c] = next[cur.first][cur.second]
                                        next[cur.first][cur.second] = ""
                                        board = next
                                        sel = null
                                        whiteTurn = !whiteTurn
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = piece,
                                color = if (isSel) colors.pillFg else colors.ink,
                                fontFamily = LcdMono,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
        LcdToggleBadge(label = "RESET BOARD", active = false, colors = colors, onClick = {
            board = initBoard(); sel = null; whiteTurn = true
        }, modifier = Modifier.fillMaxWidth().height(42.dp))
    }
}
