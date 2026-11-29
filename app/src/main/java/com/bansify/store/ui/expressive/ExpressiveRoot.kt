package com.bansify.store.ui.expressive

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bansify.store.BuildConfig
import com.bansify.store.core.AppGraph
import com.bansify.store.data.auth.AuthState
import com.bansify.store.data.download.DownloadTask
import com.bansify.store.data.model.StoreApp
import com.bansify.store.data.settings.ListingLayout
import com.bansify.store.data.settings.Settings
import com.bansify.store.data.settings.ThemeMode
import com.bansify.store.ui.StoreEvent
import com.bansify.store.ui.StoreViewModel
import com.bansify.store.ui.expressive.components.TabSpec
import com.bansify.store.ui.expressive.components.ExpressiveTabBar
import com.bansify.store.ui.expressive.screens.AccountScreen
import com.bansify.store.ui.expressive.screens.BrowseScreen
import com.bansify.store.ui.expressive.screens.DetailScreen
import com.bansify.store.ui.expressive.screens.DownloadsScreen
import com.bansify.store.ui.expressive.screens.HomeScreen
import com.bansify.store.ui.expressive.screens.InstallSheet
import com.bansify.store.ui.expressive.screens.InspectScreen
import com.bansify.store.ui.expressive.screens.LibraryScreen
import com.bansify.store.ui.expressive.screens.RepositoriesScreen
import com.bansify.store.ui.expressive.screens.OrbitScreen
import com.bansify.store.ui.expressive.screens.SearchScreen
import com.bansify.store.ui.expressive.screens.SettingsScreen
import com.bansify.store.ui.expressive.theme.BansifyExpressiveTheme
import com.bansify.store.ui.expressive.theme.BansifyPalettes
import kotlinx.coroutines.launch

/** Full-screen destinations that sit above the tab host. */
sealed interface ExpOverlay {
    data class Detail(val appId: String) : ExpOverlay
    data object Search : ExpOverlay
    data object Settings : ExpOverlay
    data object Downloads : ExpOverlay
    data object Library : ExpOverlay
    data object About : ExpOverlay
    data object Orbit : ExpOverlay
    data object Inspect : ExpOverlay
    data object Repositories : ExpOverlay
}

/**
 * Bansify Store · Expressive root.
 *
 * One activity, one tab host, one overlay stack — the same information
 * architecture as the design reference, but wired to the existing
 * StoreViewModel and the Gothwad Worker. Nothing here talks to a database
 * directly: every read and write goes through AppGraph.
 */
