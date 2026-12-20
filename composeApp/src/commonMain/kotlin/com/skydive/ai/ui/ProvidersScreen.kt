package com.skydive.ai.ui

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.skydive.ai.data.ProviderConfig
import com.skydive.ai.vm.ChatViewModel

@Composable
fun ProvidersScreen(vm: ChatViewModel) {
    val providers = vm.settings.providers
    Column(Modifier.fillMaxSize()) {
        Text(
            "Providers",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
        Text(
            "Priority order. If a provider hits its rate limit or quota, the app " +
                "automatically switches to the next one.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(providers) { index, cfg ->
                ProviderCard(vm, cfg, index, providers.size)
            }
            item {
                OutlinedButton(
                    onClick = vm::addProvider,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add custom endpoint")
                }
            }
        }
    }
}

@Composable
private fun ProviderCard(vm: ChatViewModel, cfg: ProviderConfig, index: Int, total: Int) {
    var expanded by remember(cfg.id) { mutableStateOf(false) }
    var apiKey by remember(cfg.id) { mutableStateOf(cfg.apiKey) }
    var model by remember(cfg.id) { mutableStateOf(cfg.model) }
    var baseUrl by remember(cfg.id) { mutableStateOf(cfg.baseUrl) }
    var quota by remember(cfg.id) { mutableStateOf(cfg.dailyQuota.toString()) }
    var testResult by remember(cfg.id) { mutableStateOf<String?>(null) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(cfg.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (cfg.isFree) {
                            Spacer(Modifier.width(6.dp))
                            FreeBadge()
                        }
                    }
                    Text(
                        cfg.model,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                StatusChip(vm.providerStatus(cfg))
                Switch(checked = cfg.enabled, onCheckedChange = { vm.toggleProvider(cfg.id, it) })
            }

            if (cfg.note.isNotBlank()) {
                Text(
                    cfg.note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.moveProvider(cfg.id, -1) }, enabled = index > 0) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move up")
                }
                IconButton(onClick = { vm.moveProvider(cfg.id, +1) }, enabled = index < total - 1) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move down")
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "Used today: ${cfg.usageToday}${if (cfg.dailyQuota > 0) " / ${cfg.dailyQuota}" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Hide" else "Edit") }
                IconButton(onClick = { vm.removeProvider(cfg.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Remove")
                }
            }

            if (expanded) {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = {
                        apiKey = it
                        vm.setProviderField(cfg.id) { c -> c.copy(apiKey = it) }
                    },
                    label = { Text("API key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = model,
                    onValueChange = {
                        model = it
                        vm.setProviderField(cfg.id) { c -> c.copy(model = it) }
                    },
                    label = { Text("Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = {
                        baseUrl = it
                        vm.setProviderField(cfg.id) { c -> c.copy(baseUrl = it) }
                    },
                    label = { Text("Base URL (OpenAI-compatible)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = quota,
                    onValueChange = {
                        quota = it
                        vm.setProviderField(cfg.id) { c ->
                            c.copy(dailyQuota = it.toLongOrNull() ?: 0L)
                        }
                    },
                    label = { Text("Daily request limit (0 = unlimited)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        testResult = "Testing..."
                        vm.testProvider(cfg.id) { ok, msg -> testResult = if (ok) msg else "Failed: $msg" }
                    }) {
                        Text("Test connection")
                    }
                    testResult?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }
    }
}
