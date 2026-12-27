package com.cinedrive.tv.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinedrive.tv.data.prefs.AppSettings
import com.cinedrive.tv.data.prefs.BufferProfile
import com.cinedrive.tv.data.scanner.ScanProgressState
import com.cinedrive.tv.data.server.QrCodeGenerator
import com.cinedrive.tv.ui.components.TvActionButton
import com.cinedrive.tv.ui.theme.CineColors

@Composable
fun SettingsScreen(
    settings: AppSettings,
    portalUrl: String,
    scanState: ScanProgressState,
    totalLibraryCount: Int,
    onTriggerScan: () -> Unit,
    onClearSelectedFolders: () -> Unit,
    onOpenDriveBrowser: () -> Unit,
    onSelectBufferProfile: (BufferProfile) -> Unit,
    onSelectSubtitleScale: (Float) -> Unit,
    onDisconnectDrive: () -> Unit
) {
    val qrBitmap = remember(portalUrl) { QrCodeGenerator.generate(portalUrl, 440) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        // Left Column: QR Code Wi-Fi Companion Setup Portal
        Column(
            modifier = Modifier
                .width(300.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(CineColors.SurfaceDark)
                .border(1.dp, CineColors.PlexGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "PORTAL DE CONFIGURACIÓN",
                color = CineColors.PlexGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Configura Google Drive y TMDB desde tu celular o PC",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(16.dp))

            if (qrBitmap != null) {
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(10.dp)
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "QR Configuración",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = portalUrl,
                color = CineColors.PlexGold,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Abre esta dirección en cualquier navegador conectado al mismo Wi-Fi que tu TV TCL.",
                color = CineColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }

        // Right Column: Scrollable Settings Cards
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Text(
                    text = "Ajustes",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Account & Library Card
            item {
                SettingsCard(title = "Google Drive y Biblioteca") {
                    Text(
                        text = if (settings.isDriveConnected) {
                            "Estado: Conectado (${settings.accountEmail.ifBlank { "Cuenta activa" }})"
                        } else {
                            "Estado: No conectado · Escanea el QR para vincular Google Drive"
                        },
                        color = if (settings.isDriveConnected) CineColors.SuccessGreen else CineColors.PlexGold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "TMDB (Carátulas/Sinopsis): ${if (settings.tmdbApiKey.isNotBlank()) "Configurado ✓" else "No configurado (puedes agregarlo desde el QR)"}",
                        color = CineColors.TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Videos indexados en TV: $totalLibraryCount · ${scanState.statusText.ifBlank { "Listo" }}",
                        color = CineColors.TextSecondary,
                        fontSize = 13.sp
                    )
                    if (!scanState.lastError.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(text = "Error: ${scanState.lastError}", color = CineColors.ErrorRed, fontSize = 12.sp)
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton(
                            text = if (scanState.isScanning) "Escaneando..." else "Escanear biblioteca",
                            icon = Icons.Default.Refresh,
                            primary = true,
                            onClick = onTriggerScan
                        )
                        if (settings.isDriveConnected) {
                            TvActionButton(
                                text = "Desconectar Drive",
                                icon = Icons.Default.CloudOff,
                                onClick = onDisconnectDrive
                            )
                        }
                    }
                }
            }

            // Selected Folders Card
            item {
                SettingsCard(title = "Carpetas de Google Drive a escanear") {
                    val folderDesc = if (settings.selectedFolders.isEmpty()) {
                        "Escaneando todo Google Drive (Mi unidad y Unidades compartidas)."
                    } else {
                        "Carpetas seleccionadas: ${settings.selectedFolders.joinToString(", ") { it.name }}"
                    }
                    Text(text = folderDesc, color = CineColors.TextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton(
                            text = "Elegir carpetas en Drive",
                            icon = Icons.Default.Folder,
                            onClick = onOpenDriveBrowser
                        )
                        if (settings.selectedFolders.isNotEmpty()) {
                            TvActionButton(
                                text = "Escanear todo Drive",
                                icon = Icons.Default.DeleteSweep,
                                onClick = onClearSelectedFolders
                            )
                        }
                    }
                }
            }

            // 4K Buffer Profile Card
            item {
                SettingsCard(title = "Rendimiento de Streaming 4K / HDR") {
                    Text(
                        text = "Ajusta el tamaño de buffer de Media3 ExoPlayer según el bitrate de tus archivos 4K y la memoria de tu TCL TV.",
                        color = CineColors.TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BufferProfile.entries.forEach { profile ->
                            val isSelected = settings.bufferProfile == profile
                            TvActionButton(
                                text = "${profile.label}  ·  ${profile.description}",
                                primary = isSelected,
                                selected = isSelected,
                                onClick = { onSelectBufferProfile(profile) }
                            )
                        }
                    }
                }
            }

            // Subtitle Size Card
            item {
                SettingsCard(title = "Tamaño de Subtítulos") {
                    val sizes = listOf(
                        0.85f to "Pequeño",
                        1.0f to "Normal",
                        1.25f to "Grande",
                        1.5f to "Extra Grande"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        sizes.forEach { (scale, label) ->
                            val isSelected = kotlin.math.abs(settings.subtitleFontScale - scale) < 0.05f
                            TvActionButton(
                                text = label,
                                primary = isSelected,
                                selected = isSelected,
                                onClick = { onSelectSubtitleScale(scale) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CineColors.SurfaceDark)
            .border(1.dp, CineColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(20.dp)
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        content()
    }
}
