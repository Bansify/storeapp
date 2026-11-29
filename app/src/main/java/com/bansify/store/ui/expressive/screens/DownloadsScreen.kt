package com.bansify.store.ui.expressive.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.store.core.AppGraph
import com.bansify.store.core.Format
import com.bansify.store.data.download.DownloadStatus
import com.bansify.store.data.download.DownloadTask
import com.bansify.store.data.download.isActive
import com.bansify.store.data.download.isFinished
import com.bansify.store.data.download.progress
import com.bansify.store.data.download.sizeLabel
import com.bansify.store.ui.expressive.components.EmptyState
import com.bansify.store.ui.expressive.components.ExpButton
import com.bansify.store.ui.expressive.components.ExpButtonStyle
import com.bansify.store.ui.expressive.components.ExpCard
import com.bansify.store.ui.expressive.components.ExpIconButton
import com.bansify.store.ui.expressive.components.SectionHeader
import com.bansify.store.ui.expressive.components.WavyProgress
import com.bansify.store.ui.expressive.components.WavyRing
import com.bansify.store.ui.expressive.theme.Exp
import com.bansify.store.ui.expressive.theme.ExpShapes
import kotlinx.coroutines.launch

@Composable
fun DownloadsScreen(
    onBack: () -> Unit,
    onInstallTask: (DownloadTask) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tasks by AppGraph.downloads.tasks.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val active = tasks.filter { it.isActive || it.status == DownloadStatus.PAUSED }
    val finished = tasks.filter { it.isFinished || it.status == DownloadStatus.FAILED }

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
                Text("Downloads", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${Format.bytes(AppGraph.downloader.usedBytes())} on disk",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (finished.isNotEmpty()) {
                ExpIconButton(
                    icon = Icons.Rounded.Delete,
                    contentDescription = "Clear finished",
                    onClick = { scope.launch { AppGraph.downloader.clearFinished() } },
                )
            }
        }

        if (tasks.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Download,
                title = "No downloads yet",
                message = "Anything you install from Bansify Store shows up here with " +
                    "resume, retry and checksum verification.",
            )
            return@Column
        }

        LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
            if (active.isNotEmpty()) {
                item { SectionHeader(title = "In progress", subtitle = "${active.size} jobs") }
                items(active, key = { it.id }) { task ->
                    ActiveDownloadCard(
                        task = task,
                        onInstall = { onInstallTask(task) },
                    )
                }
            }
            if (finished.isNotEmpty()) {
                item { SectionHeader(title = "Finished") }
                items(finished, key = { "f-${it.id}" }) { task ->
                    FinishedDownloadCard(
                        task = task,
                        onInstall = { onInstallTask(task) },
                        onRemove = { scope.launch { AppGraph.downloader.remove(task.id) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveDownloadCard(task: DownloadTask, onInstall: () -> Unit) {
    ExpCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        shape = ExpShapes.card,
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WavyRing(
                progress = task.progress,
                size = 46.dp,
                center = {
                    Text(
                        text = "${(task.progress * 100).toInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = task.appName.ifBlank { task.fileName },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${task.versionName} · ${task.sizeLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                WavyProgress(progress = task.progress, height = 8.dp)
            }
            Spacer(Modifier.width(10.dp))
            when (task.status) {
                DownloadStatus.RUNNING, DownloadStatus.QUEUED -> ExpIconButton(
                    icon = Icons.Rounded.Pause,
                    contentDescription = "Pause",
                    onClick = { AppGraph.downloader.pause(task.id) },
                )
                DownloadStatus.PAUSED -> ExpIconButton(
                    icon = Icons.Rounded.PlayArrow,
                    contentDescription = "Resume",
                    onClick = { AppGraph.downloader.resume(task.id) },
                    filled = true,
                )
                else -> ExpIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Retry",
                    onClick = { AppGraph.downloader.retry(task.id) },
                )
            }
            ExpIconButton(
                icon = Icons.Rounded.Cancel,
                contentDescription = "Cancel",
                onClick = { AppGraph.downloader.cancel(task.id) },
            )
        }
    }
}

@Composable
private fun FinishedDownloadCard(
    task: DownloadTask,
    onInstall: () -> Unit,
    onRemove: () -> Unit,
) {
    val ok = task.status == DownloadStatus.COMPLETED || task.status == DownloadStatus.INSTALLED
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(ExpShapes.tile)
            .clickable { if (ok) onInstall() }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(ExpShapes.squircleSmall)
                .background(
                    if (ok) MaterialTheme.colorScheme.primaryContainer else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (ok) Icons.Rounded.Download else Icons.Rounded.Cancel,
                contentDescription = null,
                tint = if (ok) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                },
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = task.appName.ifBlank { task.fileName },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = when (task.status) {
                    DownloadStatus.INSTALLED -> "Installed · ${task.versionName}"
                    DownloadStatus.COMPLETED -> "Ready to install · ${task.sizeLabel}"
                    else -> task.error ?: "Failed"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (ok) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (ok && task.status != DownloadStatus.INSTALLED) {
            ExpButton(
                text = "Install",
                onClick = onInstall,
                style = ExpButtonStyle.Tonal,
            )
            Spacer(Modifier.width(4.dp))
        }
        ExpIconButton(
            icon = Icons.Rounded.Delete,
            contentDescription = "Remove",
            onClick = onRemove,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
