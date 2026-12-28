package com.cinedrive.tv

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinedrive.tv.data.db.MediaItemEntity
import com.cinedrive.tv.data.prefs.AppSettings
import com.cinedrive.tv.player.PlayerActivity
import com.cinedrive.tv.ui.components.BotanicalBackgroundOverlay
import com.cinedrive.tv.ui.components.MushroomCinemaLogo
import com.cinedrive.tv.ui.screens.DriveBrowserScreen
import com.cinedrive.tv.ui.screens.HomeScreen
import com.cinedrive.tv.ui.screens.MovieDetailScreen
import com.cinedrive.tv.ui.screens.MoviesScreen
import com.cinedrive.tv.ui.screens.SearchScreen
import com.cinedrive.tv.ui.screens.SeriesDetailScreen
import com.cinedrive.tv.ui.screens.SeriesScreen
import com.cinedrive.tv.ui.screens.SettingsScreen
import com.cinedrive.tv.ui.theme.CineColors
import com.cinedrive.tv.ui.theme.CineDriveTheme
import kotlinx.coroutines.launch

private enum class NavTab(val label: String, val icon: ImageVector? = null, val drawableRes: Int? = null) {
    HOME("Inicio", drawableRes = R.drawable.cd_ic_home_fungi),
    MOVIES("Películas", icon = Icons.Default.Movie),
    SERIES("Series", icon = Icons.Default.Tv),
    DRIVE("Drive", drawableRes = R.drawable.cd_ic_drive_folder),
    SEARCH("Buscar", drawableRes = R.drawable.cd_ic_search_forest),
    SETTINGS("Ajustes", icon = Icons.Default.Settings)
}

private sealed class DetailOverlay {
    data class Movie(val fileId: String) : DetailOverlay()
    data class Series(val seriesTitle: String) : DetailOverlay()
}

class MainActivity : ComponentActivity() {

    private val app by lazy { application as CineDriveApp }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Start embedded Wi-Fi setup portal so user can configure from phone/PC anytime
        val portalUrl = app.pairingServer.start()

