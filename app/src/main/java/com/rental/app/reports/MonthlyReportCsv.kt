package com.rental.app.reports

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.rental.app.data.model.DashboardSummaryDto
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale

object MonthlyReportCsv {
    fun create(context: Context, month: String, summary: DashboardSummaryDto): File {
        fun cell(value: Any?): String {
            val raw = value?.toString().orEmpty()
            return "\"" + raw.replace("\"", "\"\"") + "\""
        }
        val rows = mutableListOf<List<Any?>>()
        rows += listOf("RentalManager monthly report", month)
        rows += emptyList()
        rows += listOf("Financial summary", "Amount (INR)")
        rows += listOf("Expected rent and utilities", summary.expected)
        rows += listOf("Collected payments", summary.collected)
        rows += listOf("Outstanding", summary.outstanding)
        rows += listOf("Property expenses", summary.totalExpenses)
        rows += listOf("Net income", summary.netIncome)
        rows += emptyList()
        rows += listOf("Expenses by property")
        rows += listOf("Property", "Expense count", "Total (INR)")
        summary.expensesByProperty.forEach { rows += listOf(it.propertyName, it.expenseCount, it.total) }
        rows += emptyList()
        rows += listOf("Outstanding rent")
        rows += listOf("Tenant", "Property", "Room", "Billing month", "Due date", "Total due", "Paid", "Outstanding", "Status")
        summary.outstandingItems.forEach {
            rows += listOf(it.tenantName, it.propertyName, it.roomNumber, it.billingMonth, it.dueDate, it.rentDue, it.paid, it.outstanding, it.status)
        }
        val csv = rows.joinToString("\n") { row -> row.joinToString(",") { cell(it) } }
        val directory = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(directory, "rental-report-$month.csv")
        FileOutputStream(file).use { it.write(csv.toByteArray(Charsets.UTF_8)) }
        return file
    }

    fun share(context: Context, month: String, summary: DashboardSummaryDto) {
        val file = create(context, month, summary)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Rental report - $month")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share monthly report"))
    }
}
