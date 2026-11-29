package com.geostamp.checkin.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.geostamp.checkin.data.CheckinEntry
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

object CsvExporter {

    private fun escape(s: String): String = "\"" + s.replace("\"", "\"\"") + "\""

    fun buildCsv(entries: List<CheckinEntry>): String {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.getDefault())
        val header = "waktu_iso,lat,lon,akurasi_m"
        val rows = entries.joinToString("\n") { e ->
            listOf(
                iso.format(e.timestampMillis),
                e.latitude?.toString() ?: "",
                e.longitude?.toString() ?: "",
                e.accuracyMeters?.let { Math.round(it).toString() } ?: ""
            ).joinToString(",") { escape(it) }
        }
        return "\uFEFF$header\n$rows"
    }

    /** Menulis CSV ke cache aplikasi lalu membuka share sheet Android (simpan/kirim sesuai pilihan pengguna). */
    fun shareCsv(context: Context, entries: List<CheckinEntry>) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "checkin_log.csv")
        file.writeText(buildCsv(entries))

        val uri = FileProvider.getUriForFile(context, "com.geostamp.checkin.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan log check-in").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}
