package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Career
import com.example.data.model.SquadPlayer
import com.example.data.seed.LeagueCatalog
import com.example.domain.MatchEngine
import com.example.ui.components.OvrBadge
import com.example.ui.components.PositionBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatBar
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SquadScreen(
    career: Career,
    squad: List<SquadPlayer>,
    isBusy: Boolean,
    onSetCaptain: (SquadPlayer) -> Unit,
    onTrainPlayer: (SquadPlayer) -> Unit,
    onSellPlayer: (SquadPlayer) -> Unit
) {
    val filters = listOf("Semua", "Inti", "Cadangan", "GK", "DEF", "MID", "FWD")
    var selectedFilter by remember { mutableStateOf("Semua") }
    var selectedPlayer by remember { mutableStateOf<SquadPlayer?>(null) }
    var pendingSell by remember { mutableStateOf<SquadPlayer?>(null) }

    val filtered = remember(squad, selectedFilter) {
        val sorted = squad.sortedWith(
            compareByDescending<SquadPlayer> { it.starter }
                .thenBy { MatchEngine.getPositionOrder(it) }
                .thenByDescending { it.overall }
        )
        when (selectedFilter) {
            "Inti" -> sorted.filter { it.starter }
            "Cadangan" -> sorted.filter { !it.starter }
            "GK", "DEF", "MID", "FWD" -> sorted.filter { it.position == selectedFilter }
            else -> sorted
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianPitch)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            SectionHeader(
                title = "Skuad ${career.clubName}",
                subtitle = "${squad.size}/${LeagueCatalog.MAX_SQUAD_SIZE} pemain • Anggaran ${MatchEngine.formatMoney(career.budgetM)}"
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { f ->
                    FilterChip(
                        selected = selectedFilter == f,
                        onClick = { selectedFilter = f },
                        label = { Text(f) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FloodlightEmerald,
                            selectedLabelColor = OnEmerald,
                            containerColor = DugoutSurface,
                            labelColor = ChalkMuted
                        ),
                        modifier = Modifier.testTag("squad_filter_$f")
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.id }) { player ->
                SquadPlayerRow(
                    player = player,
                    onClick = { selectedPlayer = player }
                )
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    // Player Detail Sheet
    val player = selectedPlayer?.let { p -> squad.firstOrNull { it.id == p.id } ?: p }
    if (player != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedPlayer = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = DugoutElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(DugoutSurface)
                            .border(2.dp, FloodlightEmerald, CircleShape)
                    ) {
                        Text(
                            text = "#${player.jerseyNumber}",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = ChalkWhite,
                            fontSize = 15.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(player.name, style = MaterialTheme.typography.titleLarge, color = ChalkWhite)
                            if (player.captain) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Rounded.Star, "Kapten", tint = TrophyGold, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PositionBadge(player.posEnum)
                            Text("${player.age} thn • ${if (player.starter) "Inti" else "Cadangan"}", style = MaterialTheme.typography.bodySmall, color = ChalkMuted)
                        }
                    }
                    OvrBadge(player.overall)
                }

                Spacer(Modifier.height(16.dp))
                // Financial & season stats row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MiniStatChip("NILAI", MatchEngine.formatMoney(player.marketValueM), TrophyGold, Modifier.weight(1f))
                    MiniStatChip("MAIN", player.apps.toString(), ChalkWhite, Modifier.weight(0.7f))
                    MiniStatChip("GOL", player.goals.toString(), FloodlightEmerald, Modifier.weight(0.7f))
                    MiniStatChip("AST", player.assists.toString(), TacticalSky, Modifier.weight(0.7f))
                }

                Spacer(Modifier.height(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBar("Kecepatan (PAC)", player.pace, TacticalSky)
                    StatBar("Tembakan (SHO)", player.shooting, TrophyGold)
                    StatBar("Umpan (PAS)", player.passing, FloodlightEmerald)
                    StatBar("Bertahan (DEF)", player.defending, ChalkWhite)
                    StatBar("Kebugaran", player.stamina, if (player.stamina >= 70) FloodlightEmerald else CardAmber)
                    StatBar("Moral", player.morale, if (player.morale >= 70) FloodlightEmerald else CardAmber)
                }

                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onTrainPlayer(player) },
                        enabled = !isBusy && career.budgetM >= 1.5 && player.overall < 95,
                        colors = ButtonDefaults.buttonColors(containerColor = FloodlightEmerald, contentColor = OnEmerald),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("train_player_button")
                    ) {
                        Icon(Icons.Rounded.FitnessCenter, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Latih (€1,5 Jt)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onSetCaptain(player) },
                        enabled = !player.captain && !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("set_captain_button")
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = TrophyGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (player.captain) "Kapten" else "Jadikan Kapten", color = ChalkWhite, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { pendingSell = player },
                    enabled = !isBusy && squad.size > LeagueCatalog.MIN_SQUAD_SIZE,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sell_player_button")
                ) {
                    Icon(Icons.Rounded.Sell, null, tint = WhistleCrimson, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Jual Pemain (${MatchEngine.formatMoney(player.marketValueM)})", color = WhistleCrimson)
                }
            }
        }
    }

    val toSell = pendingSell
    if (toSell != null) {
        AlertDialog(
            onDismissRequest = { pendingSell = null },
            containerColor = DugoutElevated,
            title = { Text("Jual ${toSell.name}?", color = ChalkWhite) },
            text = {
                Text(
                    "Dana sebesar ${MatchEngine.formatMoney(toSell.marketValueM)} akan langsung masuk ke anggaran transfer klub.",
                    color = ChalkMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingSell = null
                        selectedPlayer = null
                        onSellPlayer(toSell)
                    }
                ) {
                    Text("Ya, Jual", color = WhistleCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSell = null }) {
                    Text("Batal", color = ChalkWhite)
                }
            }
        )
    }
}

@Composable
private fun SquadPlayerRow(
    player: SquadPlayer,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DugoutSurface)
            .border(
                1.dp,
                if (player.starter) FloodlightEmerald.copy(alpha = 0.35f) else PitchLineBorder,
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .testTag("player_card_${player.id}")
            .padding(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(DugoutElevated)
        ) {
            Text(
                text = player.jerseyNumber.toString(),
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (player.starter) FloodlightEmerald else ChalkMuted
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = ChalkWhite
                )
                if (player.captain) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.Star, "Kapten", tint = TrophyGold, modifier = Modifier.size(14.dp))
                }
                if (!player.available) {
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.MedicalServices, "Cedera", tint = WhistleCrimson, modifier = Modifier.size(14.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PositionBadge(player.posEnum)
                Text(
                    text = if (player.starter) "Inti" else "Cadangan",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (player.starter) FloodlightEmerald else ChalkMuted
                )
                if (!player.available) {
                    Text(
                        text = "Cedera (${player.injuredMatches} laga)",
                        style = MaterialTheme.typography.labelSmall,
                        color = WhistleCrimson
                    )
                } else {
                    Text(
                        text = "• Fisik ${player.stamina}%",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = if (player.stamina >= 70) ChalkMuted else CardAmber
                    )
                }
            }
            if (player.goals > 0 || player.assists > 0) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${player.goals} Gol • ${player.assists} Assist • ${player.apps} Main",
                    style = MaterialTheme.typography.bodySmall,
                    color = TacticalSky
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        OvrBadge(overall = player.overall)
    }
}

@Composable
private fun MiniStatChip(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(DugoutSurface)
            .border(1.dp, PitchLineBorder, RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Text(label, fontFamily = MonoFontFamily, fontSize = 9.sp, color = ChalkMuted)
        Text(value, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = valueColor, maxLines = 1)
    }
}
