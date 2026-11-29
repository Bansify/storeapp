package com.bansify.store.ui.expressive.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.store.core.AppGraph
import com.bansify.store.core.Format
import com.bansify.store.data.install.InstallMethod
import com.bansify.store.data.model.StoreApp
import com.bansify.store.data.repoman.ExtraRepo
import com.bansify.store.ui.expressive.components.AppRow
import com.bansify.store.ui.expressive.components.EmptyState
import com.bansify.store.ui.expressive.components.ExpButton
import com.bansify.store.ui.expressive.components.ExpButtonStyle
import com.bansify.store.ui.expressive.components.ExpCard
import com.bansify.store.ui.expressive.components.ExpIconButton
import com.bansify.store.ui.expressive.components.SectionHeader
import com.bansify.store.ui.expressive.components.SourceBadge
import com.bansify.store.ui.expressive.components.StatPill
import com.bansify.store.ui.expressive.theme.ExpShapes
import kotlinx.coroutines.launch

/**
 * Repositories — third-party F-Droid-compatible indexes the user adds.
 *
 * The two built-in shelves stay untouched; this screen adds repos by URL
 * (Guardian Project, Molly, Briar, microG…), reads each one's index-v1.jar and
 * installs straight from the repository that publishes the APK.
 */
@Composable
fun RepositoriesScreen(
    onBack: () -> Unit,
    onInstall: (StoreApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val repoManager = AppGraph.repos
    val repos by repoManager.repos.collectAsStateWithLifecycle()
    val catalog by repoManager.catalog.collectAsStateWithLifecycle()
    val busy by repoManager.busy.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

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
                Text("Repositories", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Any index that speaks the F-Droid format",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (repos.isNotEmpty()) {
                ExpIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Refresh all",
                    onClick = { scope.launch { repoManager.refreshAll() } },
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
            label = { Text("Repository URL") },
            placeholder = { Text("https://molly.im/fdroid/repo") },
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExpButton(
                text = if (busy) "Reading index…" else "Add repository",
                enabled = !busy,
                modifier = Modifier.weight(1f),
                onClick = {
                    if (input.isNotBlank()) {
                        message = null
                        scope.launch {
                            repoManager.add(input)
                                .onSuccess {
                                    input = ""
                                    message = "Added ${it.name} · ${it.appCount} apps"
                                }
                                .onFailure { message = it.message }
                        }
                    }
                },
            )
            if (busy) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        }

        message?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }

        if (repos.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Storage,
                title = "No extra repositories",
                message = "F-Droid and IzzyOnDroid are always on. Add more indexes here — " +
                    "Guardian Project, Molly, Briar, microG — and their apps appear below.",
            )
            return@Column
        }

        LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
            item { SectionHeader(title = "Your repositories", subtitle = "${repos.size} added") }
            items(repos, key = { it.id }) { repo ->
                RepoRow(
                    repo = repo,
                    onRefresh = { scope.launch { repoManager.refresh(repo.id) } },
                    onRemove = { scope.launch { repoManager.remove(repo.id) } },
                )
            }
            val apps = catalog.apps
            if (apps.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Apps from your repositories",
                        subtitle = "${apps.size} listings",
                    )
                }
                items(apps.take(120), key = { it.id }) { app ->
                    AppRow(
                        app = app,
                        modifier = Modifier.padding(horizontal = 10.dp),
                        release = catalog.releases.firstOrNull { it.appId == app.id },
                        onClick = { onInstall(app) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RepoRow(
    repo: ExtraRepo,
    onRefresh: () -> Unit,
    onRemove: () -> Unit,
) {
    ExpCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        shape = ExpShapes.tile,
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = repo.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = repo.repoUrl.removePrefix("https://"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatPill(text = "${repo.appCount} apps")
                    if (repo.lastChecked > 0) {
                        StatPill(text = Format.relative(repo.lastChecked))
                    }
                }
                repo.error?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            ExpIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Refresh",
                onClick = onRefresh,
            )
            ExpIconButton(
                icon = Icons.Rounded.Delete,
                contentDescription = "Remove",
                onClick = onRemove,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
