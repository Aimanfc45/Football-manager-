package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MentalityType
import com.example.data.model.SquadPlayer
import com.example.domain.LiveMatchState
import com.example.domain.MatchEvent
import com.example.domain.MatchEventType
import com.example.ui.components.ClubCrest
import com.example.ui.components.LiveMiniPitch
import com.example.ui.components.OvrBadge
import com.example.ui.components.PositionBadge
import com.example.ui.theme.CardAmber
import com.example.ui.theme.ChalkMuted
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.DisplayFontFamily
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
fun MatchdayScreen(
    state: LiveMatchState,
    onSetSpeed: (Int) -> Unit,
    onSkipToEnd: () -> Unit,
    onChangeMentality: (MentalityType) -> Unit,
    onSubstitute: (outPlayer: SquadPlayer, inPlayer: SquadPlayer) -> Unit,
    onFinishClose: () -> Unit
) {
    // Allow back press only once match is finished
    BackHandler(enabled = true) {
        if (state.finished) onFinishClose()
    }

    var showSubSheet by remember { mutableStateOf(false) }
    var selectedOut by remember { mutableStateOf<SquadPlayer?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianPitch)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Scoreboard Header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(DugoutElevated, DugoutSurface)
                    )
                )
                .border(1.5.dp, if (state.finished) TrophyGold.copy(alpha = 0.6f) else FloodlightEmerald.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (state.finished) TrophyGold.copy(alpha = 0.18f) else FloodlightEmerald.copy(alpha = 0.18f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                val clockLabel = when {
                    state.finished -> "FULL TIME • PEKAN ${state.matchday}"
                    state.minute > 90 -> "LIVE ${state.minute}' (+${state.minute - 90})"
                    else -> "LIVE ${state.minute}' • PEKAN ${state.matchday}"
                }
                Text(
                    text = clockLabel,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (state.finished) TrophyGold else FloodlightEmerald
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    ClubCrest(state.homeShort, state.homeColorHex, size = 48.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.homeName,
                        style = MaterialTheme.typography.titleSmall,
                        color = ChalkWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(
                        text = state.homeGoals.toString(),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 46.sp,
                        color = ChalkWhite
                    )
                    Text(
                        text = " - ",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 34.sp,
                        color = ChalkMuted
                    )
                    Text(
                        text = state.awayGoals.toString(),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 46.sp,
                        color = ChalkWhite
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    ClubCrest(state.awayShort, state.awayColorHex, size = 48.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.awayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = ChalkWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            LiveMiniPitch(
                ballX = state.ballX,
                homeColorHex = state.homeColorHex,
                awayColorHex = state.awayColorHex
            )

            Spacer(Modifier.height(10.dp))
            // Quick live stats row
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                LiveStatBlock("Penguasaan", "${state.homePossession}% - ${100 - state.homePossession}%")
                LiveStatBlock("Tembakan", "${state.homeShots} - ${state.awayShots}")
                LiveStatBlock("On Target", "${state.homeOnTarget} - ${state.awayOnTarget}")
                LiveStatBlock("Sudut", "${state.homeCorners} - ${state.awayCorners}")
            }
        }

        Spacer(Modifier.height(12.dp))

        // Speed & Substitution Controls (or Full Time Summary CTA)
        if (!state.finished) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                SpeedChip(label = "||", active = state.speedMultiplier == 0, onClick = { onSetSpeed(0) })
                SpeedChip(label = "1x", active = state.speedMultiplier == 1, onClick = { onSetSpeed(1) })
                SpeedChip(label = "2x", active = state.speedMultiplier == 2, onClick = { onSetSpeed(2) })
                SpeedChip(label = "4x", active = state.speedMultiplier == 4, onClick = { onSetSpeed(4) })
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = { showSubSheet = true },
                    enabled = state.subsUsed < 3 && state.availableBench.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("open_sub_button")
                ) {
                    Icon(Icons.Rounded.SwapHoriz, null, tint = FloodlightEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ganti (${3 - state.subsUsed})", color = ChalkWhite, fontSize = 11.sp)
                }
                Button(
                    onClick = onSkipToEnd,
                    colors = ButtonDefaults.buttonColors(containerColor = DugoutElevated, contentColor = TrophyGold),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("skip_match_button")
                ) {
                    Icon(Icons.Rounded.FastForward, "Skip", modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MentalityType.entries) { m ->
                    FilterChip(
                        selected = state.currentMentality == m,
                        onClick = { onChangeMentality(m) },
                        label = { Text(m.labelId, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FloodlightEmerald,
                            selectedLabelColor = OnEmerald,
                            containerColor = DugoutSurface,
                            labelColor = ChalkMuted
                        )
                    )
                }
            }
        } else {
            val userG = if (state.userIsHome) state.homeGoals else state.awayGoals
            val oppG = if (state.userIsHome) state.awayGoals else state.homeGoals
            val outcomeText = when {
                userG > oppG -> "KEMENANGAN GEMILANG! +3 POIN"
                userG == oppG -> "HASIL IMBANG • +1 POIN"
                else -> "KALAH • EVALUASI TAKTIK"
            }
            val outcomeColor = when {
                userG > oppG -> FloodlightEmerald
                userG == oppG -> CardAmber
                else -> WhistleCrimson
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(outcomeColor.copy(alpha = 0.14f))
                    .border(1.dp, outcomeColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Text(outcomeText, fontFamily = DisplayFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = outcomeColor)
                Text("Man of the Match: ${state.manOfTheMatch}", style = MaterialTheme.typography.bodySmall, color = ChalkWhite)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onFinishClose,
                    colors = ButtonDefaults.buttonColors(containerColor = FloodlightEmerald, contentColor = OnEmerald),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("close_match_button")
                ) {
                    Text("Kembali ke Klub", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Komentar Pertandingan", style = MaterialTheme.typography.titleSmall, color = ChalkWhite)
        Spacer(Modifier.height(6.dp))

        // Live Commentary Feed
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(state.events) { ev ->
                CommentaryCard(ev)
            }
        }
    }

    if (showSubSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showSubSheet = false
                selectedOut = null
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = DugoutElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                val outP = selectedOut
                if (outP == null) {
                    Text("Pilih Pemain yang Ditarik Keluar", style = MaterialTheme.typography.headlineSmall, color = ChalkWhite)
                    Text("Sisa kuota pergantian: ${3 - state.subsUsed}", style = MaterialTheme.typography.bodySmall, color = ChalkMuted)
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.activeStarters, key = { it.id }) { p ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DugoutSurface)
                                    .clickable { selectedOut = p }
                                    .padding(12.dp)
                            ) {
                                PositionBadge(p.posEnum)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleSmall, color = ChalkWhite)
                                    val injuredNote = if (p.id in state.injuredPlayerIds) " • CEDERA!" else ""
                                    Text("Fisik ${p.stamina}%$injuredNote", style = MaterialTheme.typography.bodySmall, color = if (injuredNote.isNotEmpty()) WhistleCrimson else ChalkMuted)
                                }
                                OvrBadge(p.overall)
                            }
                        }
                    }
                } else {
                    Text("Masukkan Pengganti untuk ${outP.name}", style = MaterialTheme.typography.headlineSmall, color = ChalkWhite)
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.availableBench, key = { it.id }) { b ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DugoutSurface)
                                    .border(1.dp, if (b.position == outP.position) FloodlightEmerald.copy(alpha = 0.5f) else PitchLineBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSubstitute(outP, b)
                                        selectedOut = null
                                        showSubSheet = false
                                    }
                                    .padding(12.dp)
                            ) {
                                PositionBadge(b.posEnum)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(b.name, style = MaterialTheme.typography.titleSmall, color = ChalkWhite)
                                    Text("Fisik ${b.stamina}%", style = MaterialTheme.typography.bodySmall, color = FloodlightEmerald)
                                }
                                OvrBadge(b.overall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveStatBlock(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = ChalkMuted)
        Text(value, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = ChalkWhite)
    }
}

