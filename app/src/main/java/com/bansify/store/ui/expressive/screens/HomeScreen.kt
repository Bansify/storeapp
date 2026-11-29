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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.store.core.Format
import com.bansify.store.data.model.StoreApp
import com.bansify.store.data.model.StoreCategory
import com.bansify.store.ui.CatalogBundle
import com.bansify.store.ui.StoreViewModel
import com.bansify.store.ui.UiState
import com.bansify.store.ui.expressive.components.AppRow
import com.bansify.store.ui.expressive.components.AppTile
import com.bansify.store.ui.expressive.components.CategoryTile
import com.bansify.store.ui.expressive.components.EmptyState
import com.bansify.store.ui.expressive.components.ErrorState
import com.bansify.store.ui.expressive.components.ExpCard
import com.bansify.store.ui.expressive.components.ExpChip
import com.bansify.store.ui.expressive.components.ExpressiveTopBar
import com.bansify.store.ui.expressive.components.HeroCard
import com.bansify.store.ui.expressive.components.IconBubble
import com.bansify.store.ui.expressive.components.RefreshStrip
import com.bansify.store.ui.expressive.components.SectionHeader
import com.bansify.store.ui.expressive.components.ShimmerBox
import com.bansify.store.ui.expressive.components.SourceBadge
import com.bansify.store.ui.expressive.theme.Exp
import com.bansify.store.ui.expressive.theme.ExpShapes

@Composable
fun HomeScreen(
    vm: StoreViewModel,
    installedPackages: Map<String, Long>,
    onOpenApp: (StoreApp) -> Unit,
    onSearch: () -> Unit,
    onAccount: () -> Unit,
    onSeeAll: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenUpdates: () -> Unit,
    recentlyViewed: List<String>,
    avatarUrl: String?,
    avatarInitial: String,
    modifier: Modifier = Modifier,
) {
    val home by vm.home.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val fdroid by vm.fdroid.collectAsStateWithLifecycle()
    val known by vm.knownApps.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            ExpressiveTopBar(
                title = "Bansify Store",
                subtitle = com.bansify.store.ui.NetworkStatus.networkLabel(),
                onSearch = onSearch,
                onAccount = onAccount,
                avatarUrl = avatarUrl,
                avatarInitial = avatarInitial,
            )
        }

        when (val state = home) {
            is UiState.Loading -> {
                item { RefreshStrip() }
                item { HomeSkeleton() }
            }
            is UiState.Failed -> item {
                ErrorState(message = state.message, onRetry = { vm.refreshHome() })
            }
            is UiState.Ready -> {
                val bundle = state.value
                val featured = bundle.apps.filter { !it.featured.isNullOrBlank() }
                    .ifEmpty { bundle.apps.take(6) }

                if (featured.isNotEmpty()) {
                    item {
                        HeroCarousel(
                            apps = featured,
                            installed = installedPackages,
                            onOpenApp = onOpenApp,
                        )
                    }
                }

                item { Spacer(Modifier.height(8.dp)) }

                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            listOf(
                                "Top free" to "top-free",
                                "Trending" to "trending",
                                "New & updated" to "new",
                                "Open source" to "open-source",
                                "Games" to "games",
                            ),
                        ) { (label, key) ->
                            ExpChip(
                                label = label,
                                selected = false,
                                onClick = { onSeeAll(key) },
                            )
                        }
                    }
                }

                if (bundle.apps.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Fresh in the store",
                            subtitle = "${bundle.apps.size} listings live right now",
                            actionLabel = "See all",
                            onAction = { onSeeAll("all") },
                        )
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(bundle.apps.take(12), key = { it.id }) { app ->
                                AppTile(
                                    app = app,
                                    modifier = Modifier.width(148.dp),
                                    installed = installedPackages.containsKey(app.packageName),
                                    onClick = { onOpenApp(app) },
                                )
                            }
                        }
                    }
                }

                val topFree = bundle.apps
                    .filter { !it.isGame }
                    .sortedByDescending { it.downloadsCount }
                    .take(6)
                if (topFree.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Most downloaded",
                            subtitle = "What everyone else installed",
                            actionLabel = "Charts",
                            onAction = { onSeeAll("charts") },
                        )
                    }
                    items(topFree, key = { "top-${it.id}" }) { app ->
                        AppRow(
                            app = app,
                            modifier = Modifier.padding(horizontal = 10.dp),
                            installed = installedPackages.containsKey(app.packageName),
                            release = vm.releaseFor(app),
                            onClick = { onOpenApp(app) },
                        )
                    }
                }
            }
        }

        val cats = (categories as? UiState.Ready<List<StoreCategory>>)?.value.orEmpty()
        if (cats.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Browse by category",
                    subtitle = "Find your corner of the store",
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(cats, key = { it.slug }) { category ->
                        CategoryTile(
                            category = category,
                            modifier = Modifier.width(124.dp),
                            onClick = { onOpenCategory(category.slug) },
                        )
                    }
                }
            }
        }

        val fdroidApps = fdroid.apps
        if (fdroidApps.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Open source · F-Droid",
                    subtitle = "Straight from the F-Droid index",
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(fdroidApps.take(12), key = { "fd-${it.id}" }) { app ->
                        AppTile(
                            app = app,
                            modifier = Modifier.width(148.dp),
                            installed = installedPackages.containsKey(app.packageName),
                            onClick = { onOpenApp(app) },
                        )
                    }
                }
            }
        }

        val updateCount = installedPackages.keys.count { pkg ->
            val app = known.values.firstOrNull { it.packageName == pkg }
            val latest = app?.let { vm.releaseFor(it) }
            val current = installedPackages[pkg] ?: 0L
            latest != null && latest.versionCode > current
        }
        if (updateCount > 0) {
            item {
                ExpCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .clip(ExpShapes.card)
                        .clickable(onClick = onOpenUpdates),
                    shape = ExpShapes.card,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBubble(
                            icon = Icons.Rounded.Update,
                            size = 42.dp,
                            shape = ExpShapes.blob,
                            background = MaterialTheme.colorScheme.surface,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "$updateCount update${if (updateCount == 1) "" else "s"} ready",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "Newer builds are live in the catalogue",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Icon(
                            Icons.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }

        val recent = recentlyViewed.mapNotNull { id -> known[id] }
        if (recent.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Pick up where you left off",
                    subtitle = "Recently opened",
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(recent.take(10), key = { "rv-${it.id}" }) { app ->
                        AppTile(
                            app = app,
                            modifier = Modifier.width(148.dp),
                            installed = installedPackages.containsKey(app.packageName),
                            onClick = { onOpenApp(app) },
                        )
                    }
                }
            }
        }

        item { StoreFooter() }
    }
}