        setContent {
            CineDriveTheme {
                CineDriveMainScreen(
                    app = app,
                    portalUrl = portalUrl,
                    onDirectGoogleLogin = { clientId ->
                        if (clientId.isBlank()) {
                            Toast.makeText(this, "Escanea el código QR para configurar Google Client ID", Toast.LENGTH_LONG).show()
                        } else {
                            app.pairingServer.start()
                            val authUrl = app.authManager.buildAuthorizationUrl(clientId)
                            try {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)))
                            } catch (e: ActivityNotFoundException) {
                                Toast.makeText(
                                    this,
                                    "Esta TV no tiene navegador web. Escanea el código QR con tu celular.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    onLaunchPlayer = { item, fromBeginning ->
                        startActivity(PlayerActivity.createIntent(this, item, fromBeginning))
                    },
                    onLaunchDirectFile = { file, subs ->
                        startActivity(PlayerActivity.createDirectFileIntent(this, file.id, file.name, subs))
                    }
                )
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Support Xbox/Bluetooth gamepads (A = Select, B = Back) across all menus
        if (event.keyCode == KeyEvent.KEYCODE_BUTTON_A) {
            val mapped = KeyEvent(
                event.downTime,
                event.eventTime,
                event.action,
                KeyEvent.KEYCODE_DPAD_CENTER,
                event.repeatCount,
                event.metaState
            )
            return super.dispatchKeyEvent(mapped)
        }
        if (event.keyCode == KeyEvent.KEYCODE_BUTTON_B) {
            val mapped = KeyEvent(
                event.downTime,
                event.eventTime,
                event.action,
                KeyEvent.KEYCODE_BACK,
                event.repeatCount,
                event.metaState
            )
            return super.dispatchKeyEvent(mapped)
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        app.pairingServer.stop()
        super.onDestroy()
    }
}

@Composable
private fun CineDriveMainScreen(
    app: CineDriveApp,
    portalUrl: String,
    onDirectGoogleLogin: (String) -> Unit,
    onLaunchPlayer: (MediaItemEntity, Boolean) -> Unit,
    onLaunchDirectFile: (com.cinedrive.tv.data.drive.DriveFileDto, List<com.cinedrive.tv.data.drive.ExternalSubtitleRef>) -> Unit
) {
    val scope = rememberCoroutineScope()
    val settings by app.settingsStore.settingsFlow.collectAsState(initial = AppSettings())
    val scanState by app.libraryScanner.scanState.collectAsState()
    val allItems by app.mediaDao.observeAll().collectAsState(initial = emptyList())
    val movies by app.mediaDao.observeMovies().collectAsState(initial = emptyList())
    val movies4K by app.mediaDao.observe4KMovies().collectAsState(initial = emptyList())
    val episodes by app.mediaDao.observeAllEpisodes().collectAsState(initial = emptyList())
    val continueWatching by app.mediaDao.observeContinueWatching().collectAsState(initial = emptyList())

    var activeTab by remember { mutableStateOf(NavTab.HOME) }
    var detailOverlay by remember { mutableStateOf<DetailOverlay?>(null) }

    // Trigger background auto-refresh if connected and library is empty on launch
    LaunchedEffect(settings.isDriveConnected) {
        if (settings.isDriveConnected && allItems.isEmpty() && settings.lastScanTimestamp == 0L && !scanState.isScanning) {
            app.libraryScanner.scanLibrary()
        }
    }

    BackHandler(enabled = detailOverlay != null || activeTab != NavTab.HOME) {
        if (detailOverlay != null) {
            detailOverlay = null
        } else {
            activeTab = NavTab.HOME
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CineColors.BgForest)
    ) {
        // Subtle minimalist botanical line art background
        BotanicalBackgroundOverlay()

        val currentOverlay = detailOverlay
        if (currentOverlay != null) {
            when (currentOverlay) {
                is DetailOverlay.Movie -> {
                    val movie by app.mediaDao.observeById(currentOverlay.fileId).collectAsState(initial = null)
                    val target = movie ?: allItems.firstOrNull { it.driveFileId == currentOverlay.fileId }
                    if (target != null) {
                        MovieDetailScreen(
                            movie = target,
                            onPlay = { fromStart -> onLaunchPlayer(target, fromStart) },
                            onToggleWatched = {
                                scope.launch {
                                    app.mediaDao.setWatched(target.driveFileId, !target.watched)
                                }
                            },
                            onBack = { detailOverlay = null }
                        )
                    } else {
                        detailOverlay = null
                    }
                }

                is DetailOverlay.Series -> {
                    val seriesEpisodes by app.mediaDao
                        .observeEpisodesForSeries(currentOverlay.seriesTitle)
                        .collectAsState(initial = emptyList())
                    SeriesDetailScreen(
                        seriesTitle = currentOverlay.seriesTitle,
                        episodes = seriesEpisodes,
                        onPlayEpisode = { ep -> onLaunchPlayer(ep, false) },
                        onBack = { detailOverlay = null }
                    )
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                // Dark Forest Left Navigation Rail
                TvNavigationRail(
                    activeTab = activeTab,
                    isDriveConnected = settings.isDriveConnected,
                    onSelectTab = { activeTab = it }
                )

                // Active Content Area
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        NavTab.HOME -> HomeScreen(
                            settings = settings,
                            portalUrl = portalUrl,
                            scanState = scanState,
                            continueWatching = continueWatching,
                            movies = movies,
                            movies4K = movies4K,
                            episodes = episodes,
                            onPlayItem = { item -> onLaunchPlayer(item, false) },
                            onOpenMovieDetail = { movie -> detailOverlay = DetailOverlay.Movie(movie.driveFileId) },
                            onOpenSeriesDetail = { seriesTitle -> detailOverlay = DetailOverlay.Series(seriesTitle) },
                            onTriggerScan = { scope.launch { app.libraryScanner.scanLibrary() } },
                            onOpenSettings = { activeTab = NavTab.SETTINGS },
                            onOpenDriveBrowser = { activeTab = NavTab.DRIVE },
                            onOpenSearch = { activeTab = NavTab.SEARCH },
                            onDirectGoogleLogin = { onDirectGoogleLogin(settings.clientId) }
                        )

                        NavTab.MOVIES -> MoviesScreen(
                            movies = movies,
                            onOpenMovieDetail = { movie -> detailOverlay = DetailOverlay.Movie(movie.driveFileId) }
                        )

                        NavTab.SERIES -> SeriesScreen(
                            episodes = episodes,
                            onOpenSeriesDetail = { seriesTitle -> detailOverlay = DetailOverlay.Series(seriesTitle) }
                        )

                        NavTab.DRIVE -> DriveBrowserScreen(
                            settings = settings,
                            driveApi = app.driveApi,
                            onPlayDirectFile = onLaunchDirectFile,
                            onToggleLibraryFolder = { folder ->
                                scope.launch { app.settingsStore.toggleFolder(folder) }
                            }
                        )

                        NavTab.SEARCH -> SearchScreen(
                            allItems = allItems,
                            onOpenMovieDetail = { movie -> detailOverlay = DetailOverlay.Movie(movie.driveFileId) },
                            onOpenSeriesDetail = { seriesTitle -> detailOverlay = DetailOverlay.Series(seriesTitle) }
                        )

                        NavTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            portalUrl = portalUrl,
                            scanState = scanState,
                            totalLibraryCount = allItems.size,
                            onTriggerScan = { scope.launch { app.libraryScanner.scanLibrary() } },
                            onClearSelectedFolders = {
                                scope.launch { app.settingsStore.saveSelectedFolders(emptyList()) }
                            },
                            onOpenDriveBrowser = { activeTab = NavTab.DRIVE },
                            onSelectBufferProfile = { profile ->
                                scope.launch { app.settingsStore.saveBufferProfile(profile) }
                            },
                            onSelectSubtitleScale = { scale ->
                                scope.launch { app.settingsStore.saveSubtitleFontScale(scale) }
                            },
                            onDirectGoogleLogin = { onDirectGoogleLogin(settings.clientId) },
                            onDisconnectDrive = {
                                scope.launch {
                                    app.settingsStore.clearDriveAuth()
                                    app.authManager.invalidateMemoryCache()
                                    app.mediaDao.clearAll()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvNavigationRail(
    activeTab: NavTab,
    isDriveConnected: Boolean,
    onSelectTab: (NavTab) -> Unit
) {
    Column(
        modifier = Modifier
            .width(164.dp)
            .fillMaxHeight()
            .background(CineColors.BgDeepForest)
            .border(width = 1.dp, color = CineColors.MutedMoss.copy(alpha = 0.35f))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Brand Logo (Mushroom + Cinema emblem)
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            MushroomCinemaLogo(size = 32.dp)
            Column {
                Text(
                    text = "CineDrive",
                    color = CineColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (isDriveConnected) "▲ Drive activo" else "4K Forest UI",
                    color = if (isDriveConnected) CineColors.SuccessGreen else CineColors.Terracotta,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        NavTab.entries.forEach { tab ->
            NavRailItem(
                tab = tab,
                selected = tab == activeTab,
                onClick = { onSelectTab(tab) }
            )
        }
    }
}

@Composable
private fun NavRailItem(
    tab: NavTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    val bg = when {
        focused -> CineColors.PlexGold
        selected -> CineColors.SurfaceElevated
        else -> Color.Transparent
    }
    val fg = when {
        focused -> CineColors.BgObsidian
        selected -> CineColors.PlexGold
        else -> CineColors.TextSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) Color.White else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (tab.drawableRes != null) {
            Icon(
                painter = painterResource(tab.drawableRes),
                contentDescription = tab.label,
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
        } else if (tab.icon != null) {
            Icon(tab.icon, contentDescription = tab.label, tint = fg, modifier = Modifier.size(20.dp))
        }
        Text(
            text = tab.label,
            color = fg,
            fontSize = 14.sp,
            fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium
        )
    }
}
