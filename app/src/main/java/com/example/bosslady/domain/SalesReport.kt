package com.example.bosslady.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

enum class ReportPeriod {
    TODAY,
    THIS_WEEK,
    THIS_MONTH,
    LAST_MONTH,
    ALL,
}

enum class ProductSort {
    PIECES,
    VALUE,
}

data class BillLineRecord(
    val code: String,
    val quantity: Int,
    val lineTotalPaise: Long,
)

data class BillRecord(
    val id: Long,
    val number: String,
    val createdAt: Long,
    val totalPaise: Long,
    val discountPaise: Long,
    val payment: PaymentMode,
    val customerName: String,
    val customerPhone: String,
    val lines: List<BillLineRecord>,
)

data class ProductStat(
    val code: String,
    val pieces: Int,
    val billCount: Int,
    val soldValuePaise: Long,
)

data class RepeatCustomer(
    val phone: String,
    val name: String,
    val visitsInPeriod: Int,
    val visitsOverall: Int,
    val spentInPeriodPaise: Long,
    val lastVisitAt: Long,
    val topCodes: List<String>,
)

data class SalesReport(
    val totalPaise: Long,
    val billCount: Int,
    val averageBillPaise: Long,
    val discountPaise: Long,
    val cashPaise: Long,
    val upiPaise: Long,
    val products: List<ProductStat>,
    val repeatCustomers: List<RepeatCustomer>,
    val repeatSharePaise: Long,
    val walkInBillCount: Int,
)

fun phoneKey(phone: String): String = phone.filter { it.isDigit() }

fun salesReport(
    bills: List<BillRecord>,
    savedCodes: List<String>,
    period: ReportPeriod,
    now: Instant,
    zone: ZoneId,
    sortProductsBy: ProductSort,
): SalesReport {
    val range = periodRange(period, now, zone)
    fun inPeriod(bill: BillRecord) = range == null || bill.createdAt in range
    val periodBills = bills.filter(::inPeriod)
    val total = periodBills.sumOf { it.totalPaise }
    val count = periodBills.size
    val byPhone = bills
        .filter { phoneKey(it.customerPhone).isNotEmpty() }
        .groupBy { phoneKey(it.customerPhone) }
    val repeatPhones = byPhone.filterValues { it.size > 1 }.keys
    val repeatSpend = periodBills
        .filter { phoneKey(it.customerPhone) in repeatPhones }
        .sumOf { it.totalPaise }

    val productMap = linkedMapOf<String, ProductAccumulator>()
    periodBills.forEach { bill ->
        bill.lines.groupBy { it.code }.forEach { (code, lines) ->
            val acc = productMap.getOrPut(code) { ProductAccumulator() }
            acc.pieces += lines.sumOf { it.quantity }
            acc.billCount += 1
            acc.soldValue += lines.sumOf { it.lineTotalPaise }
        }
    }
    savedCodes.forEach { code ->
        if (productMap.keys.none { it.equals(code, ignoreCase = true) }) {
            productMap[code] = ProductAccumulator()
        }
    }
    val products = productMap.map { (code, acc) ->
        ProductStat(code, acc.pieces, acc.billCount, acc.soldValue)
    }.sortedWith(
        when (sortProductsBy) {
            ProductSort.PIECES -> compareByDescending<ProductStat> { it.pieces }
                .thenByDescending { it.soldValuePaise }
            ProductSort.VALUE -> compareByDescending<ProductStat> { it.soldValuePaise }
                .thenByDescending { it.pieces }
        }.thenBy { it.code.lowercase() },
    )

    val repeats = byPhone
        .filter { it.value.size > 1 }
        .mapNotNull { (phone, history) ->
            val inPeriodBills = history.filter(::inPeriod)
            if (inPeriodBills.isEmpty()) return@mapNotNull null
            val latest = history.maxBy { it.createdAt }
            val topCodes = inPeriodBills
                .flatMap { it.lines }
                .groupBy { it.code }
                .map { (code, lines) -> code to lines.sumOf { it.quantity } }
                .sortedByDescending { it.second }
                .take(3)
                .map { it.first }
            RepeatCustomer(
                phone = phone,
                name = latest.customerName,
                visitsInPeriod = inPeriodBills.size,
                visitsOverall = history.size,
                spentInPeriodPaise = inPeriodBills.sumOf { it.totalPaise },
                lastVisitAt = history.maxOf { it.createdAt },
                topCodes = topCodes,
            )
        }
        .sortedByDescending { it.spentInPeriodPaise }

    return SalesReport(
        totalPaise = total,
        billCount = count,
        averageBillPaise = if (count == 0) 0L else total / count,
        discountPaise = periodBills.sumOf { it.discountPaise },
        cashPaise = periodBills.filter { it.payment == PaymentMode.CASH }.sumOf { it.totalPaise },
        upiPaise = periodBills.filter { it.payment == PaymentMode.UPI }.sumOf { it.totalPaise },
        products = products,
        repeatCustomers = repeats,
        repeatSharePaise = repeatSpend,
        walkInBillCount = periodBills.count { phoneKey(it.customerPhone).isEmpty() },
    )
}

private class ProductAccumulator {
    var pieces: Int = 0
    var billCount: Int = 0
    var soldValue: Long = 0L
}

internal fun periodRange(period: ReportPeriod, now: Instant, zone: ZoneId): LongRange? {
    val zoned = now.atZone(zone)
    return when (period) {
        ReportPeriod.ALL -> null
        ReportPeriod.TODAY -> dayRange(zoned)
        ReportPeriod.THIS_WEEK -> {
            val start = zoned.toLocalDate().with(DayOfWeek.MONDAY).atStartOfDay(zone)
            start.toInstant().toEpochMilli() until start.plusWeeks(1).toInstant().toEpochMilli()
        }
        ReportPeriod.THIS_MONTH -> monthRange(zoned)
        ReportPeriod.LAST_MONTH -> monthRange(zoned.minusMonths(1))
    }
}

private fun dayRange(zoned: ZonedDateTime): LongRange {
    val start = zoned.toLocalDate().atStartOfDay(zoned.zone)
    return start.toInstant().toEpochMilli() until start.plusDays(1).toInstant().toEpochMilli()
}

private fun monthRange(zoned: ZonedDateTime): LongRange {
    val start = zoned.toLocalDate().withDayOfMonth(1).atStartOfDay(zoned.zone)
    return start.toInstant().toEpochMilli() until start.plusMonths(1).toInstant().toEpochMilli()
}
