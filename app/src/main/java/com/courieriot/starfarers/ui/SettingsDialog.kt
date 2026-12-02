package com.courieriot.starfarers.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courieriot.starfarers.GameViewModel

@Composable
fun SettingsDialog(vm: GameViewModel, onClose: () -> Unit) {
    val st = vm.settings
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var importText by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Neon.Panel,
        title = { Text("SHIP SETTINGS", color = Neon.Cyan, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ToggleRow("Sound effects", st.sound) { v -> vm.updateSettings { it.copy(sound = v) } }
                ToggleRow("Haptics", st.haptics) { v -> vm.updateSettings { it.copy(haptics = v) } }
                ToggleRow("Scientific numbers (1.2e6)", st.scientific) { v -> vm.updateSettings { it.copy(scientific = v) } }
                ToggleRow("Keep screen awake", st.keepAwake) { v -> vm.updateSettings { it.copy(keepAwake = v) } }

                Spacer(Modifier.height(10.dp))
                NeonButton("REPLAY TUTORIAL", color = Neon.Cyan, modifier = Modifier.fillMaxWidth()) {
                    vm.replayTutorial()
                    onClose()
                }

                SectionTitle("SAVE BACKUP", Neon.Magenta)
                NeonButton("COPY SAVE CODE", color = Neon.Green, modifier = Modifier.fillMaxWidth()) {
                    clipboard.setText(AnnotatedString(vm.exportCode()))
                    message = "Save code copied. Paste it somewhere safe."
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("Paste a save code", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Neon.Text,
                        unfocusedTextColor = Neon.Text,
                        focusedBorderColor = Neon.Cyan,
                        unfocusedBorderColor = Neon.Dim,
                        focusedLabelColor = Neon.Cyan,
                        unfocusedLabelColor = Neon.Dim,
                    ),
                )
                Spacer(Modifier.height(6.dp))
                NeonButton(
                    "LOAD SAVE CODE",
                    sub = "replaces your current save",
                    color = Neon.Yellow,
                    enabled = importText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    message = if (vm.importCode(importText)) {
                        importText = ""
                        "Save loaded."
                    } else {
                        "That code didn't work. Check you copied all of it."
                    }
                }
                message?.let {
                    Text(it, color = Neon.Yellow, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
                Spacer(Modifier.height(10.dp))
                Dim("Starfarers S v$version")
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("DONE", color = Neon.Cyan) } },
    )
}

@Composable
private fun ToggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Neon.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = value,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Neon.Bg,
                checkedTrackColor = Neon.Cyan,
                uncheckedThumbColor = Neon.Dim,
                uncheckedTrackColor = Neon.Panel2,
            ),
        )
    }
}
