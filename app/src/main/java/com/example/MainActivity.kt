package com.example

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarViewDay
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CalendarViewDay
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.KurdVisionRepository
import com.example.data.local.KurdVisionDatabase
import com.example.data.local.LocalPreferencesStore
import com.example.localization.stringsFor
import com.example.ui.MainViewModel
import com.example.ui.player.VideoPlayerScreen
import com.example.ui.screens.EpgGuideScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.KurdVisionTheme
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryNavy
import com.example.ui.theme.Turquoise
import com.example.ui.theme.Violet

const val ROUTE_HOME = "home"
const val ROUTE_LIVE_TV = "live_tv"
const val ROUTE_EPG_GUIDE = "epg_guide"
const val ROUTE_FAVORITES = "favorites"
const val ROUTE_SEARCH = "search"
const val ROUTE_SETTINGS = "settings"

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val uiModeManager = app.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
                        val isTv = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
                        val isTablet = (app.resources.configuration.screenLayout and Configuration.SCREENLAYOUT_SIZE_MASK) >=
                            Configuration.SCREENLAYOUT_SIZE_LARGE
                        val db = KurdVisionDatabase.getInstance(app)
                        val repo = KurdVisionRepository(dao = db.dao(), appContext = app)
                        MainViewModel(
                            repository = repo,
                            localPrefs = LocalPreferencesStore(app),
                            appContext = app,
                            isTvDevice = isTv,
                            isTabletDevice = isTablet
                        )
                    }
                }
            )
            KurdVisionAppShell(viewModel = viewModel)
        }
    }
}