@Composable
private fun SpeedChip(label: String, active: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = active,
        onClick = onClick,
        label = { Text(label, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = FloodlightEmerald,
            selectedLabelColor = OnEmerald,
            containerColor = DugoutSurface,
            labelColor = ChalkMuted
        )
    )
}

@Composable
private fun CommentaryCard(ev: MatchEvent) {
    val accent = when (ev.type) {
        MatchEventType.GOAL -> TrophyGold
        MatchEventType.YELLOW_CARD -> CardAmber
        MatchEventType.RED_CARD, MatchEventType.INJURY -> WhistleCrimson
        MatchEventType.SAVE -> TacticalSky
        MatchEventType.SUB, MatchEventType.TACTIC -> FloodlightEmerald
        else -> ChalkMuted
    }
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (ev.type == MatchEventType.GOAL) TrophyGold.copy(alpha = 0.14f) else DugoutSurface)
            .border(
                1.dp,
                if (ev.type == MatchEventType.GOAL) TrophyGold.copy(alpha = 0.5f) else PitchLineBorder,
                RoundedCornerShape(12.dp)
            )
            .padding(10.dp)
    ) {
        Text(
            text = "${ev.minute}'",
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = accent,
            modifier = Modifier.width(34.dp)
        )
        Text(
            text = ev.text,
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.type == MatchEventType.GOAL) ChalkWhite else Color(0xFFD6E4DC),
            fontWeight = if (ev.type == MatchEventType.GOAL) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
