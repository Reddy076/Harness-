package com.jarves.mh.runtime

/**
 * Compact VT100/ANSI screen buffer for rendering interactive `agy` PTY output
 * cleanly inside Compose without garbled cursor-repositioning escape codes.
 */
internal class AnsiTerminalBuffer(
    val rows: Int = 36,
    val cols: Int = 90,
) {
    private var grid = Array(rows) { CharArray(cols) { ' ' } }
    private var altGrid: Array<CharArray>? = null
    private var usingAltScreen = false
    private val scrollback = ArrayDeque<String>()

    var cursorRow: Int = 0
        private set
    var cursorCol: Int = 0
        private set

    private var savedRow: Int = 0
    private var savedCol: Int = 0
    private var altSavedRow: Int = 0
    private var altSavedCol: Int = 0
    private var sawTerminalDeviceQuery = false

    private enum class State { TEXT, ESC, CSI, OSC, OSC_ESC }

    private var state = State.TEXT
    private val csiBuffer = StringBuilder()

    fun reset() {
        grid = Array(rows) { CharArray(cols) { ' ' } }
        altGrid = null
        usingAltScreen = false
        scrollback.clear()
        cursorRow = 0
        cursorCol = 0
        savedRow = 0
        savedCol = 0
        altSavedRow = 0
        altSavedCol = 0
        state = State.TEXT
        csiBuffer.clear()
        sawTerminalDeviceQuery = false
    }

    /** Appends raw PTY UTF-8 text and returns true if `agy` queried terminal capabilities. */
    fun append(chunk: String): Boolean {
        sawTerminalDeviceQuery = false
        for (ch in chunk) {
            processChar(ch)
        }
        return sawTerminalDeviceQuery
    }

    fun snapshotLines(maxScrollback: Int = 80): List<String> {
        val visible = grid.map { row -> row.concatToString().trimEnd() }
        val nonEmptyTail = visible.indexOfLast { it.isNotEmpty() }
        val activeRows = if (nonEmptyTail >= 0) {
            visible.take(maxOf(nonEmptyTail + 1, cursorRow + 1).coerceAtMost(rows))
        } else {
            emptyList()
        }
        if (usingAltScreen || scrollback.isEmpty()) return activeRows
        val history = if (scrollback.size > maxScrollback) {
            scrollback.drop(scrollback.size - maxScrollback)
        } else {
            scrollback.toList()
        }
        return history + activeRows
    }

    private fun processChar(ch: Char) {
        when (state) {
            State.TEXT -> when (ch) {
                '\u001B' -> state = State.ESC
                '\r' -> cursorCol = 0
                '\n' -> {
                    cursorCol = 0
                    lineFeed()
                }
                '\b' -> if (cursorCol > 0) cursorCol--
                '\t' -> {
                    val nextTab = ((cursorCol / 8) + 1) * 8
                    cursorCol = nextTab.coerceAtMost(cols - 1)
                }
                '\u0007' -> Unit // BEL
                else -> if (ch >= ' ' && ch != '\u007F') putPrintable(ch)
            }
            State.ESC -> when (ch) {
                '[' -> {
                    csiBuffer.clear()
                    state = State.CSI
                }
                ']' -> state = State.OSC
                '7' -> {
                    savedRow = cursorRow
                    savedCol = cursorCol
                    state = State.TEXT
                }
                '8' -> {
                    cursorRow = savedRow.coerceIn(0, rows - 1)
                    cursorCol = savedCol.coerceIn(0, cols - 1)
                    state = State.TEXT
                }
                'c' -> {
                    reset()
                }
                else -> state = State.TEXT
            }
            State.CSI -> {
                if (ch in '@'..'~') {
                    handleCsi(csiBuffer.toString(), ch)
                    state = State.TEXT
                } else {
                    if (csiBuffer.length < 64) csiBuffer.append(ch)
                }
            }
            State.OSC -> when (ch) {
                '\u0007' -> state = State.TEXT
                '\u001B' -> state = State.OSC_ESC
                else -> Unit
            }
            State.OSC_ESC -> {
                state = if (ch == '\\') State.TEXT else State.OSC
            }
        }
    }

    private fun putPrintable(ch: Char) {
        if (cursorCol >= cols) {
            cursorCol = 0
            lineFeed()
        }
        grid[cursorRow][cursorCol] = ch
        cursorCol++
    }

    private fun lineFeed() {
        if (cursorRow < rows - 1) {
            cursorRow++
        } else {
            if (!usingAltScreen) {
                if (scrollback.size >= 400) scrollback.removeFirst()
                scrollback.addLast(grid[0].concatToString().trimEnd())
            }
            for (r in 0 until rows - 1) {
                grid[r] = grid[r + 1]
            }
            grid[rows - 1] = CharArray(cols) { ' ' }
        }
    }

    private fun handleCsi(params: String, finalChar: Char) {
        if (params.startsWith("?")) {
            val cleaned = params.removePrefix("?")
            if (finalChar == 'u') {
                sawTerminalDeviceQuery = true
                return
            }
            val nums = parseInts(cleaned)
            when (finalChar) {
                'h' -> if (1049 in nums || 1047 in nums || 47 in nums) enterAltScreen()
                'l' -> if (1049 in nums || 1047 in nums || 47 in nums) exitAltScreen()
            }
            return
        }

        val nums = parseInts(params)
        val n0 = nums.getOrElse(0) { 0 }
        when (finalChar) {
            'A' -> cursorRow = (cursorRow - n0.coerceAtLeast(1)).coerceAtLeast(0)
            'B' -> cursorRow = (cursorRow + n0.coerceAtLeast(1)).coerceAtMost(rows - 1)
            'C' -> cursorCol = (cursorCol + n0.coerceAtLeast(1)).coerceAtMost(cols - 1)
            'D' -> cursorCol = (cursorCol - n0.coerceAtLeast(1)).coerceAtLeast(0)
            'E' -> {
                cursorRow = (cursorRow + n0.coerceAtLeast(1)).coerceAtMost(rows - 1)
                cursorCol = 0
            }
            'F' -> {
                cursorRow = (cursorRow - n0.coerceAtLeast(1)).coerceAtLeast(0)
                cursorCol = 0
            }
            'G' -> cursorCol = (n0.coerceAtLeast(1) - 1).coerceIn(0, cols - 1)
            'H', 'f' -> {
                val r = nums.getOrElse(0) { 1 }.coerceAtLeast(1) - 1
                val c = nums.getOrElse(1) { 1 }.coerceAtLeast(1) - 1
                cursorRow = r.coerceIn(0, rows - 1)
                cursorCol = c.coerceIn(0, cols - 1)
            }
            'J' -> clearDisplay(n0)
            'K' -> clearLine(n0)
            's' -> {
                savedRow = cursorRow
                savedCol = cursorCol
            }
            'u' -> {
                cursorRow = savedRow.coerceIn(0, rows - 1)
                cursorCol = savedCol.coerceIn(0, cols - 1)
            }
            'm' -> Unit // SGR styling ignored cleanly
        }
    }

    private fun clearDisplay(mode: Int) {
        when (mode) {
            0 -> {
                clearLine(0)
                for (r in cursorRow + 1 until rows) grid[r].fill(' ')
            }
            1 -> {
                for (r in 0 until cursorRow) grid[r].fill(' ')
                clearLine(1)
            }
            2, 3 -> {
                grid.forEach { it.fill(' ') }
            }
        }
    }

    private fun clearLine(mode: Int) {
        val row = grid[cursorRow]
        when (mode) {
            0 -> for (c in cursorCol.coerceIn(0, cols) until cols) row[c] = ' '
            1 -> for (c in 0..cursorCol.coerceAtMost(cols - 1)) row[c] = ' '
            2 -> row.fill(' ')
        }
    }

    private fun enterAltScreen() {
        if (usingAltScreen) return
        altSavedRow = cursorRow
        altSavedCol = cursorCol
        altGrid = Array(rows) { r -> grid[r].copyOf() }
        usingAltScreen = true
        grid = Array(rows) { CharArray(cols) { ' ' } }
        cursorRow = 0
        cursorCol = 0
    }

    private fun exitAltScreen() {
        if (!usingAltScreen) return
        grid = altGrid ?: Array(rows) { CharArray(cols) { ' ' } }
        altGrid = null
        usingAltScreen = false
        cursorRow = altSavedRow.coerceIn(0, rows - 1)
        cursorCol = altSavedCol.coerceIn(0, cols - 1)
    }

    private fun parseInts(params: String): List<Int> {
        if (params.isBlank()) return emptyList()
        return params.split(';').map { it.trim().toIntOrNull() ?: 0 }
    }
}
