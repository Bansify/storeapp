package com.bansify.store.ui.expressive.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.store.core.AppGraph
import com.bansify.store.core.Format
import com.bansify.store.data.orbit.OrbitSource
import com.bansify.store.ui.expressive.components.EmptyState
import com.bansify.store.ui.expressive.components.ExpButton
import com.bansify.store.ui.expressive.components.ExpButtonStyle
import com.bansify.store.ui.expressive.components.ExpCard
import com.bansify.store.ui.expressive.components.ExpChip
import com.bansify.store.ui.expressive.components.ExpIconButton
import com.bansify.store.ui.expressive.components.SectionHeader
import com.bansify.store.ui.expressive.components.SourceBadge
import com.bansify.store.ui.expressive.components.StatPill
import com.bansify.store.ui.expressive.theme.ExpShapes
import kotlinx.coroutines.launch

/**
 * Orbit — follow an app from the page it is published on.
 *
 * Paste a GitHub, GitLab or Codeberg repository, or a direct .apk link. Orbit
 * reads that project's own releases and hands the newest APK to the normal
 * download + install pipeline; nothing is proxied through Bansify.
 */
@Composable
fun OrbitScreen(
    onBack: () -> Unit,
    onInstall: (OrbitSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    val orbit = AppGraph.orbit
    val sources by orbit.sources.collectAsStateWithLifecycle()
    val busy by orbit.busy.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var importOpen by remember { mutableStateOf(false) }

    if (importOpen) {
        ObtainiumImportDialog(
            onDismiss = { importOpen = false },
            onImport = { json ->
                importOpen = false
                scope.launch {
                    orbit.importObtainium(json)
                        .onSuccess { (added, skipped) ->
                            message = "Imported $added sources" +
                                if (skipped > 0) " · skipped $skipped" else ""
                        }
                        .onFailure { message = it.message }
                }
            },
        )
    }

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
                onClick = onBack,
            )
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text("Orbit", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Follow any app from its own releases",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (sources.isNotEmpty()) {
                ExpIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Check every source",
                    onClick = { scope.launch { orbit.refreshAll() } },
                )
            }
        }

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            label = { Text("Repository or .apk link") },
            placeholder = { Text("github.com/owner/repo") },
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExpButton(
                text = if (busy) "Reading…" else "Add to Orbit",
                onClick = {
                    if (input.isNotBlank()) {
                        message = null
                        scope.launch {
                            orbit.add(input)
                                .onSuccess {
                                    input = ""
                                    message = "Added ${it.displayName}"
                                }
                                .onFailure { message = it.message }
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.weight(1f),
            )
            if (busy) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpChip(
                label = "Import from Obtainium",
                selected = false,
                onClick = { importOpen = true },
            )
        }

        message?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }

        if (sources.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.TravelExplore,
                title = "Nothing in Orbit yet",
                message = "Paste a repository and Orbit will follow its releases. " +
                    "GitHub, GitLab and Codeberg work out of the box, and a direct .apk " +
                    "link is kept as-is.",
            )
            return@Column
        }

        LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
            item { SectionHeader(title = "Following", subtitle = "${sources.size} sources") }
            items(sources, key = { it.id }) { source ->
                OrbitRow(
                    source = source,
                    onRefresh = { scope.launch { orbit.refresh(source.id) } },
                    onInstall = { onInstall(source) },
                    onRemove = { scope.launch { orbit.remove(source.id) } },
                    onChannel = { channel ->
                        scope.launch { orbit.setChannel(source.id, channel) }
                    },
                )
            }
        }
    }
}

@Composable
private fun OrbitRow(
    source: OrbitSource,
    onRefresh: () -> Unit,
    onInstall: () -> Unit,
    onRemove: () -> Unit,
    onChannel: (String) -> Unit,
) {
    ExpCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        shape = ExpShapes.card,
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(ExpShapes.squircleSmall)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = Format.initials(source.displayName),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = source.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = source.url.removePrefix("https://"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ExpIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Check for updates",
                    onClick = onRefresh,
                )
                ExpIconButton(
                    icon = Icons.Rounded.Delete,
                    contentDescription = "Remove",
                    onClick = onRemove,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SourceBadge(source.host)
                Spacer(Modifier.width(6.dp))
                StatPill(text = source.latestVersion.ifBlank { "not checked" })
                if (source.latestSize > 0) {
                    Spacer(Modifier.width(6.dp))
                    StatPill(text = Format.bytes(source.latestSize))
                }
            }

            if (!source.isDirect) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpChip(
                        label = "Stable",
                        selected = !source.isBeta,
                        onClick = { onChannel(OrbitSource.CHANNEL_STABLE) },
                    )
                    ExpChip(
                        label = "Beta",
                        selected = source.isBeta,
                        onClick = { onChannel(OrbitSource.CHANNEL_BETA) },
                    )
                }
            }

            source.error?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (source.hasRelease) {
                Spacer(Modifier.height(10.dp))
                ExpButton(
                    text = if (source.isDirect) "Download & install" else "Install ${source.latestVersion}",
                    onClick = onInstall,
                    icon = Icons.Rounded.Download,
                    style = ExpButtonStyle.Tonal,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ObtainiumImportDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Import from Obtainium") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "In Obtainium: Settings → Export. Paste the JSON here — every " +
                        "GitHub, GitLab or Codeberg source it finds is added to Orbit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(16.dp),
                    label = { Text("Obtainium export JSON") },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (text.isNotBlank()) onImport(text) },
                enabled = text.isNotBlank(),
            ) { Text("Import") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