@Composable
private fun HeroCarousel(
    apps: List<StoreApp>,
    installed: Map<String, Long>,
    onOpenApp: (StoreApp) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { apps.size })
    Column {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 12.dp,
        ) { page ->
            val app = apps[page]
            HeroCard(
                app = app,
                modifier = Modifier.fillMaxWidth(),
                label = if (installed.containsKey(app.packageName)) "Installed" else "Featured",
                onClick = { onOpenApp(app) },
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(apps.size) { index ->
                val active = index == pagerState.currentPage
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .width(if (active) 22.dp else 7.dp)
                        .height(7.dp)
                        .clip(ExpShapes.pill)
                        .background(
                            if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                )
            }
        }
    }
}

@Composable
private fun HomeSkeleton() {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
        ShimmerBox(Modifier.fillMaxWidth().height(178.dp), shape = ExpShapes.card)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) {
                ShimmerBox(Modifier.width(148.dp).height(180.dp), shape = ExpShapes.card)
            }
        }
        Spacer(Modifier.height(20.dp))
        repeat(4) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShimmerBox(Modifier.size(54.dp))
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    ShimmerBox(Modifier.fillMaxWidth(0.55f).height(14.dp))
                    Spacer(Modifier.height(6.dp))
                    ShimmerBox(Modifier.fillMaxWidth(0.35f).height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun StoreFooter() {
    ExpCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        shape = ExpShapes.card,
        color = Exp.colors.accentGlow,
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Bansify Store",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.width(8.dp))
                SourceBadge("Made in India")
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Open-source apps, F-Droid listings and developer uploads — " +
                    "reviewed by hand, served from Cloudflare's edge.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(
                    Icons.Rounded.Extension,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Managed by Gothwad Tech",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
