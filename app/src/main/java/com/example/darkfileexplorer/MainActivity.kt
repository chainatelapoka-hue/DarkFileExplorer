package com.example.darkfileexplorer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.darkfileexplorer.data.FileRepository
import com.example.darkfileexplorer.ui.screens.AnalyzerScreen
import com.example.darkfileexplorer.ui.screens.BrowserScreen
import com.example.darkfileexplorer.ui.screens.HomeScreen
import com.example.darkfileexplorer.ui.screens.OnboardingScreen
import com.example.darkfileexplorer.ui.screens.SafeFolderScreen
import com.example.darkfileexplorer.ui.screens.SettingsScreen
import com.example.darkfileexplorer.ui.theme.DarkFileExplorerTheme
import com.example.darkfileexplorer.ui.theme.TextPrimary
import com.example.darkfileexplorer.ui.theme.TextSecondary
import com.example.darkfileexplorer.ui.theme.ColorDanger
import com.example.darkfileexplorer.ui.theme.Accent
import com.example.darkfileexplorer.ui.theme.AppBg
import com.example.darkfileexplorer.ui.theme.CardSelected
import androidx.compose.foundation.background
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DarkFileExplorerTheme {
                ExploApp()
            }
        }
    }
}

enum class Screen { ONBOARDING, HOME, BROWSER, ANALYZER, SAFE, SETTINGS }

private data class DrawerEntry(val label: String, val icon: ImageVector, val action: () -> Unit)

@Composable
fun ExploApp() {
    val root = FileRepository.root()
    var screen by remember { mutableStateOf(Screen.ONBOARDING) }
    var current by remember { mutableStateOf(root) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun closeDrawer() {
        scope.launch { drawerState.close() }
    }

    fun openDir(dir: File) {
        current = dir
        screen = Screen.BROWSER
        closeDrawer()
    }

    val drawerItems = listOf(
        DrawerEntry("Internal Storage", Icons.Default.Storage) { openDir(root) },
        DrawerEntry("Downloads", Icons.Default.Download) { openDir(File(root, "Download")) },
        DrawerEntry("DCIM (Camera)", Icons.Default.Image) { openDir(File(root, "DCIM")) },
        DrawerEntry("Documents", Icons.Default.Description) { openDir(File(root, "Documents")) },
        DrawerEntry("Telegram", Icons.Default.Folder) { openDir(File(root, "Telegram")) },
        DrawerEntry("Recent", Icons.Default.Schedule) { screen = Screen.HOME; closeDrawer() },
        DrawerEntry("Starred", Icons.Default.Star) { screen = Screen.HOME; closeDrawer() },
        DrawerEntry("Safe Folder", Icons.Default.Lock) { screen = Screen.SAFE; closeDrawer() },
        DrawerEntry("Recycle Bin", Icons.Default.Delete) { screen = Screen.HOME; closeDrawer() },
        DrawerEntry("App Settings", Icons.Default.Settings) { screen = Screen.SETTINGS; closeDrawer() }
    )

    // Back: close drawer first, then go up folders, then back to Home.
    BackHandler(enabled = drawerState.isOpen) { closeDrawer() }
    BackHandler(enabled = screen == Screen.BROWSER && current != root) {
        current = current.parentFile ?: root
    }
    BackHandler(enabled = screen == Screen.BROWSER || screen == Screen.ANALYZER || screen == Screen.SAFE || screen == Screen.SETTINGS) {
        screen = Screen.HOME
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = screen != Screen.ONBOARDING,
        drawerContent = {
            if (screen != Screen.ONBOARDING) {
                ModalDrawerSheet(drawerContainerColor = AppBg) {
                    Text(
                        "Explo",
                        color = Accent,
                        modifier = Modifier.padding(start = 28.dp, top = 24.dp, bottom = 12.dp)
                    )
                    drawerItems.forEach { entry ->
                        NavigationDrawerItem(
                            label = { Text(entry.label, color = TextPrimary) },
                            icon = { Icon(entry.icon, contentDescription = null, tint = TextSecondary) },
                            selected = false,
                            onClick = entry.action,
                            colors = androidx.compose.material3.NavigationDrawerItemDefaults.colors(
                                unselectedContainerColor = AppBg
                            ),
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
                    onMenu = { scope.launch { drawerState.open() } },
                    onCategory = { openDir(it) },
                    onAnalyzer = { screen = Screen.ANALYZER },
                    onOpenFile = { FileRepository.openFile(context, it) }
                )
                Screen.BROWSER -> BrowserScreen(
                    current = current,
                    root = root,
                    onNavigate = { current = it },
                    onBack = {
                        if (current == root) screen = Screen.HOME else current = current.parentFile ?: root
                    },
                    onOpenFile = { FileRepository.openFile(context, it) }
                )
                Screen.ANALYZER -> AnalyzerScreen(onBack = { screen = Screen.HOME })
                Screen.SAFE -> SafeFolderScreen(onBack = { screen = Screen.HOME })
                Screen.SETTINGS -> SettingsScreen(onBack = { screen = Screen.HOME })
            }
        }
    }
}
