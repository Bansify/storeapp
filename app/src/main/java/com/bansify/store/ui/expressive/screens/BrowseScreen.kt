package com.bansify.store.ui.expressive.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bansify.store.data.model.StoreApp
import com.bansify.store.data.model.StoreCategory
import com.bansify.store.data.model.StoreRelease
import com.bansify.store.data.settings.ListingLayout
import com.bansify.store.ui.CatalogBundle
import com.bansify.store.ui.UiState
import com.bansify.store.ui.expressive.components.AppRow
import com.bansify.store.ui.expressive.components.AppTile
import com.bansify.store.ui.expressive.components.EmptyState
import com.bansify.store.ui.expressive.components.ErrorState
import com.bansify.store.ui.expressive.components.ExpChip
import com.bansify.store.ui.expressive.components.ExpIconButton
import com.bansify.store.ui.expressive.components.ExpSegmented
import com.bansify.store.ui.expressive.components.ExpressiveTopBar
import com.bansify.store.ui.expressive.components.ShimmerBox

/**
 * One listing screen for Apps, Bansify, Games, charts and category pages.
 * The caller decides which catalogue flow feeds it; this composable only
 * renders state, filters and layout.
 */
@Composable
fun BrowseScreen(
    title: String,
    state: UiState<CatalogBundle>,
    installedPackages: Map<String, Long>,
    layout: ListingLayout,
    onToggleLayout: () -> Unit,
    onOpenApp: (StoreApp) -> Unit,
    onSearch: () -> Unit,
    onAccount: () -> Unit,
    onRetry: () -> Unit,
    avatarUrl: String?,
    avatarInitial: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    categories: List<StoreCategory> = emptyList(),
    selectedCategory: String? = null,
    onSelectCategory: (String?) -> Unit = {},
    releaseFor: (StoreApp) -> StoreRelease? = { null },
) {
    Column(modifier.fillMaxWidth()) {
        ExpressiveTopBar(
            title = title,
            subtitle = subtitle,
            onSearch = onSearch,
            onAccount = onAccount,
            avatarUrl = avatarUrl,
            avatarInitial = avatarInitial,
            trailing = {
                ExpIconButton(
                    icon = if (layout == ListingLayout.Grid) {
                        Icons.AutoMirrored.Rounded.ViewList
                    } else {
                        Icons.Rounded.GridView
                    },
                    contentDescription = "Change layout",
                    onClick = onToggleLayout,
                )
            },
        )

        if (categories.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    ExpChip(
                        label = "All",
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                    )
                }
                items(categories, key = { it.slug }) { category ->
                    ExpChip(
                        label = category.name,
                        selected = selectedCategory == category.slug,
                        onClick = { onSelectCategory(category.slug) },
                    )
                }
            }
        }

        when (state) {
            is UiState.Loading -> BrowseSkeleton(layout)
            is UiState.Failed -> ErrorState(message = state.message, onRetry = onRetry)
            is UiState.Ready -> {
                val apps = state.value.apps
                if (apps.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Inbox,
                        title = "Nothing here yet",
                        message = "No listings match this filter right now. " +
                            "New apps land after a manual review, usually within a day.",
                    )
                } else if (layout == ListingLayout.Grid) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(132.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 130.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(apps, key = { it.id }) { app ->
                            AppTile(
                                app = app,
                                installed = installedPackages.containsKey(app.packageName),
                                onClick = { onOpenApp(app) },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 6.dp, bottom = 130.dp),
                    ) {
                        items(apps, key = { it.id }) { app ->
                            AppRow(
                                app = app,
                                modifier = Modifier.padding(horizontal = 10.dp),
                                installed = installedPackages.containsKey(app.packageName),
                                release = releaseFor(app),
                                onClick = { onOpenApp(app) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseSkeleton(layout: ListingLayout) {
    if (layout == ListingLayout.Grid) {
        Column(Modifier.padding(16.dp)) {
            repeat(4) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(3) {
                        ShimmerBox(Modifier.weight(1f).height(178.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    } else {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            repeat(8) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ShimmerBox(Modifier.size(54.dp))
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        ShimmerBox(Modifier.fillMaxWidth(0.5f).height(14.dp))
                        Spacer(Modifier.height(6.dp))
                        ShimmerBox(Modifier.fillMaxWidth(0.3f).height(10.dp))
                    }
                }
            }
        }
    }
}
