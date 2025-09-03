package com.spacetec.diagnostic.reports.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.spacetec.diagnostic.reports.models.ExportConfig
import com.spacetec.diagnostic.reports.models.ExportFormat
import java.io.File
import javax.inject.Inject
import kotlin.random.Random

class ReportExporter @Inject constructor(private val context: Context) {

    fun exportAndShareReport(filePath: String, exportConfig: ExportConfig): Uri? {
        val file = File(filePath)

        val authority = context.applicationContext.packageName + ".provider"
        val uri = FileProvider.getUriForFile(context, authority, file)

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = when (exportConfig.format) {
                ExportFormat.PDF -> "application/pdf"
                ExportFormat.EXCEL -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                ExportFormat.CSV -> "text/csv"
                ExportFormat.HTML -> "text/html"
                ExportFormat.JSON -> "application/json"
            }
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(shareIntent, "Share report using"))

        return uri
    }

    fun saveReportToExternalStorage(fileName: String, content: ByteArray): String? {
        val externalStorageDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
        externalStorageDir?.mkdirs()

        val reportFile = File(externalStorageDir, fileName)
        return try {
            reportFile.writeBytes(content)
            reportFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun generateFileName(baseName: String, format: ExportFormat): String {
        val extension = when (format) {
            ExportFormat.PDF -> ".pdf"
            ExportFormat.EXCEL -> ".xlsx"
            ExportFormat.CSV -> ".csv"
            ExportFormat.HTML -> ".html"
            ExportFormat.JSON -> ".json"
        }
        return "$baseName-${Random.nextInt(1000, 9999)}$extension"
    }
}
