package com.example.darkfileexplorer.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class StorageReport(
    val media: Long,
    val apps: Long,
    val other: Long,
    val large: List<File>,
    val dupes: List<File>,
    val dupeBytes: Long
)

object AppPrefs {
    private const val NAME = "explo"

    private fun p(ctx: Context) = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun bool(ctx: Context, key: String, def: Boolean): Boolean = p(ctx).getBoolean(key, def)
    fun setBool(ctx: Context, key: String, v: Boolean) { p(ctx).edit().putBoolean(key, v).apply() }
    fun int(ctx: Context, key: String, def: Int): Int = p(ctx).getInt(key, def)
    fun setInt(ctx: Context, key: String, v: Int) { p(ctx).edit().putInt(key, v).apply() }

    fun str(ctx: Context, key: String): String? = p(ctx).getString(key, null)
    fun setStr(ctx: Context, key: String, v: String?) {
        val e = p(ctx).edit()
        if (v == null) e.remove(key) else e.putString(key, v)
        e.apply()
    }

    fun starred(ctx: Context): Set<String> = p(ctx).getStringSet("starred", emptySet())?.toSet() ?: emptySet()
    fun isStarred(ctx: Context, path: String): Boolean = starred(ctx).contains(path)
    fun setStarred(ctx: Context, path: String, on: Boolean) {
        val s = starred(ctx).toMutableSet()
        if (on) s.add(path) else s.remove(path)
        p(ctx).edit().putStringSet("starred", s).apply()
    }

    fun hasPin(ctx: Context): Boolean = str(ctx, "pin_hash") != null
    fun savePin(ctx: Context, pin: String) = setStr(ctx, "pin_hash", sha(pin))
    fun checkPin(ctx: Context, pin: String): Boolean = str(ctx, "pin_hash") == sha(pin)

    private fun sha(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
}

object FileOps {
    private val mediaExt = setOf("jpg", "jpeg", "png", "gif", "webp", "mp4", "mkv", "avi", "mov", "mp3", "wav", "aac", "m4a")
    private const val LARGE_BYTES = 100L * 1024 * 1024
    private const val DUPE_MIN_BYTES = 1024L * 1024

    fun safeDir(root: File): File = File(root, ".ExploSafe").apply { mkdirs() }

    private fun recycleDir(ctx: Context): File = File(ctx.filesDir, "recycle").apply { mkdirs() }

    fun listFiles(dir: File, showHidden: Boolean): List<File> =
        dir.listFiles()
            ?.filter { showHidden || !it.name.startsWith(".") }
            ?.sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
            ?: emptyList()

    private fun uniqueIn(dir: File, name: String): File {
        val hasExt = name.contains('.')
        val base = if (hasExt) name.substringBeforeLast('.') else name
        val ext = if (hasExt) "." + name.substringAfterLast('.') else ""
        var i = 1
        var f = File(dir, name)
        while (f.exists()) {
            f = File(dir, "$base ($i)$ext")
            i++
        }
        return f
    }

    private fun copyOrNull(src: File, target: File): Boolean =
        try { src.copyRecursively(target) } catch (e: Exception) { false }

    fun copyTo(src: File, destDir: File): File? {
        destDir.mkdirs()
        if (destDir.absolutePath == src.absolutePath || destDir.absolutePath.startsWith(src.absolutePath + "/")) return null
        val t = uniqueIn(destDir, src.name)
        return if (copyOrNull(src, t)) t else null
    }

    fun move(src: File, destDir: File): File? {
        destDir.mkdirs()
        if (destDir.absolutePath.startsWith(src.absolutePath + "/")) return null
        val t = uniqueIn(destDir, src.name)
        if (src.renameTo(t)) return t
        return if (copyOrNull(src, t) && src.deleteRecursively()) t else null
    }

    fun rename(src: File, newName: String): Boolean {
        if (newName.isBlank() || newName.contains('/')) return false
        val parent = src.parentFile ?: return false
        val t = File(parent, newName)
        if (t.exists()) return false
        return src.renameTo(t)
    }