@Composable
fun ExpressiveRoot() {
    val vm: StoreViewModel = viewModel()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settingsState by AppGraph.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val library by AppGraph.library.state.collectAsStateWithLifecycle()
    val auth by AppGraph.auth.state.collectAsStateWithLifecycle()

    val settings: Settings = settingsState ?: Settings()

    // A user-made palette is rebuilt from its saved seed on every launch.
    val customPalette = remember(settings.customPaletteSeed) {
        if (settings.customPaletteSeed == 0L) {
            null
        } else {
            com.bansify.store.ui.expressive.theme.PaletteMaker.fromSeed(
                androidx.compose.ui.graphics.Color(settings.customPaletteSeed.toInt()),
            )
        }
    }

    var oled by rememberSaveable { mutableStateOf(false) }
    var dusk by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf<ExpOverlay?>(null) }
    var installApp by remember { mutableStateOf<StoreApp?>(null) }
    var installTask by remember { mutableStateOf<DownloadTask?>(null) }
    var categorySlug by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        vm.refreshHome()
        vm.refreshApps()
        vm.refreshWebStore()
        vm.refreshGames()
        vm.refreshCategories()
        vm.loadFdroid()
    }

    val event by vm.events.collectAsStateWithLifecycle()
    LaunchedEffect(event) {
        when (val current = event) {
            null -> Unit
            is StoreEvent.Message -> {
                snackbarHostState.showSnackbar(current.text)
                vm.consumeEvent()
            }
            is StoreEvent.NeedsSignIn -> {
                snackbarHostState.showSnackbar(current.reason)
                vm.consumeEvent()
                tab = 4
            }
            StoreEvent.NeedsInstallPermission -> {
                snackbarHostState.showSnackbar("Bansify Store needs permission to install apps.")
                vm.consumeEvent()
                overlay = ExpOverlay.Settings
            }
            is StoreEvent.ShowInstallSheet -> {
                installApp = current.app
                installTask = AppGraph.downloader.taskFor(current.app.id)
                vm.consumeEvent()
            }
        }
    }

    val navRequest by AppGraph.navigationRequest.collectAsStateWithLifecycle()
    LaunchedEffect(navRequest) {
        val request = navRequest ?: return@LaunchedEffect
        when (request.route) {
            "downloads" -> overlay = ExpOverlay.Downloads
            "install" -> {
                val task = request.taskId?.let { id -> vm.downloads.value.firstOrNull { it.id == id } }
                if (task != null) installTask = task else overlay = ExpOverlay.Downloads
            }
            "settings" -> overlay = ExpOverlay.Settings
            else -> Unit
        }
        AppGraph.consumeNavigation()
    }

    BackHandler(enabled = overlay != null) { overlay = null }

    val avatarUrl = (auth as? AuthState.SignedIn)?.user?.picture
    val avatarInitial = (auth as? AuthState.SignedIn)?.user?.initial ?: "K"

    fun openApp(app: StoreApp) {
        vm.openApp(app.id)
        scope.launch { AppGraph.settings.addRecentlyViewed(app.id) }
        overlay = ExpOverlay.Detail(app.id)
    }

    fun toggleWishlist(app: StoreApp) {
        scope.launch {
            runCatching { AppGraph.library.toggleWishlist(app.id) }
                .onFailure { vm.emit(StoreEvent.Message("Sign in to use the wishlist.")) }
        }
    }

    fun writeReview(app: StoreApp, rating: Int, body: String) {
        scope.launch {
            runCatching { AppGraph.store.submitReview(app.id, rating, body) }
                .onSuccess {
                    vm.emit(StoreEvent.Message("Thanks — your review is live."))
                    vm.openApp(app.id)
                }
                .onFailure {
                    vm.emit(StoreEvent.Message("Could not post the review. Sign in and try again."))
                }
        }
    }

    fun report(app: StoreApp) {
        scope.launch {
            runCatching { AppGraph.store.report(app.id, "Other", "Reported from Bansify Store app") }
                .onSuccess { vm.emit(StoreEvent.Message("Report sent to the moderators.")) }
                .onFailure { vm.emit(StoreEvent.Message("Could not send the report.")) }
        }
    }

    fun share(app: StoreApp) {
        val text = "${app.name} on Bansify Store — ${BuildConfig.STORE_WEB_URL}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share ${app.name}")) }
    }

    BansifyExpressiveTheme(
        themeMode = settings.themeMode,
        paletteId = settings.paletteId,
        oled = oled,
        dusk = dusk,
        customPalette = customPalette,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(Modifier.fillMaxSize()) {
                val current = overlay
                if (current == null) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                    ) {
                        Box(Modifier.weight(1f)) {
                            when (tab) {
                                0 -> HomeScreen(
                                    vm = vm,
                                    installedPackages = library.installed,
                                    onOpenApp = { openApp(it) },
                                    onSearch = { overlay = ExpOverlay.Search },
                                    onAccount = { tab = 4 },
                                    onSeeAll = { tab = 1 },
                                    onOpenCategory = { slug ->
                                        categorySlug = slug
                                        vm.loadCategory(slug, null)
                                        tab = 1
                                    },
                                    onOpenUpdates = { overlay = ExpOverlay.Library },
                                    recentlyViewed = settings.recentlyViewed,
                                    avatarUrl = avatarUrl,
                                    avatarInitial = avatarInitial,
                                )
                                1 -> BrowseScreen(
                                    title = "Apps",
                                    subtitle = "Everything on Bansify Store",
                                    state = if (categorySlug == null) vm.apps.collectAsStateWithLifecycle().value else {
                                        vm.categoryApps.collectAsStateWithLifecycle().value
                                    },
                                    installedPackages = library.installed,
                                    layout = settings.listingLayout,
                                    onToggleLayout = {
                                        scope.launch {
                                            AppGraph.settings.setLayout(
                                                if (settings.listingLayout == ListingLayout.Grid) {
                                                    ListingLayout.List
                                                } else {
                                                    ListingLayout.Grid
                                                },
                                            )
                                        }
                                    },
                                    onOpenApp = { openApp(it) },
                                    onSearch = { overlay = ExpOverlay.Search },
                                    onAccount = { tab = 4 },
                                    onRetry = { vm.refreshApps() },
                                    avatarUrl = avatarUrl,
                                    avatarInitial = avatarInitial,
                                    categories = (vm.categories.collectAsStateWithLifecycle().value
                                        as? com.bansify.store.ui.UiState.Ready<List<com.bansify.store.data.model.StoreCategory>>)
                                        ?.value.orEmpty(),
                                    selectedCategory = categorySlug,
                                    onSelectCategory = { slug ->
                                        categorySlug = slug
                                        if (slug == null) vm.refreshApps() else vm.loadCategory(slug, null)
                                    },
                                    releaseFor = { vm.releaseFor(it) },
                                )
                                2 -> BrowseScreen(
                                    title = "Bansify",
                                    subtitle = "Live on the web store",
                                    state = vm.webStore.collectAsStateWithLifecycle().value,
                                    installedPackages = library.installed,
                                    layout = settings.listingLayout,
                                    onToggleLayout = {
                                        scope.launch {
                                            AppGraph.settings.setLayout(
                                                if (settings.listingLayout == ListingLayout.Grid) {
                                                    ListingLayout.List
                                                } else {
                                                    ListingLayout.Grid
                                                },
                                            )
                                        }
                                    },
                                    onOpenApp = { openApp(it) },
                                    onSearch = { overlay = ExpOverlay.Search },
                                    onAccount = { tab = 4 },
                                    onRetry = { vm.refreshWebStore() },
                                    avatarUrl = avatarUrl,
                                    avatarInitial = avatarInitial,
                                    releaseFor = { vm.releaseFor(it) },
                                )
                                3 -> BrowseScreen(
                                    title = "Games",
                                    subtitle = "Android and Android TV games",
                                    state = vm.games.collectAsStateWithLifecycle().value,
                                    installedPackages = library.installed,
                                    layout = settings.listingLayout,
                                    onToggleLayout = {
                                        scope.launch {
                                            AppGraph.settings.setLayout(
                                                if (settings.listingLayout == ListingLayout.Grid) {
                                                    ListingLayout.List
                                                } else {
                                                    ListingLayout.Grid
                                                },
                                            )
                                        }
                                    },
                                    onOpenApp = { openApp(it) },
                                    onSearch = { overlay = ExpOverlay.Search },
                                    onAccount = { tab = 4 },
                                    onRetry = { vm.refreshGames() },
                                    avatarUrl = avatarUrl,
                                    avatarInitial = avatarInitial,
                                    releaseFor = { vm.releaseFor(it) },
                                )
                                else -> AccountScreen(
                                    installedCount = library.installed.size,
                                    onOpenLibrary = { overlay = ExpOverlay.Library },
                                    onOpenDownloads = { overlay = ExpOverlay.Downloads },
                                    onOpenSettings = { overlay = ExpOverlay.Settings },
                                    onOpenOrbit = { overlay = ExpOverlay.Orbit },
                                    onOpenInspect = { overlay = ExpOverlay.Inspect },
                                    onOpenRepos = { overlay = ExpOverlay.Repositories },
                                    onSearch = { overlay = ExpOverlay.Search },
                                )
                            }
                        }
                        ExpressiveTabBar(
                            tabs = tabs,
                            selectedIndex = tab,
                            onSelect = { tab = it },
                            modifier = Modifier.navigationBarsPadding(),
                        )
                    }
                } else {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                    ) {
                        when (current) {
                            is ExpOverlay.Detail -> DetailScreen(
                                vm = vm,
                                appId = current.appId,
                                installedPackages = library.installed,
                                wishlisted = current.appId in library.wishlist,
                                onBack = { overlay = null },
                                onInstall = { vm.onAppAction(it) },
                                onOpenApp = { openApp(it) },
                                onToggleWishlist = { toggleWishlist(it) },
                                onWriteReview = { app, rating, body -> writeReview(app, rating, body) },
                                onReport = { report(it) },
                                onShare = { share(it) },
                            )
                            ExpOverlay.Search -> SearchScreen(
                                vm = vm,
                                installedPackages = library.installed,
                                history = settings.searchHistory,
                                onOpenApp = { openApp(it) },
                                onBack = { overlay = null },
                                onRemember = { term -> scope.launch { AppGraph.settings.addSearchTerm(term) } },
                                onClearHistory = { scope.launch { AppGraph.settings.clearSearchHistory() } },
                            )
                            ExpOverlay.Settings -> SettingsScreen(
                                settings = settings,
                                paletteId = settings.paletteId,
                                customSeed = settings.customPaletteSeed,
                                oled = oled,
                                dusk = dusk,
                                onPalette = { id ->
                                    scope.launch { AppGraph.settings.setPalette(id) }
                                },
                                onCustomPalette = { seed ->
                                    scope.launch { AppGraph.settings.setCustomPalette(seed) }
                                },
                                onOled = { oled = it },
                                onDusk = { dusk = it },
                                onBack = { overlay = null },
                                onAbout = { overlay = ExpOverlay.About },
                            )
                            ExpOverlay.Downloads -> DownloadsScreen(
                                onBack = { overlay = null },
                                onInstallTask = { installTask = it },
                            )
                            ExpOverlay.Library -> LibraryScreen(
                                vm = vm,
                                installedPackages = library.installed,
                                onOpenApp = { openApp(it) },
                                onBack = { overlay = null },
                            )
                            ExpOverlay.About -> AboutOverlay(onBack = { overlay = null })
                            ExpOverlay.Repositories -> RepositoriesScreen(
                                onBack = { overlay = null },
                                onInstall = { app ->
                                    val release = AppGraph.repos.catalog.value.releases
                                        .firstOrNull { it.appId == app.id }
                                    if (release == null) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("That app has no APK in the repository.")
                                        }
                                    } else {
                                        scope.launch {
                                            AppGraph.repos.install(app, release, settings.installMethod)
                                            overlay = ExpOverlay.Downloads
                                        }
                                    }
                                },
                            )
                            ExpOverlay.Inspect -> InspectScreen(
                                settings = settings,
                                onBack = { overlay = null },
                            )
                            ExpOverlay.Orbit -> OrbitScreen(
                                onBack = { overlay = null },
                                onInstall = { source ->
                                    scope.launch {
                                        val task = AppGraph.orbit.install(source, settings.installMethod)
                                        if (task != null) {
                                            overlay = ExpOverlay.Downloads
                                            snackbarHostState.showSnackbar("Downloading ${source.displayName}…")
                                        } else {
                                            snackbarHostState.showSnackbar("That source has no APK to install yet.")
                                        }
                                    }
                                },
                            )
                        }
                    }
                }

                val sheetApp = installApp
                val sheetTask = installTask
            if (sheetApp != null || sheetTask != null) {
                InstallSheet(
                    app = sheetApp,
                    task = sheetTask,
                    versionLabel = sheetApp?.let { vm.releaseFor(it)?.versionName.orEmpty() }
                        ?: sheetTask?.versionName.orEmpty(),
                    sizeLabel = sheetApp?.let { vm.releaseFor(it)?.apkSizeBytes }
                        ?.let { com.bansify.store.core.Format.bytes(it) }
                        ?: com.bansify.store.core.Format.bytes(sheetTask?.totalBytes ?: 0L),
                    onPick = { method ->
                        val app = sheetApp
                        val task = sheetTask
                        installApp = null
                        installTask = null
                        scope.launch {
                            if (method != com.bansify.store.data.install.InstallMethod.Ask) {
                                AppGraph.settings.setInstallMethod(method)
                            }
                            when {
                                vm.installerNeedsPermission(method) ->
                                    vm.emit(
                                        StoreEvent.Message("${method.displayName()} needs a one-time setup first."),
                                    )
                                task != null && !task.filePath.isNullOrBlank() ->
                                    vm.installDownloaded(task, method)
                                app != null -> vm.startInstallWith(app, method)
                            }
                        }
                    },
                    onDismiss = {
                        installApp = null
                        installTask = null
                    },
                )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 84.dp, start = 16.dp, end = 16.dp),
                )
            }
        }
    }

}

