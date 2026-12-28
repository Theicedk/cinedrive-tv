package com.cinedrive.tv.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinedrive.tv.R
import com.cinedrive.tv.data.db.MediaItemEntity
import com.cinedrive.tv.data.prefs.AppSettings
import com.cinedrive.tv.data.prefs.DriveFolderConfig
import com.cinedrive.tv.data.scanner.ScanProgressState
import com.cinedrive.tv.data.server.QrCodeGenerator
import com.cinedrive.tv.ui.components.ContinueWatchingCard
import com.cinedrive.tv.ui.components.DefaultUserAvatar
import com.cinedrive.tv.ui.components.DriveStatusBadge
import com.cinedrive.tv.ui.components.EditorialFungiIllustration
import com.cinedrive.tv.ui.components.HeroBanner
import com.cinedrive.tv.ui.components.MushroomCinemaLogo
import com.cinedrive.tv.ui.components.PosterMediaCard
import com.cinedrive.tv.ui.components.SectionMyceliumDivider
import com.cinedrive.tv.ui.components.SporeRingLoader
import com.cinedrive.tv.ui.components.TvActionButton
import com.cinedrive.tv.ui.theme.CineColors

data class SeriesGroupSummary(
    val seriesTitle: String,
    val posterUrl: String,
    val backdropUrl: String,
    val year: Int?,
    val rating: Double,
    val episodeCount: Int,
    val seasonCount: Int,
    val has4K: Boolean,
    val hdrLabel: String,
    val representative: MediaItemEntity
)

fun groupEpisodesBySeries(episodes: List<MediaItemEntity>): List<SeriesGroupSummary> {
    return episodes.groupBy { it.seriesTitle.ifBlank { it.title } }.map { (seriesName, eps) ->
        val first = eps.first()
        SeriesGroupSummary(
            seriesTitle = seriesName,
            posterUrl = eps.firstNotNullOfOrNull { it.bestPosterUrl.takeIf { u -> u.isNotBlank() } }.orEmpty(),
            backdropUrl = eps.firstNotNullOfOrNull { it.bestBackdropUrl.takeIf { u -> u.isNotBlank() } }.orEmpty(),
            year = first.year,
            rating = eps.maxOfOrNull { it.rating } ?: 0.0,
            episodeCount = eps.size,
            seasonCount = eps.map { it.seasonNumber }.distinct().size,
            has4K = eps.any { it.is4K },
            hdrLabel = eps.firstNotNullOfOrNull { it.hdrLabel.takeIf { h -> h.isNotBlank() } }.orEmpty(),
            representative = first
        )
    }.sortedBy { it.seriesTitle.lowercase() }
}

