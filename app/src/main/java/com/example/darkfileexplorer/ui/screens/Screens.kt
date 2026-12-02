package com.example.darkfileexplorer.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import com.example.darkfileexplorer.data.FileModel
import com.example.darkfileexplorer.data.FileRepository
import com.example.darkfileexplorer.ui.theme.*
import java.io.File

// ---------- Onboarding ----------

@Composable
fun OnboardingScreen(onStart: () -> Unit) {
    val context = LocalContext.current
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { onStart() }
    val manageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { onStart() }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Explo", color = Accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(32.dp))
        Box(
            modifier = Modifier.size(220.dp).clip(RoundedCornerShape(32.dp)).background(CardBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Folder, contentDescription = null, tint = ColorYellow, modifier = Modifier.size(96.dp))
        }
        Spacer(Modifier.height(32.dp))
        Text(
            "Manage your device files easily!",
            color = TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Browse internal storage, SD card and more. Tap to begin.",
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
                    manageLauncher.launch(
                        Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permLauncher.launch(
                        arrayOf(
                            Manifest.permission.READ_MEDIA_IMAGES,
                            Manifest.permission.READ_MEDIA_VIDEO,
                            Manifest.permission.READ_MEDIA_AUDIO
                        )
                    )
                } else {
                    onStart()
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Let's Start")
        }
    }
}

// ---------- Home ----------

