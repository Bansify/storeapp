package com.bansify.store.ui.expressive.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.store.core.AppGraph
import com.bansify.store.core.Format
import com.bansify.store.data.inspect.ApkFacts
import com.bansify.store.data.inspect.ApkInspector
import com.bansify.store.data.inspect.VirusTotal
import com.bansify.store.data.settings.Settings
import com.bansify.store.ui.expressive.components.EmptyState
import com.bansify.store.ui.expressive.components.ExpButton
import com.bansify.store.ui.expressive.components.ExpButtonStyle
import com.bansify.store.ui.expressive.components.ExpCard
import com.bansify.store.ui.expressive.components.ExpIconButton
import com.bansify.store.ui.expressive.components.IconBubble
import com.bansify.store.ui.expressive.components.SectionHeader
import com.bansify.store.ui.expressive.components.SoftDivider
import com.bansify.store.ui.expressive.components.StatPill
import com.bansify.store.ui.expressive.theme.Exp
import com.bansify.store.ui.expressive.theme.ExpShapes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * APK inspector: what is actually inside a downloaded file, before or after it
 * is installed. Hash, signer, permissions and an optional VirusTotal lookup by
 * hash — nothing is uploaded and no key leaves the device.
 */
@Composable
fun InspectScreen(
    settings: Settings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tasks by AppGraph.downloads.tasks.collectAsStateWithLifecycle()
    val apks = tasks.filter { !it.filePath.isNullOrBlank() }

    var selected by remember { mutableStateOf<ApkFacts?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var vtLine by remember { mutableStateOf<String?>(null) }

    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, top = 8.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExpIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = { if (selected != null) selected = null else onBack() },
            )
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text("APK inspector", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Hash, signer and permissions of a downloaded file",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val facts = selected
        if (facts == null) {
            if (apks.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Security,
                    title = "No APKs on this device",
                    message = "Download something from the store or Orbit first — the inspector " +
                        "reads the file without installing it.",
                )
                return@Column
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                item { SectionHeader(title = "Downloaded files", subtitle = "${apks.size} APKs") }
                items(apks, key = { it.id }) { task ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        ExpCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = ExpShapes.tile,
                        ) {
                            Row(
                                Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconBubble(
                                    icon = Icons.Rounded.Security,
                                    size = 38.dp,
                                    shape = ExpShapes.squircleSmall,
                                    background = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = task.appName.ifBlank { task.fileName },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${task.fileName} · ${Format.bytes(task.totalBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                ExpButton(
                                    text = "Inspect",
                                    style = ExpButtonStyle.Tonal,
                                    onClick = {
                                        val path = task.filePath ?: return@ExpButton
                                        vtLine = null
                                        scope.launch {
                                            selected = withContext(Dispatchers.IO) {
                                                ApkInspector.inspect(context, File(path))
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
            return@Column
        }

        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 120.dp),
        ) {
            ExpCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = ExpShapes.card,
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(facts.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = facts.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatPill(text = facts.versionName.ifBlank { "?" })
                        StatPill(text = Format.bytes(facts.sizeBytes))
                        if (facts.debuggable) StatPill(text = "debuggable")
                    }
                }
            }

            SectionHeader(title = "Integrity")
            ExpCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = ExpShapes.tile,
            ) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    FactRow("SHA-256", facts.sha256.ifBlank { "unavailable" })
                    SoftDivider()
                    FactRow("Signer SHA-256", facts.signatureSha256 ?: "unsigned")
                    SoftDivider()
                    FactRow("Signers", "${facts.signerCount}")
                    SoftDivider()
                    FactRow("Version code", "${facts.versionCode}")
                    SoftDivider()
                    FactRow("Min / target SDK", "${facts.minSdk ?: "?"} / ${facts.targetSdk ?: "?"}")
                }
            }

            SectionHeader(title = "Permissions", subtitle = "${facts.permissions.size} requested")
            ExpCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = ExpShapes.tile,
            ) {
                Column(Modifier.padding(14.dp)) {
                    if (facts.permissions.isEmpty()) {
                        Text(
                            text = "This APK requests no permissions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        facts.permissions.take(30).forEach { permission ->
                            Text(
                                text = "· " + Format.permission(permission),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            SectionHeader(title = "VirusTotal", subtitle = "Hash lookup, nothing uploaded")
            ExpCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = ExpShapes.tile,
            ) {
                Column(Modifier.padding(14.dp)) {
                    val key = settings.virusTotalApiKey
                    Text(
                        text = if (key.isBlank()) {
                            "Add your VirusTotal API key in Settings → Security to scan by hash."
                        } else {
                            "Scanning with your own key. Bansify never sees it."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    ExpButton(
                        text = if (scanning) "Checking…" else "Check on VirusTotal",
                        icon = Icons.Rounded.Shield,
                        enabled = key.isNotBlank() && !scanning,
                        onClick = {
                            scanning = true
                            vtLine = null
                            scope.launch {
                                val result = VirusTotal.lookup(AppGraph.http, key, facts.sha256)
                                scanning = false
                                vtLine = when (result) {
                                    is VirusTotal.Result.Found ->
                                        if (result.report.isClean) {
                                            "Clean — 0 of ${result.report.engines} engines flagged it"
                                        } else {
                                            "${result.report.malicious} malicious, " +
                                                "${result.report.suspicious} suspicious of " +
                                                "${result.report.engines} engines"
                                        }
                                    VirusTotal.Result.Unknown -> "VirusTotal has never seen this file"
                                    is VirusTotal.Result.Failed -> result.message
                                }
                            }
                        },
                    )
                    vtLine?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (it.startsWith("Clean")) {
                                Exp.colors.success
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FactRow(label: String, value: String) {
    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
