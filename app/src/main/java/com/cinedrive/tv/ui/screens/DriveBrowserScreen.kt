package com.cinedrive.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinedrive.tv.R
import com.cinedrive.tv.data.drive.DriveFileDto
import com.cinedrive.tv.data.drive.ExternalSubtitleRef
import com.cinedrive.tv.data.drive.GoogleDriveApi
import com.cinedrive.tv.data.drive.SharedDriveDto
import com.cinedrive.tv.data.prefs.AppSettings
import com.cinedrive.tv.data.prefs.DriveFolderConfig
import com.cinedrive.tv.data.scanner.MediaFilenameParser
import com.cinedrive.tv.ui.components.EditorialFungiIllustration
import com.cinedrive.tv.ui.components.QualityBadgePill
import com.cinedrive.tv.ui.components.SporePlayIcon
import com.cinedrive.tv.ui.components.SporeRingLoader
import com.cinedrive.tv.ui.components.TvActionButton
import com.cinedrive.tv.ui.theme.CineColors
import kotlinx.coroutines.launch

private data class FolderCrumb(
    val id: String,
    val name: String,
    val isSharedDrive: Boolean = false
)

@Composable
fun DriveBrowserScreen(
    settings: AppSettings,
    driveApi: GoogleDriveApi,
    onPlayDirectFile: (DriveFileDto, List<ExternalSubtitleRef>) -> Unit,
    onToggleLibraryFolder: (DriveFolderConfig) -> Unit
) {
    val scope = rememberCoroutineScope()
    var stack by remember { mutableStateOf(listOf(FolderCrumb("root", "Mi unidad"))) }
    var sharedDrives by remember { mutableStateOf<List<SharedDriveDto>>(emptyList()) }
    var itemsInFolder by remember { mutableStateOf<List<DriveFileDto>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val currentFolder = stack.last()
    val selectedFolderIds = remember(settings.selectedFolders) {
        settings.selectedFolders.map { it.id }.toSet()
    }

    fun loadCurrentFolder() {
        if (!settings.isDriveConnected) return
        scope.launch {
            loading = true
            errorMsg = null
            runCatching {
                if (sharedDrives.isEmpty()) {
                    sharedDrives = driveApi.listSharedDrives()
                }
                driveApi.listFolderContents(currentFolder.id)
            }.onSuccess { files ->
                itemsInFolder = files.filter { it.isFolder || it.isVideoFile }
            }.onFailure { err ->
                errorMsg = err.message ?: "Error al listar archivos de Google Drive"
            }
            loading = false
        }
    }

    LaunchedEffect(currentFolder.id, settings.isDriveConnected) {
        loadCurrentFolder()
    }

    if (!settings.isDriveConnected) {
        Box(modifier = Modifier.fillMaxSize().padding(36.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                EditorialFungiIllustration(width = 190.dp)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Conecta tu cuenta de Google Drive en Ajustes para explorar tus carpetas y reproducir en 4K.",
                    color = CineColors.TextSecondary,
                    fontSize = 16.sp
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Explorar Google Drive",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = stack.joinToString("  /  ") { it.name },
                    color = CineColors.PlexGold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (stack.size > 1) {
                    TvActionButton(
                        text = "Subir",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = { stack = stack.dropLast(1) }
                    )
                }
                val isCurrentSelected = currentFolder.id in selectedFolderIds
                TvActionButton(
                    text = if (isCurrentSelected) "En Biblioteca" else "Indexar esta carpeta",
                    icon = if (isCurrentSelected) Icons.Default.CheckCircle else Icons.Default.AddCircleOutline,
                    selected = isCurrentSelected,
                    onClick = {
                        onToggleLibraryFolder(
                            DriveFolderConfig(
                                id = currentFolder.id,
                                name = currentFolder.name,
                                isSharedDrive = currentFolder.isSharedDrive
                            )
                        )
                    }
                )
                TvActionButton(
                    text = "Recargar",
                    icon = Icons.Default.Refresh,
                    onClick = { loadCurrentFolder() }
                )
            }
        }

        // Quick Drive Root Switcher (My Drive + Compartidos conmigo + Shared Drives)
        Spacer(Modifier.height(14.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                val isRootActive = stack.first().id == "root"
                TvActionButton(
                    text = "Mi unidad",
                    icon = Icons.Default.Cloud,
                    selected = isRootActive,
                    primary = isRootActive,
                    onClick = { stack = listOf(FolderCrumb("root", "Mi unidad")) }
                )
            }
            item {
                val isSharedActive = stack.first().id == "sharedWithMe"
                TvActionButton(
                    text = "Compartidos conmigo",
                    icon = Icons.Default.Cloud,
                    selected = isSharedActive,
                    primary = isSharedActive,
                    onClick = { stack = listOf(FolderCrumb("sharedWithMe", "Compartidos conmigo")) }
                )
            }
            items(sharedDrives, key = { it.id }) { sd ->
                val isActive = stack.first().id == sd.id
                TvActionButton(
                    text = sd.name,
                    icon = Icons.Default.Cloud,
                    selected = isActive,
                    primary = isActive,
                    onClick = { stack = listOf(FolderCrumb(sd.id, sd.name, isSharedDrive = true)) }
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        when {
            loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        SporeRingLoader(size = 58.dp)
                        Spacer(Modifier.height(10.dp))
                        Text("Cargando carpeta de Google Drive...", color = CineColors.TextSecondary, fontSize = 14.sp)
                    }
                }
            }

            errorMsg != null -> {
                Text(text = "Error: $errorMsg", color = CineColors.ErrorRed, fontSize = 15.sp)
            }

            itemsInFolder.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        EditorialFungiIllustration(width = 180.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "No hay carpetas ni videos en esta ubicación.",
                            color = CineColors.TextSecondary,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    items(itemsInFolder, key = { it.id }) { entry ->
                        DriveEntryRow(
                            file = entry,
                            isIndexedFolder = entry.isFolder && entry.effectiveId in selectedFolderIds,
                            onClick = {
                                if (entry.isFolder) {
                                    stack = stack + FolderCrumb(entry.effectiveId, entry.name)
                                } else {
                                    scope.launch {
                                        val resolvedEntry = if (entry.isShortcut) entry.copy(id = entry.effectiveId, mimeType = entry.effectiveMimeType) else entry
                                        val parentToSearch = if (currentFolder.id == "sharedWithMe") {
                                            resolvedEntry.parents.firstOrNull().orEmpty()
                                        } else {
                                            currentFolder.id
                                        }
                                        val subs = driveApi.findExternalSubtitlesInFolder(parentToSearch, resolvedEntry)
                                        onPlayDirectFile(resolvedEntry, subs)
                                    }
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
private fun DriveEntryRow(
    file: DriveFileDto,
    isIndexedFolder: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val parsed = remember(file.id) {
        if (file.isVideoFile) {
            MediaFilenameParser.parse(
                file.name,
                videoWidth = file.videoMediaMetadata?.width ?: 0,
                videoHeight = file.videoMediaMetadata?.height ?: 0
            )
        } else null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (focused) CineColors.SurfaceElevated else CineColors.SurfaceDark)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) CineColors.PlexGold else CineColors.BorderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (file.isFolder) {
            Icon(
                painter = painterResource(R.drawable.cd_ic_drive_folder),
                contentDescription = null,
                tint = if (focused) CineColors.TerracottaBright else CineColors.Terracotta,
                modifier = Modifier.size(26.dp)
            )
        } else {
            SporePlayIcon(
                tint = if (focused) CineColors.Terracotta else CineColors.AccentSage,
                size = 26.dp
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.name,
                color = if (focused) CineColors.PlexGold else Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!file.isFolder && file.sizeBytes > 0L) {
                val gb = file.sizeBytes / (1024.0 * 1024.0 * 1024.0)
                val sizeLabel = if (gb >= 1.0) String.format("%.2f GB", gb) else String.format("%.0f MB", file.sizeBytes / (1024.0 * 1024.0))
                Text(
                    text = sizeLabel,
                    color = CineColors.TextSecondary,
                    fontSize = 12.sp
                )
            } else if (isIndexedFolder) {
                Text(
                    text = "Carpeta incluida en el escaneo de Biblioteca",
                    color = CineColors.SuccessGreen,
                    fontSize = 12.sp
                )
            }
        }

        if (parsed != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (parsed.resolutionLabel.isNotBlank()) QualityBadgePill(parsed.resolutionLabel)
                if (parsed.hdrLabel.isNotBlank()) QualityBadgePill(parsed.hdrLabel)
                if (parsed.codecLabel.isNotBlank()) QualityBadgePill(parsed.codecLabel)
            }
        }
    }
}
