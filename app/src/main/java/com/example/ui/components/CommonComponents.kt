package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FormationType
import com.example.data.model.PlayerPosition
import com.example.data.model.SquadPlayer
import com.example.domain.MatchEngine
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.ChalkMuted
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.DugoutElevated
import com.example.ui.theme.FloodlightEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PitchLineBorder
import com.example.ui.theme.PosDefColor
import com.example.ui.theme.PosFwdColor
import com.example.ui.theme.PosGkColor
import com.example.ui.theme.PosMidColor
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurfChalkLine
import com.example.ui.theme.TurfStripeDark
import com.example.ui.theme.TurfStripeLight
import com.example.ui.theme.WhistleCrimson

fun parseHexColor(hex: String, fallback: Color = FloodlightEmerald): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    fallback
}

fun positionColor(pos: PlayerPosition): Color = when (pos) {
    PlayerPosition.GK -> PosGkColor
    PlayerPosition.DEF -> PosDefColor
    PlayerPosition.MID -> PosMidColor
    PlayerPosition.FWD -> PosFwdColor
}

@Composable
fun ClubCrest(
    shortName: String,
    colorHex: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val clubColor = parseHexColor(colorHex)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Lambang klub $shortName" }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val shield = Path().apply {
                moveTo(w * 0.5f, h * 0.04f)
                lineTo(w * 0.92f, h * 0.20f)
                lineTo(w * 0.88f, h * 0.62f)
                quadraticTo(w * 0.72f, h * 0.86f, w * 0.5f, h * 0.96f)
                quadraticTo(w * 0.28f, h * 0.86f, w * 0.12f, h * 0.62f)
                lineTo(w * 0.08f, h * 0.20f)
                close()
            }
            drawPath(shield, color = clubColor.copy(alpha = 0.20f))
            drawPath(shield, color = clubColor, style = Stroke(width = w * 0.06f))
        }
        Text(
            text = shortName.take(3).uppercase(),
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.30f).sp,
            color = ChalkWhite,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun PositionBadge(position: PlayerPosition, modifier: Modifier = Modifier) {
    val color = positionColor(position)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = position.code,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = color
        )
    }
}

@Composable
fun OvrBadge(overall: Int, modifier: Modifier = Modifier) {
    val bgColor = when {
        overall >= 82 -> TrophyGold.copy(alpha = 0.18f)
        overall >= 75 -> FloodlightEmerald.copy(alpha = 0.18f)
        else -> DugoutElevated
    }
    val fgColor = when {
        overall >= 82 -> TrophyGold
        overall >= 75 -> FloodlightEmerald
        else -> ChalkWhite
    }
    val borderColor = when {
        overall >= 82 -> TrophyGold.copy(alpha = 0.6f)
        overall >= 75 -> FloodlightEmerald.copy(alpha = 0.5f)
        else -> PitchLineBorder
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
    ) {
        Text(
            text = overall.toString(),
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = fgColor
        )
    }
}

