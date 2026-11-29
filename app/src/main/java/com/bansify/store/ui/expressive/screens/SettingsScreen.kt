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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.store.BuildConfig
import com.bansify.store.core.AppGraph
import com.bansify.store.core.Format
import com.bansify.store.data.install.InstallMethod
import com.bansify.store.data.settings.Settings
import com.bansify.store.data.settings.ThemeMode
import com.bansify.store.ui.expressive.components.ExpButton
import com.bansify.store.ui.expressive.components.ExpButtonStyle
import com.bansify.store.ui.expressive.components.ExpCard
import com.bansify.store.ui.expressive.components.ExpChip
import com.bansify.store.ui.expressive.components.ExpIconButton
import com.bansify.store.ui.expressive.components.ExpSegmented
import com.bansify.store.ui.expressive.components.SettingGroup
import com.bansify.store.ui.expressive.components.SettingRow
import com.bansify.store.ui.expressive.components.SoftDivider
import com.bansify.store.ui.expressive.theme.ExpShapes
import com.bansify.store.ui.expressive.theme.BansifyPalettes
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: Settings,
    paletteId: String,
    customSeed: Long,
    oled: Boolean,
    dusk: Boolean,
    onPalette: (String) -> Unit,
    onCustomPalette: (Long) -> Unit,
    onOled: (Boolean) -> Unit,
    onDusk: (Boolean) -> Unit,
    onBack: () -> Unit,
    onAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var makerOpen by remember { mutableStateOf(false) }

    if (makerOpen) {
        PaletteMakerDialog(
            initialSeed = customSeed,
            onDismiss = { makerOpen = false },
            onSave = { seed ->
                makerOpen = false
                onCustomPalette(seed)
            },
        )
    }
    val capabilities by AppGraph.installer.capabilities.collectAsStateWithLifecycle()
    val fdroidStatus by AppGraph.store.fdroidStatus.collectAsStateWithLifecycle()
    val prefs = AppGraph.settings

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 130.dp),
    ) {
        item {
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
                Text("Settings", style = MaterialTheme.typography.headlineSmall)
            }
        }

        // ── Appearance ───────────────────────────────────────────────────
        item {
            SettingGroup(title = "Appearance") {
                SettingRow(
                    title = "Theme",
                    subtitle = settings.themeMode.label,
                    icon = Icons.Rounded.DarkMode,
                )
                Row(Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                    ExpSegmented(
                        options = listOf("System", "Light", "Dark"),
                        selectedIndex = when (settings.themeMode) {
                            ThemeMode.System -> 0
                            ThemeMode.Light -> 1
                            ThemeMode.Dark -> 2
                        },
                        onSelect = { index ->
                            scope.launch {
                                prefs.setTheme(
                                    when (index) {
                                        1 -> ThemeMode.Light
                                        2 -> ThemeMode.Dark
                                        else -> ThemeMode.System
                                    },
                                )
                            }
                        },
                    )
                }
                Spacer(Modifier.height(6.dp))
                SettingRow(
                    title = "True black (OLED)",
                    subtitle = "Pure #000 background in dark mode",
                    icon = Icons.Rounded.Palette,
                    trailing = {
                        Switch(checked = oled, onCheckedChange = onOled)
                    },
                )
                SoftDivider()
                SettingRow(
                    title = "Dusk tint",
                    subtitle = "Warm, low-glare dark surfaces",
                    icon = Icons.Rounded.DarkMode,
                    trailing = {
                        Switch(checked = dusk, onCheckedChange = onDusk)
                    },
                )
            }
        }

        item {
            SettingGroup(title = "Palette") {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = "Pick a tonal palette. Every surface, container and " +
                            "outline is derived from the four seeds.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    BansifyPalettes.all.chunked(2).forEach { row ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEach { palette ->
                                val selected = palette.id == paletteId
                                ExpCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onPalette(palette.id) },
                                    shape = ExpShapes.tile,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                ) {
                                    Row(
                                        Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row {
                                            Box(
                                                Modifier
                                                    .size(18.dp)
                                                    .clip(ExpShapes.pill)
                                                    .background(palette.accent),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Box(
                                                Modifier
                                                    .size(18.dp)
                                                    .clip(ExpShapes.pill)
                                                    .background(palette.tertiary),
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = palette.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (selected) {
                                            androidx.compose.material3.Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val usingCustom = paletteId == com.bansify.store.ui.expressive.theme.PaletteMaker.CUSTOM_ID
                    ExpCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { makerOpen = true },
                        shape = ExpShapes.tile,
                        color = if (usingCustom) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(ExpShapes.blob)
                                    .background(
                                        if (customSeed != 0L) {
                                            androidx.compose.ui.graphics.Color(customSeed.toInt())
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                    ),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Create your own",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = if (customSeed != 0L) {
                                        com.bansify.store.ui.expressive.theme.PaletteMaker.describe(
                                            androidx.compose.ui.graphics.Color(customSeed.toInt()),
                                        )
                                    } else {
                                        "Pick a seed colour, we derive the rest"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            androidx.compose.material3.Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }

        // ── Installer ────────────────────────────────────────────────────
        item {
            SettingGroup(title = "Installer") {
                SettingRow(
                    title = "Install method",
                    subtitle = settings.installMethod.displayName(),
                    icon = Icons.Rounded.Security,
                    trailingText = capabilities.healthSummary().take(28),
                )
                Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                    InstallMethod.selectable.forEach { method ->
                        val selected = method == settings.installMethod
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(ExpShapes.tile)
                                .clickable {
                                    scope.launch { prefs.setInstallMethod(method) }
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(20.dp)
                                    .clip(ExpShapes.pill)
                                    .background(
                                        if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    androidx.compose.material3.Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(method.displayName(), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = method.blurb,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingGroup(title = "Downloads") {
                SettingRow(
                    title = "Wi-Fi only",
                    subtitle = "Do not download APKs on mobile data",
                    icon = Icons.Rounded.Wifi,
                    trailing = {
                        Switch(
                            checked = settings.downloadOnWifiOnly,
                            onCheckedChange = { value ->
                                scope.launch { prefs.setWifiOnly(value) }
                            },
                        )
                    },
                )
                SoftDivider()
                SettingRow(
                    title = "Verify checksum",
                    subtitle = "Compare the publisher SHA-256 before installing",
                    icon = Icons.Rounded.Security,
                    trailing = {
                        Switch(
                            checked = settings.verifyChecksum,
                            onCheckedChange = { value ->
                                scope.launch { prefs.setVerifyChecksum(value) }
                            },
                        )
                    },
                )
                SoftDivider()
                SettingRow(
                    title = "Auto-install after download",
                    subtitle = "Hand the APK to the installer without a second tap",
                    icon = Icons.Rounded.Download,
                    trailing = {
                        Switch(
                            checked = settings.autoInstallAfterDownload,
                            onCheckedChange = { value ->
                                scope.launch { prefs.setAutoInstall(value) }
                            },
                        )
                    },
                )
                SoftDivider()
                SettingRow(
                    title = "Parallel downloads",
                    subtitle = "${settings.downloadParallel} at a time",
                    icon = Icons.Rounded.Download,
                    trailing = {
                        Row {
                            listOf(1, 2, 3).forEach { count ->
                                Box(Modifier.padding(horizontal = 3.dp)) {
                                    ExpChip(
                                        label = "$count",
                                        selected = settings.downloadParallel == count,
                                        onClick = {
                                            scope.launch { prefs.setParallel(count) }
                                        },
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }

        // ── Sources ──────────────────────────────────────────────────────
        item {
            SettingGroup(title = "Sources") {
                SettingRow(
                    title = "Bansify Store catalogue",
                    subtitle = BuildConfig.STORE_API_BASE_URL,
                    icon = Icons.Rounded.Extension,
                    trailingText = if (settings.dataSaver) "Data saver" else "Live",
                )
                SoftDivider()
                SettingRow(
                    title = fdroidStatus.fdroid.name,
                    subtitle = "${fdroidStatus.fdroid.apps} apps · " +
                        Format.bytes(fdroidStatus.fdroid.indexBytes),
                    icon = Icons.Rounded.Download,
                    trailingText = Format.relative(fdroidStatus.fdroid.lastSyncedAt),
                )
                SoftDivider()
                SettingRow(
                    title = fdroidStatus.izzy.name,
                    subtitle = "${fdroidStatus.izzy.apps} apps · " +
                        Format.bytes(fdroidStatus.izzy.indexBytes),
                    icon = Icons.Rounded.Download,
                    trailingText = Format.relative(fdroidStatus.izzy.lastSyncedAt),
                )
                SoftDivider()
                SettingRow(
                    title = "Refresh upstream index",
                    subtitle = "Re-download the F-Droid and IzzyOnDroid indexes",
                    icon = Icons.Rounded.Wifi,
                    onClick = {
                        scope.launch { AppGraph.store.fdroidCatalog(forceRefresh = true) }
                    },
                )
            }
        }

        item {
            SettingGroup(title = "Security") {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        text = "VirusTotal API key",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Used by the APK inspector for hash lookups. The key stays " +
                            "on this device and is never sent to Bansify.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    var vtKey by remember(settings.virusTotalApiKey) {
                        mutableStateOf(settings.virusTotalApiKey)
                    }
                    androidx.compose.material3.OutlinedTextField(
                        value = vtKey,
                        onValueChange = { vtKey = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = { Text("paste your API key") },
                    )
                    Spacer(Modifier.height(10.dp))
                    ExpButton(
                        text = "Save key",
                        onClick = { scope.launch { prefs.setVirusTotalKey(vtKey.trim()) } },
                        style = ExpButtonStyle.Tonal,
                    )
                }
            }
        }

        item {
            SettingGroup(title = "About") {
                SettingRow(
                    title = "Bansify Store",
                    subtitle = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    icon = Icons.Rounded.Info,
                    onClick = onAbout,
                )
            }
        }

        item {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 14.dp)) {
                ExpButton(
                    text = "Privacy policy",
                    onClick = { },
                    style = ExpButtonStyle.Ghost,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Bansify Store never talks to Supabase or any database directly. " +
                        "Every request goes through the Gothwad Worker, and no credentials " +
                        "ship inside the APK.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PaletteMakerDialog(
    initialSeed: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
) {
    val start = if (initialSeed != 0L) initialSeed.toInt() else 0xFF0494F4.toInt()
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(start, hsv)
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var sat by remember { mutableFloatStateOf(hsv[1].coerceAtLeast(0.5f)) }
    val seed = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, 0.9f))
    val palette = com.bansify.store.ui.expressive.theme.PaletteMaker.fromSeed(
        androidx.compose.ui.graphics.Color(seed),
    )

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Palette maker") },
        text = {
            Column {
                Text(
                    text = com.bansify.store.ui.expressive.theme.PaletteMaker.describe(
                        androidx.compose.ui.graphics.Color(seed),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row {
                    listOf(palette.accent, palette.tertiary, palette.accent.copy(alpha = 0.35f)).forEach { c ->
                        Box(
                            Modifier
                                .padding(end = 8.dp)
                                .size(30.dp)
                                .clip(ExpShapes.pill)
                                .background(c),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Hue", style = MaterialTheme.typography.labelSmall)
                androidx.compose.material3.Slider(
                    value = hue,
                    onValueChange = { hue = it },
                    valueRange = 0f..360f,
                )
                Text("Saturation", style = MaterialTheme.typography.labelSmall)
                androidx.compose.material3.Slider(
                    value = sat,
                    onValueChange = { sat = it },
                    valueRange = 0.15f..1f,
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { onSave(seed.toLong() and 0xFFFFFFFFL) }) {
                Text("Use this palette")
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
