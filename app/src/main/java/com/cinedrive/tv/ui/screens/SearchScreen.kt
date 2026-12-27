package com.cinedrive.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinedrive.tv.R
import com.cinedrive.tv.data.db.MediaItemEntity
import com.cinedrive.tv.ui.components.EditorialFungiIllustration
import com.cinedrive.tv.ui.components.PosterMediaCard
import com.cinedrive.tv.ui.components.TvActionButton
import com.cinedrive.tv.ui.theme.CineColors

@Composable
fun SearchScreen(
    allItems: List<MediaItemEntity>,
    onOpenMovieDetail: (MediaItemEntity) -> Unit,
    onOpenSeriesDetail: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val quickTags = listOf("4K", "Dolby Vision", "HDR", "REMUX", "Acción", "Ciencia ficción", "Anime")

    val results = remember(allItems, query) {
        val q = query.trim()
        if (q.isBlank()) {
            allItems.sortedByDescending { it.is4K }.take(30)
        } else {
            allItems.filter { item ->
                item.title.contains(q, ignoreCase = true) ||
                    item.seriesTitle.contains(q, ignoreCase = true) ||
                    item.fileName.contains(q, ignoreCase = true) ||
                    item.genres.contains(q, ignoreCase = true) ||
                    item.resolutionLabel.contains(q, ignoreCase = true) ||
                    item.hdrLabel.contains(q, ignoreCase = true) ||
                    (q.equals("REMUX", ignoreCase = true) && item.isRemux)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp)
    ) {
        Text(
            text = "Buscar en tu biblioteca",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Título, serie, género, 4K, HDR...", color = CineColors.TextMuted) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.cd_ic_search_forest),
                        contentDescription = null,
                        tint = CineColors.Terracotta
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CineColors.PlexGold,
                    unfocusedBorderColor = CineColors.BorderSubtle,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = CineColors.PlexGold,
                    focusedContainerColor = CineColors.SurfaceDark,
                    unfocusedContainerColor = CineColors.SurfaceDark
                ),
                modifier = Modifier.weight(1f)
            )
            if (query.isNotBlank()) {
                TvActionButton(
                    text = "Limpiar",
                    icon = Icons.Default.Clear,
                    onClick = { query = "" }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            quickTags.forEach { tag ->
                TvActionButton(
                    text = tag,
                    selected = query.equals(tag, ignoreCase = true),
                    onClick = { query = if (query.equals(tag, ignoreCase = true)) "" else tag }
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        if (results.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EditorialFungiIllustration(width = 175.dp)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Sin resultados para \"$query\"",
                    color = CineColors.TextSecondary,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            items(results, key = { it.driveFileId }) { item ->
                PosterMediaCard(
                    title = if (item.isEpisode) item.seriesTitle else item.title,
                    subtitle = if (item.isEpisode) "T${item.seasonNumber}E${item.episodeNumber}" else item.year?.toString().orEmpty(),
                    posterUrl = item.bestPosterUrl,
                    is4K = item.is4K,
                    hdrLabel = item.hdrLabel,
                    rating = item.rating,
                    progressFraction = item.progressFraction,
                    watched = item.watched,
                    onClick = {
                        if (item.isEpisode) onOpenSeriesDetail(item.seriesTitle)
                        else onOpenMovieDetail(item)
                    }
                )
            }
        }
        }
    }
}
