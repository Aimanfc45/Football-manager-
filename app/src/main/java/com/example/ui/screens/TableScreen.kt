package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Career
import com.example.data.model.MatchRecord
import com.example.data.model.SquadPlayer
import com.example.data.model.Standing
import com.example.data.seed.LeagueCatalog
import com.example.ui.components.ClubCrest
import com.example.ui.components.PositionBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CardAmber
import com.example.ui.theme.ChalkMuted
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.DugoutElevated
import com.example.ui.theme.DugoutSurface
import com.example.ui.theme.FloodlightEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianPitch
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.PitchLineBorder
import com.example.ui.theme.TacticalSky
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.WhistleCrimson

@Composable
fun TableScreen(
    career: Career,
    standings: List<Standing>,
    matches: List<MatchRecord>,
    squad: List<SquadPlayer>
) {
    var tabIdx by remember { mutableIntStateOf(0) }
    val tabs = listOf("Klasemen", "Riwayat Laga", "Top Skor")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianPitch)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        SectionHeader(
            title = LeagueCatalog.LEAGUE_NAME,
            subtitle = "Musim ${career.season} • Pekan ${career.currentMatchday}/${career.totalMatchdays}"
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = tabIdx == idx,
                    onClick = { tabIdx = idx },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FloodlightEmerald,
                        selectedLabelColor = OnEmerald,
                        containerColor = DugoutSurface,
                        labelColor = ChalkMuted
                    ),
                    modifier = Modifier.testTag("table_tab_$idx")
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        when (tabIdx) {
            0 -> StandingsTab(standings, career.clubId)
            1 -> MatchesHistoryTab(matches, career.clubId)
            else -> TopScorersTab(squad)
        }
    }
}

@Composable
private fun StandingsTab(standings: List<Standing>, userClubId: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(DugoutSurface)
            .border(1.dp, PitchLineBorder, RoundedCornerShape(16.dp))
    ) {
        // Table Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(DugoutElevated)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text("#", fontFamily = MonoFontFamily, fontSize = 10.sp, color = ChalkMuted, modifier = Modifier.width(24.dp))
            Text("KLUB", fontFamily = MonoFontFamily, fontSize = 10.sp, color = ChalkMuted, modifier = Modifier.weight(1f))
            Text("M", fontFamily = MonoFontFamily, fontSize = 10.sp, color = ChalkMuted, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
            Text("M/S/K", fontFamily = MonoFontFamily, fontSize = 10.sp, color = ChalkMuted, textAlign = TextAlign.Center, modifier = Modifier.width(52.dp))
            Text("SG", fontFamily = MonoFontFamily, fontSize = 10.sp, color = ChalkMuted, textAlign = TextAlign.Center, modifier = Modifier.width(34.dp))
            Text("PTS", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = TrophyGold, textAlign = TextAlign.End, modifier = Modifier.width(34.dp))
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(standings, key = { _, s -> s.id }) { idx, row ->
                val isUser = row.id == userClubId
                val rankColor = when {
                    idx == 0 -> TrophyGold
                    idx >= standings.size - 2 -> WhistleCrimson
                    else -> ChalkMuted
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isUser) FloodlightEmerald.copy(alpha = 0.14f) else DugoutSurface)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "${idx + 1}",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = rankColor,
                        modifier = Modifier.width(24.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        ClubCrest(row.shortName, row.colorHex, size = 26.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = row.clubName,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isUser) FloodlightEmerald else ChalkWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = row.played.toString(),
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        color = ChalkWhite,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(26.dp)
                    )
                    Text(
                        text = "${row.won}/${row.drawn}/${row.lost}",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = ChalkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(52.dp)
                    )
                    val gdText = if (row.goalDiff > 0) "+${row.goalDiff}" else row.goalDiff.toString()
                    Text(
                        text = gdText,
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        color = if (row.goalDiff > 0) FloodlightEmerald else if (row.goalDiff < 0) WhistleCrimson else ChalkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(34.dp)
                    )
                    Text(
                        text = row.points.toString(),
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (isUser) TrophyGold else ChalkWhite,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(34.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchesHistoryTab(matches: List<MatchRecord>, userClubId: String) {
    if (matches.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(DugoutSurface)
                .border(1.dp, PitchLineBorder, RoundedCornerShape(16.dp))
        ) {
            Text("Belum ada pertandingan tercatat.", color = ChalkMuted)
        }
        return
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        itemsIndexed(matches, key = { _, m -> m.id }) { _, m ->
            val userIsHome = m.homeClubId == userClubId
            val userG = if (userIsHome) m.homeGoals else m.awayGoals
            val oppG = if (userIsHome) m.awayGoals else m.homeGoals
            val accent = when {
                userG > oppG -> FloodlightEmerald
                userG == oppG -> CardAmber
                else -> WhistleCrimson
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DugoutSurface)
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Musim ${m.season} • Pekan ${m.matchday}", fontFamily = MonoFontFamily, fontSize = 10.sp, color = ChalkMuted)
                    Text("Penguasaan ${m.possessionHome}% - ${100 - m.possessionHome}%", fontFamily = MonoFontFamily, fontSize = 10.sp, color = TacticalSky)
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(m.homeName, style = MaterialTheme.typography.titleSmall, color = ChalkWhite, modifier = Modifier.weight(1f))
                    Text(
                        text = "${m.homeGoals} - ${m.awayGoals}",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    Text(m.awayName, style = MaterialTheme.typography.titleSmall, color = ChalkWhite, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tembakan: ${m.shotsHome}-${m.shotsAway} • MOTM: ${m.manOfTheMatch}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChalkMuted
                )
            }
        }
    }
}

@Composable
private fun TopScorersTab(squad: List<SquadPlayer>) {
    val scorers = remember(squad) {
        squad.filter { it.goals > 0 || it.assists > 0 }
            .sortedWith(compareByDescending<SquadPlayer> { it.goals }.thenByDescending { it.assists })
    }
    if (scorers.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(DugoutSurface)
                .border(1.dp, PitchLineBorder, RoundedCornerShape(16.dp))
        ) {
            Text("Belum ada pencetak gol musim ini.", color = ChalkMuted)
        }
        return
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        itemsIndexed(scorers, key = { _, p -> p.id }) { idx, p ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DugoutSurface)
                    .border(1.dp, if (idx == 0) TrophyGold.copy(alpha = 0.5f) else PitchLineBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = "#${idx + 1}",
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (idx == 0) TrophyGold else ChalkMuted,
                    modifier = Modifier.width(30.dp)
                )
                PositionBadge(p.posEnum)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(p.name, style = MaterialTheme.typography.titleSmall, color = ChalkWhite)
                    Text("${p.apps} Penampilan", style = MaterialTheme.typography.bodySmall, color = ChalkMuted)
                }
                Text("${p.goals} G", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = TrophyGold)
                Spacer(Modifier.width(10.dp))
                Text("${p.assists} A", fontFamily = MonoFontFamily, color = TacticalSky)
            }
        }
    }
}
