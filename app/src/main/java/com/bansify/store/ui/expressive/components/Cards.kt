package com.bansify.store.ui.expressive.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import com.bansify.store.core.Format
import com.bansify.store.data.model.StoreApp
import com.bansify.store.data.model.StoreCategory
import com.bansify.store.data.model.StoreRelease
import com.bansify.store.ui.expressive.theme.Exp
import com.bansify.store.ui.expressive.theme.ExpShapes

/** "#RRGGBB" / "#AARRGGBB" from the Worker → Color, with a safe fallback. */
fun parseHexColor(raw: String?, fallback: Color = Color(0xFF2F7D4F)): Color {
    if (raw.isNullOrBlank()) return fallback
    val hex = raw.removePrefix("#").trim()
    return runCatching {
        when (hex.length) {
            6 -> Color(0xFF000000 or hex.toLong(16))
            8 -> Color(hex.toLong(16))
            else -> fallback
        }
    }.getOrDefault(fallback)
}

@Composable
private fun AppIcon(
    app: StoreApp,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val tint = parseHexColor(app.iconColor)
    Box(
        modifier = modifier
            .size(size)
            .clip(ExpShapes.squircle)
            .background(
                Brush.linearGradient(
                    listOf(
                        tint.copy(alpha = 0.28f),
                        tint.copy(alpha = 0.10f),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (app.iconUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(app.iconUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = app.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(ExpShapes.squircle),
            )
        } else {
            Text(
                text = Format.initials(app.name),
                style = MaterialTheme.typography.titleLarge,
                color = tint,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Vertical card used in every grid shelf. */
@Composable
fun AppTile(
    app: StoreApp,
    modifier: Modifier = Modifier,
    installed: Boolean = false,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(ExpShapes.card)
            .clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AppIcon(app = app, size = 62.dp)
            if (installed) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(ExpShapes.pill)
                        .background(Exp.colors.success),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = app.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = app.developerName.ifBlank { app.category.ifBlank { "Bansify Store" } },
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        RatingLine(rating = app.ratingAvg, count = app.ratingCount)
    }
}

/** Wide row used in lists, search results and library shelves. */
@Composable
fun AppRow(
    app: StoreApp,
    modifier: Modifier = Modifier,
    installed: Boolean = false,
    release: StoreRelease? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(ExpShapes.tile)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app = app, size = 54.dp)
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (app.developerVerified == true) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Rounded.Verified,
                        contentDescription = "Verified developer",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            Text(
                text = listOfNotNull(
                    app.developerName.takeIf { it.isNotBlank() },
                    app.category.takeIf { it.isNotBlank() },
                ).joinToString(" · ").ifBlank { app.source },
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RatingLine(rating = app.ratingAvg, count = app.ratingCount)
                Spacer(Modifier.width(8.dp))
                if (release != null) {
                    StatPill(text = Format.bytes(release.apkSizeBytes))
                } else if (app.downloadsCount > 0) {
                    StatPill(text = Format.installs(app.downloadsCount))
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        when {
            trailing != null -> trailing()
            installed -> IconBubble(
                icon = Icons.Rounded.Check,
                size = 38.dp,
                background = MaterialTheme.colorScheme.surfaceContainerHigh,
                tint = Exp.colors.success,
            )
            else -> IconBubble(
                icon = Icons.Rounded.Download,
                size = 38.dp,
                background = MaterialTheme.colorScheme.primaryContainer,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

/** Large feature card: gradient wash, big icon, one-line pitch. */
@Composable
fun HeroCard(
    app: StoreApp,
    modifier: Modifier = Modifier,
    label: String = "Featured",
    onClick: () -> Unit,
) {
    val tint = parseHexColor(app.iconColor)
    Box(
        modifier = modifier
            .width(300.dp)
            .height(178.dp)
            .clip(ExpShapes.card)
            .clickable(onClick = onClick)
            .background(
                Brush.linearGradient(
                    listOf(
                        tint.copy(alpha = 0.34f),
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                ),
            ),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(app = app, size = 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column {
                Text(
                    text = app.shortDesc.ifBlank { app.fullDesc }
                        .ifBlank { "Open source, no trackers." },
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RatingLine(rating = app.ratingAvg, count = app.ratingCount)
                    Spacer(Modifier.width(8.dp))
                    StatPill(text = Format.installs(app.downloadsCount))
                }
            }
        }
    }
}

/** Big square category shortcut. */
@Composable
fun CategoryTile(
    category: StoreCategory,
    modifier: Modifier = Modifier,
    count: Int? = null,
    onClick: () -> Unit,
) {
    val shape = when (category.slug.length % 3) {
        0 -> ExpShapes.squircle
        1 -> ExpShapes.clover
        else -> ExpShapes.blob
    }
    Column(
        modifier = modifier
            .clip(ExpShapes.tile)
            .clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(14.dp),
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = Format.initials(category.name),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = category.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (count != null) {
            Text(
                text = "$count apps",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Horizontal screenshot strip with rounded, expressive frames. */
@Composable
fun ScreenshotStrip(
    urls: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = 190.dp,
) {
    if (urls.isEmpty()) return
    androidx.compose.foundation.lazy.LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(urls.size) { index ->
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.height(height),
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(urls[index])
                        .crossfade(true)
                        .build(),
                    contentDescription = "Screenshot ${index + 1}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(height * 0.52f)
                        .aspectRatio(0.52f)
                        .clip(RoundedCornerShape(24.dp)),
                )
            }
        }
    }
}

/** Small attribution chip — "From F-Droid" and friends. */
@Composable
fun SourceBadge(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = ExpShapes.pill,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}
