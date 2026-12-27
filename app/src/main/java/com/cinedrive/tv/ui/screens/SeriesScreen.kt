package com.cinedrive.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinedrive.tv.data.db.MediaItemEntity
import com.cinedrive.tv.ui.components.EditorialFungiIllustration
import com.cinedrive.tv.ui.components.PosterMediaCard
import com.cinedrive.tv.ui.theme.CineColors

@Composable
fun SeriesScreen(
    episodes: List<MediaItemEntity>,
    onOpenSeriesDetail: (String) -> Unit
) {
    val seriesList = remember(episodes) { groupEpisodesBySeries(episodes) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp)
    ) {
        Text(
            text = "Series (${seriesList.size})",
            color = CineColors.TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(18.dp))

        if (seriesList.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EditorialFungiIllustration(width = 185.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "No se detectaron series todavía. Los episodios con formato S01E01 o en carpetas de Temporada aparecerán aquí automáticamente.",
                    color = CineColors.TextSecondary,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 165.dp),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                items(seriesList, key = { it.seriesTitle }) { series ->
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
