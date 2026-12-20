package com.skydive.ai.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.skydive.ai.local.offlinePresets
import com.skydive.ai.model.ChatMode
import com.skydive.ai.vm.ChatViewModel

@Composable
fun OfflineScreen(vm: ChatViewModel) {
    LaunchedEffect(Unit) { vm.rescanModels() }
    var systemPrompt by remember { mutableStateOf(vm.settings.systemPrompt) }

    Column(Modifier.fillMaxSize()) {
        Text(
            "Offline mode",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )

        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text("Chat mode", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = vm.settings.chatMode == ChatMode.AUTO,
                        onClick = { vm.setChatMode(ChatMode.AUTO) },
                        label = { Text("Auto") },
                    )
                    FilterChip(
                        selected = vm.settings.chatMode == ChatMode.ONLINE_ONLY,
                        onClick = { vm.setChatMode(ChatMode.ONLINE_ONLY) },
                        label = { Text("Online only") },
                    )
                    FilterChip(
                        selected = vm.settings.chatMode == ChatMode.OFFLINE_ONLY,
                        onClick = { vm.setChatMode(ChatMode.OFFLINE_ONLY) },
                        label = { Text("Offline only") },
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = {
                        systemPrompt = it
                        vm.setSystemPrompt(it)
                    },
                    label = { Text("System prompt") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item { HorizontalDivider(Modifier.padding(vertical = 6.dp)) }

            item {
                Text(
                    "Local GGUF model (llama.cpp)",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            item {
                vm.offlineLoaded?.let { name ->
                    Surface(
                        color = Color(0xFF4CAF50).copy(alpha = 0.15f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Loaded: $name",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF7BD88A),
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = vm::unloadModel) { Text("Unload") }
                        }
                    }
                }
            }

            item {
                Text("Downloaded files", style = MaterialTheme.typography.labelMedium)
                if (vm.localModels.isEmpty()) {
                    Text(
                        "Nothing yet - download a model below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(vm.localModels) { name ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            name,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = { vm.loadModel(name) },
                            enabled = vm.offlineLoaded != name,
                        ) {
                            Text(if (vm.offlineLoaded == name) "Loaded" else "Load")
                        }
                    }
                }
            }

            item { HorizontalDivider(Modifier.padding(vertical = 6.dp)) }

            item {
                Text(
                    "Download from Hugging Face",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            items(offlinePresets) { preset ->
                val progress = vm.downloads[preset.id]
                val downloaded = vm.localModels.contains(preset.fileName)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(preset.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${preset.sizeGb} GB" + if (preset.recommended) " - recommended" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            when {
                                downloaded -> Text(
                                    "Downloaded",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF7BD88A),
                                )
                                progress != null -> Button(onClick = {}, enabled = false) {
                                    Text("Downloading")
                                }
                                else -> Button(onClick = { vm.downloadPreset(preset) }) {
                                    Text("Download")
                                }
                            }
                        }
                        if (progress != null) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { progress.fraction },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                "${mb(progress.done)} / ${mb(progress.total)}",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    "Tip: 1B-1.5B models run on phones with 4 GB RAM. " +
                        "The 3B model needs 6-8 GB. On desktop everything runs fine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
