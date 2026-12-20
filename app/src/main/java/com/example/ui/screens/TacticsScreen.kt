package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Career
import com.example.data.model.FormationType
import com.example.data.model.MentalityType
import com.example.data.model.PassingStyleType
import com.example.data.model.PressingType
import com.example.data.model.SquadPlayer
import com.example.domain.MatchEngine
import com.example.ui.components.OvrBadge
import com.example.ui.components.PositionBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.TacticalPitchBoard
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TacticsScreen(
    career: Career,
    squad: List<SquadPlayer>,
    onUpdateTactics: (FormationType, MentalityType, PressingType, PassingStyleType) -> Unit,
    onSwapPlayers: (SquadPlayer, SquadPlayer) -> Unit
) {
    val formation = FormationType.fromCode(career.formation)
    val mentality = MentalityType.fromCode(career.mentality)
    val pressing = PressingType.fromCode(career.pressing)
    val passing = PassingStyleType.fromCode(career.passingStyle)

    val starters = remember(squad) {
        squad.filter { it.starter }.sortedBy { it.pitchSlot }.take(11)
    }
    val bench = remember(squad) {
        val sIds = starters.map { it.id }.toSet()
        squad.filter { it.id !in sIds }.sortedByDescending { it.overall }
    }
    val ratings = remember(starters, formation, mentality, pressing) {
        MatchEngine.calculateTeamRatings(starters, formation, mentality, pressing)
    }

    var swapSource by remember { mutableStateOf<SquadPlayer?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianPitch)
    ) {
        item {
            SectionHeader(
                title = "Papan Taktik",
                subtitle = "Ketuk pemain di lapangan untuk menukar dengan cadangan"
            )
        }

        // Team Ratings Strip
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RatingPill("SERANG", ratings.attack, TrophyGold, Modifier.weight(1f))
                RatingPill("TENGAH", ratings.midfield, FloodlightEmerald, Modifier.weight(1f))
                RatingPill("BERTAHAN", ratings.defense, TacticalSky, Modifier.weight(1f))
                RatingPill("OVR TIM", ratings.overall, ChalkWhite, Modifier.weight(1f))
            }
        }

        // Interactive Pitch
        item {
            TacticalPitchBoard(
                formation = formation,
                starters = starters,
                clubColorHex = career.clubColorHex,
                onPlayerTap = { swapSource = it }
            )
        }

        // Formation Selector
        item {
            TacticalSelectorRow(
                title = "Formasi",
                options = FormationType.entries.map { it to it.code },
                selected = formation,
                onSelect = { onUpdateTactics(it, mentality, pressing, passing) },
                tagPrefix = "formation"
            )
        }

        // Mentality Selector
        item {
            TacticalSelectorRow(
                title = "Mentalitas Bermain",
                options = MentalityType.entries.map { it to it.labelId },
                selected = mentality,
                onSelect = { onUpdateTactics(formation, it, pressing, passing) },
                tagPrefix = "mentality"
            )
        }

        // Pressing Selector
        item {
            TacticalSelectorRow(
                title = "Tekanan (Pressing)",
                options = PressingType.entries.map { it to it.labelId },
                selected = pressing,
                onSelect = { onUpdateTactics(formation, mentality, it, passing) },
                tagPrefix = "pressing"
            )
        }

        // Passing Style Selector
        item {
            TacticalSelectorRow(
                title = "Gaya Umpan",
                options = PassingStyleType.entries.map { it to it.labelId },
                selected = passing,
                onSelect = { onUpdateTactics(formation, mentality, pressing, it) },
                tagPrefix = "passing"
            )
        }

        // Bench hint
        item {
            SectionHeader(
                title = "Bangku Cadangan (${bench.size})",
                subtitle = "Pemain siap menggantikan tim inti"
            )
        }
        items(bench, key = { it.id }) { sub ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DugoutSurface)
                    .border(1.dp, PitchLineBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                PositionBadge(sub.posEnum)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(sub.name, style = MaterialTheme.typography.titleSmall, color = ChalkWhite)
                    Text(
                        text = if (sub.available) "Fisik ${sub.stamina}% • Moral ${sub.morale}%" else "Cedera (${sub.injuredMatches} laga)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (sub.available) ChalkMuted else CardAmber
                    )
                }
                OvrBadge(sub.overall)
            }
        }
    }

    val source = swapSource
    if (source != null) {
        ModalBottomSheet(
            onDismissRequest = { swapSource = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = DugoutElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Ganti ${source.name}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ChalkWhite
                )
                Text(
                    text = "Pilih pemain cadangan untuk menggantikan posisi ${source.posEnum.labelId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChalkMuted
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(bench, key = { it.id }) { candidate ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(DugoutSurface)
                                .border(
                                    1.dp,
                                    if (candidate.position == source.position) FloodlightEmerald.copy(alpha = 0.5f) else PitchLineBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    swapSource = null
                                    onSwapPlayers(source, candidate)
                                }
                                .padding(12.dp)
                        ) {
                            PositionBadge(candidate.posEnum)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(candidate.name, style = MaterialTheme.typography.titleSmall, color = ChalkWhite)
                                Text(
                                    text = "Fisik ${candidate.stamina}%${if (candidate.position == source.position) " • Posisi Cocok" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (candidate.position == source.position) FloodlightEmerald else ChalkMuted
                                )
                            }
                            OvrBadge(candidate.overall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RatingPill(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DugoutSurface)
            .border(1.dp, PitchLineBorder, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp)
    ) {
        Text(label, fontFamily = MonoFontFamily, fontSize = 9.sp, color = ChalkMuted)
        Text(value.toString(), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = color)
    }
}

@Composable
private fun <T> TacticalSelectorRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tagPrefix: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = ChalkWhite)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { (value, label) ->
                FilterChip(
                    selected = value == selected,
                    onClick = { onSelect(value) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FloodlightEmerald,
                        selectedLabelColor = OnEmerald,
                        containerColor = DugoutSurface,
                        labelColor = ChalkMuted
                    ),
                    modifier = Modifier.testTag("${tagPrefix}_$label")
                )
            }
        }
    }
}
