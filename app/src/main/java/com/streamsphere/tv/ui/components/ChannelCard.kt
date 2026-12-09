package com.streamsphere.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.streamsphere.tv.model.Channel
import com.streamsphere.tv.ui.theme.TvColors
import kotlin.math.abs

@Composable
fun ChannelCard(
    channel: Channel,
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardAlpha = if (channel.isOffline) 0.55f else 1f
    val initials = remember(channel.name) { computeInitials(channel.name) }
    val monogramBrush = remember(channel.name) { computeMonogramBrush(channel.name) }

    AppCard(
        onClick = onClick,
        modifier = modifier
            .height(166.dp)
            .alpha(cardAlpha),
        shape = RoundedCornerShape(14.dp),
        containerColor = TvColors.CardBg,
        focusedContainerColor = TvColors.AccentSoft,
        borderColor = TvColors.BorderSubtle,
        focusedBorderColor = TvColors.Accent,
        focusedScale = 1.04f,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Logo Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(TvColors.LogoBoxStart, TvColors.LogoBoxEnd)
                        )
                    )
                    .padding(10.dp),
            ) {
                if (channel.logo.isNotBlank()) {
                    SubcomposeAsyncImage(
                        model = channel.logo,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        error = {
                            MonogramFallback(initials = initials, brush = monogramBrush)
                        },
                        loading = {
                            MonogramFallback(initials = initials, brush = monogramBrush)
                        },
                    )
                } else {
                    MonogramFallback(initials = initials, brush = monogramBrush)
                }

                // Top-left status pill (inside dark-slate logo stage)
                Row(
                    modifier = Modifier.align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (channel.isActive) {
                        StatusDotPill(color = Color(0xFF22C55E), text = "LIVE")
                    } else if (channel.isOffline) {
                        StatusDotPill(color = Color(0xFFEF4444), text = "OFF")
                    }
                    if (channel.resolution.isNotBlank()) {
                        BadgePill(
                            text = channel.resolution.uppercase(),
                            bg = Color(0xCC0F172A),
                            fg = Color(0xFF93C5FD),
                        )
                    }
                }

                // Top-right favorite heart
                if (isFavorite) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(Color(0xCC0F172A))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "♥",
                            color = Color(0xFFFB7185),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Channel Metadata
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = channel.name,
                    color = TvColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${channel.flag} ${channel.countryName}".trim(),
                        color = TvColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = channel.categoryNames.firstOrNull() ?: "Live",
                        color = TvColors.TextMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonogramFallback(initials: String, brush: Brush) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(brush),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun StatusDotPill(color: Color, text: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xCC0F172A))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun BadgePill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 5.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

fun computeInitials(name: String): String {
    val words = name.replace(Regex("[^a-zA-Z0-9\\s]"), " ").trim().split(Regex("\\s+"))
    return if (words.size >= 2 && words[0].isNotEmpty() && words[1].isNotEmpty()) {
        "${words[0][0]}${words[1][0]}".uppercase()
    } else {
        (words.firstOrNull() ?: "TV").take(2).uppercase()
    }
}

fun computeMonogramBrush(name: String): Brush {
    var hash = 0
    for (ch in name) {
        hash = (hash * 31 + ch.code)
    }
    val hue = (abs(hash) % 360).toFloat()
    val c1 = Color.hsl(hue, 0.62f, 0.36f)
    val c2 = Color.hsl((hue + 45f) % 360f, 0.68f, 0.24f)
    return Brush.linearGradient(listOf(c1, c2))
}
