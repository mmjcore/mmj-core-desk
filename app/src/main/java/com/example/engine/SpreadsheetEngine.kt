package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.text.DecimalFormat
import java.util.Locale
import kotlin.math.abs

enum class CellNumberFormat(val label: String) {
    AUTO("Auto"),
    NUMBER("1,234.5"),
    CURRENCY("$"),
    PERCENT("%"),
}

data class SheetCell(
    val raw: String = "",
    val bold: Boolean = false,
    val align: TextAlignOption = TextAlignOption.START,
    val format: CellNumberFormat = CellNumberFormat.AUTO,
    val bgColorHex: Long? = null,
)

data class SpreadsheetData(
    val rows: Int = 14,
    val cols: Int = 6,
    val cells: Map<String, SheetCell> = emptyMap(),
) {
    fun cellAt(row: Int, col: Int): SheetCell = cells[cellKey(row, col)] ?: SheetCell()

    fun updateCell(row: Int, col: Int, transform: (SheetCell) -> SheetCell): SpreadsheetData {
        val key = cellKey(row, col)
        val updated = transform(cells[key] ?: SheetCell())
        val newMap = cells.toMutableMap()
        if (updated.raw.isEmpty() && !updated.bold && updated.align == TextAlignOption.START &&
            updated.format == CellNumberFormat.AUTO && updated.bgColorHex == null
        ) {
            newMap.remove(key)
        } else {
            newMap[key] = updated
        }
        return copy(cells = newMap)
    }

    fun addRow(): SpreadsheetData = copy(rows = (rows + 1).coerceAtMost(60))

    fun removeLastRow(): SpreadsheetData {
        if (rows <= 3) return this
        val targetRow = rows - 1
        val filtered = cells.filterKeys { key -> parseKey(key)?.first != targetRow }
        return copy(rows = targetRow, cells = filtered)
    }

    fun addCol(): SpreadsheetData = copy(cols = (cols + 1).coerceAtMost(20))

    fun removeLastCol(): SpreadsheetData {
        if (cols <= 2) return this
        val targetCol = cols - 1
        val filtered = cells.filterKeys { key -> parseKey(key)?.second != targetCol }
        return copy(cols = targetCol, cells = filtered)
    }

    fun displayValue(row: Int, col: Int): String {
        val cell = cellAt(row, col)
        val raw = cell.raw
        if (raw.isEmpty()) return ""
        if (!raw.startsWith("=")) {
            val numeric = raw.toDoubleOrNull()
            return if (numeric != null && cell.format != CellNumberFormat.AUTO) {
                formatNumber(numeric, cell.format)
            } else {
                raw
            }
        }
        val eval = evaluateFormula(raw.substring(1), mutableSetOf(cellKey(row, col)))
        return when (eval) {
            is FormulaResult.NumberVal -> formatNumber(eval.value, cell.format)
            is FormulaResult.ErrorVal -> eval.code
        }
    }

    private fun evaluateNumber(row: Int, col: Int, visiting: MutableSet<String>): Double? {
        val key = cellKey(row, col)
        val raw = cells[key]?.raw?.trim().orEmpty()
        if (raw.isEmpty()) return null
        if (!raw.startsWith("=")) {
            return raw.replace(",", "").replace("$", "").replace("%", "").toDoubleOrNull()
        }
        if (!visiting.add(key)) return Double.NaN
        val res = evaluateFormula(raw.substring(1), visiting)
        visiting.remove(key)
        return when (res) {
            is FormulaResult.NumberVal -> res.value
            is FormulaResult.ErrorVal -> Double.NaN
        }
    }

    private sealed interface FormulaResult {
        data class NumberVal(val value: Double) : FormulaResult
        data class ErrorVal(val code: String) : FormulaResult
    }

    private fun evaluateFormula(expr: String, visiting: MutableSet<String>): FormulaResult {
        return try {
            val parser = FormulaParser(expr.trim(), this, visiting)
            val result = parser.parseExpression()
            if (parser.hasRemaining()) return FormulaResult.ErrorVal("#ERR!")
            if (result.isNaN()) return FormulaResult.ErrorVal("#CYCLE!")
            if (result.isInfinite()) return FormulaResult.ErrorVal("#DIV/0!")
            FormulaResult.NumberVal(result)
        } catch (e: ArithmeticException) {
            FormulaResult.ErrorVal("#DIV/0!")
        } catch (e: Exception) {
            FormulaResult.ErrorVal("#ERR!")
        }
    }

    private class FormulaParser(
        private val input: String,
        private val sheet: SpreadsheetData,
        private val visiting: MutableSet<String>,
    ) {
        private var pos = 0

        private fun skipSpaces() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        fun hasRemaining(): Boolean {
            skipSpaces()
            return pos < input.length
        }

        fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                skipSpaces()
                value = when {
                    match('+') -> value + parseTerm()
                    match('-') -> value - parseTerm()
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                skipSpaces()
                value = when {
                    match('*') -> value * parseFactor()
                    match('/') -> {
                        val denom = parseFactor()
                        if (abs(denom) < 1e-12) throw ArithmeticException("Divide by zero")
                        value / denom
                    }
                    else -> return value
                }
            }
        }

        private fun parseFactor(): Double {
            skipSpaces()
            if (match('+')) return parseFactor()
            if (match('-')) return -parseFactor()
            if (match('(')) {
                val inner = parseExpression()
                if (!match(')')) throw IllegalArgumentException("Missing closing parenthesis")
                return inner
            }
            if (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                return parseNumber()
            }
            if (pos < input.length && input[pos].isLetter()) {
                val ident = parseIdentifier().uppercase(Locale.US)
                skipSpaces()
                if (match('(')) {
                    val values = parseArgList()
                    if (!match(')')) throw IllegalArgumentException("Missing )")
                    return applyFunction(ident, values)
                }
                val ref = parseCellRef(ident) ?: throw IllegalArgumentException("Invalid ref $ident")
                return sheet.evaluateNumber(ref.first, ref.second, visiting) ?: 0.0
            }
            throw IllegalArgumentException("Unexpected token at $pos")
        }

        private fun parseArgList(): List<Double> {
            val values = mutableListOf<Double>()
            skipSpaces()
            if (pos < input.length && input[pos] == ')') return values
            while (true) {
                skipSpaces()
                val startPos = pos
                if (pos < input.length && input[pos].isLetter()) {
                    val firstIdent = parseIdentifier().uppercase(Locale.US)
                    skipSpaces()
                    if (match(':')) {
                        val secondIdent = parseIdentifier().uppercase(Locale.US)
                        val startRef = parseCellRef(firstIdent) ?: throw IllegalArgumentException("Bad range")
                        val endRef = parseCellRef(secondIdent) ?: throw IllegalArgumentException("Bad range")
                        val r0 = minOf(startRef.first, endRef.first)
                        val r1 = maxOf(startRef.first, endRef.first)
                        val c0 = minOf(startRef.second, endRef.second)
                        val c1 = maxOf(startRef.second, endRef.second)
                        for (r in r0..r1) {
                            for (c in c0..c1) {
                                val num = sheet.evaluateNumber(r, c, visiting)
                                if (num != null) values.add(num)
                            }
                        }
                    } else {
                        pos = startPos
                        values.add(parseExpression())
                    }
                } else {
                    values.add(parseExpression())
                }
                skipSpaces()
                if (!match(',')) break
            }
            return values
        }

        private fun applyFunction(name: String, values: List<Double>): Double {
            if (values.any { it.isNaN() }) return Double.NaN
            return when (name) {
                "SUM" -> values.sum()
                "AVERAGE", "AVG" -> if (values.isEmpty()) 0.0 else values.average()
                "COUNT" -> values.size.toDouble()
                "MIN" -> values.minOrNull() ?: 0.0
                "MAX" -> values.maxOrNull() ?: 0.0
                else -> throw IllegalArgumentException("Unknown function $name")
            }
        }

        private fun parseNumber(): Double {
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
            return input.substring(start, pos).toDouble()
        }

        private fun parseIdentifier(): String {
            val start = pos
            while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '_')) pos++
            return input.substring(start, pos)
        }

        private fun match(ch: Char): Boolean {
            skipSpaces()
            if (pos < input.length && input[pos] == ch) {
                pos++
                return true
            }
            return false
        }
    }

    fun toCsv(): String = buildString {
        for (r in 0 until rows) {
            val line = (0 until cols).joinToString(",") { c ->
                val value = displayValue(r, c)
                if (value.contains(',') || value.contains('"') || value.contains('\n')) {
                    "\"${value.replace("\"", "\"\"")}\""
                } else {
                    value
                }
            }
            appendLine(line)
        }
    }.trimEnd()

    fun summaryForAssistant(): String = buildString {
        appendLine("Columns: ${(0 until cols).joinToString(", ") { colLabel(it) }}, Rows: $rows")
        for (r in 0 until rows) {
            val nonEmpty = (0 until cols).mapNotNull { c ->
                val cell = cellAt(r, c)
                if (cell.raw.isNotBlank()) "${colLabel(c)}${r + 1}=${cell.raw} (shown: ${displayValue(r, c)})" else null
            }
            if (nonEmpty.isNotEmpty()) appendLine("Row ${r + 1}: ${nonEmpty.joinToString("; ")}")
        }
    }.trim()

    fun toJson(): String {
        val cellsObj = JSONObject()
        cells.forEach { (key, cell) ->
            val obj = JSONObject()
                .put("raw", cell.raw)
                .put("bold", cell.bold)
                .put("align", cell.align.name)
                .put("format", cell.format.name)
            if (cell.bgColorHex != null) obj.put("bgColorHex", cell.bgColorHex)
            cellsObj.put(key, obj)
        }
        return JSONObject()
            .put("rows", rows)
            .put("cols", cols)
            .put("cells", cellsObj)
            .toString()
    }

    companion object {
        fun colLabel(col: Int): String {
            var c = col
            val sb = StringBuilder()
            do {
                sb.append(('A' + (c % 26)))
                c = c / 26 - 1
            } while (c >= 0)
            return sb.reverse().toString()
        }

        fun cellKey(row: Int, col: Int): String = "${colLabel(col)}${row + 1}"

        fun parseKey(key: String): Pair<Int, Int>? = parseCellRef(key)

        private fun parseCellRef(ref: String): Pair<Int, Int>? {
            val match = Regex("^([A-Z]+)(\\d+)$").matchEntire(ref.uppercase(Locale.US)) ?: return null
            val colStr = match.groupValues[1]
            val rowNum = match.groupValues[2].toIntOrNull() ?: return null
            if (rowNum <= 0) return null
            var col = 0
            for (ch in colStr) {
                col = col * 26 + (ch - 'A' + 1)
            }
            return (rowNum - 1) to (col - 1)
        }

        fun formatNumber(value: Double, format: CellNumberFormat): String {
            return when (format) {
                CellNumberFormat.CURRENCY -> DecimalFormat("$#,##0.00").format(value)
                CellNumberFormat.PERCENT -> DecimalFormat("#,##0.0%").format(value)
                CellNumberFormat.NUMBER -> DecimalFormat("#,##0.##").format(value)
                CellNumberFormat.AUTO -> {
                    if (abs(value - value.toLong()) < 1e-9 && abs(value) < 1e12) {
                        DecimalFormat("#,##0").format(value)
                    } else {
                        DecimalFormat("#,##0.##").format(value)
                    }
                }
            }
        }

        fun fromCsv(csv: String): SpreadsheetData {
            val lines = parseCsvLines(csv)
            if (lines.isEmpty()) return SpreadsheetData()
            val maxCols = lines.maxOfOrNull { it.size }?.coerceIn(4, 20) ?: 6
            val rowCount = lines.size.coerceIn(10, 60)
            val map = mutableMapOf<String, SheetCell>()
            lines.forEachIndexed { r, row ->
                row.forEachIndexed { c, value ->
                    val trimmed = value.trim()
                    if (trimmed.isNotEmpty() && r < rowCount && c < maxCols) {
                        map[cellKey(r, c)] = SheetCell(raw = trimmed, bold = r == 0)
                    }
                }
            }
            return SpreadsheetData(rows = rowCount, cols = maxCols, cells = map)
        }

        private fun parseCsvLines(csv: String): List<List<String>> {
            val result = mutableListOf<List<String>>()
            val currentRow = mutableListOf<String>()
            val currentField = StringBuilder()
            var inQuotes = false
            var i = 0
            while (i < csv.length) {
                val ch = csv[i]
                when {
                    inQuotes -> {
                        if (ch == '"' && i + 1 < csv.length && csv[i + 1] == '"') {
                            currentField.append('"')
                            i++
                        } else if (ch == '"') {
                            inQuotes = false
                        } else {
                            currentField.append(ch)
                        }
                    }
                    ch == '"' -> inQuotes = true
                    ch == ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                    }
                    ch == '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        if (currentRow.any { it.isNotBlank() }) result.add(currentRow.toList())
                        currentRow.clear()
                    }
                    ch == '\r' -> Unit
                    else -> currentField.append(ch)
                }
                i++
            }
            if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
                currentRow.add(currentField.toString())
                if (currentRow.any { it.isNotBlank() }) result.add(currentRow.toList())
            }
            return result
        }

        fun fromJson(raw: String): SpreadsheetData {
            return runCatching {
                val obj = JSONObject(raw)
                val rows = obj.optInt("rows", 14).coerceIn(3, 60)
                val cols = obj.optInt("cols", 6).coerceIn(2, 20)
                val cellsObj = obj.optJSONObject("cells") ?: JSONObject()
                val map = mutableMapOf<String, SheetCell>()
                val keys = cellsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val cObj = cellsObj.getJSONObject(key)
                    map[key] = SheetCell(
                        raw = cObj.optString("raw"),
                        bold = cObj.optBoolean("bold", false),
                        align = runCatching { TextAlignOption.valueOf(cObj.optString("align")) }
                            .getOrDefault(TextAlignOption.START),
                        format = runCatching { CellNumberFormat.valueOf(cObj.optString("format")) }
                            .getOrDefault(CellNumberFormat.AUTO),
                        bgColorHex = if (cObj.has("bgColorHex") && !cObj.isNull("bgColorHex")) cObj.getLong("bgColorHex") else null,
                    )
                }
                SpreadsheetData(rows = rows, cols = cols, cells = map)
            }.getOrDefault(SpreadsheetData())
        }
    }
}
