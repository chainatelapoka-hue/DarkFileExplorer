package com.example.darkfileexplorer.ui.screens

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.darkfileexplorer.data.AppPrefs
import com.example.darkfileexplorer.data.FileOps
import com.example.darkfileexplorer.data.FileRepository
import com.example.darkfileexplorer.ui.theme.*
import java.io.File

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FileListScreen(
    title: String,
    subtitle: String = "",
    files: List<File>,
    root: File,
    emptyText: String,
    recycleMode: Boolean = false,
    nameOf: (File) -> String = { it.name },
    onBack: (() -> Unit)? = null,
    onOpenDir: (File) -> Unit,
    onChanged: () -> Unit
) {
    val context = LocalContext.current
    var grid by rememberSaveable { mutableStateOf(AppPrefs.bool(context, "grid_default", false)) }
    var selected by remember(files) { mutableStateOf(setOf<String>()) }
    var sheet by remember { mutableStateOf<File?>(null) }
    var dialog by remember { mutableStateOf<Dlg?>(null) }

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    fun selectedFiles(): List<File> = files.filter { selected.contains(it.absolutePath) }
    fun toggle(f: File) {
        selected = if (selected.contains(f.absolutePath)) selected - f.absolutePath else selected + f.absolutePath
    }
    fun clearSel() { selected = emptySet() }
    fun tap(f: File) {
        when {
            selected.isNotEmpty() -> toggle(f)
            f.isDirectory && !recycleMode -> onOpenDir(f)
            else -> sheet = f
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = TextPrimary) }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                if (subtitle.isNotEmpty()) Text(subtitle, color = Accent, fontSize = 12.sp)
            }
            IconButton(onClick = { grid = !grid }) {
                Icon(if (grid) Icons.Default.ViewList else Icons.Default.GridView, "Toggle view", tint = TextSecondary)
            }
        }

        if (selected.isNotEmpty()) {
            val sel = selectedFiles()
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardSelected),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { clearSel() }) { Icon(Icons.Default.Close, "Clear", tint = TextPrimary) }
                Text("${sel.size} টি নির্বাচিত", color = TextPrimary, modifier = Modifier.weight(1f))
                if (recycleMode) {
                    IconButton(onClick = {
                        val n = sel.count { FileOps.restore(context, it) }
                        toast("$n টি ফিরিয়ে আনা হয়েছে")
                        clearSel()
                        onChanged()
                    }) { Icon(Icons.Default.Restore, "Restore", tint = Accent) }
                    IconButton(onClick = { dialog = Dlg.DeleteForever(sel) }) {
                        Icon(Icons.Default.Delete, "Delete forever", tint = ColorDanger)
                    }
                } else {
                    IconButton(onClick = { FileOps.share(context, sel) }) { Icon(Icons.Default.Share, "Share", tint = TextPrimary) }
                    IconButton(onClick = { dialog = Dlg.Copy(sel) }) { Icon(Icons.Default.ContentCopy, "Copy", tint = TextPrimary) }
                    IconButton(onClick = { dialog = Dlg.Move(sel) }) { Icon(Icons.Default.DriveFileMove, "Move", tint = TextPrimary) }
                    IconButton(onClick = { dialog = Dlg.Delete(sel) }) { Icon(Icons.Default.Delete, "Delete", tint = ColorDanger) }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (files.isEmpty()) {
            Text(emptyText, color = TextSecondary, modifier = Modifier.padding(16.dp))
        } else if (grid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(files, key = { it.absolutePath }) { f ->
                    val isSel = selected.contains(f.absolutePath)
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) CardSelected else CardBg)
                            .combinedClickable(onClick = { tap(f) }, onLongClick = { toggle(f) })
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(iconFor(f), null, tint = tintFor(f), modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            nameOf(f), color = TextPrimary, fontSize = 12.sp, maxLines = 2,
                            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                        )
                        Text(metaOf(f), color = TextSecondary, fontSize = 11.sp)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(files, key = { it.absolutePath }) { f ->
                    val isSel = selected.contains(f.absolutePath)
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) CardSelected else CardBg)
                            .combinedClickable(onClick = { tap(f) }, onLongClick = { toggle(f) })
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(iconFor(f), null, tint = tintFor(f), modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(nameOf(f), color = TextPrimary, fontSize = 14.sp)
                            Text(metaOf(f), color = TextSecondary, fontSize = 12.sp)
                        }
                        if (isSel) {
                            Icon(Icons.Default.Check, null, tint = Accent)
                        } else if (f.isDirectory && !recycleMode) {
                            Icon(Icons.Default.ChevronRight, null, tint = TextSecondary)
                        }
                    }
                }
            }
        }
    }

    sheet?.let { f ->
        ModalBottomSheet(onDismissRequest = { sheet = null }, containerColor = CardBg) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(iconFor(f), null, tint = tintFor(f), modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(nameOf(f), color = TextPrimary, fontWeight = FontWeight.Medium)
                        Text(metaOf(f), color = TextSecondary, fontSize = 12.sp)
                    }
                }
                if (recycleMode) {
                    SheetAction("Restore", Icons.Default.Restore, Accent) {
                        sheet = null
                        toast(if (FileOps.restore(context, f)) "ফিরিয়ে আনা হয়েছে" else "ফিরিয়ে আনা যায়নি")
                        onChanged()
                    }
                    SheetAction("Delete forever", Icons.Default.Delete, ColorDanger) {
                        sheet = null
                        dialog = Dlg.DeleteForever(listOf(f))
                    }
                } else {
                    if (f.isDirectory) {
                        SheetAction("Open", Icons.Default.Folder, TextPrimary) { sheet = null; onOpenDir(f) }
                    } else {
                        SheetAction("Open with", Icons.Default.Visibility, TextPrimary) {
                            sheet = null
                            FileRepository.openFile(context, f)
                        }
                    }
                    SheetAction("Share", Icons.Default.Share, TextPrimary) { sheet = null; FileOps.share(context, listOf(f)) }
                    SheetAction("Copy to", Icons.Default.ContentCopy, TextPrimary) { sheet = null; dialog = Dlg.Copy(listOf(f)) }
                    SheetAction("Move to", Icons.Default.DriveFileMove, TextPrimary) { sheet = null; dialog = Dlg.Move(listOf(f)) }
                    SheetAction("Rename", Icons.Default.Edit, TextPrimary) { sheet = null; dialog = Dlg.Rename(f) }
                    val starred = AppPrefs.isStarred(context, f.absolutePath)
                    SheetAction(if (starred) "Remove star" else "Star", Icons.Default.Star, ColorYellow) {
                        sheet = null
                        AppPrefs.setStarred(context, f.absolutePath, !starred)
                        toast(if (starred) "স্টার সরানো হয়েছে" else "স্টার দেওয়া হয়েছে")
                        onChanged()
                    }
                    if (!f.isDirectory) {
                        SheetAction("Compress (ZIP)", Icons.Default.Archive, TextPrimary) {
                            sheet = null
                            val z = FileOps.zip(f)
                            toast(if (z != null) "ZIP তৈরি: ${z.name}" else "ZIP তৈরি হয়নি")
                            onChanged()
                        }
                    }
                    if (f.parentFile?.name != ".ExploSafe") {
                        SheetAction("Move to Safe Folder", Icons.Default.Lock, Accent) {
                            sheet = null
                            val ok = FileOps.move(f, FileOps.safeDir(root)) != null
                            toast(if (ok) "Safe Folder-এ সরানো হয়েছে" else "সরানো যায়নি")
                            onChanged()
                        }
                    }
                    SheetAction("File details", Icons.Default.Info, TextPrimary) { sheet = null; dialog = Dlg.Details(f) }
                    SheetAction("Delete", Icons.Default.Delete, ColorDanger) { sheet = null; dialog = Dlg.Delete(listOf(f)) }
                }
            }
        }
    }

    when (val d = dialog) {
        null -> Unit
        is Dlg.Copy -> FolderPickerDialog(
            root = root,
            title = "কপি করার ফোল্ডার",
            onPick = { dest ->
                dialog = null
                val n = d.items.count { FileOps.copyTo(it, dest) != null }
                toast("$n টি কপি হয়েছে")
                clearSel()
                onChanged()
            },
            onDismiss = { dialog = null }
        )
        is Dlg.Move -> FolderPickerDialog(
            root = root,
            title = "সরানোর ফোল্ডার",
            onPick = { dest ->
                dialog = null
                val n = d.items.count { FileOps.move(it, dest) != null }
                toast("$n টি সরানো হয়েছে")
                clearSel()
                onChanged()
            },
            onDismiss = { dialog = null }
        )
        is Dlg.Delete -> ConfirmDialog(
            title = "মুছে ফেলবেন?",
            text = "${d.items.size} টি আইটেম রিসাইকেল বিনে যাবে।",
            confirmLabel = "Delete",
            danger = true,
            onConfirm = {
                d.items.forEach { FileOps.toRecycle(context, it) }
                dialog = null
                toast("রিসাইকেল বিনে পাঠানো হয়েছে")
                clearSel()
                onChanged()
            },
            onDismiss = { dialog = null }
        )
        is Dlg.DeleteForever -> ConfirmDialog(
            title = "স্থায়ীভাবে মুছবেন?",
            text = "এটি আর ফিরিয়ে আনা যাবে না।",
            confirmLabel = "Delete forever",
            danger = true,
            onConfirm = {
                d.items.forEach { FileOps.deleteForever(context, it) }
                dialog = null
                toast("স্থায়ীভাবে মুছে ফেলা হয়েছে")
                clearSel()
                onChanged()
            },
            onDismiss = { dialog = null }
        )
        is Dlg.Rename -> RenameDialog(
            initial = d.file.name,
            onConfirm = { newName ->
                dialog = null
                toast(if (FileOps.rename(d.file, newName)) "নাম বদলানো হয়েছে" else "নাম বদলানো যায়নি")
                onChanged()
            },
            onDismiss = { dialog = null }
        )
        is Dlg.Details -> DetailsDialog(file = d.file, onDismiss = { dialog = null })
    }
}

