package com.fini.data.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionType
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CsvExporter @Inject constructor() {

    fun export(context: Context, transactions: List<Transaction>): Uri {
        val file = File(context.cacheDir, "fini_transactions_${System.currentTimeMillis()}.csv")

        file.bufferedWriter().use { w ->
            w.write("Date,Type,Amount,Merchant,Category,Description,Source,Verified\n")
            val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            transactions.forEach { tx ->
                val row = listOf(
                    fmt.format(Date(tx.date)),
                    tx.type.name,
                    "%.2f".format(tx.amount),
                    tx.merchant.csvEscape(),
                    tx.category.csvEscape(),
                    tx.description.csvEscape(),
                    tx.source.name,
                    if (tx.isVerified) "Yes" else "No",
                ).joinToString(",")
                w.write(row)
                w.newLine()
            }
        }

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun share(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export Transactions CSV"))
    }

    private fun String.csvEscape(): String {
        return if (contains(",") || contains("\"") || contains("\n")) {
            "\"${replace("\"", "\"\"")}\""
        } else this
    }
}
