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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.bansify.store.BuildConfig
import com.bansify.store.core.AppGraph
import com.bansify.store.core.Format
import com.bansify.store.data.auth.AuthState
import com.bansify.store.ui.expressive.components.ExpButton
import com.bansify.store.ui.expressive.components.ExpButtonStyle
import com.bansify.store.ui.expressive.components.ExpCard
import com.bansify.store.ui.expressive.components.ExpressiveTopBar
import com.bansify.store.ui.expressive.components.IconBubble
import com.bansify.store.ui.expressive.components.SettingGroup
import com.bansify.store.ui.expressive.components.SettingRow
import com.bansify.store.ui.expressive.components.SoftDivider
import com.bansify.store.ui.expressive.components.StatPill
import com.bansify.store.ui.expressive.theme.ExpShapes
import kotlinx.coroutines.launch

@Composable
fun AccountScreen(
    installedCount: Int,
    onOpenLibrary: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenOrbit: () -> Unit,
    onOpenInspect: () -> Unit,
    onOpenRepos: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val auth by AppGraph.auth.state.collectAsStateWithLifecycle()
    val library by AppGraph.library.state.collectAsStateWithLifecycle()
    val downloads by AppGraph.downloads.tasks.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 130.dp),
    ) {
        item {
            ExpressiveTopBar(
                title = "Profile",
                subtitle = "Gothwad account · Bansify Store",
                onSearch = onSearch,
                avatarUrl = (auth as? AuthState.SignedIn)?.user?.picture,
                avatarInitial = (auth as? AuthState.SignedIn)?.user?.initial ?: "K",
            )
        }

        item {
            when (val state = auth) {
                is AuthState.SignedIn -> ExpCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = ExpShapes.card,
                ) {
                    Row(
                        Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(64.dp)
                                .clip(ExpShapes.blob)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!state.user.picture.isNullOrBlank()) {
                                AsyncImage(
                                    model = state.user.picture,
                                    contentDescription = state.user.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(ExpShapes.blob),
                                )
                            } else {
                                Text(
                                    text = state.user.initial,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = state.user.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (state.developer?.verified == true) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                            Text(
                                text = state.user.email.ifBlank { "@${state.user.username}" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (state.isAdmin) {
                                Spacer(Modifier.height(6.dp))
                                StatPill(text = "Admin", icon = Icons.Rounded.AdminPanelSettings)
                            }
                        }
                    }
                }

                AuthState.Loading -> ExpCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = ExpShapes.card,
                ) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBubble(
                            icon = Icons.Rounded.Login,
                            size = 48.dp,
                            shape = ExpShapes.blob,
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = "Checking your session…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                AuthState.SignedOut -> ExpCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = ExpShapes.card,
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text(
                            text = "Sign in with Gothwad",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Your library, wishlist and reviews follow you across " +
                                "the web store and the app. One account, no passwords " +
                                "stored on the device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        ExpButton(
                            text = "Continue",
                            icon = Icons.Rounded.Login,
                            onClick = { AppGraph.auth.startSignIn() },
                        )
                    }
                }
            }
        }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ShortcutCard(
                    label = "Installed",
                    value = "$installedCount",
                    icon = Icons.Rounded.PhoneAndroid,
                    onClick = onOpenLibrary,
                    modifier = Modifier.weight(1f),
                )
                ShortcutCard(
                    label = "Wishlist",
                    value = "${library.wishlist.size}",
                    icon = Icons.Rounded.FavoriteBorder,
                    onClick = onOpenLibrary,
                    modifier = Modifier.weight(1f),
                )
                ShortcutCard(
                    label = "Downloads",
                    value = "${downloads.size}",
                    icon = Icons.Rounded.Download,
                    onClick = onOpenDownloads,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            SettingGroup(title = "Library") {
                SettingRow(
                    title = "My apps",
                    subtitle = "Installed apps, updates and wishlist",
                    icon = Icons.Rounded.PhoneAndroid,
                    onClick = onOpenLibrary,
                )
                SoftDivider()
                SettingRow(
                    title = "Downloads",
                    subtitle = Format.bytes(AppGraph.downloader.usedBytes()) + " on disk",
                    icon = Icons.Rounded.Download,
                    onClick = onOpenDownloads,
                )
                SoftDivider()
                SettingRow(
                    title = "Orbit",
                    subtitle = "Follow any app from its own releases",
                    icon = Icons.Rounded.TravelExplore,
                    onClick = onOpenOrbit,
                )
                SoftDivider()
                SettingRow(
                    title = "Repositories",
                    subtitle = "Add any F-Droid-compatible index",
                    icon = Icons.Rounded.Storage,
                    onClick = onOpenRepos,
                )
                SoftDivider()
                SettingRow(
                    title = "APK inspector",
                    subtitle = "Hash, signer and permissions of a downloaded file",
                    icon = Icons.Rounded.Security,
                    onClick = onOpenInspect,
                )
                SoftDivider()
                SettingRow(
                    title = "Settings",
                    subtitle = "Appearance, installer, sources",
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    onClick = onOpenSettings,
                )
            }
        }

        if (auth is AuthState.SignedIn) {
            item {
                SettingGroup(title = "Session") {
                    SettingRow(
                        title = "Sign out",
                        subtitle = "Removes the tokens from this device",
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        onClick = { scope.launch { AppGraph.auth.signOut() } },
                    )
                }
            }
        }

        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Bansify Store ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Gothwad Tech · Dark Root",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ShortcutCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExpCard(
        modifier = modifier.clickable(onClick = onClick),
        shape = ExpShapes.tile,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(text = value, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
