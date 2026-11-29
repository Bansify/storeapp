package com.bansify.store.ui.expressive.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.store.core.AppGraph
import com.bansify.store.data.model.StoreApp
import com.bansify.store.ui.StoreViewModel
import com.bansify.store.ui.expressive.components.AppRow
import com.bansify.store.ui.expressive.components.EmptyState
import com.bansify.store.ui.expressive.components.ExpIconButton
import com.bansify.store.ui.expressive.components.ExpSegmented

@Composable
fun LibraryScreen(
    vm: StoreViewModel,
    installedPackages: Map<String, Long>,
    onOpenApp: (StoreApp) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val library by AppGraph.library.state.collectAsStateWithLifecycle()
    val known by vm.knownApps.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }

    val installedApps = known.values
        .filter { installedPackages.containsKey(it.packageName) }
        .sortedBy { it.name.lowercase() }
    val wishlistApps = library.wishlist.mapNotNull { id -> known[id] }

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
                Text("My apps", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${installedPackages.size} installed · ${library.wishlist.size} wishlisted",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        ExpSegmented(
            options = listOf("Installed", "Wishlist"),
            selectedIndex = tab,
            onSelect = { tab = it },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )

        val list = if (tab == 0) installedApps else wishlistApps
        if (list.isEmpty()) {
            if (tab == 0) {
                EmptyState(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = "Nothing installed yet",
                    message = "Apps you install through Bansify Store are tracked here, " +
                        "with update checks against the live release.",
                )
            } else {
                EmptyState(
                    icon = Icons.Rounded.FavoriteBorder,
                    title = "Wishlist is empty",
                    message = "Tap the heart on any app to keep it here. " +
                        "It syncs to your Gothwad account when you sign in.",
                )
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                items(list, key = { it.id }) { app ->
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
}
