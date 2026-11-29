package com.bansify.store.ui.expressive.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.store.core.AppGraph
import com.bansify.store.core.Format
import com.bansify.store.data.download.DownloadTask
import com.bansify.store.data.install.InstallMethod
import com.bansify.store.data.install.InstallerAvailability
import com.bansify.store.data.model.StoreApp
import com.bansify.store.ui.expressive.components.ExpCard
import com.bansify.store.ui.expressive.components.SheetHeader
import com.bansify.store.ui.expressive.components.StatPill
import com.bansify.store.ui.expressive.theme.Exp
import com.bansify.store.ui.expressive.theme.ExpShapes

/**
 * The single install chooser. It is opened from the detail page, the download
 * card and the download notification, so every entry point shows the same
 * method list and the same capability warnings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallSheet(
    app: StoreApp?,
    task: DownloadTask?,
    versionLabel: String,
    sizeLabel: String,
    onPick: (InstallMethod) -> Unit,
    onDismiss: () -> Unit,
) {
    val capabilities by AppGraph.installer.capabilities.collectAsStateWithLifecycle()
    val settings by AppGraph.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selected = settings?.installMethod ?: InstallMethod.Session

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = ExpShapes.sheet,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
        ) {
            SheetHeader(
                title = "Install ${app?.name ?: task?.appName ?: "app"}",
                subtitle = listOfNotNull(
                    versionLabel.takeIf { it.isNotBlank() },
                    sizeLabel.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
            )

            Row(
                Modifier.padding(horizontal = 22.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatPill(
                    text = if (task != null) "Downloaded file" else "From Bansify Store",
                    icon = Icons.Rounded.Security,
                )
                StatPill(text = capabilities.healthSummary().take(26))
            }

            Spacer(Modifier.height(10.dp))

            InstallMethod.selectable.forEach { method ->
                val availability = capabilities.statusOf(method)
                val enabled = availability == InstallerAvailability.Available ||
                    availability == InstallerAvailability.NeedsPermission
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(ExpShapes.tile)
                        .clickable(enabled = enabled) { onPick(method) }
                        .background(
                            if (method == selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(ExpShapes.pill)
                            .background(
                                when (availability) {
                                    InstallerAvailability.Available -> Exp.colors.success
                                    InstallerAvailability.NeedsPermission -> Exp.colors.warning
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (method == selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = method.displayName(),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = when (availability) {
                                InstallerAvailability.Available -> method.blurb
                                InstallerAvailability.NeedsPermission -> "One-time setup required"
                                InstallerAvailability.NotInstalled -> "Not installed on this device"
                                InstallerAvailability.Unavailable -> "Unavailable right now"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            ExpCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = "Checks before install",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append("SHA-256 verification ")
                            append(if (settings?.verifyChecksum == true) "on" else "off")
                            append(" · minimum Android check · ")
                            append(
                                if (settings?.autoInstallAfterDownload == true) {
                                    "auto-install after download"
                                } else {
                                    "confirm before install"
                                },
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (task != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "File: ${task.fileName} · ${Format.bytes(task.totalBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