@Composable
fun HomeScreen(
    onMenu: () -> Unit,
    onCategory: (File) -> Unit,
    onAnalyzer: () -> Unit,
    onOpenFile: (File) -> Unit
) {
    val (used, total) = remember { FileRepository.storage() }
    val pct = if (total == 0L) 0f else used.toFloat() / total.toFloat()
    val root = FileRepository.root()
    val downloads = File(root, "Download")
    val recent = remember { FileRepository.list(downloads).filter { !it.isDirectory }.take(3) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMenu) { Icon(Icons.Default.Menu, contentDescription = "Menu", tint = TextPrimary) }
            Spacer(Modifier.width(4.dp))
            Text("Explo", color = Accent, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Icon(Icons.Default.Notifications, contentDescription = null, tint = TextSecondary)
        }

        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Internal Storage", color = TextPrimary, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${FileRepository.sizeText(used)} of ${FileRepository.sizeText(total)}",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onAnalyzer) { Text("Clean up") }
                }
                StorageDonut(pct)
            }
        }

        Text("Categories", color = TextPrimary, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CategoryTile("Images", Icons.Default.Image, ColorGreen, Modifier.weight(1f)) { onCategory(File(root, "DCIM")) }
            CategoryTile("Videos", Icons.Default.Movie, ColorRed, Modifier.weight(1f)) { onCategory(File(root, "Movies")) }
            CategoryTile("Audio", Icons.Default.Audiotrack, ColorCyan, Modifier.weight(1f)) { onCategory(File(root, "Music")) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CategoryTile("Documents", Icons.Default.Description, ColorYellow, Modifier.weight(1f)) { onCategory(File(root, "Documents")) }
            CategoryTile("Downloads", Icons.Default.Download, Accent, Modifier.weight(1f)) { onCategory(downloads) }
            CategoryTile("APKs", Icons.Default.Apps, ColorGreen, Modifier.weight(1f)) { onCategory(downloads) }
        }

        Text("Recent files", color = TextPrimary, fontWeight = FontWeight.Medium)
        if (recent.isEmpty()) {
            Text("Downloads folder-এ কোনো ফাইল পাওয়া যায়নি", color = TextSecondary, fontSize = 13.sp)
        } else {
            recent.forEach { f ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardBg)
                        .clickable { onOpenFile(File(f.path)) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.InsertDriveFile, contentDescription = null, tint = TextPrimary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(f.name, color = TextPrimary, fontSize = 14.sp)
                        Text(FileRepository.sizeText(f.size), color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageDonut(pct: Float) {
    Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = TrackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = Accent,
                startAngle = -90f,
                sweepAngle = 360f * pct,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text("${(pct * 100).toInt()}%", color = TextPrimary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CategoryTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(CardBg).clickable(onClick = onClick).padding(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(label, color = TextPrimary, fontSize = 13.sp)
    }
}

// ---------- Browser ----------

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
    current: File,
    root: File,
    onNavigate: (File) -> Unit,
    onBack: () -> Unit,
    onOpenFile: (File) -> Unit
) {
    val context = LocalContext.current
    var grid by rememberSaveable { mutableStateOf(false) }
    var selected by remember(current) { mutableStateOf(setOf<String>()) }
    var sheetFile by remember { mutableStateOf<FileModel?>(null) }
    val files = remember(current) { FileRepository.list(current) }

    val crumbs = current.absolutePath.removePrefix(root.absolutePath).trim('/')
    val crumbText = if (crumbs.isEmpty()) "Internal storage" else "Internal storage › ${crumbs.replace("/", " › ")}"

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = TextPrimary) }
            Text(current.name.ifEmpty { "Internal storage" }, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            IconButton(onClick = { Toast.makeText(context, "Search শীঘ্রই আসছে", Toast.LENGTH_SHORT).show() }) {
                Icon(Icons.Default.Search, "Search", tint = TextSecondary)
            }
            IconButton(onClick = { grid = !grid }) {
                Icon(if (grid) Icons.Default.ViewList else Icons.Default.GridView, "Toggle view", tint = TextSecondary)
            }
        }
        Text(crumbText, color = Accent, fontSize = 12.sp, modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))

        if (selected.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardSelected).padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selected = emptySet() }) { Icon(Icons.Default.Close, "Clear", tint = TextPrimary) }
                Text("${selected.size} selected", color = TextPrimary, modifier = Modifier.weight(1f))
                IconButton(onClick = { toast(context, "Share শীঘ্রই আসছে") }) { Icon(Icons.Default.Share, "Share", tint = TextPrimary) }
                IconButton(onClick = { toast(context, "Copy শীঘ্রই আসছে") }) { Icon(Icons.Default.ContentCopy, "Copy", tint = TextPrimary) }
                IconButton(onClick = { toast(context, "Delete শীঘ্রই আসছে") }) { Icon(Icons.Default.Delete, "Delete", tint = ColorDanger) }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (files.isEmpty()) {
            Text("এই ফোল্ডার খালি বা পড়া যাচ্ছে না", color = TextSecondary, modifier = Modifier.padding(16.dp))
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 80.dp)) {
            items(files, key = { it.path }) { item ->
                val isSel = selected.contains(item.path)
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(if (isSel) CardSelected else CardBg)
                        .combinedClickable(
                            onClick = {
                                if (selected.isNotEmpty()) {
                                    selected = if (isSel) selected - item.path else selected + item.path
                                } else if (item.isDirectory) {
                                    onNavigate(File(item.path))
                                } else {
                                    sheetFile = item
                                }
                            },
                            onLongClick = {
                                selected = if (isSel) selected - item.path else selected + item.path
                            }
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(iconFor(item), contentDescription = null, tint = tintFor(item), modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, color = TextPrimary, fontSize = 14.sp)
                        Text(
                            if (item.isDirectory) "Folder" else FileRepository.sizeText(item.size),
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    if (isSel) Icon(Icons.Default.Check, contentDescription = null, tint = Accent)
                    else if (item.isDirectory) Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary)
                }
            }
        }
    }

    sheetFile?.let { file ->
        ModalBottomSheet(onDismissRequest = { sheetFile = null }, containerColor = CardBg) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(iconFor(file), contentDescription = null, tint = tintFor(file), modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(file.name, color = TextPrimary, fontWeight = FontWeight.Medium)
                        Text("${FileRepository.sizeText(file.size)}", color = TextSecondary, fontSize = 12.sp)
                    }
                }
                SheetAction("Open with", Icons.Default.Visibility, TextPrimary) {
                    sheetFile = null
                    FileRepository.openFile(context, File(file.path))
                }
                SheetAction("Share", Icons.Default.Share, TextPrimary) { sheetFile = null; toast(context, "Share শীঘ্রই আসছে") }
                SheetAction("Copy to", Icons.Default.ContentCopy, TextPrimary) { sheetFile = null; toast(context, "Copy শীঘ্রই আসছে") }
                SheetAction("Move to", Icons.Default.DriveFileMove, TextPrimary) { sheetFile = null; toast(context, "Move শীঘ্রই আসছে") }
                SheetAction("Rename", Icons.Default.Edit, TextPrimary) { sheetFile = null; toast(context, "Rename শীঘ্রই আসছে") }
                SheetAction("Compress (ZIP)", Icons.Default.Archive, TextPrimary) { sheetFile = null; toast(context, "Compress শীঘ্রই আসছে") }
                SheetAction("File details", Icons.Default.Info, TextPrimary) {
                    sheetFile = null
                    toast(context, "${file.name} • ${FileRepository.sizeText(file.size)}")
                }
                SheetAction("Delete", Icons.Default.Delete, ColorDanger) { sheetFile = null; toast(context, "Delete শীঘ্রই আসছে") }
            }
        }
    }
}

@Composable
private fun SheetAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, color = tint)
    }
}

private fun toast(context: android.content.Context, msg: String) {
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}

