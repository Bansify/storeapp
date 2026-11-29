package com.bansify.store.ui.expressive.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.store.core.Format
import com.bansify.store.data.install.InstallPhase
import com.bansify.store.data.model.AppDetailResponse
import com.bansify.store.data.model.StoreApp
import com.bansify.store.data.model.StoreRelease
import com.bansify.store.data.model.StoreReview
import com.bansify.store.ui.StoreViewModel
import com.bansify.store.ui.UiState
import com.bansify.store.ui.expressive.components.AppRow
import com.bansify.store.ui.expressive.components.ErrorState
import com.bansify.store.ui.expressive.components.ExpButton
import com.bansify.store.ui.expressive.components.ExpButtonStyle
import com.bansify.store.ui.expressive.components.ExpCard
import com.bansify.store.ui.expressive.components.ExpIconButton
import com.bansify.store.ui.expressive.components.IconBubble
import com.bansify.store.ui.expressive.components.RatingLine
import com.bansify.store.ui.expressive.components.RatingStars
import com.bansify.store.ui.expressive.components.ScreenshotStrip
import com.bansify.store.ui.expressive.components.SectionHeader
import com.bansify.store.ui.expressive.components.ShimmerBox
import com.bansify.store.ui.expressive.components.SoftDivider
import com.bansify.store.ui.expressive.components.SourceBadge
import com.bansify.store.ui.expressive.components.StatPill
import com.bansify.store.ui.expressive.components.WavyProgress
import com.bansify.store.ui.expressive.components.parseHexColor
import com.bansify.store.ui.expressive.theme.Exp
import com.bansify.store.ui.expressive.theme.ExpShapes

