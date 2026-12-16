package com.krishna.questblock.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.SmarterPrefs
import kotlinx.coroutines.delay
import kotlin.math.abs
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

// ── Shared Pixel Art Helpers ──
private fun DrawScope.drawPixelMask(
    mask: List<String>,
    ink: Color,
    ox: Float = 0f,
    oy: Float = 0f,
    w: Float = size.width,
    h: Float = size.height,
) {
    val rows = mask.size
    val cols = mask.firstOrNull()?.length ?: return
    val cw = w / cols
    val ch = h / rows
    for (r in 0 until rows) {
        val line = mask[r]
        for (c in 0 until cols) {
            if (line[c] == '#') {
                drawRect(ink, Offset(ox + c * cw, oy + r * ch), Size(cw + 0.4f, ch + 0.4f))
            }
        }
    }
}

private val HEART_MASK = listOf(
    ".##..##.",
    "########",
    "########",
    "########",
    ".######.",
    "..####..",
    "...##...",
    "........",
)

@Composable
private fun LcdHeartLives(lives: Int, maxLives: Int, colors: SmarterLcdColors) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until maxLives) {
            Canvas(Modifier.size(12.dp)) {
                if (i < lives) {
                    drawPixelMask(HEART_MASK, colors.ink)
                } else {
                    drawPixelMask(HEART_MASK, colors.border.copy(alpha = 0.35f))
                }
            }
        }
    }
}

private fun DrawScope.drawDotMatrixGrid(cols: Int, rows: Int, dotColor: Color) {
    val cw = size.width / cols
    val ch = size.height / rows
    for (r in 1 until rows) {
        for (c in 1 until cols) {
            drawRect(dotColor, Offset(c * cw - 0.8f, r * ch - 0.8f), Size(1.6f, 1.6f))
        }
    }
}

