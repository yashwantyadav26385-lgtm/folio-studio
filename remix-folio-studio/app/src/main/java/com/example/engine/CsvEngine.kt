package com.example.engine

object CsvEngine {

    fun parseCsv(raw: String): List<List<String>> {
        if (raw.isBlank()) {
            return listOf(
                listOf("Column A", "Column B", "Column C"),
                listOf("", "", ""),
                listOf("", "", "")
            )
        }
        val rows = mutableListOf<MutableList<String>>()
        var currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < raw.length && raw[i + 1] == '"') {
                            cell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        cell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(cell.toString())
                    cell.clear()
                }
                ch == '\r' -> {
                    // ignore CR, handle LF
                }
                ch == '\n' -> {
                    currentRow.add(cell.toString())
                    cell.clear()
                    rows.add(currentRow)
                    currentRow = mutableListOf()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString())
            rows.add(currentRow)
        }
        val maxCols = (rows.maxOfOrNull { it.size } ?: 3).coerceAtLeast(1)
        return rows.map { r ->
            if (r.size < maxCols) r + List(maxCols - r.size) { "" } else r
        }
    }

    fun serializeCsv(rows: List<List<String>>): String {
        return rows.joinToString("\n") { row ->
            row.joinToString(",") { cell ->
                if (cell.contains(',') || cell.contains('"') || cell.contains('\n')) {
                    "\"${cell.replace("\"", "\"\"")}\""
                } else {
                    cell
                }
            }
        }
    }
}