@Composable
fun HomeScreen(
    settings: AppSettings,
    portalUrl: String,
    scanState: ScanProgressState,
    continueWatching: List<MediaItemEntity>,
    movies: List<MediaItemEntity>,
    movies4K: List<MediaItemEntity>,
    episodes: List<MediaItemEntity>,
    onPlayItem: (MediaItemEntity) -> Unit,
    onOpenMovieDetail: (MediaItemEntity) -> Unit,
    onOpenSeriesDetail: (String) -> Unit,
    onTriggerScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDriveBrowser: () -> Unit,
    onOpenSearch: () -> Unit,
    onDirectGoogleLogin: () -> Unit
) {
    val seriesList = remember(episodes) { groupEpisodesBySeries(episodes) }

    // Onboarding when Drive is not connected yet
    if (!settings.isDriveConnected) {
        OnboardingConnectView(
            portalUrl = portalUrl,
            onDirectGoogleLogin = onDirectGoogleLogin,
            onOpenSettings = onOpenSettings
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Natural Forest CineDrive Header + Search Pill + User Avatar
        item {
            HomeTopHeader(
                accountEmail = settings.accountEmail,
                onOpenSearch = onOpenSearch,
                onOpenSettings = onOpenSettings
            )
        }

        // Scanning banner
        if (scanState.isScanning) {
            item {
                ScanBanner(scanState)
            }
        }

        // Empty library prompt (Drive connected, but no videos scanned yet)
        if (movies.isEmpty() && episodes.isEmpty()) {
            item {
                EmptyLibraryCard(
                    accountEmail = settings.accountEmail,
                    isScanning = scanState.isScanning,
                    lastError = scanState.lastError,
                    onTriggerScan = onTriggerScan,
                    onOpenDriveBrowser = onOpenDriveBrowser,
                    onOpenSettings = onOpenSettings
                )
            }
            return@LazyColumn
        }

        // Featured Hero Banner (prefer 4K movie with backdrop)
        val heroItem = movies4K.firstOrNull { it.backdropUrl.isNotBlank() }
            ?: movies.firstOrNull { it.backdropUrl.isNotBlank() }
            ?: movies4K.firstOrNull()
            ?: movies.firstOrNull()
            ?: episodes.firstOrNull()

        if (heroItem != null) {
            item {
                HeroBanner(
                    item = heroItem,
                    onPlay = { onPlayItem(heroItem) },
                    onDetails = {
                        if (heroItem.isEpisode) onOpenSeriesDetail(heroItem.seriesTitle)
                        else onOpenMovieDetail(heroItem)
                    }
                )
            }
        }

        // Continue Watching row
        if (continueWatching.isNotEmpty()) {
            item {
                SectionMyceliumDivider()
                Spacer(Modifier.height(6.dp))
                SectionHeader("Continuar viendo", "${continueWatching.size} en progreso")
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    items(continueWatching, key = { it.driveFileId }) { item ->
                        ContinueWatchingCard(
                            item = item,
                            onClick = { onPlayItem(item) }
                        )
                    }
                }
            }
        }

        // 4K UHD Showcase row
        if (movies4K.isNotEmpty()) {
            item {
                SectionHeader("Cine 4K UHD · HDR", "${movies4K.size} títulos en ultra alta definición")
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    items(movies4K.take(25), key = { "4k_${it.driveFileId}" }) { movie ->
                        PosterMediaCard(
                            title = movie.title,
                            subtitle = listOfNotNull(
                                movie.year?.toString(),
                                movie.formattedFileSize().takeIf { it.isNotBlank() }
                            ).joinToString(" · "),
                            posterUrl = movie.bestPosterUrl,
                            is4K = movie.is4K,
                            hdrLabel = movie.hdrLabel,
                            rating = movie.rating,
                            progressFraction = movie.progressFraction,
                            watched = movie.watched,
                            onClick = { onOpenMovieDetail(movie) }
                        )
                    }
                }
            }
        }

        // Drive Folders quick row (selected folders or Drive Browser shortcut)
        item {
            SectionMyceliumDivider()
            Spacer(Modifier.height(6.dp))
            val folderCards = if (settings.selectedFolders.isNotEmpty()) {
                settings.selectedFolders
            } else {
                listOf(DriveFolderConfig("root", "Mi unidad · Explorar Google Drive"))
            }
            SectionHeader("Carpetas de tu Drive", "Acceso directo a tu almacenamiento")
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(folderCards, key = { it.id }) { folder ->
                    HomeDriveFolderChip(
                        name = folder.name,
                        onClick = onOpenDriveBrowser
                    )
                }
            }
        }

        // All Recent Movies
        if (movies.isNotEmpty()) {
            item {
                SectionHeader("Agregados recientemente", "${movies.size} películas en Google Drive")
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    items(movies.take(30), key = { "mv_${it.driveFileId}" }) { movie ->
                        PosterMediaCard(
                            title = movie.title,
                            subtitle = movie.year?.toString().orEmpty(),
                            posterUrl = movie.bestPosterUrl,
                            is4K = movie.is4K,
                            hdrLabel = movie.hdrLabel,
                            rating = movie.rating,
                            progressFraction = movie.progressFraction,
                            watched = movie.watched,
                            onClick = { onOpenMovieDetail(movie) }
                        )
                    }
                }
            }
        }

        // TV Shows row
        if (seriesList.isNotEmpty()) {
            item {
                SectionHeader("Series", "${seriesList.size} series")
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    items(seriesList, key = { "sr_${it.seriesTitle}" }) { series ->
                        PosterMediaCard(
                            title = series.seriesTitle,
                            subtitle = "${series.seasonCount} temp · ${series.episodeCount} eps",
                            posterUrl = series.posterUrl,
                            is4K = series.has4K,
                            hdrLabel = series.hdrLabel,
                            rating = series.rating,
                            onClick = { onOpenSeriesDetail(series.seriesTitle) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    accountEmail: String,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var searchFocused by remember { mutableStateOf(false) }
    var avatarFocused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MushroomCinemaLogo(size = 38.dp)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "CineDrive",
                    color = CineColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                DriveStatusBadge(
                    isConnected = true,
                    label = if (accountEmail.isNotBlank()) "Drive Activo · $accountEmail" else "Drive Activo"
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .width(310.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (searchFocused) CineColors.SurfaceElevated else CineColors.SurfaceDark)
                    .border(
                        width = if (searchFocused) 2.dp else 1.dp,
                        color = if (searchFocused) CineColors.Terracotta else CineColors.BorderSubtle,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .onFocusChanged { searchFocused = it.isFocused }
                    .focusable()
                    .clickable { onOpenSearch() }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.cd_ic_search_forest),
                    contentDescription = "Buscar",
                    tint = if (searchFocused) CineColors.Terracotta else CineColors.TextPrimary,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = "Buscar películas, series, carpetas...",
                    color = CineColors.TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Asset #20: Default Mushroom User Avatar (opens Settings/Profile)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .border(
                        width = if (avatarFocused) 2.dp else 0.dp,
                        color = if (avatarFocused) CineColors.Terracotta else Color.Transparent,
                        shape = RoundedCornerShape(99.dp)
                    )
                    .onFocusChanged { avatarFocused = it.isFocused }
                    .focusable()
                    .clickable { onOpenSettings() }
            ) {
                DefaultUserAvatar(size = 40.dp)
            }
        }
    }
}

@Composable
private fun HomeDriveFolderChip(
    name: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (focused) CineColors.SurfaceElevated else CineColors.SurfaceDark)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) CineColors.Terracotta else CineColors.BorderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.cd_ic_drive_folder),
            contentDescription = null,
            tint = if (focused) CineColors.Terracotta else CineColors.AccentSage,
            modifier = Modifier.size(21.dp)
        )
        Text(
            text = name,
            color = if (focused) CineColors.TerracottaBright else CineColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String = "") {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            color = CineColors.TextPrimary,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = CineColors.TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
fun ScanBanner(scanState: ScanProgressState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CineColors.SurfaceElevated)
            .border(1.dp, CineColors.PlexGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SporeRingLoader(size = 34.dp)
        Column {
            Text(
                text = "Actualizando catálogo desde Google Drive...",
                color = CineColors.PlexGold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = scanState.statusText,
                color = CineColors.TextPrimary,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun OnboardingConnectView(
    portalUrl: String,
    onDirectGoogleLogin: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val qrBitmap = remember(portalUrl) { QrCodeGenerator.generate(portalUrl, 440) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CineColors.SurfaceDark)
                .border(1.dp, CineColors.BorderSubtle, RoundedCornerShape(20.dp))
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(modifier = Modifier.weight(1.3f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MushroomCinemaLogo(size = 44.dp)
                    Text(
                        text = "BIENVENIDO A CINEDRIVE TV",
                        color = CineColors.Terracotta,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Tu cine 4K HDR directo desde Google Drive",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 38.sp
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Reproduce tus películas y series 4K/MKV/HEVC/HDR directamente en tu TCL Android TV sin mantener ninguna PC encendida.",
                    color = CineColors.TextSecondary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "Acceso listo en 1 clic (Google Drive y carátulas TMDB ya preconfigurados):",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "• Automático en este dispositivo: toca \"Iniciar sesión con Google\" y volverás solo a la app.\n• Desde tu celular hacia la TV: escanea el código QR y autoriza tu cuenta.",
                    color = CineColors.TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvActionButton(
                        text = "Iniciar sesión con Google",
                        icon = Icons.Default.CloudQueue,
                        primary = true,
                        onClick = onDirectGoogleLogin
                    )
                    TvActionButton(
                        text = "Ajustes",
                        icon = Icons.Default.Settings,
                        onClick = onOpenSettings
                    )
                }
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(CineColors.SurfaceCard)
                    .border(1.dp, CineColors.PlexGold.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (qrBitmap != null) {
                    Box(
                        modifier = Modifier
                            .size(165.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(8.dp)
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR de configuración",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Escanea con tu celular",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = portalUrl,
                    color = CineColors.PlexGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "(Mismo Wi-Fi que tu TV TCL)",
                    color = CineColors.TextMuted,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    accountEmail: String,
    isScanning: Boolean,
    lastError: String?,
    onTriggerScan: () -> Unit,
    onOpenDriveBrowser: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CineColors.SurfaceDark)
            .border(1.dp, CineColors.BorderSubtle, RoundedCornerShape(18.dp))
            .padding(32.dp)
    ) {
        EditorialFungiIllustration(width = 175.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Google Drive conectado (${accountEmail.ifBlank { "Cuenta activa" }})",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Tu biblioteca aún está vacía. Escanea tu Google Drive para importar tus películas y series 4K con carátulas automáticas, o explora tus carpetas directamente.",
            color = CineColors.TextSecondary,
            fontSize = 15.sp
        )
        if (!lastError.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(text = "Último error: $lastError", color = CineColors.ErrorRed, fontSize = 13.sp)
        }
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TvActionButton(
                text = if (isScanning) "Escaneando..." else "Escanear Google Drive",
                icon = Icons.Default.Refresh,
                primary = true,
                onClick = onTriggerScan
            )
            TvActionButton(
                text = "Explorar carpetas Drive",
                icon = Icons.Default.CloudQueue,
                onClick = onOpenDriveBrowser
            )
            TvActionButton(
                text = "Ajustes",
                icon = Icons.Default.Settings,
                onClick = onOpenSettings
            )
        }
    }
}
