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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.fragment.app.FragmentActivity
import com.example.darkfileexplorer.data.AppPrefs
import com.example.darkfileexplorer.data.FileOps
import com.example.darkfileexplorer.data.FileRepository
import com.example.darkfileexplorer.data.StorageReport
import com.example.darkfileexplorer.data.Volume
import com.example.darkfileexplorer.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    root: File,
    volumes: List<Volume>,
    onMenu: () -> Unit,
    onCategory: (File) -> Unit,
    onAnalyzer: () -> Unit,
    onOpenFile: (File) -> Unit,
    onVolume: (Volume) -> Unit
) {
    val context = LocalContext.current
    var permTick by remember { mutableIntStateOf(0) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { permTick++ }
    val hasAccess = remember(permTick) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
    }
    val recent by produceState(initialValue = emptyList<File>(), key1 = root, key2 = permTick) {
        value = withContext(Dispatchers.IO) { if (hasAccess) FileOps.recent(root).take(3) else emptyList() }
    }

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

        if (!hasAccess) {
            Card(colors = CardDefaults.cardColors(containerColor = CardSelected), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("ফাইল দেখতে অনুমতি দরকার", color = TextPrimary, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "'All files access' চালু করলে ইন্টারনাল ও SD কার্ডের সব ফাইল দেখা যাবে।",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = {
                        permLauncher.launch(
                            Intent(
                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    }) { Text("অনুমতি দিন") }
                }
            }
        }

        Text("Storage", color = TextPrimary, fontWeight = FontWeight.Medium)
        volumes.forEach { v ->
            val used = v.total - v.free
            val pct = if (v.total == 0L) 0f else used.toFloat() / v.total.toFloat()
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onVolume(v) },
                colors = CardDefaults.cardColors(containerColor = CardBg),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.label, color = TextPrimary, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${FileRepository.sizeText(used)} used of ${FileRepository.sizeText(v.total)}",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                        Text(
                            "${FileRepository.sizeText(v.free)} free",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                        if (!v.removable) {
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = onAnalyzer) { Text("Clean up") }
                        }
                    }
                    StorageDonut(pct)
                }
            }
        }
        if (volumes.none { it.removable }) {
            Text("SD কার্ড পাওয়া যায়নি", color = TextSecondary, fontSize = 12.sp)
        }

        Text("Categories", color = TextPrimary, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CategoryTile("Images", Icons.Default.Image, ColorGreen, Modifier.weight(1f)) { onCategory(File(root, "DCIM")) }
            CategoryTile("Videos", Icons.Default.Movie, ColorRed, Modifier.weight(1f)) { onCategory(File(root, "Movies")) }
            CategoryTile("Audio", Icons.Default.Audiotrack, ColorCyan, Modifier.weight(1f)) { onCategory(File(root, "Music")) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CategoryTile("Documents", Icons.Default.Description, ColorYellow, Modifier.weight(1f)) { onCategory(File(root, "Documents")) }
            CategoryTile("Downloads", Icons.Default.Download, Accent, Modifier.weight(1f)) { onCategory(File(root, "Download")) }
            CategoryTile("APKs", Icons.Default.Apps, ColorGreen, Modifier.weight(1f)) { onCategory(File(root, "Download")) }
        }

        Text("Recent files", color = TextPrimary, fontWeight = FontWeight.Medium)
        if (recent.isEmpty()) {
            Text("সাম্প্রতিক কোনো ফাইল পাওয়া যায়নি", color = TextSecondary, fontSize = 13.sp)
        } else {
            recent.forEach { f ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardBg)
                        .clickable { onOpenFile(f) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.InsertDriveFile, contentDescription = null, tint = TextPrimary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(f.name, color = TextPrimary, fontSize = 14.sp)
                        Text(FileRepository.sizeText(f.length()), color = TextSecondary, fontSize = 12.sp)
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
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
            )
            drawArc(
                color = Accent,
                startAngle = -90f,
                sweepAngle = 360f * pct,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = stroke,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            )
        }
        Text("${(pct * 100).toInt()}%", color = TextPrimary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CategoryTile(
    label: String,
    icon: ImageVector,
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

// ---------- Storage analyzer (real scan) ----------

@Composable
fun AnalyzerScreen(root: File, onBack: () -> Unit) {
    val context = LocalContext.current
    var reloadKey by remember { mutableIntStateOf(0) }
    val report by produceState<StorageReport?>(initialValue = null, key1 = reloadKey) {
        value = withContext(Dispatchers.IO) { FileOps.analyze(root) }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = TextPrimary) }
            Text("Storage analyzer", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }

        val r = report
        if (r == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Accent)
                Spacer(Modifier.width(12.dp))
                Text("স্টোরেজ স্ক্যান হচ্ছে…", color = TextSecondary)
            }
            return@Column
        }

        val bars = listOf(
            Triple("Media", r.media, ColorCyan),
            Triple("Apps", r.apps, Accent),
            Triple("Other", r.other, ColorYellow),
            Triple("Duplicates", r.dupeBytes, ColorRed)
        )
        val maxBytes = bars.maxOf { it.second }.coerceAtLeast(1L)

        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Canvas(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                    val barW = size.width / (bars.size * 2f)
                    bars.forEachIndexed { i, (_, v, c) ->
                        val h = size.height * (v.toFloat() / maxBytes.toFloat())
                        drawRoundRect(
                            color = c,
                            topLeft = Offset(i * barW * 2f + barW / 2f, size.height - h),
                            size = Size(barW, h.coerceAtLeast(2f)),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    bars.forEach { (label, v, _) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(label, color = TextSecondary, fontSize = 11.sp)
                            Text(FileRepository.sizeText(v), color = TextPrimary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Text("বড় ফাইল (১০০ MB+)", color = TextPrimary, fontWeight = FontWeight.Medium)
        if (r.large.isEmpty()) {
            Text("কোনো বড় ফাইল নেই", color = TextSecondary, fontSize = 13.sp)
        }
        r.large.forEach { f ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardBg)
                    .clickable { FileRepository.openFile(context, f) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Storage, contentDescription = null, tint = Accent)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(f.name, color = TextPrimary, fontSize = 14.sp)
                    Text(FileRepository.sizeText(f.length()), color = TextSecondary, fontSize = 12.sp)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Duplicate files", color = TextPrimary, fontWeight = FontWeight.Medium)
                Text(
                    "${r.dupes.size} টি ডুপ্লিকেট, মোট ${FileRepository.sizeText(r.dupeBytes)}। প্রথম কপিটি রেখে বাকিগুলো রিসাইকেল বিনে যাবে।",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        r.dupes.forEach { FileOps.toRecycle(context, it) }
                        Toast.makeText(context, "ডুপ্লিকেট সরানো হয়েছে", Toast.LENGTH_SHORT).show()
                        reloadKey += 1
                    },
                    enabled = r.dupes.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Clean up") }
            }
        }
    }
}

// ---------- Safe folder (PIN + fingerprint) ----------

@Composable
fun SafeFolderScreen(root: File, onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var pinSet by remember { mutableStateOf(AppPrefs.hasPin(context)) }
    var unlocked by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    val files by produceState(initialValue = emptyList<File>(), key1 = refresh, key2 = unlocked) {
        value = withContext(Dispatchers.IO) { FileOps.listFiles(FileOps.safeDir(root), showHidden = true) }
    }
    val bioEnabled = AppPrefs.bool(context, "biometric", false)

    if (!unlocked) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = TextPrimary) }
            }
            Icon(Icons.Default.Lock, contentDescription = null, tint = Accent, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(16.dp))
            Text(
                if (pinSet) "Unlock Safe Folder" else "Safe Folder-এর জন্য PIN সেট করুন",
                color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            PinPad(
                title = if (pinSet) "PIN দিন" else "নতুন ৪-সংখ্যার PIN",
                onComplete = { pin ->
                    if (!pinSet) {
                        AppPrefs.savePin(context, pin)
                        pinSet = true
                        unlocked = true
                    } else if (AppPrefs.checkPin(context, pin)) {
                        unlocked = true
                    } else {
                        Toast.makeText(context, "ভুল PIN", Toast.LENGTH_SHORT).show()
                    }
                }
            )
            if (pinSet && bioEnabled && activity != null) {
                Spacer(Modifier.height(16.dp))
                Button(onClick = {
                    showBiometric(
                        activity,
                        onSuccess = { unlocked = true },
                        onFail = { Toast.makeText(context, "ফিঙ্গারপ্রিন্ট কাজ করেনি, PIN ব্যবহার করুন", Toast.LENGTH_SHORT).show() }
                    )
                }) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Fingerprint দিয়ে আনলক")
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, top = 8.dp, end = 12.dp)) {
                IconButton(onClick = { unlocked = false; onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = TextPrimary)
                }
                Text("Safe Folder", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                IconButton(onClick = { unlocked = false }) { Icon(Icons.Default.Lock, "Lock", tint = Accent) }
            }
            FileListScreen(
                title = "",
                files = files,
                root = root,
                emptyText = "Safe Folder খালি। ব্রাউজার থেকে ফাইল-অপশন শিটে 'Move to Safe Folder' দিন।",
                onBack = null,
                onOpenDir = { },
                onChanged = { refresh += 1 }
            )
        }
    }
}

