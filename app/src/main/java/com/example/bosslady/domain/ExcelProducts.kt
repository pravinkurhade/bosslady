package com.example.bosslady.domain

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

data class ParsedProductRow(
    val code: String,
    val pricePaise: Long,
)

data class ExcelParseResult(
    val rows: List<ParsedProductRow>,
    val skipped: Int,
    val headerMissing: Boolean,
)

fun parseProductWorkbook(bytes: ByteArray): ExcelParseResult {
    val files = unzip(bytes)
    val sheetName = files.keys.firstOrNull { name ->
        val lower = name.lowercase()
        lower.startsWith("xl/worksheets/sheet") && lower.endsWith(".xml")
    } ?: return ExcelParseResult(emptyList(), skipped = 0, headerMissing = true)
    val shared = files["xl/sharedStrings.xml"]?.let { readSharedStrings(it) }.orEmpty()
    val grid = readSheet(files.getValue(sheetName), shared)
    if (grid.isEmpty()) return ExcelParseResult(emptyList(), skipped = 0, headerMissing = true)

    val header = grid.first()
    val codeColumn = header.entries.firstOrNull { it.value.equals("code", ignoreCase = true) }?.key
    val priceColumn = header.entries.firstOrNull { it.value.equals("price", ignoreCase = true) }?.key
    if (codeColumn == null || priceColumn == null) {
        return ExcelParseResult(emptyList(), skipped = grid.size - 1, headerMissing = true)
    }

    val byCode = linkedMapOf<String, ParsedProductRow>()
    var skipped = 0
    grid.drop(1).forEach { row ->
        val code = row[codeColumn]?.trim().orEmpty()
        val price = row[priceColumn]?.let { parseRupeesToPaise(it) }
        if (code.isEmpty() || price == null) {
            if (row.values.any { it.isNotBlank() }) skipped += 1
            return@forEach
        }
        byCode[code.lowercase()] = ParsedProductRow(code, price)
    }
    return ExcelParseResult(byCode.values.toList(), skipped, headerMissing = false)
}

private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
    val files = linkedMapOf<String, ByteArray>()
    ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
        var entry = zip.nextEntry
        while (entry != null) {
            if (!entry.isDirectory) {
                files[entry.name.replace('\\', '/')] = zip.readBytes()
            }
            zip.closeEntry()
            entry = zip.nextEntry
        }
    }
    return files
}

private fun readSharedStrings(xml: ByteArray): List<String> {
    val document = xmlDocument(xml)
    val items = document.getElementsByTagName("si")
    return List(items.length) { index ->
        val item = items.item(index)
        val texts = (item as org.w3c.dom.Element).getElementsByTagName("t")
        buildString {
            for (textIndex in 0 until texts.length) {
                append(texts.item(textIndex).textContent)
            }
        }
    }
}

private fun readSheet(xml: ByteArray, shared: List<String>): List<Map<Int, String>> {
    val document = xmlDocument(xml)
    val rows = document.getElementsByTagName("row")
    return List(rows.length) { rowIndex ->
        val row = rows.item(rowIndex) as org.w3c.dom.Element
        val cells = row.getElementsByTagName("c")
        val values = linkedMapOf<Int, String>()
        for (cellIndex in 0 until cells.length) {
            val cell = cells.item(cellIndex) as org.w3c.dom.Element
            val column = columnIndex(cell.getAttribute("r"), cellIndex)
            values[column] = cellText(cell, shared)
        }
        values
    }
}

private fun cellText(cell: org.w3c.dom.Element, shared: List<String>): String {
    val type = cell.getAttribute("t")
    if (type == "inlineStr") {
        val texts = cell.getElementsByTagName("t")
        return buildString {
            for (index in 0 until texts.length) append(texts.item(index).textContent)
        }
    }
    val value = cell.getElementsByTagName("v").item(0)?.textContent.orEmpty()
    if (type == "s") {
        val index = value.toIntOrNull() ?: return ""
        return shared.getOrElse(index) { "" }
    }
    return value
}

private fun columnIndex(reference: String, fallback: Int): Int {
    val letters = reference.takeWhile { it.isLetter() }
    if (letters.isEmpty()) return fallback
    return letters.fold(0) { acc, char -> acc * 26 + (char.uppercaseChar() - 'A' + 1) } - 1
}

private fun xmlDocument(xml: ByteArray): org.w3c.dom.Document {
    val factory = DocumentBuilderFactory.newInstance()
    factory.isNamespaceAware = false
    return factory.newDocumentBuilder().parse(ByteArrayInputStream(xml))
}
