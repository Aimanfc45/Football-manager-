package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Career
import com.example.data.model.SquadPlayer
import com.example.data.model.TransferTarget
import com.example.data.seed.LeagueCatalog
import com.example.domain.MatchEngine
import com.example.ui.components.OvrBadge
import com.example.ui.components.PositionBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChalkMuted
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.DugoutElevated
import com.example.ui.theme.DugoutSurface
import com.example.ui.theme.FloodlightEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianPitch
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.PitchLineBorder
import com.example.ui.theme.TrophyGold

@Composable
fun TransfersScreen(
    career: Career,
    squad: List<SquadPlayer>,
    targets: List<TransferTarget>,
    isBusy: Boolean,
    onBuyPlayer: (TransferTarget) -> Unit,
    onScoutRefresh: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var posFilter by remember { mutableStateOf("Semua") }
    var pendingBuy by remember { mutableStateOf<TransferTarget?>(null) }

    val available = remember(targets, query, posFilter) {
        targets
            .filter { !it.sold }
            .filter { posFilter == "Semua" || it.position == posFilter }
            .filter {
                query.isBlank() ||
                    it.name.contains(query, ignoreCase = true) ||
                    it.clubOrigin.contains(query, ignoreCase = true)
            }
            .sortedByDescending { it.overall }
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
                title = "Bursa Transfer",
                subtitle = "Rekrut pemain terbaik untuk memperkuat skuad"
            )
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DugoutSurface)
                    .border(1.dp, TrophyGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccountBalanceWallet, null, tint = TrophyGold, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("ANGGARAN TRANSFER", fontFamily = MonoFontFamily, fontSize = 9.sp, color = ChalkMuted)
                        Text(
                            text = MatchEngine.formatMoney(career.budgetM),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = TrophyGold
                        )
                    }
                }
                OutlinedButton(
                    onClick = onScoutRefresh,
                    enabled = !isBusy && career.budgetM >= LeagueCatalog.SCOUT_FEE_M,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("scout_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, null, tint = FloodlightEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scout €1 Jt", color = ChalkWhite, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari nama atau klub asal...", color = ChalkMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ChalkMuted) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FloodlightEmerald,
                    unfocusedBorderColor = PitchLineBorder,
                    focusedContainerColor = DugoutSurface,
                    unfocusedContainerColor = DugoutSurface,
                    focusedTextColor = ChalkWhite,
                    unfocusedTextColor = ChalkWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transfer_search_input")
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Semua", "GK", "DEF", "MID", "FWD")) { p ->
                    FilterChip(
                        selected = posFilter == p,
                        onClick = { posFilter = p },
                        label = { Text(p) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FloodlightEmerald,
                            selectedLabelColor = OnEmerald,
                            containerColor = DugoutSurface,
                            labelColor = ChalkMuted
                        )
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (available.isEmpty()) {
                item {
                    Text(
                        text = "Tidak ada pemain yang cocok. Coba tekan \"Scout\" untuk daftar pemain baru.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChalkMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(available, key = { it.id }) { target ->
                    val canAfford = career.budgetM >= target.askingPriceM && squad.size < LeagueCatalog.MAX_SQUAD_SIZE
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(DugoutSurface)
                            .border(1.dp, PitchLineBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        OvrBadge(target.overall)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(target.name, style = MaterialTheme.typography.titleSmall, color = ChalkWhite)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PositionBadge(target.posEnum)
                                Text("${target.age} thn • ${target.clubOrigin}", style = MaterialTheme.typography.bodySmall, color = ChalkMuted)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "PAC ${target.pace} • SHO ${target.shooting} • PAS ${target.passing} • DEF ${target.defending}",
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                color = ChalkMuted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { pendingBuy = target },
                            enabled = canAfford && !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (canAfford) FloodlightEmerald else DugoutElevated,
                                contentColor = if (canAfford) OnEmerald else ChalkMuted
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("buy_target_${target.id}")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Rekrut", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(MatchEngine.formatMoney(target.askingPriceM), fontFamily = MonoFontFamily, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    val target = pendingBuy
    if (target != null) {
        AlertDialog(
            onDismissRequest = { pendingBuy = null },
            containerColor = DugoutElevated,
            title = { Text("Rekrut ${target.name}?", color = ChalkWhite) },
            text = {
                Text(
                    "Biaya transfer ${MatchEngine.formatMoney(target.askingPriceM)} dari ${target.clubOrigin}. Sisa anggaran: ${MatchEngine.formatMoney(career.budgetM - target.askingPriceM)}.",
                    color = ChalkMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingBuy = null
                        onBuyPlayer(target)
                    }
                ) {
                    Text("Ya, Rekrut", color = FloodlightEmerald, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBuy = null }) {
                    Text("Batal", color = ChalkWhite)
                }
            }
        )
    }
}
