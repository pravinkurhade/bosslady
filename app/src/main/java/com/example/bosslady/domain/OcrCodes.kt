package com.example.bosslady.domain

private val tokenSplit = Regex("[^A-Za-z0-9\\-_/]+")
private val codeToken = Regex("^[A-Za-z0-9]+(?:[-_/][A-Za-z0-9]+)*$")
private val letterDigitCode = Regex("^([A-Za-z]+)(\\d+[A-Za-z0-9]*)$")
private val printedTagCode = Regex("(?i)\\b([A-Za-z]{1,8})[ \\t]*[\\-_/]?[ \\t]*(\\d{1,6})\\b")

fun printedTagCodes(raw: String): List<String> {
    val found = linkedSetOf<String>()
    ocrSources(raw).forEach { source ->
        printedTagCode.findAll(source).forEach { match ->
            val letters = match.groupValues[1].uppercase()
            val digits = match.groupValues[2]
            found += "$letters-$digits"
            found += "$letters$digits"
        }
    }
    return found.sortedWith(compareByDescending<String> { it.length }.thenBy { it })
}

fun preferredPrintedCode(raw: String): String? =
    printedTagCodes(raw).firstOrNull { '-' in it } ?: printedTagCodes(raw).firstOrNull()

fun ocrCodeCandidates(raw: String): List<String> {
    val found = linkedSetOf<String>()
    printedTagCodes(raw).forEach { found += it }
    ocrSources(raw).forEach { source ->
        source.lineSequence().forEach { line ->
            val tokens = line.split(tokenSplit).map { it.trim('-', '_', '/') }.filter { it.isNotEmpty() }
            tokens.forEach { token ->
                if (isOcrCodeCandidate(token)) found += token
            }
            tokens.zipWithNext().forEach { (left, right) ->
                listOf("$left-$right", "$left$right", "${left}_$right", "$left/$right").forEach { joined ->
                    if (isOcrCodeCandidate(joined)) found += joined
                }
            }
        }
    }
    val whole = raw.trim()
    if (isOcrCodeCandidate(whole)) found += whole
    return found.sortedWith(ocrCandidateOrder)
}

fun productLookupCodes(raw: String): List<String> {
    val code = raw.trim()
    if (code.isEmpty()) return emptyList()
    val found = linkedSetOf(code)
    val compact = compactCode(code)
    if (compact.isNotEmpty()) found += compact
    val split = letterDigitCode.matchEntire(compact)
    if (split != null) {
        found += "${split.groupValues[1]}-${split.groupValues[2]}"
        found += "${split.groupValues[1]}_${split.groupValues[2]}"
        found += "${split.groupValues[1]}/${split.groupValues[2]}"
    }
    return found.toList()
}

fun ocrTextContainsCode(ocr: String, code: String): Boolean {
    return ocrSources(ocr).any { source -> containsCode(source, code) }
}

fun isOcrCodeCandidate(value: String): Boolean {
    val code = value.trim()
    if (code.length !in 2..40) return false
    return codeToken.matches(code)
}

private fun containsCode(ocr: String, code: String): Boolean {
    val trimmed = code.trim()
    if (trimmed.length < 2) return false
    if (containsBounded(ocr, trimmed)) return true
    val compactNeedle = compactCode(trimmed)
    if (compactNeedle.length < 2) return false
    val flexible = compactNeedle.toList().joinToString("[^A-Za-z0-9]*") { Regex.escape(it.toString()) }
    val pattern = Regex("(?i)(?<![A-Za-z0-9])$flexible(?![A-Za-z0-9])")
    return pattern.containsMatchIn(ocr)
}

private fun ocrSources(raw: String): List<String> {
    val vertical = joinVerticalOcr(raw)
    val spaced = joinSpacedOcr(raw)
    return listOf(raw, vertical, spaced, joinSpacedOcr(vertical), joinVerticalOcr(spaced)).distinct()
}

private fun joinVerticalOcr(raw: String): String {
    val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    if (lines.size < 3) return raw
    if (lines.all { it.length == 1 || it == "-" || it == "_" || it == "/" }) {
        return lines.joinToString("")
    }
    return raw
}

private fun joinSpacedOcr(raw: String): String =
    raw.lineSequence().joinToString("\n") { line ->
        val tokens = line.trim().split(Regex("[ \\t]+")).filter { it.isNotEmpty() }
        if (tokens.size >= 3 && tokens.all { it.length == 1 || it == "-" || it == "_" || it == "/" }) {
            tokens.joinToString("")
        } else {
            line
        }
    }

private fun compactCode(value: String): String =
    value.uppercase().filter { it.isLetterOrDigit() }

private fun containsBounded(haystack: String, needle: String): Boolean {
    if (needle.isEmpty()) return false
    val pattern = Regex("(?i)(?<![A-Za-z0-9])${Regex.escape(needle)}(?![A-Za-z0-9])")
    return pattern.containsMatchIn(haystack)
}

private val ocrCandidateOrder = compareBy<String> { candidate ->
    when {
        printedTagCode.matches(candidate) -> 0
        candidate.any { it.isLetter() } && candidate.any { it.isDigit() } -> 1
        candidate.any { it.isDigit() } -> 2
        else -> 3
    }
}.thenByDescending { it.length }.thenBy { it.uppercase() }
