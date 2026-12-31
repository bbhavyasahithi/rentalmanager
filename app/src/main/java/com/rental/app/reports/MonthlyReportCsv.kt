package com.rental.app.reports

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.rental.app.data.model.DashboardSummaryDto
import java.io.File
import java.io.FileOutputStream

object MonthlyReportCsv {
    fun create(context: Context, month: String, summary: DashboardSummaryDto): File {
        fun cell(value: Any?): String {
            val raw = value?.toString().orEmpty()
            return "\"" + raw.replace("\"", "\"\"") + "\""
        }
        val rows = mutableListOf<List<Any?>>()
        rows.add(listOf("RentalManager monthly report", month))
        rows.add(emptyList())
        rows.add(listOf("Financial summary", "Amount (INR)"))
        rows.add(listOf("Expected rent and utilities", summary.expected))
        rows.add(listOf("Collected payments", summary.collected))
        rows.add(listOf("Outstanding", summary.outstanding))
        rows.add(listOf("Property expenses", summary.totalExpenses))
        rows.add(listOf("Net income", summary.netIncome))
        rows.add(emptyList())
        rows.add(listOf("Expenses by property"))
        rows.add(listOf("Property", "Expense count", "Total (INR)"))
        summary.expensesByProperty.forEach { rows.add(listOf(it.propertyName, it.expenseCount, it.total)) }
        rows.add(emptyList())
        rows.add(listOf("Outstanding rent"))
        rows.add(listOf("Tenant", "Property", "Room", "Billing month", "Due date", "Total due", "Paid", "Outstanding", "Status"))
        summary.outstandingItems.forEach {
            rows.add(listOf(it.tenantName, it.propertyName, it.roomNumber, it.billingMonth, it.dueDate, it.rentDue, it.paid, it.outstanding, it.status))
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
