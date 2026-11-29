package com.bansify.store.ui.expressive.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.store.data.model.StoreApp
import com.bansify.store.ui.StoreViewModel
import com.bansify.store.ui.UiState
import com.bansify.store.ui.expressive.components.AppRow
import com.bansify.store.ui.expressive.components.EmptyState
import com.bansify.store.ui.expressive.components.ExpChip
import com.bansify.store.ui.expressive.components.ExpIconButton
import com.bansify.store.ui.expressive.components.ShimmerBox

@Composable
fun SearchScreen(
    vm: StoreViewModel,
    installedPackages: Map<String, Long>,
    history: List<String>,
    onOpenApp: (StoreApp) -> Unit,
    onBack: () -> Unit,
    onRemember: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { focus.requestFocus() }

    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 14.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExpIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
            )
            Spacer(Modifier.width(4.dp))
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    vm.search(it)
                },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus),
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                placeholder = { Text("Search apps, games, packages") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        ExpIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            onClick = {
                                query = ""
                                vm.search("")
                            },
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    if (query.isNotBlank()) onRemember(query.trim())
                }),
            )
        }

        if (query.isBlank()) {
            if (history.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Recent searches",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onClearHistory)
                            .padding(6.dp),
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(history) { term ->
                        ExpChip(
                            label = term,
                            selected = false,
                            onClick = {
                                query = term
                                vm.search(term)
                            },
                        )
                    }
                }
            }
            EmptyState(
                icon = Icons.Rounded.Search,
                title = "Find anything",
                message = "Search the Bansify Store catalogue and the merged F-Droid index " +
                    "in one place. Package names work too.",
                shape = com.bansify.store.ui.expressive.theme.ExpShapes.squircle,
            )
            return@Column
        }

        when (val state = results) {
            is UiState.Loading -> Column(Modifier.padding(20.dp)) {
                repeat(5) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ShimmerBox(Modifier.height(54.dp).width(54.dp))
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            ShimmerBox(Modifier.fillMaxWidth(0.5f).height(14.dp))
                            Spacer(Modifier.height(6.dp))
                            ShimmerBox(Modifier.fillMaxWidth(0.3f).height(10.dp))
                        }
                    }
                }
            }
            is UiState.Failed -> EmptyState(
                icon = Icons.Rounded.Search,
                title = "Search failed",
                message = state.message,
            )
            is UiState.Ready -> {
                val apps = state.value.apps
                if (apps.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = "No matches",
                        message = "Nothing found for \"$query\". Try a shorter word or the package name.",
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                        items(apps, key = { it.id }) { app ->
                            AppRow(
                                app = app,
                                modifier = Modifier.padding(horizontal = 10.dp),
                                installed = installedPackages.containsKey(app.packageName),
                                release = vm.releaseFor(app),
                                onClick = {
                                    onRemember(query.trim())
                                    onOpenApp(app)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