@Composable
fun DetailScreen(
    vm: StoreViewModel,
    appId: String,
    installedPackages: Map<String, Long>,
    wishlisted: Boolean,
    onBack: () -> Unit,
    onInstall: (StoreApp) -> Unit,
    onOpenApp: (StoreApp) -> Unit,
    onToggleWishlist: (StoreApp) -> Unit,
    onWriteReview: (StoreApp, Int, String) -> Unit,
    onReport: (StoreApp) -> Unit,
    onShare: (StoreApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val detail by vm.detail.collectAsStateWithLifecycle()
    val phases by vm.installPhases.collectAsStateWithLifecycle()
    val known by vm.knownApps.collectAsStateWithLifecycle()

    Box(modifier.fillMaxSize()) {
        when (val state = detail) {
            is UiState.Loading -> DetailSkeleton()
            is UiState.Failed -> ErrorState(
                message = state.message,
                onRetry = { vm.retryDetail(appId) },
            )
            is UiState.Ready -> DetailContent(
                response = state.value,
                related = known.values
                    .filter { it.id != state.value.app.id && it.category == state.value.app.category }
                    .take(4),
                installed = installedPackages.containsKey(state.value.app.packageName),
                wishlisted = wishlisted,
                phase = phases[state.value.app.id] ?: InstallPhase.Idle,
                onBack = onBack,
                onInstall = onInstall,
                onOpenApp = onOpenApp,
                onToggleWishlist = onToggleWishlist,
                onWriteReview = onWriteReview,
                onReport = onReport,
                onShare = onShare,
            )
        }
    }
}

@Composable
private fun DetailContent(
    response: AppDetailResponse,
    related: List<StoreApp>,
    installed: Boolean,
    wishlisted: Boolean,
    phase: InstallPhase,
    onBack: () -> Unit,
    onInstall: (StoreApp) -> Unit,
    onOpenApp: (StoreApp) -> Unit,
    onToggleWishlist: (StoreApp) -> Unit,
    onWriteReview: (StoreApp, Int, String) -> Unit,
    onReport: (StoreApp) -> Unit,
    onShare: (StoreApp) -> Unit,
) {
    val app = response.app
    val release = response.liveRelease ?: response.releases.firstOrNull()
    var aboutExpanded by remember { mutableStateOf(false) }
    var reviewOpen by remember { mutableStateOf(false) }
    val tint = parseHexColor(app.iconColor)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 40.dp),
    ) {
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                tint.copy(alpha = 0.32f),
                                MaterialTheme.colorScheme.background,
                            ),
                        ),
                    ),
            ) {
                Column {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExpIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack,
                        )
                        Spacer(Modifier.weight(1f))
                        ExpIconButton(
                            icon = if (wishlisted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Wishlist",
                            onClick = { onToggleWishlist(app) },
                            tint = if (wishlisted) MaterialTheme.colorScheme.primary else null,
                        )
                        ExpIconButton(
                            icon = Icons.Rounded.Share,
                            contentDescription = "Share",
                            onClick = { onShare(app) },
                        )
                    }
                    Row(
                        Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(86.dp)
                                .clip(ExpShapes.squircle)
                                .background(tint.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            coil.compose.AsyncImage(
                                model = app.iconUrl,
                                contentDescription = app.name,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(ExpShapes.squircle),
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = app.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (app.developerVerified == true) {
                                    Spacer(Modifier.width(5.dp))
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = app.developerName.ifBlank { "Independent developer" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RatingLine(app.ratingAvg, app.ratingCount)
                                Spacer(Modifier.width(8.dp))
                                StatPill(text = Format.installs(app.downloadsCount))
                                if (app.source.isNotBlank()) {
                                    Spacer(Modifier.width(6.dp))
                                    SourceBadge(app.source)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(6.dp)) }

        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                when (phase) {
                    is InstallPhase.Installing -> {
                        Column {
                            Text(
                                text = phase.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(8.dp))
                            WavyProgress(progress = phase.progress, height = 12.dp)
                        }
                    }
                    is InstallPhase.Preparing -> WavyProgress(progress = 0.25f, height = 12.dp)
                    else -> Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpButton(
                            text = when {
                                installed -> "Installed"
                                phase is InstallPhase.Completed -> "Installed"
                                else -> "Install"
                            },
                            onClick = { onInstall(app) },
                            icon = if (installed) Icons.Rounded.Check else Icons.Rounded.Download,
                            style = if (installed) ExpButtonStyle.Tonal else ExpButtonStyle.Filled,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(10.dp))
                        if (release != null) {
                            StatPill(
                                text = "${release.versionName.ifBlank { "latest" }} · " +
                                    Format.bytes(release.apkSizeBytes),
                            )
                        }
                    }
                }
            }
        }

        if (response.screenshots.isNotEmpty()) {
            item { Spacer(Modifier.height(20.dp)) }
            item { SectionHeader(title = "Screenshots") }
            item { ScreenshotStrip(urls = response.screenshots) }
        }

        item { Spacer(Modifier.height(18.dp)) }
        item { SectionHeader(title = "About this app") }
        item {
            Column(
                Modifier
                    .padding(horizontal = 20.dp)
                    .animateContentSize(),
            ) {
                Text(
                    text = app.fullDesc.ifBlank { app.shortDesc },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (aboutExpanded) Int.MAX_VALUE else 5,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (aboutExpanded) "Show less" else "Read more",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(ExpShapes.pill)
                        .clickable { aboutExpanded = !aboutExpanded }
                        .padding(vertical = 4.dp),
                )
            }
        }

        if (app.tags.isNotEmpty()) {
            item {
                Row(
                    Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    app.tags.take(4).forEach { tag -> StatPill(text = "#$tag") }
                }
            }
        }

        if (release != null && release.changelog.isNotBlank()) {
            item { SectionHeader(title = "What's new", subtitle = release.versionName) }
            item {
                ExpCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = ExpShapes.tile,
                ) {
                    Text(
                        text = release.changelog,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }

        if (response.releases.size > 1) {
            item {
                SectionHeader(
                    title = "Other versions",
                    subtitle = "${response.releases.size} builds published",
                )
            }
            items(response.releases.take(8), key = { "rel-${it.id}" }) { build ->
                ExpCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    shape = ExpShapes.tile,
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = build.versionName.ifBlank { "Build ${build.versionCode}" },
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = listOfNotNull(
                                    Format.bytes(build.apkSizeBytes),
                                    build.minSdk?.let { "Android ${it}+" },
                                    Format.isoDate(build.createdAt).takeIf { it.isNotBlank() },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatPill(text = if (build.isLive) "Live" else build.reviewStatus)
                    }
                }
            }
        }

        if (release != null && release.permissions.isNotEmpty()) {
            item { SectionHeader(title = "Permissions", subtitle = "${release.permissions.size} declared") }
            item {
                ExpCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = ExpShapes.tile,
                ) {
                    Column(Modifier.padding(14.dp)) {
                        release.permissions.take(8).forEach { permission ->
                            Row(
                                Modifier.padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconBubble(
                                    icon = Icons.Rounded.Check,
                                    size = 22.dp,
                                    shape = ExpShapes.squircleSmall,
                                    background = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = Format.permission(permission),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeader(title = "App info") }
        item {
            ExpCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = ExpShapes.tile,
            ) {
                Column(Modifier.padding(vertical = 6.dp)) {
                    InfoRow("Package", app.packageName)
                    SoftDivider()
                    InfoRow("Category", app.category.ifBlank { "—" })
                    SoftDivider()
                    InfoRow("Kind", if (app.isGame) "Game" else "App")
                    SoftDivider()
                    InfoRow("Updated", Format.isoDate(app.updatedAt))
                    if (release != null) {
                        SoftDivider()
                        InfoRow("Version", release.versionName.ifBlank { "—" })
                        SoftDivider()
                        InfoRow("Size", Format.bytes(release.apkSizeBytes))
                        if (release.minSdk != null) {
                            SoftDivider()
                            InfoRow("Minimum Android", "API ${release.minSdk}")
                        }
                    }
                }
            }
        }

        if (response.reviews.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Ratings & reviews",
                    subtitle = "${response.reviews.size} reviews",
                    actionLabel = "Write",
                    onAction = { reviewOpen = true },
                )
            }
            items(response.reviews.take(6), key = { it.id }) { review ->
                ReviewCard(review)
            }
        } else {
            item {
                SectionHeader(
                    title = "Ratings & reviews",
                    subtitle = "No reviews yet",
                    actionLabel = "Write one",
                    onAction = { reviewOpen = true },
                )
            }
        }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ExpButton(
                    text = "Report a problem",
                    onClick = { onReport(app) },
                    style = ExpButtonStyle.Ghost,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (related.isNotEmpty()) {
            item { SectionHeader(title = "More like this") }
            items(related, key = { "rel-${it.id}" }) { other ->
                AppRow(
                    app = other,
                    modifier = Modifier.padding(horizontal = 10.dp),
                    onClick = { onOpenApp(other) },
                )
            }
        }
    }

    if (reviewOpen) {
        WriteReviewSheet(
            app = app,
            onDismiss = { reviewOpen = false },
            onSubmit = { rating, body ->
                reviewOpen = false
                onWriteReview(app, rating, body)
            },
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ReviewCard(review: StoreReview) {
    ExpCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp),
        shape = ExpShapes.tile,
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(
                    icon = Icons.Rounded.Star,
                    size = 34.dp,
                    shape = ExpShapes.blob,
                    background = MaterialTheme.colorScheme.primaryContainer,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = review.username.ifBlank { "Bansify user" },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    RatingStars(review.rating.toDouble(), starSize = 11.dp)
                }
                Text(
                    text = Format.relative(review.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (review.body.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = review.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!review.developerReply.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            text = "Developer reply",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = review.developerReply,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSkeleton() {
    Column(Modifier.padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShimmerBox(Modifier.size(86.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                ShimmerBox(Modifier.fillMaxWidth(0.7f).height(20.dp))
                Spacer(Modifier.height(8.dp))
                ShimmerBox(Modifier.fillMaxWidth(0.4f).height(12.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        ShimmerBox(Modifier.fillMaxWidth().height(52.dp), shape = ExpShapes.pill)
        Spacer(Modifier.height(24.dp))
        repeat(3) {
            ShimmerBox(Modifier.fillMaxWidth().height(14.dp))
            Spacer(Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WriteReviewSheet(
    app: StoreApp,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> Unit,
) {
    var rating by remember { mutableStateOf(5) }
    var body by remember { mutableStateOf("") }
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
            Text("Rate ${app.name}", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            Row {
                (1..5).forEach { index ->
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "$index stars",
                        tint = if (index <= rating) Exp.colors.star else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        modifier = Modifier
                            .size(34.dp)
                            .clip(ExpShapes.pill)
                            .clickable { rating = index }
                            .padding(4.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            androidx.compose.material3.OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(18.dp),
                label = { Text("Your review") },
                placeholder = { Text("What worked, what broke?") },
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    style = ExpButtonStyle.Ghost,
                    modifier = Modifier.weight(1f),
                )
                ExpButton(
                    text = "Post review",
                    onClick = { onSubmit(rating, body.trim()) },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