private fun iconFor(f: FileModel): androidx.compose.ui.graphics.vector.ImageVector = when {
    f.isDirectory -> Icons.Default.Folder
    f.extension == "apk" -> Icons.Default.Apps
    f.extension in setOf("zip", "rar", "7z") -> Icons.Default.Archive
    f.extension in setOf("jpg", "jpeg", "png", "gif", "webp") -> Icons.Default.Image
    f.extension in setOf("mp4", "mkv", "avi", "mov") -> Icons.Default.Movie
    f.extension in setOf("mp3", "wav", "aac", "m4a") -> Icons.Default.Audiotrack
    f.extension in setOf("pdf", "doc", "docx", "txt") -> Icons.Default.Description
    else -> Icons.Default.InsertDriveFile
}

private fun tintFor(f: FileModel): Color = when {
    f.isDirectory -> ColorYellow
    f.extension == "apk" -> ColorGreen
    f.extension in setOf("zip", "rar", "7z") -> ColorCyan
    f.extension in setOf("jpg", "jpeg", "png", "gif", "webp") -> ColorGreen
    f.extension in setOf("mp4", "mkv", "avi", "mov") -> ColorRed
    f.extension in setOf("mp3", "wav", "aac", "m4a") -> ColorPurple
    f.extension == "pdf" -> ColorRed
    f.extension in setOf("doc", "docx", "txt") -> ColorPurple
    else -> TextPrimary
}

// ---------- Storage analyzer (demo values from design) ----------

@Composable
fun AnalyzerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val bars = listOf(
        Triple("Media", 580f, ColorCyan),
        Triple("Apps", 420f, Accent),
        Triple("System", 240f, ColorYellow),
        Triple("Duplicates", 300f, ColorRed)
    )
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = TextPrimary) }
            Text("Storage analyzer", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }
        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
            Canvas(modifier = Modifier.fillMaxWidth().height(160.dp).padding(16.dp)) {
                val max = 600f
                val barW = size.width / (bars.size * 2f)
                bars.forEachIndexed { i, (_, v, c) ->
                    val h = size.height * (v / max)
                    drawRoundRect(
                        color = c,
                        topLeft = Offset(i * barW * 2f + barW / 2f, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceAround) {
                bars.forEach { (label, _, _) -> Text(label, color = TextSecondary, fontSize = 11.sp) }
            }
        }
        Text("Large files (>100MB)", color = TextPrimary, fontWeight = FontWeight.Medium)
        listOf("Large file 1 — 100 MB", "Large file 2 — 130 MB", "Large file 3 — 192 MB").forEach { label ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardBg).clickable { toast(context, "ডেমো ডেটা") }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Storage, contentDescription = null, tint = Accent)
                Spacer(Modifier.width(12.dp))
                Text(label, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Duplicate files", color = TextPrimary, fontWeight = FontWeight.Medium)
                Text("Duplicate ফাইল খুঁজে সরানোর সুবিধা শীঘ্রই আসছে", color = TextSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { toast(context, "Clean up শীঘ্রই আসছে") }, modifier = Modifier.fillMaxWidth()) { Text("Clean up") }
            }
        }
    }
}

// ---------- Safe folder ----------

@Composable
fun SafeFolderScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = TextPrimary) }
        }
        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = Accent, modifier = Modifier.size(120.dp))
        Spacer(Modifier.height(24.dp))
        Text("Unlock Safe Folder", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Fingerprint বা PIN দিয়ে আনলক করুন", color = TextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(4) { Box(Modifier.size(12.dp).clip(CircleShape).background(TextSecondary)) }
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = { toast(context, "Safe Folder আনলক শীঘ্রই আসছে") }) { Text("Unlock") }
    }
}

// ---------- Settings ----------

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    var darkTheme by rememberSaveable { mutableStateOf(true) }
    var showHidden by rememberSaveable { mutableStateOf(true) }
    var biometric by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = TextPrimary) }
            Text("Explo Settings", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }
        SettingSwitch("Dark theme", Icons.Default.Settings, darkTheme) { darkTheme = it }
        SettingSwitch("Show hidden files", Icons.Default.Visibility, showHidden) { showHidden = it }
        SettingSwitch("Biometric lock", Icons.Default.Fingerprint, biometric) { biometric = it }
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardBg).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Restore, contentDescription = null, tint = TextPrimary)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Recycle Bin retention", color = TextPrimary)
                Text("Monthly", color = TextSecondary, fontSize = 12.sp)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary)
        }
    }
}

@Composable
private fun SettingSwitch(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardBg).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = TextPrimary)
        Spacer(Modifier.width(12.dp))
        Text(label, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