    /** Moves an item into the app's private recycle bin. Name is "<timestamp>__<original>". */
    fun toRecycle(ctx: Context, src: File): Boolean {
        val name = "${System.currentTimeMillis()}__${src.name}"
        val t = File(recycleDir(ctx), name)
        val ok = copyOrNull(src, t) && src.deleteRecursively()
        if (ok) AppPrefs.setStr(ctx, "orig_$name", src.absolutePath)
        return ok
    }

    fun recycleItems(ctx: Context): List<File> =
        recycleDir(ctx).listFiles()?.sortedByDescending { tsOf(it) } ?: emptyList()

    fun recycleName(f: File): String = f.name.substringAfter("__")

    private fun tsOf(f: File): Long = f.name.substringBefore("__").toLongOrNull() ?: 0L

    fun restore(ctx: Context, item: File): Boolean {
        val key = "orig_${item.name}"
        val orig = AppPrefs.str(ctx, key) ?: return false
        val origFile = File(orig)
        val parent = origFile.parentFile ?: return false
        parent.mkdirs()
        val t = uniqueIn(parent, origFile.name)
        val ok = copyOrNull(item, t) && item.deleteRecursively()
        if (ok) AppPrefs.setStr(ctx, key, null)
        return ok
    }

    fun deleteForever(ctx: Context, item: File) {
        item.deleteRecursively()
        AppPrefs.setStr(ctx, "orig_${item.name}", null)
    }

    /** Removes recycle-bin items older than the retention setting (0 = never). */
    fun purgeRecycle(ctx: Context) {
        val days = AppPrefs.int(ctx, "retention_days", 30)
        if (days <= 0) return
        val cutoff = System.currentTimeMillis() - days * 86_400_000L
        recycleItems(ctx).filter { tsOf(it) < cutoff }.forEach { deleteForever(ctx, it) }
    }

    fun zip(src: File): File? {
        val parent = src.parentFile ?: return null
        val out = uniqueIn(parent, "${src.name}.zip")
        return try {
            ZipOutputStream(FileOutputStream(out)).use { z -> addToZip(z, src, src.name) }
            out
        } catch (e: Exception) {
            out.delete()
            null
        }
    }

    private fun addToZip(z: ZipOutputStream, f: File, entry: String) {
        if (f.isDirectory) {
            z.putNextEntry(ZipEntry("$entry/"))
            z.closeEntry()
            f.listFiles()?.forEach { addToZip(z, it, "$entry/${it.name}") }
        } else {
            z.putNextEntry(ZipEntry(entry))
            f.inputStream().use { it.copyTo(z) }
            z.closeEntry()
        }
    }

    fun share(ctx: Context, files: List<File>) {
        if (files.isEmpty()) return
        val uris = files.map { FileProvider.getUriForFile(ctx, "${ctx.packageName}.provider", it) }
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        }
        intent.type = "*/*"
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(intent, "শেয়ার করুন"))
    }

    fun starredFiles(ctx: Context): List<File> =
        AppPrefs.starred(ctx).map { File(it) }.filter { it.exists() }.sortedBy { it.name.lowercase() }

    fun recent(root: File, limit: Int = 100): List<File> =
        root.walkTopDown()
            .maxDepth(4)
            .onEnter { !it.name.startsWith(".") && it.name != "Android" }
            .filter { it.isFile }
            .sortedByDescending { it.lastModified() }
            .take(limit)
            .toList()

    fun analyze(root: File): StorageReport {
        var media = 0L
        var apps = 0L
        var other = 0L
        val large = mutableListOf<File>()
        val groups = HashMap<String, MutableList<File>>()
        root.walkTopDown()
            .onEnter { !it.name.startsWith(".") && it.name != "Android" }
            .forEach { f ->
                if (!f.isFile) return@forEach
                val len = f.length()
                val ext = f.extension.lowercase()
                when {
                    ext in mediaExt -> media += len
                    ext == "apk" -> apps += len
                    else -> other += len
                }
                if (len >= LARGE_BYTES) large += f
                if (len >= DUPE_MIN_BYTES) groups.getOrPut("${f.name}|$len") { mutableListOf() }.add(f)
            }
        val dupes = groups.values.filter { it.size > 1 }.flatMap { it.drop(1) }
        return StorageReport(
            media = media,
            apps = apps,
            other = other,
            large = large.sortedByDescending { it.length() }.take(10),
            dupes = dupes,
            dupeBytes = dupes.sumOf { it.length() }
        )
    }
}
