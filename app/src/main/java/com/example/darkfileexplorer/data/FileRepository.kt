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

data class FileModel(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val extension: String
)

object FileRepository {

    fun root(): File = Environment.getExternalStorageDirectory()

    fun list(dir: File): List<FileModel> {
        val files = dir.listFiles()?.filter { !it.name.startsWith(".") } ?: return emptyList()
        return files
            .map { f ->
                FileModel(
                    name = f.name,
                    path = f.absolutePath,
                    isDirectory = f.isDirectory,
                    size = if (f.isDirectory) 0L else f.length(),
                    lastModified = f.lastModified(),
                    extension = f.extension.lowercase()
                )
            }
            .sortedWith(compareBy<FileModel>({ !it.isDirectory }, { it.name.lowercase() }))
    }

    /** Returns Pair(usedBytes, totalBytes). */
    fun storage(): Pair<Long, Long> {
        val stat = StatFs(root().path)
        val total = stat.totalBytes
        val free = stat.availableBytes
        return Pair(total - free, total)
    }

    fun sizeText(bytes: Long): String = when {
        bytes >= 1L shl 30 -> String.format("%.1f GB", bytes / (1L shl 30).toDouble())
        bytes >= 1L shl 20 -> String.format("%.1f MB", bytes / (1L shl 20).toDouble())
        bytes >= 1L shl 10 -> String.format("%.0f KB", bytes / (1L shl 10).toDouble())
        else -> "$bytes B"
    }

    fun openFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "এই ফাইল খোলার মতো অ্যাপ পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
        }
    }
}
