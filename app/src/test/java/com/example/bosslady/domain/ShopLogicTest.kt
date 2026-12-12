package com.example.bosslady.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class InvoiceCalculatorTest {
    @Test
    fun amountDiscountCannotPassTheSubtotal() {
        val totals = InvoiceCalculator.calculate(
            lines = listOf(LineInput(quantity = 1, unitPricePaise = 5_000)),
            kind = DiscountKind.AMOUNT,
            discountInput = 9_000,
        )
        assertEquals(5_000, totals.subtotalPaise)
        assertEquals(5_000, totals.discountPaise)
        assertEquals(0, totals.totalPaise)
    }

    @Test
    fun percentDiscountUsesTheSubtotal() {
        val totals = InvoiceCalculator.calculate(
            lines = listOf(LineInput(2, 10_000), LineInput(1, 5_000)),
            kind = DiscountKind.PERCENT,
            discountInput = 10 * InvoiceCalculator.PERCENT_SCALE,
        )
        assertEquals(25_000, totals.subtotalPaise)
        assertEquals(2_500, totals.discountPaise)
        assertEquals(22_500, totals.totalPaise)
    }

    @Test
    fun rupeeSymbolGroupsIndianDigits() {
        assertEquals("₹499", formatRupees(49_900))
        assertEquals("₹1,299.50", formatRupees(1_29_950))
        assertEquals("₹1,00,000", formatRupees(10_000_000))
    }
}

class SalesReportTest {
    private val zone = ZoneOffset.UTC
    private val now = Instant.parse("2026-12-08T10:00:00Z")

    @Test
    fun repeatPhoneIsCountedAndWalkInIsNot() {
        val bills = listOf(
            bill(1, "2026-12-01T10:00:00Z", "Priya", "9876543210", 20_000, "ER1"),
            bill(2, "2026-12-08T09:00:00Z", "Priya S", "98765 43210", 30_000, "ER1"),
            bill(3, "2026-12-08T09:30:00Z", "", "", 10_000, "NK2"),
        )
        val report = salesReport(
            bills = bills,
            savedCodes = listOf("ER1", "NK2", "ZZ9"),
            period = ReportPeriod.TODAY,
            now = now,
            zone = zone,
            sortProductsBy = ProductSort.PIECES,
        )
        assertEquals(40_000, report.totalPaise)
        assertEquals(2, report.billCount)
        assertEquals(1, report.walkInBillCount)
        assertEquals(1, report.repeatCustomers.size)
        assertEquals("9876543210", report.repeatCustomers.first().phone)
        assertEquals("Priya S", report.repeatCustomers.first().name)
        assertEquals(1, report.repeatCustomers.first().visitsInPeriod)
        assertEquals(2, report.repeatCustomers.first().visitsOverall)
        assertEquals(30_000, report.repeatSharePaise)
        assertTrue(report.products.any { it.code == "ZZ9" && it.pieces == 0 })
    }

    @Test
    fun codeWithZeroSalesStaysOnTheList() {
        val report = salesReport(
            bills = emptyList(),
            savedCodes = listOf("AA1"),
            period = ReportPeriod.ALL,
            now = now,
            zone = zone,
            sortProductsBy = ProductSort.VALUE,
        )
        assertEquals(1, report.products.size)
        assertEquals(0, report.products.first().pieces)
        assertTrue(report.repeatCustomers.isEmpty())
        assertFalse(report.billCount == 1)
    }

    private fun bill(
        id: Long,
        time: String,
        name: String,
        phone: String,
        total: Long,
        code: String,
    ) = BillRecord(
        id = id,
        number = "BL-%04d".format(id),
        createdAt = Instant.parse(time).toEpochMilli(),
        totalPaise = total,
        discountPaise = 0,
        payment = PaymentMode.CASH,
        customerName = name,
        customerPhone = phone,
        lines = listOf(BillLineRecord(code, 1, total)),
    )
}

class ExcelProductsTest {
    @Test
    fun readsCodeAndPriceAndSkipsABadRow() {
        val result = parseProductWorkbook(sampleWorkbook())
        assertFalse(result.headerMissing)
        assertEquals(2, result.rows.size)
        assertEquals("ER-101", result.rows[0].code)
        assertEquals(49_900, result.rows[0].pricePaise)
        assertEquals(1_29_950, result.rows[1].pricePaise)
        assertEquals(1, result.skipped)
    }

    private fun sampleWorkbook(): ByteArray {
        val entries = mapOf(
            "[Content_Types].xml" to "<Types></Types>",
            "xl/sharedStrings.xml" to """
                <sst>
                  <si><t>Code</t></si>
                  <si><t>Price</t></si>
                  <si><t>ER-101</t></si>
                  <si><t>NK-22</t></si>
                  <si><t>BAD</t></si>
                </sst>
            """.trimIndent(),
            "xl/worksheets/sheet1.xml" to """
                <worksheet>
                  <sheetData>
                    <row r="1">
                      <c r="A1" t="s"><v>0</v></c>
                      <c r="B1" t="s"><v>1</v></c>
                    </row>
                    <row r="2">
                      <c r="A2" t="s"><v>2</v></c>
                      <c r="B2"><v>499</v></c>
                    </row>
                    <row r="3">
                      <c r="A3" t="s"><v>3</v></c>
                      <c r="B3"><v>1299.50</v></c>
                    </row>
                    <row r="4">
                      <c r="A4" t="s"><v>4</v></c>
                      <c r="B4" t="s"><v>4</v></c>
                    </row>
                  </sheetData>
                </worksheet>
            """.trimIndent(),
        )
        val output = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(output).use { zip ->
            entries.forEach { (name, xml) ->
                zip.putNextEntry(java.util.zip.ZipEntry(name))
                zip.write(xml.toByteArray())
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }
}
