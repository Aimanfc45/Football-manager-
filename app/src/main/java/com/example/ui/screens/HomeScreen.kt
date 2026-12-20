package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Stadium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppTab
import com.example.data.model.Career
import com.example.data.model.FixturePair
import com.example.data.model.MatchRecord
import com.example.data.model.SquadPlayer
import com.example.data.model.Standing
import com.example.data.seed.LeagueCatalog
import com.example.domain.MatchEngine
import com.example.ui.components.ClubCrest
import com.example.ui.components.SectionHeader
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

@Composable
fun HomeScreen(
    career: Career,
    squad: List<SquadPlayer>,
    standings: List<Standing>,
    matches: List<MatchRecord>,
    nextFixture: FixturePair?,
    isBusy: Boolean,
    onPlayMatch: () -> Unit,
    onTrainTeam: () -> Unit,
    onNextSeason: () -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    onResetCareer: () -> Unit,
    onSignOut: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val userRank = standings.indexOfFirst { it.id == career.clubId }.let { if (it >= 0) it + 1 else 1 }
    val userStanding = standings.firstOrNull { it.id == career.clubId }
    val avgOvr = remember(squad) {
        squad.filter { it.starter }.takeIf { it.isNotEmpty() }?.map { it.overall }?.average()?.toInt()
            ?: squad.map { it.overall }.average().takeIf { !it.isNaN() }?.toInt() ?: 70
    }
    val avgStamina = remember(squad) {
        squad.filter { it.starter }.takeIf { it.isNotEmpty() }?.map { it.stamina }?.average()?.toInt() ?: 90
    }
    val avgMorale = remember(squad) {
        squad.map { it.morale }.average().takeIf { !it.isNaN() }?.toInt() ?: 80
    }
    val topScorer = remember(squad) {
        squad.maxByOrNull { it.goals }?.takeIf { it.goals > 0 }
    }
    val trainedThisWeek = career.lastTrainingMatchday >= career.currentMatchday
    val seasonFinished = career.seasonStatus == "FINISHED"

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianPitch)
    ) {
        // Stadium Dugout Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_stadium_hero),
                    contentDescription = "Stadion kandang ${career.clubName}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x9908100C),
                                0.5f to Color(0x8808100C),
                                1.0f to ObsidianPitch
                            )
                        )
                )

                // Top Bar inside hero
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xAA08100C))
                            .border(1.dp, TrophyGold.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "MUSIM ${career.season} • PEKAN ${career.currentMatchday}/${career.totalMatchdays}",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = TrophyGold
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("home_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Menu akun dan karier",
                                tint = ChalkWhite
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = DugoutElevated
                        ) {
                            DropdownMenuItem(
                                text = { Text("Ganti Klub / Reset Karier", color = ChalkWhite) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.RestartAlt, null, tint = CardAmber)
                                },
                                onClick = {
                                    menuExpanded = false
                                    showResetConfirm = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Keluar Akun", color = WhistleCrimson) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Logout, null, tint = WhistleCrimson)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSignOut()
                                }
                            )
                        }
                    }
                }

                // Bottom Club Info
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    ClubCrest(shortName = career.clubShort, colorHex = career.clubColorHex, size = 62.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = career.clubName.uppercase(),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 32.sp,
                            lineHeight = 32.sp,
                            color = ChalkWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Manajer: ${career.managerName} • ${career.trophies} Trofi",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChalkMuted
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "#$userRank",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 34.sp,
                            color = if (userRank == 1) TrophyGold else FloodlightEmerald
                        )
                        Text(
                            text = "${userStanding?.points ?: 0} POIN",
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            color = ChalkMuted
                        )
                    }
                }
            }
        }

        // Budget & KPI Strip
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                MetricTile(
                    label = "ANGGARAN",
                    value = MatchEngine.formatMoney(career.budgetM),
                    accent = TrophyGold,
                    modifier = Modifier.weight(1.3f)
                )
                MetricTile(
                    label = "OVR TIM",
                    value = avgOvr.toString(),
                    accent = FloodlightEmerald,
                    modifier = Modifier.weight(0.8f)
                )
                MetricTile(
                    label = "FISIK",
                    value = "$avgStamina%",
                    accent = if (avgStamina >= 75) TacticalSky else CardAmber,
                    modifier = Modifier.weight(0.9f)
                )
                MetricTile(
                    label = "MORAL",
                    value = "$avgMorale%",
                    accent = FloodlightEmerald,
                    modifier = Modifier.weight(0.9f)
                )
            }
        }

        // Season End Trophy Banner OR Next Fixture Card
        item {
            if (seasonFinished) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.5.dp, TrophyGold.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_trophy_banner),
                        contentDescription = "Trofi Liga Nusantara Pro",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color(0xF208100C),
                                    0.6f to Color(0xCC08100C),
                                    1.0f to Color(0x3308100C)
                                )
                            )
                    )
                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .padding(20.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = TrophyGold, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "MUSIM ${career.season} SELESAI",
                                style = MaterialTheme.typography.labelMedium,
                                color = TrophyGold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (userRank == 1) "JUARA LIGA!" else "FINISH PERINGKAT #$userRank",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 32.sp,
                            color = ChalkWhite
                        )
                        Text(
                            text = "Bonus awal musim baru €18,0 Jt menanti.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChalkMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onNextSeason,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TrophyGold,
                                contentColor = ObsidianPitch
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("start_next_season_button")
                        ) {
                            Text("Lanjut Musim ${career.season + 1}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (nextFixture != null) {
                val homeClub = LeagueCatalog.getClubById(nextFixture.homeClubId)
                val awayClub = LeagueCatalog.getClubById(nextFixture.awayClubId)
                val homeSt = standings.firstOrNull { it.id == homeClub.id }
                val awaySt = standings.firstOrNull { it.id == awayClub.id }
                val isHome = nextFixture.homeClubId == career.clubId

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(DugoutSurface)
                        .border(1.dp, PitchLineBorder, RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Stadium, null, tint = FloodlightEmerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "PERTANDINGAN BERIKUTNYA",
                                style = MaterialTheme.typography.labelSmall,
                                color = FloodlightEmerald
                            )
                        }
                        Text(
                            text = if (isHome) "KANDANG" else "TANDANG",
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isHome) TrophyGold else TacticalSky
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            ClubCrest(homeClub.shortName, homeClub.colorHex, size = 56.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = homeClub.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = ChalkWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "OVR ${if (isHome) avgOvr else homeSt?.strength ?: homeClub.strength}",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                color = ChalkMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "VS",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 28.sp,
                                color = TrophyGold
                            )
                            Text(
                                text = "PEKAN ${nextFixture.matchday}",
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                color = ChalkMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            ClubCrest(awayClub.shortName, awayClub.colorHex, size = 56.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = awayClub.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = ChalkWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "OVR ${if (!isHome) avgOvr else awaySt?.strength ?: awayClub.strength}",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                color = ChalkMuted
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onPlayMatch,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FloodlightEmerald,
                            contentColor = OnEmerald
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("play_match_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Mulai Pertandingan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Quick Manager Actions Row
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                OutlinedButton(
                    onClick = onTrainTeam,
                    enabled = !trainedThisWeek && !isBusy && !seasonFinished,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("train_team_button")
                ) {
                    Icon(
                        Icons.Rounded.FitnessCenter,
                        null,
                        tint = if (trainedThisWeek) ChalkMuted else FloodlightEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (trainedThisWeek) "Sudah Latihan" else "Latihan Tim",
                        color = if (trainedThisWeek) ChalkMuted else ChalkWhite,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = { onNavigateTab(AppTab.TRANSFERS) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("open_transfers_button")
                ) {
                    Icon(Icons.Rounded.AccountBalanceWallet, null, tint = TrophyGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Bursa Transfer", color = ChalkWhite, maxLines = 1)
                }
            }
        }

        // Top Scorer Highlight Card
        if (topScorer != null) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(DugoutSurface)
                        .border(1.dp, TrophyGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = TrophyGold, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("TOP SKOR KLUB", style = MaterialTheme.typography.labelSmall, color = TrophyGold)
                        Text(topScorer.name, style = MaterialTheme.typography.titleMedium, color = ChalkWhite)
                    }
                    Text(
                        text = "${topScorer.goals} GOL",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        color = TrophyGold
                    )
                }
            }
        }

        // Recent Matches
        item {
            SectionHeader(
                title = "Hasil Pertandingan Terakhir",
                subtitle = if (matches.isEmpty()) "Belum ada laga dimainkan musim ini" else "Riwayat laga terbaru ${career.clubName}",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (matches.isEmpty()) {
            item {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(DugoutSurface)
                        .border(1.dp, PitchLineBorder, RoundedCornerShape(16.dp))
                        .padding(24.dp)
                ) {
                    Text(
                        text = "Tekan \"Mulai Pertandingan\" untuk memulai laga perdana musim ${career.season}!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChalkMuted
                    )
                }
            }
        } else {
            items(matches.take(5), key = { it.id }) { m ->
                val userIsHome = m.homeClubId == career.clubId
                val userG = if (userIsHome) m.homeGoals else m.awayGoals
                val oppG = if (userIsHome) m.awayGoals else m.homeGoals
                val badgeText = when {
                    userG > oppG -> "M"
                    userG == oppG -> "S"
                    else -> "K"
                }
                val badgeColor = when {
                    userG > oppG -> FloodlightEmerald
                    userG == oppG -> CardAmber
                    else -> WhistleCrimson
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(DugoutSurface)
                        .border(1.dp, PitchLineBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeColor.copy(alpha = 0.2f))
                            .border(1.dp, badgeColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    ) {
                        Text(badgeText, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = badgeColor, fontSize = 12.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${m.homeName} vs ${m.awayName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChalkWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Pekan ${m.matchday} • MOTM: ${m.manOfTheMatch}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChalkMuted
                        )
                    }
                    Text(
                        text = "${m.homeGoals} - ${m.awayGoals}",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = ChalkWhite
                    )
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = DugoutElevated,
            title = { Text("Reset Karier?", color = ChalkWhite) },
            text = { Text("Seluruh progres, skuad, dan klasemen saat ini akan dihapus dan kamu bisa memilih klub baru.", color = ChalkMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetCareer()
                    }
                ) {
                    Text("Ya, Reset", color = WhistleCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Batal", color = ChalkWhite)
                }
            }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(DugoutSurface)
            .border(1.dp, PitchLineBorder, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Text(
            text = label,
            fontFamily = MonoFontFamily,
            fontSize = 9.sp,
            color = ChalkMuted,
            maxLines = 1
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = accent,
            maxLines = 1
        )
    }
}
