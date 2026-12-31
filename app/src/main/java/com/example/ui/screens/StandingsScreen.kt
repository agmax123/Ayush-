package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LeagueStandingRow
import com.example.ui.GroundedSyncState
import com.example.ui.StandingsSortColumn
import com.example.ui.theme.ClubGold
import com.example.ui.theme.ClubGreen
import com.example.ui.theme.ClubMaroon
import com.example.ui.theme.DrawAmber
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.WinGreen

@Composable
fun StandingsScreen(
    rows: List<LeagueStandingRow>,
    sortColumn: StandingsSortColumn,
    sortAscending: Boolean,
    syncState: GroundedSyncState,
    onToggleSort: (StandingsSortColumn) -> Unit,
    onSyncStandings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedClub by remember { mutableStateOf<String?>("Mohun Bagan Super Giant") }
    val mbsgRow = rows.firstOrNull { it.mbsgClub }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.standings_title).uppercase(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.standings_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = onSyncStandings,
                    enabled = syncState !is GroundedSyncState.Loading,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.secondary
                    ),
                    modifier = Modifier.testTag("sync_standings_button")
                ) {
                    if (syncState is GroundedSyncState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Live Sync", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Grounded Live Standings Update Card
        item {
            AnimatedVisibility(visible = syncState !is GroundedSyncState.Idle) {
                when (syncState) {
                    is GroundedSyncState.Loading -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Verifying latest ISL table via Google Search…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    is GroundedSyncState.Success -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            border = BorderStroke(1.dp, ClubGreen),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Public,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Web-Verified Table Snapshot",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ClubGold
                                        )
                                    }
                                    Text(
                                        text = syncState.briefing.updatedAtLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FormattedMarkdownText(rawText = syncState.briefing.markdownContent)
                            }
                        }
                    }
                    is GroundedSyncState.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = syncState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    GroundedSyncState.Idle -> Unit
                }
            }
        }

        // MBSG Spotlight Summary Banner
        if (mbsgRow != null) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.5.dp, ClubGold.copy(alpha = 0.7f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ClubMaroon.copy(alpha = 0.55f),
                                        ClubGreen.copy(alpha = 0.45f)
                                    )
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF470101))
                                        .padding(3.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_mariners_emblem),
                                        contentDescription = "Mohun Bagan Super Giant crest",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "MOHUN BAGAN SUPER GIANT",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Rank #${mbsgRow.rank} • Recent Form",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "League standing badge",
                                    tint = ClubGold,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatPill(label = "RANK", value = "#${mbsgRow.rank}")
                                StatPill(label = "PLAYED", value = "${mbsgRow.played}")
                                StatPill(
                                    label = "GD",
                                    value = if (mbsgRow.goalDifference >= 0) "+${mbsgRow.goalDifference}" else "${mbsgRow.goalDifference}"
                                )
                                StatPill(label = "POINTS", value = "${mbsgRow.points}", highlight = true)
                            }
                        }
                    }
                }
            }
        }

        // Interactive Table Header
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SortableHeaderCell(
                        label = "#",
                        active = sortColumn == StandingsSortColumn.RANK,
                        ascending = sortAscending,
                        onClick = { onToggleSort(StandingsSortColumn.RANK) },
                        modifier = Modifier.width(38.dp)
                    )
                    Text(
                        text = "CLUB",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    SortableHeaderCell(
                        label = "MP",
                        active = sortColumn == StandingsSortColumn.PLAYED,
                        ascending = sortAscending,
                        onClick = { onToggleSort(StandingsSortColumn.PLAYED) },
                        modifier = Modifier.width(46.dp)
                    )
                    SortableHeaderCell(
                        label = "GD",
                        active = sortColumn == StandingsSortColumn.GOAL_DIFF,
                        ascending = sortAscending,
                        onClick = { onToggleSort(StandingsSortColumn.GOAL_DIFF) },
                        modifier = Modifier.width(50.dp)
                    )
                    SortableHeaderCell(
                        label = "PTS",
                        active = sortColumn == StandingsSortColumn.POINTS,
                        ascending = sortAscending,
                        onClick = { onToggleSort(StandingsSortColumn.POINTS) },
                        modifier = Modifier.width(50.dp)
                    )
                }
            }
        }

        // Table Rows
        items(rows, key = { it.clubName }) { row ->
            val isExpanded = expandedClub == row.clubName
            StandingRowItem(
                row = row,
                isExpanded = isExpanded,
                onClick = {
                    expandedClub = if (isExpanded) null else row.clubName
                }
            )
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Surface(
        color = if (highlight) ClubGold.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.35f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (highlight) ClubGold else Color.White.copy(alpha = 0.2f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = if (highlight) ClubGold else Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SortableHeaderCell(
    label: String,
    active: Boolean,
    ascending: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) ClubGold else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
        if (active) {
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = if (ascending) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                contentDescription = "Sorted",
                tint = ClubGold,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun StandingRowItem(
    row: LeagueStandingRow,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (row.mbsgClub) {
        ClubMaroon.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = if (row.mbsgClub) ClubGold else MaterialTheme.colorScheme.outlineVariant

    Card(
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(if (row.mbsgClub) 1.5.dp else 1.dp, borderColor),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(if (row.mbsgClub) "standing_row_mbsg" else "standing_row_${row.shortName}")
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.width(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = when {
                            row.mbsgClub -> ClubGold
                            row.rank <= 6 -> ClubGreen.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = CircleShape,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${row.rank}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (row.mbsgClub) Color.Black else Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.clubName,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (row.mbsgClub) ClubGold else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (row.mbsgClub) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (row.mbsgClub) {
                        Text(
                            text = "League Leaders • Sabuj Maroon",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Text(
                    text = "${row.played}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(46.dp)
                )

                val gdText = if (row.goalDifference >= 0) "+${row.goalDifference}" else "${row.goalDifference}"
                Text(
                    text = gdText,
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        row.goalDifference > 0 -> WinGreen
                        row.goalDifference < 0 -> LossCrimson
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(50.dp)
                )

                Text(
                    text = "${row.points}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (row.mbsgClub) ClubGold else Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(50.dp)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "W: ${row.won}   D: ${row.drawn}   L: ${row.lost}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Form:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            row.form.forEach { result ->
                                val pillColor = when (result) {
                                    "W" -> WinGreen
                                    "D" -> DrawAmber
                                    else -> LossCrimson
                                }
                                Surface(
                                    color = pillColor.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, pillColor),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = result,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = pillColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