private val tabs = listOf(
    TabSpec(route = "home", label = "Home", icon = Icons.Rounded.Home),
    TabSpec(route = "apps", label = "Apps", icon = Icons.Rounded.Apps),
    TabSpec(route = "bansify", label = "Bansify", icon = Icons.Rounded.Storefront),
    TabSpec(route = "games", label = "Games", icon = Icons.Rounded.SportsEsports),
    TabSpec(route = "profile", label = "Profile", icon = Icons.Rounded.Person),
)

@Composable
private fun AboutOverlay(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(20.dp),
    ) {
        androidx.compose.material3.Text(
            text = "About Bansify Store",
            style = MaterialTheme.typography.headlineMedium,
        )
        androidx.compose.foundation.layout.Spacer(Modifier.padding(6.dp))
        androidx.compose.material3.Text(
            text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n\n" +
                "Bansify Store is a native Kotlin / Jetpack Compose client for the " +
                "Gothwad Worker. Catalogue data comes from Cloudflare D1 plus the " +
                "public F-Droid and IzzyOnDroid indexes. APKs are served by their " +
                "publishers and verified with the published SHA-256 before install.\n\n" +
                "Managed by Gothwad Tech & Dark Root. Made in India.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        androidx.compose.foundation.layout.Spacer(Modifier.padding(12.dp))
        com.bansify.store.ui.expressive.components.ExpButton(
            text = "Back",
            onClick = onBack,
            style = com.bansify.store.ui.expressive.components.ExpButtonStyle.Tonal,
        )
    }
}