// ── 1. SNAKE (Dot-Matrix LCD + Pixel Eyes + Berry + Swipe & T9 Keypad) ──
@Composable
private fun SnakeKeypadGame(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val grid = 18
    var snake by remember { mutableStateOf(listOf(9 to 7, 9 to 6, 9 to 5)) }
    var dir by remember { mutableStateOf(0 to 1) }
    var food by remember { mutableStateOf(6 to 14) }
    var paused by remember { mutableStateOf(true) }
    var gameOver by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }

    fun spawnFood(body: List<Pair<Int, Int>>): Pair<Int, Int> {
        var f = Random.nextInt(grid) to Random.nextInt(grid)
        var tries = 0
        while (f in body && tries < 120) {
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
            delay((150L - score * 2L).coerceAtLeast(70L))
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

    val speedLevel = (1 + score / 5).coerceAtMost(5)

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
                    text = "SCR $score  SPD $speedLevel",
                    color = colors.ink,
                    fontFamily = LcdMono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            },
        )

        // Outer LCD console bezel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(2.dp, colors.ink)
                .padding(4.dp)
                .border(1.dp, colors.border)
                .padding(4.dp)
                .pointerInput(Unit) {
                    var accX = 0f; var accY = 0f
                    detectDragGestures(
                        onDragStart = { accX = 0f; accY = 0f },
                        onDrag = { _, drag ->
                            accX += drag.x; accY += drag.y
                            if (abs(accX) > 28f || abs(accY) > 28f) {
                                if (abs(accX) > abs(accY)) {
                                    setDir(if (accX > 0) 1 else -1, 0)
                                } else {
                                    setDir(0, if (accY > 0) 1 else -1)
                                }
                                accX = 0f; accY = 0f
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawDotMatrixGrid(grid, grid, colors.border.copy(alpha = 0.25f))
                val cell = size.minDimension / grid

                // Pixel-art berry food
                val fx = food.first * cell
                val fy = food.second * cell
                drawRect(colors.ink, Offset(fx + cell * 0.42f, fy + cell * 0.08f), Size(cell * 0.16f, cell * 0.18f))
                drawRect(colors.ink, Offset(fx + cell * 0.20f, fy + cell * 0.26f), Size(cell * 0.60f, cell * 0.56f))
                drawRect(colors.bg, Offset(fx + cell * 0.30f, fy + cell * 0.36f), Size(cell * 0.15f, cell * 0.15f))

                // Snake segments with head eyes & tapered tail
                snake.forEachIndexed { idx, (sx, sy) ->
                    val pad = if (idx == snake.lastIndex) cell * 0.18f else cell * 0.08f
                    val x0 = sx * cell + pad
                    val y0 = sy * cell + pad
                    val seg = cell - pad * 2f
                    drawRect(colors.ink, Offset(x0, y0), Size(seg, seg))
                    if (idx == 0) {
                        val eyeS = cell * 0.18f
                        when (dir) {
                            1 to 0 -> {
                                drawRect(colors.bg, Offset(x0 + seg * 0.62f, y0 + seg * 0.18f), Size(eyeS, eyeS))
                                drawRect(colors.bg, Offset(x0 + seg * 0.62f, y0 + seg * 0.64f), Size(eyeS, eyeS))
                            }
                            -1 to 0 -> {
                                drawRect(colors.bg, Offset(x0 + seg * 0.18f, y0 + seg * 0.18f), Size(eyeS, eyeS))
                                drawRect(colors.bg, Offset(x0 + seg * 0.18f, y0 + seg * 0.64f), Size(eyeS, eyeS))
                            }
                            0 to -1 -> {
                                drawRect(colors.bg, Offset(x0 + seg * 0.18f, y0 + seg * 0.18f), Size(eyeS, eyeS))
                                drawRect(colors.bg, Offset(x0 + seg * 0.64f, y0 + seg * 0.18f), Size(eyeS, eyeS))
                            }
                            else -> {
                                drawRect(colors.bg, Offset(x0 + seg * 0.18f, y0 + seg * 0.62f), Size(eyeS, eyeS))
                                drawRect(colors.bg, Offset(x0 + seg * 0.64f, y0 + seg * 0.62f), Size(eyeS, eyeS))
                            }
                        }
                    } else if (idx % 2 == 0 && idx < snake.lastIndex) {
                        drawRect(colors.bg, Offset(x0 + seg * 0.35f, y0 + seg * 0.35f), Size(seg * 0.3f, seg * 0.3f))
                    }
                }
            }

            if (paused || gameOver) {
                Box(
                    modifier = Modifier
                        .border(1.dp, colors.ink)
                        .background(colors.pillBg)
                        .clickable { if (gameOver) reset() else paused = false }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = if (gameOver) "GAME OVER · TAP OR 5 TO RETRY" else "PAUSED · TAP OR 5 TO PLAY",
                        color = colors.pillFg,
                        fontFamily = LcdMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        val padRows = listOf(
            listOf("1" to "", "2" to "UP", "3" to ""),
            listOf("4" to "LEFT", "5" to if (paused || gameOver) "PLAY" else "PAUSE", "6" to "RIGHT"),
            listOf("7" to "", "8" to "DOWN", "9" to ""),
            listOf("*" to "", "0" to "BEST:${SmarterPrefs.snakeHighScore}", "#" to ""),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            padRows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (k, label) ->
                        val activeKey = k in listOf("2", "4", "5", "6", "8")
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .border(if (activeKey) 1.5.dp else 1.dp, if (activeKey) colors.ink else colors.border)
                                .background(if (k == "5" && !paused && !gameOver) colors.surface else Color.Transparent)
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
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (label.isNotEmpty()) {
                                    Text(label, color = colors.muted, fontFamily = LcdMono, fontSize = 8.sp, letterSpacing = 0.8.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── 2. MINES (7x7 Flood-Fill Minesweeper + Pixel Flag, Mine & Status Face) ──
private val FLAG_MASK = listOf(
    "..##....",
    "..####..",
    "..#####.",
    "..####..",
    "..#.....",
    "..#.....",
    ".#####..",
    "........",
)

private val MINE_MASK = listOf(
    "...#..#.",
    ".#.####.",
    "..######",
    "########",
    "########",
    "..######",
    ".#.####.",
    "...#..#.",
)

private val FACE_SMILE = listOf(
    "..####..",
    ".#....#.",
    "#.#..#.#",
    "#......#",
    "#.#..#.#",
    "#..##..#",
    ".#....#.",
    "..####..",
)

private val FACE_DEAD = listOf(
    "..####..",
    ".#....#.",
    "#.#..#.#",
    "#......#",
    "#..##..#",
    "#.#..#.#",
    ".#....#.",
    "..####..",
)

@Composable
private fun MinesLcdGame(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val sizeN = 7
    val mineCount = 8
    var mines by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var initialized by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(emptySet<Int>()) }
    var flagged by remember { mutableStateOf(emptySet<Int>()) }
    var flagMode by remember { mutableStateOf(false) }
    var lost by remember { mutableStateOf(false) }
    val won = initialized && !lost && revealed.size == sizeN * sizeN - mineCount

    fun adjCount(idx: Int, mSet: Set<Int>): Int {
        val r = idx / sizeN; val c = idx % sizeN
        var n = 0
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val nr = r + dr; val nc = c + dc
            if (nr in 0 until sizeN && nc in 0 until sizeN && (nr * sizeN + nc) in mSet) n++
        }
        return n
    }

    fun floodReveal(start: Int, mSet: Set<Int>, cur: Set<Int>): Set<Int> {
        val out = cur.toMutableSet()
        val queue = ArrayDeque<Int>()
        queue.add(start)
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            if (!out.add(u)) continue
            if (adjCount(u, mSet) == 0) {
                val r = u / sizeN; val c = u % sizeN
                for (dr in -1..1) for (dc in -1..1) {
                    val nr = r + dr; val nc = c + dc
                    if (nr in 0 until sizeN && nc in 0 until sizeN) {
                        val v = nr * sizeN + nc
                        if (v !in out && v !in mSet) queue.add(v)
                    }
                }
            }
        }
        return out
    }

    fun restart() {
        mines = emptySet()
        initialized = false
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${mineCount - flagged.size} LEFT", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
                    Canvas(Modifier.size(18.dp)) {
                        drawPixelMask(if (lost) FACE_DEAD else FACE_SMILE, colors.ink)
                    }
                }
            },
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(2.dp, colors.ink)
                .padding(6.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                for (r in 0 until sizeN) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (c in 0 until sizeN) {
                            val idx = r * sizeN + c
                            val isRev = idx in revealed
                            val isMine = idx in mines
                            val isFlag = idx in flagged
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .border(if (isRev) 0.75.dp else 1.5.dp, if (isRev) colors.border else colors.ink)
                                    .background(if (isRev || (lost && isMine)) colors.surface else colors.bg)
                                    .clickable(enabled = !lost && !won) {
                                        if (flagMode) {
                                            if (!isRev) flagged = if (isFlag) flagged - idx else flagged + idx
                                        } else if (!isFlag) {
                                            val activeMines = if (!initialized) {
                                                val m = HashSet<Int>()
                                                while (m.size < mineCount) {
                                                    val pick = Random.nextInt(sizeN * sizeN)
                                                    if (pick != idx) m.add(pick)
                                                }
                                                mines = m
                                                initialized = true
                                                m
                                            } else mines
                                            if (idx in activeMines) {
                                                lost = true
                                            } else {
                                                revealed = floodReveal(idx, activeMines, revealed)
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                when {
                                    lost && isMine -> Canvas(Modifier.size(18.dp)) { drawPixelMask(MINE_MASK, colors.ink) }
                                    isFlag -> Canvas(Modifier.size(18.dp)) { drawPixelMask(FLAG_MASK, colors.ink) }
                                    isRev -> {
                                        val n = adjCount(idx, mines)
                                        if (n > 0) {
                                            Text("$n", color = colors.ink, fontFamily = LcdMono, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    else -> {
                                        // Subtle raised inner corner mark on unrevealed LCD tile
                                        Box(Modifier.size(4.dp).background(colors.border.copy(alpha = 0.25f)))
                                    }
                                }
                            }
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
                modifier = Modifier.weight(1f).height(44.dp),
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
                modifier = Modifier.weight(1f).height(44.dp),
            )
        }
    }
}

// ── 3. PAIRS (8 Pixel-Art Card Sprites + Dithered Card Backs) ──
private val PAIR_SPRITES: List<List<String>> = listOf(
    HEART_MASK,
    listOf("...##...", "...##...", ".######.", "########", ".######.", "..#..#..", ".#....#.", "........"), // Star
    listOf("...##...", "..####..", ".######.", "########", ".######.", "..####..", "...##...", "........"), // Diamond
    listOf("#..##..#", "#.####.#", "########", "########", "########", ".######.", "........", "........"), // Crown
    listOf("...##...", ".#.##.#.", "..####..", "########", "..####..", ".#.##.#.", "...##...", "........"), // Sun
    listOf("..####..", ".###....", "###.....", "###.....", ".###....", "..####..", "........", "........"), // Moon
    listOf("....##..", "...##...", "..##....", ".######.", "....##..", "...##...", "..##....", "........"), // Bolt
    listOf(".####...", "#....#..", "#....#..", ".####...", "..##....", "..####..", "..##....", "..###..."), // Key
)

@Composable
private fun PairsLcdGame(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    var deck by remember { mutableStateOf(((0 until 8).toList() + (0 until 8).toList()).shuffled()) }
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
                delay(520)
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
            trailing = {
                Text("${matched.size / 2}/8 · $moves MV", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
            },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0 until 4) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0 until 4) {
                        val idx = r * 4 + c
                        val isMatch = idx in matched
                        val visible = isMatch || idx in open
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .border(1.5.dp, colors.ink)
                                .background(if (isMatch) colors.pillBg else colors.bg)
                                .padding(6.dp)
                                .clickable(enabled = !visible && open.size < 2) {
                                    open = open + idx
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                if (visible) {
                                    val fg = if (isMatch) colors.pillFg else colors.ink
                                    drawPixelMask(PAIR_SPRITES[deck[idx]], fg)
                                } else {
                                    // Crisp diamond-checker card back
                                    val step = size.minDimension / 6f
                                    for (ry in 0 until 6) {
                                        for (rx in 0 until 6) {
                                            if ((rx + ry) % 2 == 0) {
                                                drawRect(
                                                    colors.border.copy(alpha = 0.45f),
                                                    Offset(rx * step + 1f, ry * step + 1f),
                                                    Size(step - 2f, step - 2f),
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
        }

        LcdToggleBadge(
            label = if (matched.size == deck.size) "ALL PAIRED · PLAY AGAIN" else "SHUFFLE",
            active = matched.size == deck.size,
            colors = colors,
            onClick = {
                deck = ((0 until 8).toList() + (0 until 8).toList()).shuffled()
                matched = emptySet()
                open = emptyList()
                moves = 0
            },
            modifier = Modifier.fillMaxWidth().height(44.dp),
        )
    }
}

// ── 4. BRICKS (Touch-Drag + Patterned Bricks + Ball Trail + Stage Progression) ──
@Composable
private fun BricksLcdGame(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val cols = 7
    val rows = 4
    var paddleX by remember { mutableStateOf(0.5f) }
    var ballX by remember { mutableStateOf(0.5f) }
    var ballY by remember { mutableStateOf(0.76f) }
    var prevBallX by remember { mutableStateOf(0.5f) }
    var prevBallY by remember { mutableStateOf(0.76f) }
    var vx by remember { mutableStateOf(0.015f) }
    var vy by remember { mutableStateOf(-0.02f) }
    var bricks by remember { mutableStateOf((0 until rows * cols).toSet()) }
    var running by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var stage by remember { mutableIntStateOf(1) }
    var lives by remember { mutableIntStateOf(3) }

    fun reset() {
        paddleX = 0.5f; ballX = 0.5f; ballY = 0.76f; prevBallX = 0.5f; prevBallY = 0.76f
        vx = 0.015f; vy = -0.02f
        bricks = (0 until rows * cols).toSet(); score = 0; stage = 1; lives = 3; running = true
    }

    LaunchedEffect(running) {
        while (running) {
            delay(26)
            prevBallX = ballX; prevBallY = ballY
            var nx = ballX + vx
            var ny = ballY + vy
            if (nx < 0.035f || nx > 0.965f) vx = -vx
            if (ny < 0.035f) vy = -vy
            if (ny in 0.84f..0.90f && abs(nx - paddleX) < 0.145f && vy > 0) {
                vy = -vy
                vx = ((nx - paddleX) * 0.17f).coerceIn(-0.032f, 0.032f)
            }
            val row = ((ny - 0.08f) / 0.065f).toInt()
            val col = (nx * cols).toInt()
            if (row in 0 until rows && col in 0 until cols) {
                val bi = row * cols + col
                if (bi in bricks) {
                    bricks = bricks - bi
                    vy = -vy
                    score += 10
                    SmarterPrefs.recordBricksScore(ctx, score)
                    if (bricks.isEmpty()) {
                        stage++
                        bricks = (0 until rows * cols).toSet()
                        vy = -(0.02f + stage * 0.002f).coerceAtMost(0.03f)
                    }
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
            title = "Bricks · S$stage",
            colors = colors,
            onBack = onBack,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$score", color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    LcdHeartLives(lives, 3, colors)
                }
            },
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.9f)
                .border(2.dp, colors.ink)
                .padding(3.dp)
                .border(1.dp, colors.border)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        paddleX = (paddleX + dragAmount / size.width).coerceIn(0.13f, 0.87f)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height
                val bw = w / cols; val bh = h * 0.048f
                bricks.forEach { idx ->
                    val r = idx / cols; val c = idx % cols
                    val x0 = c * bw + 3f
                    val y0 = h * 0.08f + r * (h * 0.065f)
                    when (r) {
                        0 -> drawRect(colors.ink, Offset(x0, y0), Size(bw - 6f, bh))
                        1 -> {
                            drawRect(colors.ink, Offset(x0, y0), Size(bw - 6f, bh), style = Stroke(2f))
                            drawRect(colors.ink, Offset(x0 + 4f, y0 + 4f), Size(bw - 14f, bh - 8f))
                        }
                        2 -> {
                            drawRect(colors.ink, Offset(x0, y0), Size(bw - 6f, bh), style = Stroke(2f))
                            drawLine(colors.ink, Offset(x0 + 3f, y0 + bh / 2f), Offset(x0 + bw - 9f, y0 + bh / 2f), 2f)
                        }
                        else -> drawRect(colors.ink, Offset(x0, y0), Size(bw - 6f, bh), style = Stroke(2f))
                    }
                }
                // Paddle with bumper caps
                val pw = w * 0.24f
                val px0 = (paddleX - 0.12f) * w
                val py0 = h * 0.86f
                drawRect(colors.ink, Offset(px0, py0), Size(pw, h * 0.03f))
                drawRect(colors.bg, Offset(px0 + 4f, py0 + 3f), Size(pw - 8f, h * 0.012f))
                // Ball trail + ball
                drawCircle(colors.border.copy(alpha = 0.4f), radius = w * 0.016f, center = Offset(prevBallX * w, prevBallY * h))
                drawCircle(colors.ink, radius = w * 0.022f, center = Offset(ballX * w, ballY * h))
            }
            if (!running) {
                Box(
                    modifier = Modifier
                        .border(1.dp, colors.ink)
                        .background(colors.pillBg)
                        .clickable { if (lives <= 0) reset() else running = true }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = if (lives <= 0) "GAME OVER · TAP TO RETRY" else "TAP TO START · DRAG TO STEER",
                        color = colors.pillFg,
                        fontFamily = LcdMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LcdToggleBadge(label = "4 LEFT", active = false, colors = colors, onClick = { paddleX = (paddleX - 0.12f).coerceAtLeast(0.13f) }, modifier = Modifier.weight(1f).height(46.dp))
            LcdToggleBadge(label = if (running) "5 PAUSE" else "5 PLAY", active = running, colors = colors, onClick = { if (lives <= 0) reset() else running = !running }, modifier = Modifier.weight(1f).height(46.dp))
            LcdToggleBadge(label = "6 RIGHT", active = false, colors = colors, onClick = { paddleX = (paddleX + 0.12f).coerceAtMost(0.87f) }, modifier = Modifier.weight(1f).height(46.dp))
        }
    }
}

// ── 5. RAIDERS (Animated 8x8 Alien Sprites, Bunkers, Enemy Fire & Lives) ──
private val ALIEN_SQUID_A = listOf(
    "...##...",
    "..####..",
    ".######.",
    "##.##.##",
    "########",
    "..#..#..",
    ".#.##.#.",
    "#.#..#.#",
)
private val ALIEN_SQUID_B = listOf(
    "...##...",
    "..####..",
    ".######.",
    "##.##.##",
    "########",
    ".#....#.",
    "#..##..#",
    ".#....#.",
)
private val ALIEN_CRAB_A = listOf(
    ".#....#.",
    "..#..#..",
    ".######.",
    "##.##.##",
    "########",
    "#.####.#",
    "#.#..#.#",
    "..#..#..",
)
private val ALIEN_CRAB_B = listOf(
    ".#....#.",
    "#.#..#.#",
    "#.####.#",
    "###..###",
    "########",
    ".######.",
    "..#..#..",
    ".#....#.",
)
private val SHIP_SPRITE = listOf(
    "...##...",
    "...##...",
    "..####..",
    ".######.",
    "########",
    "########",
    "##.##.##",
    "........",
)

@Composable
private fun RaidersLcdGame(colors: SmarterLcdColors, onBack: () -> Unit) {
    var shipX by remember { mutableIntStateOf(4) }
    var bullet by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var enemyBullets by remember { mutableStateOf<List<Pair<Int, Int>>>(emptyList()) }
    var bunkers by remember { mutableStateOf(mapOf(1 to 3, 4 to 3, 7 to 3)) }
    var wave by remember { mutableIntStateOf(1) }
    var lives by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var invaders by remember { mutableStateOf((0..2).flatMap { r -> (1..6).map { c -> c to r } }) }
    var invDir by remember { mutableIntStateOf(1) }
    var animFrame by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }

    LaunchedEffect(wave, gameOver) {
        var tick = 0
        while (!gameOver) {
            delay((115L - wave * 5L).coerceAtLeast(65L))
            tick++
            // Move player bullet
            bullet = bullet?.let { (bx, by) ->
                val ny = by - 1
                if (ny < 0) null
                else if ((bx to ny) in invaders) {
                    invaders = invaders - (bx to ny)
                    score += 10
                    null
                } else bx to ny
            }
            // Move enemy bullets
            val nextEB = mutableListOf<Pair<Int, Int>>()
            enemyBullets.forEach { (ex, ey) ->
                val ny = ey + 1
                if (ny == 8 && (bunkers[ex] ?: 0) > 0) {
                    val hp = (bunkers[ex] ?: 0) - 1
                    bunkers = if (hp <= 0) bunkers - ex else bunkers + (ex to hp)
                } else if (ny == 9 && ex == shipX) {
                    lives--
                    if (lives <= 0) gameOver = true
                } else if (ny <= 9) {
                    nextEB.add(ex to ny)
                }
            }
            enemyBullets = nextEB

            if (invaders.isEmpty()) {
                wave++
                invaders = (0..2).flatMap { r -> (1..6).map { c -> c to r } }
                enemyBullets = emptyList()
            } else if (tick % 5 == 0) {
                animFrame = 1 - animFrame
                if (Random.nextInt(3) == 0 && enemyBullets.size < 2) {
                    val shooter = invaders.random()
                    enemyBullets = enemyBullets + (shooter.first to (shooter.second + 1))
                }
                val maxX = invaders.maxOf { it.first }
                val minX = invaders.minOf { it.first }
                if ((invDir > 0 && maxX >= 8) || (invDir < 0 && minX <= 0)) {
                    invDir = -invDir
                    invaders = invaders.map { (x, y) -> x to (y + 1) }
                    if (invaders.any { it.second >= 8 }) {
                        lives--
                        if (lives <= 0) gameOver = true
                        else invaders = (0..2).flatMap { r -> (1..6).map { c -> c to r } }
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
        LcdBackHeader(
            title = "Raiders · W$wave",
            colors = colors,
            onBack = onBack,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$score", color = colors.ink, fontFamily = LcdMono, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    LcdHeartLives(lives, 3, colors)
                }
            },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 8.dp)
                .border(2.dp, colors.ink)
                .padding(6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cw = size.width / 9f
                val ch = size.height / 10f
                invaders.forEach { (x, y) ->
                    val sprite = if (y % 2 == 0) {
                        if (animFrame == 0) ALIEN_SQUID_A else ALIEN_SQUID_B
                    } else {
                        if (animFrame == 0) ALIEN_CRAB_A else ALIEN_CRAB_B
                    }
                    drawPixelMask(sprite, colors.ink, x * cw + 2f, y * ch + 2f, cw - 4f, ch - 4f)
                }
                // Bunkers at row 8
                bunkers.forEach { (bx, hp) ->
                    val ratio = hp / 3f
                    drawRect(colors.ink, Offset(bx * cw + 3f, 8 * ch + ch * (1f - ratio * 0.65f)), Size(cw - 6f, ch * 0.65f * ratio))
                }
                bullet?.let { (bx, by) ->
                    drawRect(colors.ink, Offset(bx * cw + cw * 0.43f, by * ch), Size(cw * 0.14f, ch * 0.65f))
                }
                enemyBullets.forEach { (ex, ey) ->
                    drawRect(colors.ink, Offset(ex * cw + cw * 0.42f, ey * ch), Size(cw * 0.16f, ch * 0.55f))
                }
                drawPixelMask(SHIP_SPRITE, colors.ink, shipX * cw + 1f, 9 * ch, cw - 2f, ch)
            }
            if (gameOver) {
                Box(
                    modifier = Modifier.border(1.dp, colors.ink).background(colors.pillBg).padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text("GAME OVER · SCORE $score", color = colors.pillFg, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LcdToggleBadge(label = "LEFT", active = false, colors = colors, onClick = { shipX = (shipX - 1).coerceAtLeast(0) }, modifier = Modifier.weight(1f).height(46.dp))
            LcdToggleBadge(
                label = if (gameOver) "RETRY" else "FIRE",
                active = gameOver,
                colors = colors,
                onClick = {
                    if (gameOver) {
                        wave = 1; lives = 3; score = 0; gameOver = false
                        bunkers = mapOf(1 to 3, 4 to 3, 7 to 3)
                        enemyBullets = emptyList()
                        invaders = (0..2).flatMap { r -> (1..6).map { c -> c to r } }
                    } else if (bullet == null) {
                        bullet = shipX to 8
                    }
                },
                modifier = Modifier.weight(1f).height(46.dp),
            )
            LcdToggleBadge(label = "RIGHT", active = false, colors = colors, onClick = { shipX = (shipX + 1).coerceAtMost(8) }, modifier = Modifier.weight(1f).height(46.dp))
        }
    }
}

// ── 6. SOLITAIRE (Real Klondike: 7 Tableau Columns + Stock/Waste + 4 Foundations) ──
private data class KlondikeCard(val suit: Int, val rank: Int, val faceUp: Boolean)

private val SUIT_MASKS = listOf(
    listOf("...##...", "..####..", ".######.", "########", "########", ".##..##.", "...##...", "..####.."), // Spade
    HEART_MASK, // Heart
    listOf("...##...", "..####..", ".######.", "########", ".######.", "..####..", "...##...", "........"), // Diamond
    listOf("..####..", "..####..", ".##..##.", "########", "########", ".##..##.", "...##...", "..####.."), // Club
)

@Composable
private fun SolitaireLcdGame(colors: SmarterLcdColors, onBack: () -> Unit) {
    val ranks = listOf("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K")

    fun newDeal(): Pair<List<List<KlondikeCard>>, List<KlondikeCard>> {
        val deck = (0 until 52).shuffled().map { KlondikeCard(it / 13, it % 13, false) }.toMutableList()
        val cols = MutableList(7) { mutableListOf<KlondikeCard>() }
        for (c in 0 until 7) {
            for (r in 0..c) {
                val card = deck.removeAt(0).copy(faceUp = (r == c))
                cols[c].add(card)
            }
        }
        return cols to deck
    }

    val initial = remember { newDeal() }
    var tableau by remember { mutableStateOf(initial.first) }
    var stock by remember { mutableStateOf(initial.second) }
    var waste by remember { mutableStateOf<List<KlondikeCard>>(emptyList()) }
    var foundations by remember { mutableStateOf(listOf(0, 0, 0, 0)) }
    var selected by remember { mutableStateOf<Pair<Int, Int>?>(null) } // (-1,0) = waste, (col, idx) = tableau
    var moves by remember { mutableIntStateOf(0) }
    val won = foundations.all { it == 13 }

    fun isRed(suit: Int) = suit == 1 || suit == 2

    fun tryMoveToFoundation(card: KlondikeCard): Boolean {
        if (foundations[card.suit] == card.rank) {
            foundations = foundations.toMutableList().also { it[card.suit] = card.rank + 1 }
            return true
        }
        return false
    }

    fun removeSelectedTop(): List<KlondikeCard> {
        val sel = selected ?: return emptyList()
        return if (sel.first == -1) {
            val c = waste.lastOrNull() ?: return emptyList()
            waste = waste.dropLast(1)
            listOf(c)
        } else {
            val col = tableau[sel.first]
            val moving = col.subList(sel.second, col.size)
            val rem = col.subList(0, sel.second).toMutableList()
            if (rem.isNotEmpty() && !rem.last().faceUp) {
                rem[rem.lastIndex] = rem.last().copy(faceUp = true)
            }
            tableau = tableau.toMutableList().also { it[sel.first] = rem }
            moving
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(
            title = if (won) "Solitaire · WON!" else "Solitaire · $moves MV",
            colors = colors,
            onBack = onBack,
        )

        // Top bar: Stock + Waste + 4 Foundations
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            // Stock
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .border(1.5.dp, colors.ink)
                    .clickable {
                        selected = null
                        if (stock.isNotEmpty()) {
                            waste = waste + stock.first().copy(faceUp = true)
                            stock = stock.drop(1)
                        } else if (waste.isNotEmpty()) {
                            stock = waste.map { it.copy(faceUp = false) }
                            waste = emptyList()
                        }
                        moves++
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(if (stock.isNotEmpty()) "${stock.size}" else "0", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            // Waste
            val wTop = waste.lastOrNull()
            val wSel = selected?.first == -1
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .border(if (wSel) 2.dp else 1.dp, colors.ink)
                    .background(if (wSel) colors.pillBg else colors.surface)
                    .clickable(enabled = wTop != null) {
                        selected = if (wSel) null else (-1 to 0)
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (wTop != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(ranks[wTop.rank], color = if (wSel) colors.pillFg else colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Canvas(Modifier.size(12.dp)) { drawPixelMask(SUIT_MASKS[wTop.suit], if (wSel) colors.pillFg else colors.ink) }
                    }
                } else {
                    Text("-", color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.width(4.dp))
            // 4 Foundations
            foundations.forEachIndexed { sIdx, cnt ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .border(1.dp, if (cnt > 0) colors.ink else colors.border)
                        .clickable {
                            val sel = selected ?: return@clickable
                            val card = if (sel.first == -1) waste.lastOrNull() else {
                                val col = tableau[sel.first]
                                if (sel.second == col.lastIndex) col.last() else null
                            }
                            if (card != null && card.suit == sIdx && foundations[sIdx] == card.rank) {
                                removeSelectedTop()
                                foundations = foundations.toMutableList().also { it[sIdx] = card.rank + 1 }
                                selected = null
                                moves++
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (cnt == 0) "A" else ranks[cnt - 1], color = if (cnt == 0) colors.muted else colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Canvas(Modifier.size(11.dp)) { drawPixelMask(SUIT_MASKS[sIdx], if (cnt == 0) colors.muted else colors.ink) }
                    }
                }
            }
        }

        // 7 Tableau columns
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (c in 0 until 7) {
                val col = tableau[c]
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .border(0.5.dp, colors.border.copy(alpha = 0.4f))
                        .clickable(enabled = col.isEmpty() && selected != null) {
                            val sel = selected ?: return@clickable
                            val moving = if (sel.first == -1) listOfNotNull(waste.lastOrNull()) else tableau[sel.first].subList(sel.second, tableau[sel.first].size)
                            if (moving.firstOrNull()?.rank == 12) { // King on empty
                                val taken = removeSelectedTop()
                                tableau = tableau.toMutableList().also { it[c] = it[c] + taken }
                                selected = null
                                moves++
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    col.forEachIndexed { idx, card ->
                        val isSel = selected != null && selected!!.first == c && idx >= selected!!.second
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (card.faceUp) 34.dp else 14.dp)
                                .border(if (isSel) 2.dp else 1.dp, if (card.faceUp) colors.ink else colors.border)
                                .background(if (isSel) colors.pillBg else if (card.faceUp) colors.bg else colors.surface)
                                .clickable(enabled = card.faceUp) {
                                    val sel = selected
                                    if (sel == null) {
                                        selected = c to idx
                                    } else if (sel.first == c && sel.second == idx) {
                                        selected = null
                                    } else if (idx == col.lastIndex) {
                                        val moving = if (sel.first == -1) listOfNotNull(waste.lastOrNull()) else tableau[sel.first].subList(sel.second, tableau[sel.first].size)
                                        val lead = moving.firstOrNull()
                                        if (lead != null && isRed(lead.suit) != isRed(card.suit) && lead.rank == card.rank - 1) {
                                            val taken = removeSelectedTop()
                                            tableau = tableau.toMutableList().also { it[c] = it[c] + taken }
                                            selected = null
                                            moves++
                                        } else {
                                            selected = c to idx
                                        }
                                    } else {
                                        selected = c to idx
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (card.faceUp) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(ranks[card.rank], color = if (isSel) colors.pillFg else colors.ink, fontFamily = LcdMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Canvas(Modifier.size(9.dp)) { drawPixelMask(SUIT_MASKS[card.suit], if (isSel) colors.pillFg else colors.ink) }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LcdToggleBadge(
                label = "AUTO FDN",
                active = false,
                colors = colors,
                onClick = {
                    selected = null
                    waste.lastOrNull()?.let { w ->
                        if (tryMoveToFoundation(w)) {
                            waste = waste.dropLast(1)
                            moves++
                            return@LcdToggleBadge
                        }
                    }
                    for (c in 0 until 7) {
                        val top = tableau[c].lastOrNull() ?: continue
                        if (top.faceUp && tryMoveToFoundation(top)) {
                            val rem = tableau[c].dropLast(1).toMutableList()
                            if (rem.isNotEmpty() && !rem.last().faceUp) rem[rem.lastIndex] = rem.last().copy(faceUp = true)
                            tableau = tableau.toMutableList().also { it[c] = rem }
                            moves++
                            return@LcdToggleBadge
                        }
                    }
                },
                modifier = Modifier.weight(1f).height(44.dp),
            )
            LcdToggleBadge(
                label = "NEW DEAL",
                active = won,
                colors = colors,
                onClick = {
                    val d = newDeal()
                    tableau = d.first; stock = d.second; waste = emptyList()
                    foundations = listOf(0, 0, 0, 0); selected = null; moves = 0
                },
                modifier = Modifier.weight(1f).height(44.dp),
            )
        }
    }
}

// ── 7 & 8. CHESS & CHECKERS (Pixel Sprites + Legal Move Validation + AI Mode) ──
private val CHESS_MASKS: Map<Char, List<String>> = mapOf(
    'k' to listOf("...##...", "..####..", "...##...", ".######.", "########", ".######.", ".######.", "########"),
    'q' to listOf("#..##..#", "#.#..#.#", "########", ".######.", ".######.", ".######.", "########", "########"),
    'r' to listOf("#.#..#.#", "########", ".######.", "..####..", "..####..", "..####..", ".######.", "########"),
    'b' to listOf("...##...", "..####..", "..##.#..", "..####..", "...##...", "..####..", ".######.", "########"),
    'n' to listOf("..###...", ".#####..", "#######.", "####..#.", "..###...", "..####..", ".######.", "########"),
    'p' to listOf("........", "...##...", "..####..", "..####..", "...##...", "..####..", ".######.", "########"),
)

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
    var vsAi by remember { mutableStateOf(true) }

    fun isWhitePiece(p: String) = p.isNotEmpty() && p[0].isUpperCase()

    fun legalMoves(b: List<List<String>>, r: Int, c: Int): List<Pair<Int, Int>> {
        val p = b[r][c]
        if (p.isEmpty()) return emptyList()
        val w = isWhitePiece(p)
        val out = mutableListOf<Pair<Int, Int>>()

        if (!isChess) {
            val isKing = p == "WK" || p == "BK"
            val dirs = when {
                isKing -> listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
                w -> listOf(-1 to -1, -1 to 1)
                else -> listOf(1 to -1, 1 to 1)
            }
            for ((dr, dc) in dirs) {
                val nr = r + dr; val nc = c + dc
                if (nr in 0..7 && nc in 0..7) {
                    val t = b[nr][nc]
                    if (t.isEmpty()) {
                        out.add(nr to nc)
                    } else if (isWhitePiece(t) != w) {
                        val jr = nr + dr; val jc = nc + dc
                        if (jr in 0..7 && jc in 0..7 && b[jr][jc].isEmpty()) out.add(jr to jc)
                    }
                }
            }
            return out
        }

        val kind = Character.toLowerCase(p[0])
        fun slide(dirs: List<Pair<Int, Int>>) {
            for ((dr, dc) in dirs) {
                var nr = r + dr; var nc = c + dc
                while (nr in 0..7 && nc in 0..7) {
                    val t = b[nr][nc]
                    if (t.isEmpty()) out.add(nr to nc)
                    else {
                        if (isWhitePiece(t) != w) out.add(nr to nc)
                        break
                    }
                    nr += dr; nc += dc
                }
            }
        }
        when (kind) {
            'p' -> {
                val step = if (w) -1 else 1
                val startRow = if (w) 6 else 1
                if (r + step in 0..7 && b[r + step][c].isEmpty()) {
                    out.add((r + step) to c)
                    if (r == startRow && b[r + step * 2][c].isEmpty()) out.add((r + step * 2) to c)
                }
                for (dc in listOf(-1, 1)) {
                    val nr = r + step; val nc = c + dc
                    if (nr in 0..7 && nc in 0..7 && b[nr][nc].isNotEmpty() && isWhitePiece(b[nr][nc]) != w) {
                        out.add(nr to nc)
                    }
                }
            }
            'r' -> slide(listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1))
            'b' -> slide(listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1))
            'q' -> slide(listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1, -1 to -1, -1 to 1, 1 to -1, 1 to 1))
            'n' -> {
                for ((dr, dc) in listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)) {
                    val nr = r + dr; val nc = c + dc
                    if (nr in 0..7 && nc in 0..7 && (b[nr][nc].isEmpty() || isWhitePiece(b[nr][nc]) != w)) out.add(nr to nc)
                }
            }
            'k' -> {
                for (dr in -1..1) for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val nr = r + dr; val nc = c + dc
                    if (nr in 0..7 && nc in 0..7 && (b[nr][nc].isEmpty() || isWhitePiece(b[nr][nc]) != w)) out.add(nr to nc)
                }
            }
        }
        return out
    }

    fun applyMove(b: List<List<String>>, from: Pair<Int, Int>, to: Pair<Int, Int>): List<List<String>> {
        val next = b.map { it.toMutableList() }.toMutableList()
        var piece = next[from.first][from.second]
        next[from.first][from.second] = ""
        if (!isChess && abs(to.first - from.first) == 2) {
            next[(from.first + to.first) / 2][(from.second + to.second) / 2] = ""
        }
        if (isChess && piece.equals("p", ignoreCase = true) && (to.first == 0 || to.first == 7)) {
            piece = if (isWhitePiece(piece)) "Q" else "q"
        } else if (!isChess && (to.first == 0 || to.first == 7)) {
            piece = if (isWhitePiece(piece)) "WK" else "BK"
        }
        next[to.first][to.second] = piece
        return next
    }

    // Simple Phone AI for Black
    LaunchedEffect(whiteTurn, vsAi, board) {
        if (vsAi && !whiteTurn) {
            delay(300L)
            val candidates = mutableListOf<Triple<Pair<Int, Int>, Pair<Int, Int>, Boolean>>()
            for (r in 0..7) for (c in 0..7) {
                if (board[r][c].isNotEmpty() && !isWhitePiece(board[r][c])) {
                    legalMoves(board, r, c).forEach { to ->
                        val isCap = board[to.first][to.second].isNotEmpty() || (!isChess && abs(to.first - r) == 2)
                        candidates.add(Triple(r to c, to, isCap))
                    }
                }
            }
            if (candidates.isNotEmpty()) {
                val captures = candidates.filter { it.third }
                val pick = if (captures.isNotEmpty()) captures.random() else candidates.random()
                board = applyMove(board, pick.first, pick.second)
                whiteTurn = true
            }
        }
    }

    val targets = remember(sel, board) {
        sel?.let { (r, c) -> legalMoves(board, r, c).toSet() } ?: emptySet()
    }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LcdBackHeader(
            title = (if (isChess) "Chess" else "Checkers") + if (whiteTurn) " · WHITE" else " · BLACK",
            colors = colors,
            onBack = onBack,
        )
        Column(modifier = Modifier.fillMaxWidth().aspectRatio(1f).border(2.dp, colors.ink)) {
            for (r in 0..7) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..7) {
                        val piece = board[r][c]
                        val isSel = sel == (r to c)
                        val isTarget = (r to c) in targets
                        val darkSq = (r + c) % 2 == 1
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(
                                    when {
                                        isSel -> colors.pillBg
                                        darkSq -> colors.border.copy(alpha = 0.24f)
                                        else -> colors.bg
                                    },
                                )
                                .clickable {
                                    if (vsAi && !whiteTurn) return@clickable
                                    val cur = sel
                                    if (cur == null) {
                                        if (piece.isNotEmpty() && isWhitePiece(piece) == whiteTurn) sel = r to c
                                    } else if (cur == (r to c)) {
                                        sel = null
                                    } else if ((r to c) in targets) {
                                        board = applyMove(board, cur, r to c)
                                        sel = null
                                        whiteTurn = !whiteTurn
                                    } else if (piece.isNotEmpty() && isWhitePiece(piece) == whiteTurn) {
                                        sel = r to c
                                    } else {
                                        sel = null
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(Modifier.fillMaxSize().padding(4.dp)) {
                                if (piece.isNotEmpty()) {
                                    val wPiece = isWhitePiece(piece)
                                    val drawColor = if (isSel) colors.pillFg else colors.ink
                                    if (isChess) {
                                        val mask = CHESS_MASKS[Character.toLowerCase(piece[0])]
                                        if (mask != null) {
                                            if (wPiece) {
                                                // White piece: crisp badge outline + inner mask
                                                drawRect(colors.bg, Offset.Zero, size)
                                                drawRect(drawColor, Offset.Zero, size, style = Stroke(2.5f))
                                                drawPixelMask(mask, drawColor, size.width * 0.14f, size.height * 0.14f, size.width * 0.72f, size.height * 0.72f)
                                            } else {
                                                drawPixelMask(mask, drawColor)
                                            }
                                        }
                                    } else {
                                        val rad = size.minDimension * 0.40f
                                        if (wPiece) {
                                            drawCircle(colors.bg, rad, center)
                                            drawCircle(drawColor, rad, center, style = Stroke(3f))
                                            drawCircle(drawColor, rad * 0.5f, center, style = Stroke(1.5f))
                                        } else {
                                            drawCircle(drawColor, rad, center)
                                        }
                                        if (piece.endsWith("K")) {
                                            drawCircle(if (wPiece) drawColor else colors.bg, rad * 0.25f, center)
                                        }
                                    }
                                } else if (isTarget) {
                                    drawCircle(colors.ink, radius = size.minDimension * 0.16f, center = center)
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LcdToggleBadge(
                label = if (vsAi) "MODE: VS PHONE" else "MODE: 2P PASS",
                active = vsAi,
                colors = colors,
                onClick = { vsAi = !vsAi },
                modifier = Modifier.weight(1f).height(44.dp),
            )
            LcdToggleBadge(
                label = "RESET BOARD",
                active = false,
                colors = colors,
                onClick = { board = initBoard(); sel = null; whiteTurn = true },
                modifier = Modifier.weight(1f).height(44.dp),
            )
        }
    }
}