@Composable
fun KurdVisionAppShell(viewModel: MainViewModel) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val activeLanguage by viewModel.activeLanguage.collectAsStateWithLifecycle()
    val preferredQuality by viewModel.preferredQuality.collectAsStateWithLifecycle()
    val subtitlesEnabled by viewModel.subtitlesEnabled.collectAsStateWithLifecycle()
    val allChannels by viewModel.allChannels.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val favoriteChannels by viewModel.favoriteChannels.collectAsStateWithLifecycle()
    val recentChannels by viewModel.recentlyWatchedChannels.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activePlayerChannel by viewModel.activePlayerChannel.collectAsStateWithLifecycle()
    val devices by viewModel.devices.collectAsStateWithLifecycle()
    val customChannels by viewModel.customChannels.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val strings = remember(activeLanguage) { stringsFor(activeLanguage) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val navItems = remember(strings) {
        listOf(
            NavDestinationItem(ROUTE_HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
            NavDestinationItem(ROUTE_LIVE_TV, strings.navLiveTv, Icons.Filled.LiveTv, Icons.Outlined.LiveTv),
            NavDestinationItem(ROUTE_EPG_GUIDE, strings.navGuide, Icons.Filled.CalendarViewDay, Icons.Outlined.CalendarViewDay),
            NavDestinationItem(ROUTE_FAVORITES, strings.navFavorites, Icons.Filled.Star, Icons.Outlined.StarBorder),
            NavDestinationItem(ROUTE_SEARCH, strings.navSearch, Icons.Filled.Search, Icons.Outlined.Search),
            NavDestinationItem(ROUTE_SETTINGS, strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings)
        )
    }

    KurdVisionTheme(language = activeLanguage) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

        fun navigateTo(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MidnightNavy)
        ) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MidnightNavy,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useNavigationRail && activePlayerChannel == null) {
                        NavigationBar(
                            containerColor = SecondaryNavy,
                            contentColor = PureWhite,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MidnightNavy,
                                        selectedTextColor = Turquoise,
                                        indicatorColor = Turquoise,
                                        unselectedIconColor = MutedSlate,
                                        unselectedTextColor = MutedSlate
                                    ),
                                    modifier = Modifier.testTag("nav_bar_${item.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = SecondaryNavy,
                            contentColor = PureWhite,
                            header = {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Brush.linearGradient(listOf(Turquoise, Violet))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LiveTv,
                                            contentDescription = strings.appName,
                                            tint = PureWhite
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "KV TV",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Turquoise,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(92.dp)
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MidnightNavy,
                                        selectedTextColor = Turquoise,
                                        indicatorColor = Turquoise,
                                        unselectedIconColor = MutedSlate,
                                        unselectedTextColor = MutedSlate
                                    ),
                                    modifier = Modifier.testTag("nav_rail_${item.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    allChannels = allChannels,
                                    recentChannels = recentChannels,
                                    favoriteIds = favoriteIds,
                                    selectedCategory = selectedCategory,
                                    strings = strings,
                                    getSchedule = { viewModel.getSchedule(it) },
                                    onSelectCategory = { viewModel.selectCategory(it) },
                                    onPlayChannel = { viewModel.openPlayer(it) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onOpenLiveGrid = { cat ->
                                        viewModel.selectCategory(cat)
                                        navigateTo(ROUTE_LIVE_TV)
                                    }
                                )
                            }
                            composable(ROUTE_LIVE_TV) {
                                LiveTvScreen(
                                    allChannels = allChannels,
                                    selectedCategory = selectedCategory,
                                    favoriteIds = favoriteIds,
                                    strings = strings,
                                    getSchedule = { viewModel.getSchedule(it) },
                                    onSelectCategory = { viewModel.selectCategory(it) },
                                    onPlayChannel = { viewModel.openPlayer(it) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) }
                                )
                            }
                            composable(ROUTE_EPG_GUIDE) {
                                EpgGuideScreen(
                                    channels = allChannels,
                                    strings = strings,
                                    getSchedule = { viewModel.getSchedule(it) },
                                    onPlayChannel = { viewModel.openPlayer(it) }
                                )
                            }
                            composable(ROUTE_FAVORITES) {
                                FavoritesScreen(
                                    favoriteChannels = favoriteChannels,
                                    strings = strings,
                                    getSchedule = { viewModel.getSchedule(it) },
                                    onPlayChannel = { viewModel.openPlayer(it) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) }
                                )
                            }
                            composable(ROUTE_SEARCH) {
                                SearchScreen(
                                    query = searchQuery,
                                    allChannels = allChannels,
                                    favoriteIds = favoriteIds,
                                    strings = strings,
                                    getSchedule = { viewModel.getSchedule(it) },
                                    onQueryChange = { viewModel.updateSearchQuery(it) },
                                    onPlayChannel = { viewModel.openPlayer(it) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) }
                                )
                            }
                            composable(ROUTE_SETTINGS) {
                                SettingsScreen(
                                    preferences = preferences,
                                    devices = devices,
                                    customChannels = customChannels,
                                    currentDeviceId = viewModel.currentDeviceId,
                                    strings = strings,
                                    onLanguageChange = { viewModel.updateLanguage(it) },
                                    onQualityChange = { viewModel.updateQuality(it) },
                                    onSubtitlesChange = { viewModel.updateSubtitlesEnabled(it) },
                                    onSyncSources = { m3u, xmltv, api ->
                                        viewModel.syncRemoteSources(m3u, xmltv, api)
                                    },
                                    onAddCustomChannel = { name, url, logo, cat, type ->
                                        viewModel.addCustomChannel(name, url, logo, cat, type)
                                    },
                                    onDeleteCustomChannel = { viewModel.deleteCustomChannel(it) },
                                    onRemoveDevice = { viewModel.removeDevice(it) }
                                )
                            }
                        }
                    }
                }
            }

            val playerChannel = activePlayerChannel
            if (playerChannel != null) {
                val currentProg = remember(playerChannel.id) {
                    viewModel.getSchedule(playerChannel).firstOrNull()
                }
                VideoPlayerScreen(
                    channel = playerChannel,
                    allChannels = allChannels,
                    currentProgram = currentProg,
                    isFavorite = favoriteIds.contains(playerChannel.id),
                    preferredQuality = preferredQuality,
                    subtitlesEnabled = subtitlesEnabled,
                    strings = strings,
                    onSelectChannel = { viewModel.openPlayer(it) },
                    onSwitchRelative = { viewModel.switchChannelRelative(it) },
                    onToggleFavorite = { viewModel.toggleFavorite(playerChannel) },
                    onQualitySelected = { viewModel.updateQuality(it) },
                    onClose = { viewModel.closePlayer() }
                )
            }
        }
    }
}
