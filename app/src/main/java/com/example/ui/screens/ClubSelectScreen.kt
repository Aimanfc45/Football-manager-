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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClubTemplate
import com.example.data.seed.LeagueCatalog
import com.example.domain.MatchEngine
import com.example.ui.components.ClubCrest
import com.example.ui.components.OvrBadge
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
fun ClubSelectScreen(
    isBusy: Boolean,
    defaultManagerName: String,
    onStartCareer: (ClubTemplate, String) -> Unit
) {
    var managerName by remember { mutableStateOf(defaultManagerName.ifBlank { "Coach Nusantara" }) }
    var selectedClub by remember { mutableStateOf(LeagueCatalog.clubs.first()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianPitch)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = "KARIER BARU • ${LeagueCatalog.LEAGUE_NAME.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = TrophyGold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Pilih Klub Pertamamu",
                style = MaterialTheme.typography.displaySmall,
                color = ChalkWhite
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = managerName,
                onValueChange = { if (it.length <= 36) managerName = it },
                label = { Text("Nama Manajer") },
                leadingIcon = {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = FloodlightEmerald)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FloodlightEmerald,
                    unfocusedBorderColor = PitchLineBorder,
                    focusedContainerColor = DugoutSurface,
                    unfocusedContainerColor = DugoutSurface,
                    focusedTextColor = ChalkWhite,
                    unfocusedTextColor = ChalkWhite,
                    focusedLabelColor = FloodlightEmerald,
                    unfocusedLabelColor = ChalkMuted
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manager_name_input")
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(LeagueCatalog.clubs, key = { it.id }) { club ->
                val isSelected = selectedClub.id == club.id
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) DugoutElevated else DugoutSurface)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) FloodlightEmerald else PitchLineBorder,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { selectedClub = club }
                        .testTag("club_card_${club.id}")
                        .padding(14.dp)
                ) {
                    ClubCrest(shortName = club.shortName, colorHex = club.colorHex, size = 50.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = club.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = ChalkWhite
                            )
                            if (isSelected) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Terpilih",
                                    tint = FloodlightEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "${club.city} • ${club.stadium}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChalkMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Anggaran ${MatchEngine.formatMoney(club.startingBudgetM)}",
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            color = TrophyGold
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OvrBadge(overall = club.strength)
                }
            }
        }

        // Sticky start CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DugoutSurface)
                .border(1.dp, PitchLineBorder)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = { onStartCareer(selectedClub, managerName) },
                enabled = !isBusy && managerName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FloodlightEmerald,
                    contentColor = OnEmerald
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_career_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = OnEmerald,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = "Pimpin ${selectedClub.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
