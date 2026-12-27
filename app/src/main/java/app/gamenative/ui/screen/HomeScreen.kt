package app.gamenative.ui.screen

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.gamenative.ui.component.LocalBarBlur
import app.gamenative.ui.component.barBlurSource
import app.gamenative.ui.component.rememberBarBlurState
import app.gamenative.ui.enums.HomeDestination
import app.gamenative.ui.model.HomeViewModel
import app.gamenative.ui.model.LibraryViewModel
import app.gamenative.ui.enums.LibraryTab
import app.gamenative.ui.enums.SortOption
import app.gamenative.ui.screen.downloads.HomeDownloadsScreen
import app.gamenative.ui.screen.library.HomeLibraryScreen
import app.gamenative.ui.theme.PluviaTheme
import app.gamenative.ui.theme.ThemeBackdrop

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    onChat: (Long) -> Unit,
    onClickExit: () -> Unit,
    onClickPlay: (String, Boolean) -> Unit,
    onTestGraphics: (String) -> Unit,
    onPlayWithDiagnostics: (String) -> Unit,
    onAiDebugRun: (String) -> Unit,
    onLogout: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    onGoOnline: () -> Unit,
    isOffline: Boolean = false,
    isSteamConnected: Boolean = false,
) {
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val libraryViewModel: LibraryViewModel = hiltViewModel()
    val hubOverride by viewModel.hubVisibility.collectAsStateWithLifecycle()
    val showHub = hubOverride ?: NexusHubPreferences.enabled(context)

    // Pressing back while logged in, confirm we want to close the app.
    BackHandler {
        if (showHub) {
            viewModel.setHubVisible(false)
        } else if (homeState.currentDestination != HomeDestination.Library) {
            viewModel.onDestination(HomeDestination.Library)
        } else {
            onClickExit()
        }
    }

    val content: @Composable () -> Unit = {
        if (showHub) {
            NexusWelcomeHub(
                isOffline = isOffline,
                isSteamConnected = isSteamConnected,
                onContinue = { viewModel.setHubVisible(false) },
                onLibrary = { viewModel.onDestination(HomeDestination.Library); viewModel.setHubVisible(false) },
                onDownloads = { viewModel.onDestination(HomeDestination.Downloads); viewModel.setHubVisible(false) },
                onRecent = {
                    libraryViewModel.openHubLibrary(LibraryTab.ALL, SortOption.RECENTLY_PLAYED)
                    viewModel.onDestination(HomeDestination.Library)
                    viewModel.setHubVisible(false)
                },
                onFavorites = {
                    libraryViewModel.openHubLibrary(LibraryTab.FAVORITES, null)
                    viewModel.onDestination(HomeDestination.Library)
                    viewModel.setHubVisible(false)
                },
                onSettings = { viewModel.setHubVisible(false); onNavigateRoute(PluviaScreen.Settings.route) },
            )
        } else when (homeState.currentDestination) {
            HomeDestination.Library -> HomeLibraryScreen(
                viewModel = libraryViewModel,
                onClickPlay = onClickPlay,
                onTestGraphics = onTestGraphics,
                onPlayWithDiagnostics = onPlayWithDiagnostics,
                onAiDebugRun = onAiDebugRun,
                onNavigateRoute = { route ->
                    if (route == NexusHubPreferences.ROUTE) viewModel.setHubVisible(true) else onNavigateRoute(route)
                },
                onLogout = onLogout,
                onGoOnline = onGoOnline,
                onDownloadsClick = { viewModel.onDestination(HomeDestination.Downloads) },
                isOffline = isOffline,
                isSteamConnected = isSteamConnected,
            )
            HomeDestination.Downloads -> HomeDownloadsScreen(
                onBack = { viewModel.onDestination(HomeDestination.Library) },
                onClickPlay = onClickPlay,
                onTestGraphics = onTestGraphics,
                onPlayWithDiagnostics = onPlayWithDiagnostics,
                onAiDebugRun = onAiDebugRun,
            )
        }
    }
    val barBlur = rememberBarBlurState()
    Box(modifier = Modifier.fillMaxSize()) {
        if (PluviaTheme.hasBackdrop) ThemeBackdrop(modifier = Modifier.barBlurSource(barBlur))
        if (barBlur == null) content() else CompositionLocalProvider(LocalBarBlur provides barBlur, content)
        NexusOffersOverlay(isOffline = isOffline, modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding())
    }
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL)
@Preview(
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
    device = "spec:width=1080px,height=1920px,dpi=440,orientation=landscape",
)
@Composable
private fun Preview_HomeScreenContent() {
    PluviaTheme {
        var destination: HomeDestination by remember {
            mutableStateOf(HomeDestination.Library)
        }
        HomeScreen(
            onChat = {},
            onClickPlay = { _, _ -> },
            onTestGraphics = { },
            onPlayWithDiagnostics = { },
            onAiDebugRun = { },
            onLogout = {},
            onNavigateRoute = {},
            onClickExit = {},
            onGoOnline = {},
        )
    }
}
