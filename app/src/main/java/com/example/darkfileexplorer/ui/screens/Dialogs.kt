package com.example.darkfileexplorer.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.darkfileexplorer.data.FileRepository
import com.example.darkfileexplorer.ui.theme.Accent
import com.example.darkfileexplorer.ui.theme.CardBg
import com.example.darkfileexplorer.ui.theme.ColorDanger
import com.example.darkfileexplorer.ui.theme.TextPrimary
import com.example.darkfileexplorer.ui.theme.TextSecondary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class Dlg {
    data class Copy(val items: List<File>) : Dlg()
    data class Move(val items: List<File>) : Dlg()
    data class Delete(val items: List<File>) : Dlg()
    data class DeleteForever(val items: List<File>) : Dlg()
    data class Rename(val file: File) : Dlg()
    data class Details(val file: File) : Dlg()
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    danger: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = { Text(title, color = TextPrimary) },
        text = { Text(text, color = TextSecondary) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = if (danger) ColorDanger else Accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল", color = TextSecondary) }
        }
    )
}

@Composable
fun RenameDialog(initial: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = { Text("নাম পরিবর্তন", color = TextPrimary) },
        text = {
            OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true)
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()) }) { Text("সেভ", color = Accent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল", color = TextSecondary) }
        }
    )
}

@Composable
fun FolderPickerDialog(root: File, title: String, onPick: (File) -> Unit, onDismiss: () -> Unit) {
    var cur by remember { mutableStateOf(root) }
    val dirs = remember(cur) {
        cur.listFiles()
            ?.filter { it.isDirectory && !it.name.startsWith(".") }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = { Text(title, color = TextPrimary) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().height(320.dp).verticalScroll(rememberScrollState())) {
                Text(
                    if (cur == root) "Internal storage" else cur.absolutePath.removePrefix(root.absolutePath),
                    color = Accent,
                    fontSize = 12.sp
                )
                if (cur != root) {
                    Text(
                        "উপরের ফোল্ডারে যান",
                        color = TextSecondary,
                        modifier = Modifier.fillMaxWidth().clickable { cur = cur.parentFile ?: root }.padding(vertical = 10.dp)
                    )
                }
                dirs.forEach { d ->
                    Text(
                        d.name,
                        color = TextPrimary,
                        modifier = Modifier.fillMaxWidth().clickable { cur = d }.padding(vertical = 10.dp)
                    )
                }
                if (dirs.isEmpty()) Text("কোনো সাব-ফোল্ডার নেই", color = TextSecondary)
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(cur) }) { Text("এখানে রাখুন", color = Accent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল", color = TextSecondary) }
        }
    )
}

@Composable
fun DetailsDialog(file: File, onDismiss: () -> Unit) {
    val date = remember(file) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(file.lastModified()))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = { Text("ফাইলের বিবরণ", color = TextPrimary) },
        text = {
            Column {
                DetailLine("নাম", file.name)
                DetailLine("ধরন", if (file.isDirectory) "ফোল্ডার" else file.extension.ifEmpty { "ফাইল" }.uppercase())
                DetailLine("আকার", if (file.isDirectory) "-" else FileRepository.sizeText(file.length()))
                DetailLine("পরিবর্তিত", date)
                DetailLine("পাথ", file.absolutePath)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("ঠিক আছে", color = Accent) }
        }
    )
}

@Composable
private fun DetailLine(key: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(key, color = TextSecondary, fontSize = 12.sp)
        Text(value, color = TextPrimary, fontSize = 14.sp)
    }
}