@Composable
private fun PinPad(title: String, onComplete: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = TextSecondary, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(4) { i ->
                Box(
                    modifier = Modifier.size(14.dp).clip(CircleShape)
                        .background(if (i < input.length) Accent else TrackColor)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "⌫")).forEach { keys ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                keys.forEach { k ->
                    if (k.isEmpty()) {
                        Spacer(Modifier.size(64.dp))
                    } else {
                        Box(
                            modifier = Modifier.size(64.dp).clip(CircleShape).background(CardBg).clickable {
                                if (k == "⌫") {
                                    input = input.dropLast(1)
                                } else if (input.length < 4) {
                                    input += k
                                    if (input.length == 4) {
                                        val p = input
                                        input = ""
                                        onComplete(p)
                                    }
                                }
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(k, color = TextPrimary, fontSize = 22.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ---------- Settings (persisted) ----------

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var showHidden by remember { mutableStateOf(AppPrefs.bool(context, "show_hidden", false)) }
    var biometric by remember { mutableStateOf(AppPrefs.bool(context, "biometric", false)) }
    var grid by remember { mutableStateOf(AppPrefs.bool(context, "grid_default", false)) }
    var retention by remember { mutableIntStateOf(AppPrefs.int(context, "retention_days", 30)) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = TextPrimary) }
            Text("Explo Settings", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }
        SettingSwitch("Show hidden files", Icons.Default.Visibility, showHidden) {
            showHidden = it
            AppPrefs.setBool(context, "show_hidden", it)
        }
        SettingSwitch("Biometric lock", Icons.Default.Fingerprint, biometric) {
            biometric = it
            AppPrefs.setBool(context, "biometric", it)
        }
        SettingSwitch("Grid view by default", Icons.Default.GridView, grid) {
            grid = it
            AppPrefs.setBool(context, "grid_default", it)
        }
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardBg)
                .clickable {
                    val next = when (retention) { 7 -> 30; 30 -> 90; 90 -> 0; else -> 7 }
                    retention = next
                    AppPrefs.setInt(context, "retention_days", next)
                }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Restore, contentDescription = null, tint = TextPrimary)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Recycle Bin retention", color = TextPrimary)
                Text("ট্যাপ করে বদলান (৭ / ৩০ / ৯০ দিন / কখনো না)", color = TextSecondary, fontSize = 12.sp)
            }
            Text(if (retention == 0) "কখনো না" else "$retention দিন", color = Accent)
        }
    }
}

@Composable
private fun SettingSwitch(label: String, icon: ImageVector, checked: Boolean, onChange: (Boolean) -> Unit) {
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

// ---------- Biometric helper ----------

fun showBiometric(activity: FragmentActivity, onSuccess: () -> Unit, onFail: () -> Unit) {
    val canUse = androidx.biometric.BiometricManager.from(activity)
        .canAuthenticate(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG)
    if (canUse != androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) {
        onFail()
        return
    }
    val prompt = androidx.biometric.BiometricPrompt(
        activity,
        androidx.core.content.ContextCompat.getMainExecutor(activity),
        object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onFail()
            }
        }
    )
    prompt.authenticate(
        androidx.biometric.BiometricPrompt.PromptInfo.Builder()
            .setTitle("Safe Folder আনলক")
            .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("PIN ব্যবহার করুন")
            .build()
    )
}