@Composable
fun StatBar(
    label: String,
    value: Int,
    color: Color = FloodlightEmerald,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = BodyFontFamily,
                fontSize = 12.sp,
                color = ChalkMuted
            )
            Text(
                text = value.toString(),
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = ChalkWhite
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(DugoutElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (value / 100f).coerceIn(0.03f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = ChalkWhite
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ChalkMuted
                )
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun TacticalPitchBoard(
    formation: FormationType,
    starters: List<SquadPlayer>,
    clubColorHex: String,
    onPlayerTap: (SquadPlayer) -> Unit,
    modifier: Modifier = Modifier
) {
    val slotCoords = MatchEngine.getPitchSlotsForFormation(formation)
    val ordered = starters.sortedBy { it.pitchSlot }.take(11)
    val jerseyColor = parseHexColor(clubColorHex)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(370.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.5.dp, PitchLineBorder, RoundedCornerShape(20.dp))
    ) {
        val boardW = maxWidth
        val boardH = maxHeight

        // Draw mowed emerald stripes & chalk markings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stripeCount = 10
            val stripeH = size.height / stripeCount
            for (i in 0 until stripeCount) {
                drawRect(
                    color = if (i % 2 == 0) TurfStripeDark else TurfStripeLight,
                    topLeft = Offset(0f, i * stripeH),
                    size = Size(size.width, stripeH + 1f)
                )
            }
            val pad = 16f
            val stroke = Stroke(width = 2.5f)
            // Outer pitch boundary
            drawRoundRect(
                color = TurfChalkLine,
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2, size.height - pad * 2),
                cornerRadius = CornerRadius(8f, 8f),
                style = stroke
            )
            // Halfway line
            drawLine(
                color = TurfChalkLine,
                start = Offset(pad, size.height / 2f),
                end = Offset(size.width - pad, size.height / 2f),
                strokeWidth = 2.5f
            )
            // Center circle & spot
            drawCircle(
                color = TurfChalkLine,
                radius = size.width * 0.14f,
                center = Offset(size.width / 2f, size.height / 2f),
                style = stroke
            )
            drawCircle(
                color = TurfChalkLine,
                radius = 5f,
                center = Offset(size.width / 2f, size.height / 2f)
            )
            // Top penalty box
            val boxW = size.width * 0.52f
            val boxH = size.height * 0.17f
            drawRect(
                color = TurfChalkLine,
                topLeft = Offset((size.width - boxW) / 2f, pad),
                size = Size(boxW, boxH),
                style = stroke
            )
            // Bottom penalty box
            drawRect(
                color = TurfChalkLine,
                topLeft = Offset((size.width - boxW) / 2f, size.height - pad - boxH),
                size = Size(boxW, boxH),
                style = stroke
            )
        }

        // Player nodes positioned on the formation coordinates
        slotCoords.forEachIndexed { slotIdx, (nx, ny) ->
            val player = ordered.getOrNull(slotIdx)
            val pinW = 74.dp
            val pinH = 62.dp
            val offsetX = (boardW * nx) - (pinW / 2)
            val offsetY = (boardH * ny) - (pinH / 2)

            if (player != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset(x = offsetX, y = offsetY)
                        .width(pinW)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPlayerTap(player) }
                        .testTag("pitch_slot_$slotIdx")
                        .padding(vertical = 2.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (player.posEnum == PlayerPosition.GK) TrophyGold
                                    else jerseyColor
                                )
                                .border(
                                    2.dp,
                                    if (player.captain) TrophyGold else ChalkWhite,
                                    CircleShape
                                )
                        ) {
                            Text(
                                text = player.jerseyNumber.toString(),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF06110A)
                            )
                        }
                        if (player.captain) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Kapten",
                                tint = TrophyGold,
                                modifier = Modifier
                                    .size(13.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = 3.dp, y = (-2).dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xCC06100A))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "${player.name.substringAfterLast(' ').take(8)} ${player.overall}",
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 9.sp,
                            color = ChalkWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveMiniPitch(
    ballX: Float,
    homeColorHex: String,
    awayColorHex: String,
    modifier: Modifier = Modifier
) {
    val homeColor = parseHexColor(homeColorHex)
    val awayColor = parseHexColor(awayColorHex, Color(0xFF38BDF8))
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, PitchLineBorder, RoundedCornerShape(14.dp))
    ) {
        val stripes = 12
        val sw = size.width / stripes
        for (i in 0 until stripes) {
            drawRect(
                color = if (i % 2 == 0) TurfStripeDark else TurfStripeLight,
                topLeft = Offset(i * sw, 0f),
                size = Size(sw + 1f, size.height)
            )
        }
        // Center line & circle
        drawLine(
            color = TurfChalkLine,
            start = Offset(size.width / 2f, 4f),
            end = Offset(size.width / 2f, size.height - 4f),
            strokeWidth = 2f
        )
        drawCircle(
            color = TurfChalkLine,
            radius = size.height * 0.28f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = 2f)
        )
        // Goal strips
        drawRect(homeColor.copy(alpha = 0.7f), Offset(0f, size.height * 0.25f), Size(6f, size.height * 0.5f))
        drawRect(awayColor.copy(alpha = 0.7f), Offset(size.width - 6f, size.height * 0.25f), Size(6f, size.height * 0.5f))

        // Animated ball glow
        val bx = (size.width * ballX.coerceIn(0.06f, 0.94f))
        val by = size.height * 0.5f
        drawCircle(
            color = TrophyGold.copy(alpha = 0.30f),
            radius = 18f,
            center = Offset(bx, by)
        )
        drawCircle(
            color = Color.White,
            radius = 7f,
            center = Offset(bx, by)
        )
    }
}

@Composable
fun LoadingScreen(message: String = "Memuat data klub...") {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = FloodlightEmerald, strokeWidth = 3.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = ChalkMuted
            )
        }
    }
}

@Composable
fun ErrorScreen(
    message: String,
    onRetry: (() -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Terjadi kesalahan",
                tint = WhistleCrimson,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Gagal Memuat Data",
                style = MaterialTheme.typography.headlineSmall,
                color = ChalkWhite
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = ChalkMuted,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                Spacer(Modifier.height(20.dp))
                Button(onClick = onRetry) {
                    Text("Coba Lagi")
                }
            }
        }
    }
}
