package com.example.darkfileexplorer

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.darkfileexplorer.data.AppPrefs
import com.example.darkfileexplorer.data.FileOps
import com.example.darkfileexplorer.data.FileRepository
import com.example.darkfileexplorer.ui.screens.AnalyzerScreen
import com.example.darkfileexplorer.ui.screens.FileListScreen
import com.example.darkfileexplorer.ui.screens.HomeScreen
import com.example.darkfileexplorer.ui.screens.OnboardingScreen
import com.example.darkfileexplorer.ui.screens.SafeFolderScreen
import com.example.darkfileexplorer.ui.screens.SettingsScreen
import com.example.darkfileexplorer.ui.theme.AppBg
import com.example.darkfileexplorer.ui.theme.Accent
import com.example.darkfileexplorer.ui.theme.DarkFileExplorerTheme
import com.example.darkfileexplorer.ui.theme.TextPrimary
import com.example.darkfileexplorer.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DarkFileExplorerTheme {
                ExploApp()
            }
        }
    }
}

enum class Screen { ONBOARDING, HOME, BROWSER, ANALYZER, SAFE, SETTINGS, RECENT, STARRED, RECYCLE }

private data class DrawerEntry(val label: String, val icon: ImageVector, val action: () -> Unit)

private fun crumbs(dir: File, base: File, label: String): String {
    val rel = dir.absolutePath.removePrefix(base.absolutePath).trim('/')
    return if (rel.isEmpty()) label else "$label › " + rel.replace("/", " › ")
}

@Composable
fun ExploApp() {
    val context = LocalContext.current
    val root = FileRepository.root()
    var screen by remember { mutableStateOf(Screen.ONBOARDING) }
    var current by remember { mutableStateOf(root) }
    var activeRoot by remember { mutableStateOf(root) }
    val volumes = remember { FileRepository.volumes(context) }
    var refresh by remember { mutableIntStateOf(0) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { FileOps.purgeRecycle(context) }
    }

    fun closeDrawer() { scope.launch { drawerState.close() } }
    fun go(s: Screen) { screen = s; closeDrawer() }
    fun openDir(dir: File, base: File = root) { activeRoot = base; current = dir; go(Screen.BROWSER) }
    fun changed() { refresh = refresh + 1 }

    val drawerItems = listOfNotNull(
        DrawerEntry("Internal Storage", Icons.Default.Storage) { openDir(root) },
        DrawerEntry("Downloads", Icons.Default.Download) { openDir(File(root, "Download")) },
        DrawerEntry("DCIM (Camera)", Icons.Default.Image) { openDir(File(root, "DCIM")) },
        DrawerEntry("Documents", Icons.Default.Description) { openDir(File(root, "Documents")) },
        DrawerEntry("Telegram", Icons.Default.Folder) { openDir(File(root, "Telegram")) },
        volumes.firstOrNull { it.removable }?.let { v -> DrawerEntry("SD Card", Icons.Default.Storage) { openDir(v.dir, v.dir) } },
        DrawerEntry("Recent", Icons.Default.Schedule) { go(Screen.RECENT) },
        DrawerEntry("Starred", Icons.Default.Star) { go(Screen.STARRED) },
        DrawerEntry("Safe Folder", Icons.Default.Lock) { go(Screen.SAFE) },
        DrawerEntry("Recycle Bin", Icons.Default.Delete) { go(Screen.RECYCLE) },
        DrawerEntry("App Settings", Icons.Default.Settings) { go(Screen.SETTINGS) }
    )

    BackHandler(enabled = drawerState.isOpen) { closeDrawer() }
    BackHandler(enabled = screen == Screen.BROWSER && current != activeRoot) {
        current = current.parentFile ?: activeRoot
    }
    BackHandler(enabled = screen != Screen.HOME && screen != Screen.ONBOARDING && !(screen == Screen.BROWSER && current != activeRoot)) {
        screen = Screen.HOME
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = screen != Screen.ONBOARDING,
        drawerContent = {
            if (screen != Screen.ONBOARDING) {
                ModalDrawerSheet(drawerContainerColor = AppBg) {
                    Text("Explo", color = Accent, modifier = Modifier.padding(start = 28.dp, top = 24.dp, bottom = 12.dp))
                    drawerItems.forEach { entry ->
                        NavigationDrawerItem(
                            label = { Text(entry.label, color = TextPrimary) },
                            icon = { Icon(entry.icon, contentDescription = null, tint = TextSecondary) },
                            selected = false,
                            onClick = entry.action,
                            colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = AppBg),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize().background(AppBg)) {
            when (screen) {
                Screen.ONBOARDING -> OnboardingScreen(onStart = { screen = Screen.HOME })
                Screen.HOME -> HomeScreen(
                    root = root,
                    volumes = volumes,
                    onMenu = { scope.launch { drawerState.open() } },
                    onCategory = { openDir(it) },
                    onAnalyzer = { screen = Screen.ANALYZER },
                    onOpenFile = { FileRepository.openFile(context, it) },
                    onVolume = { openDir(it.dir, it.dir) }
                )
                Screen.BROWSER -> {
                    val files = remember(current, refresh) {
                        FileOps.listFiles(current, AppPrefs.bool(context, "show_hidden", false))
                    }
                    FileListScreen(
                        title = if (current == activeRoot) (if (activeRoot == root) "Internal storage" else "SD Card") else current.name,
                        subtitle = crumbs(current, activeRoot, if (activeRoot == root) "Internal storage" else "SD Card"),
                        files = files,
                        root = activeRoot,
                        emptyText = "এই ফোল্ডার খালি বা পড়া যাচ্ছে না",
                        onBack = {
                            if (current == activeRoot) screen = Screen.HOME else current = current.parentFile ?: activeRoot
                        },
                        onOpenDir = { current = it },
                        onChanged = { changed() }
                    )
                }
                Screen.RECENT -> {
                    val files by produceState(initialValue = emptyList<File>(), key1 = refresh) {
                        value = withContext(Dispatchers.IO) { FileOps.recent(root) }
                    }
                    FileListScreen(
                        title = "Recent",
                        files = files,
                        root = root,
                        emptyText = "সাম্প্রতিক ফাইল নেই",
                        onBack = { screen = Screen.HOME },
                        onOpenDir = { openDir(it) },
                        onChanged = { changed() }
                    )
                }
                Screen.STARRED -> {
                    val files = remember(refresh) { FileOps.starredFiles(context) }
                    FileListScreen(
                        title = "Starred",
                        files = files,
                        root = root,
                        emptyText = "কোনো স্টার করা ফাইল নেই। ফাইলের অপশন শিট থেকে 'Star' দিন।",
                        onBack = { screen = Screen.HOME },
                        onOpenDir = { openDir(it) },
                        onChanged = { changed() }
                    )
                }
                Screen.RECYCLE -> {
                    val files = remember(refresh) { FileOps.recycleItems(context) }
                    FileListScreen(
                        title = "Recycle Bin",
                        files = files,
                        root = root,
                        emptyText = "রিসাইকেল বিন খালি",
                        recycleMode = true,
                        nameOf = { FileOps.recycleName(it) },
                        onBack = { screen = Screen.HOME },
                        onOpenDir = { },
                        onChanged = { changed() }
                    )
                }
                Screen.ANALYZER -> AnalyzerScreen(root = root, onBack = { screen = Screen.HOME })
                Screen.SAFE -> SafeFolderScreen(root = root, onBack = { screen = Screen.HOME })
                Screen.SETTINGS -> SettingsScreen(onBack = { screen = Screen.HOME })
            }
        }
    }
}
