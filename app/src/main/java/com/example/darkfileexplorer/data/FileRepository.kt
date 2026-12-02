package com.example.darkfileexplorer.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.StatFs
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

data class Volume(val label: String, val dir: File, val total: Long, val free: Long, val removable: Boolean)

object FileRepository {

    fun root(): File = Environment.getExternalStorageDirectory()

    /** Returns Pair(usedBytes, totalBytes). */
    fun storage(): Pair<Long, Long> {
        val stat = StatFs(root().path)
        val total = stat.totalBytes
        val free = stat.availableBytes
        return Pair(total - free, total)
    }

    /** Every mounted storage volume (internal first, then SD card / USB), each with its own size. */
    fun volumes(ctx: Context): List<Volume> =
        ctx.getExternalFilesDirs(null).filterNotNull()
            .mapNotNull { f ->
                val dir = File(f.absolutePath.substringBefore("/Android/"))
                if (!dir.exists()) return@mapNotNull null
                val stat = StatFs(dir.path)
                val removable = Environment.isExternalStorageRemovable(f)
                Volume(
                    if (removable) "SD Card" else "Internal Storage",
                    dir, stat.totalBytes, stat.availableBytes, removable
                )
            }
            .distinctBy { it.dir.absolutePath }

    fun sizeText(bytes: Long): String = when {
        bytes >= 1L shl 30 -> String.format("%.1f GB", bytes / (1L shl 30).toDouble())
        bytes >= 1L shl 20 -> String.format("%.1f MB", bytes / (1L shl 20).toDouble())
        bytes >= 1L shl 10 -> String.format("%.0f KB", bytes / (1L shl 10).toDouble())
        else -> "$bytes B"
    }

    fun openFile(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "এই ফাইল খোলার মতো অ্যাপ পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
        } catch (e: IllegalArgumentException) {
            Toast.makeText(context, "এই ফাইলটি খোলা যাচ্ছে না", Toast.LENGTH_SHORT).show()
        }
    }
}
