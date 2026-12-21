package com.example.bosslady.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrCodesTest {
    @Test
    fun hyphenatedJewelleryCodesAreKept() {
        val candidates = ocrCodeCandidates("ER-01\nNK-12")
        assertTrue(candidates.contains("ER-01"))
        assertTrue(candidates.contains("NK-12"))
    }

    @Test
    fun splitTokensAreJoinedWithAHyphen() {
        val candidates = ocrCodeCandidates("ER 01")
        assertTrue(candidates.contains("ER-01"))
        assertTrue(candidates.contains("ER01"))
    }

    @Test
    fun letterOnlyNumericAndMixedCodesAreKept() {
        val candidates = ocrCodeCandidates("SALE\n499\nZZ-9\nAB_12\nNK/7")
        assertTrue(candidates.contains("SALE"))
        assertTrue(candidates.contains("499"))
        assertTrue(candidates.contains("ZZ-9"))
        assertTrue(candidates.contains("AB_12"))
        assertTrue(candidates.contains("NK/7"))
    }

    @Test
    fun tinyFragmentsAreDropped() {
        val candidates = ocrCodeCandidates("1\nA")
        assertTrue(candidates.isEmpty())
        assertFalse(isOcrCodeCandidate("A"))
    }

    @Test
    fun letterDigitCodesArePreferred() {
        val candidates = ocrCodeCandidates("SALE ER-01 NK12")
        assertTrue(candidates.contains("ER-01"))
        assertTrue(candidates.contains("NK12"))
        assertTrue(candidates.contains("SALE"))
    }

    @Test
    fun lookupTriesHyphenAndCompactForms() {
        assertEquals(listOf("ER01", "ER-01", "ER_01", "ER/01"), productLookupCodes("ER01"))
        assertTrue(productLookupCodes("ER-01").contains("ER01"))
    }

    @Test
    fun savedCodeIsFoundInsideOcrText() {
        assertTrue(ocrTextContainsCode("Item ER-01 price", "ER-01"))
        assertTrue(ocrTextContainsCode("Item ER01 price", "ER-01"))
        assertTrue(ocrTextContainsCode("Code 499", "499"))
        assertTrue(ocrTextContainsCode("SALE tag", "SALE"))
        assertFalse(ocrTextContainsCode("OTHER", "ER"))
    }

    @Test
    fun tagExamplesKeepThePrintedProductCode() {
        val necklace = """
            Boss Lady
            Premium Collection
            Anklets
            NK-22
        """.trimIndent()
        assertEquals("NK-22", preferredPrintedCode(necklace))
        assertTrue(ocrCodeCandidates(necklace).contains("NK-22"))
        assertTrue(ocrTextContainsCode(necklace, "NK-22"))

        val earring = "EAR-101"
        assertEquals("EAR-101", preferredPrintedCode(earring))
        assertTrue(ocrTextContainsCode(earring, "EAR-101"))
    }

    @Test
    fun verticalTagLettersAreJoinedIntoACode() {
        val vertical = "E\nA\nR\n-\n1\n0\n1"
        assertEquals("EAR-101", preferredPrintedCode(vertical))
        assertTrue(ocrTextContainsCode(vertical, "EAR-101"))
        assertEquals("NK-22", preferredPrintedCode("N\nK\n-\n2\n2"))
        assertEquals("EAR-101", preferredPrintedCode("E A R - 1 0 1"))
    }
}
