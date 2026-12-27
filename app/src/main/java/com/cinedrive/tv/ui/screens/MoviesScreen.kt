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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinedrive.tv.data.db.MediaItemEntity
import com.cinedrive.tv.ui.components.EditorialFungiIllustration
import com.cinedrive.tv.ui.components.PosterMediaCard
import com.cinedrive.tv.ui.components.TvActionButton
import com.cinedrive.tv.ui.theme.CineColors

private enum class MovieFilter(val label: String) {
    ALL("Todas"),
    UHD_4K("Solo 4K UHD"),
    HDR("HDR / Dolby Vision"),
    UNWATCHED("Sin ver")
}

@Composable
fun MoviesScreen(
    movies: List<MediaItemEntity>,
    onOpenMovieDetail: (MediaItemEntity) -> Unit
) {
    var filter by remember { mutableStateOf(MovieFilter.ALL) }

    val filtered = remember(movies, filter) {
        when (filter) {
            MovieFilter.ALL -> movies
            MovieFilter.UHD_4K -> movies.filter { it.is4K }
            MovieFilter.HDR -> movies.filter { it.hdrLabel.isNotBlank() }
            MovieFilter.UNWATCHED -> movies.filter { !it.watched }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp)
    ) {
        Text(
            text = "Películas (${filtered.size})",
            color = CineColors.TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MovieFilter.entries.forEach { f ->
                TvActionButton(
                    text = f.label,
                    selected = filter == f,
                    primary = filter == f,
                    onClick = { filter = f }
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EditorialFungiIllustration(width = 185.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "No hay películas que coincidan con este filtro. Escanea tu Google Drive en Ajustes.",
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
                items(filtered, key = { it.driveFileId }) { movie ->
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
}