@Composable
private fun SheetAction(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, color = tint)
    }
}

private fun metaOf(f: File): String = if (f.isDirectory) "Folder" else FileRepository.sizeText(f.length())

internal fun iconFor(f: File): ImageVector {
    val ext = f.extension.lowercase()
    return when {
        f.isDirectory -> Icons.Default.Folder
        ext == "apk" -> Icons.Default.Apps
        ext in setOf("zip", "rar", "7z") -> Icons.Default.Archive
        ext in setOf("jpg", "jpeg", "png", "gif", "webp") -> Icons.Default.Image
        ext in setOf("mp4", "mkv", "avi", "mov") -> Icons.Default.Movie
        ext in setOf("mp3", "wav", "aac", "m4a") -> Icons.Default.Audiotrack
        ext in setOf("pdf", "doc", "docx", "txt") -> Icons.Default.Description
        else -> Icons.Default.InsertDriveFile
    }
}

internal fun tintFor(f: File): Color {
    val ext = f.extension.lowercase()
    return when {
        f.isDirectory -> ColorYellow
        ext == "apk" -> ColorGreen
        ext in setOf("zip", "rar", "7z") -> ColorCyan
        ext in setOf("jpg", "jpeg", "png", "gif", "webp") -> ColorGreen
        ext in setOf("mp4", "mkv", "avi", "mov") -> ColorRed
        ext in setOf("mp3", "wav", "aac", "m4a") -> ColorPurple
        ext == "pdf" -> ColorRed
        ext in setOf("doc", "docx", "txt") -> ColorPurple
        else -> TextPrimary
    }
}
