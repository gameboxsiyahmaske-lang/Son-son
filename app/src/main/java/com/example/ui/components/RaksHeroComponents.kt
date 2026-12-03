package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.remote.ShopSettingsModel
import com.example.ui.theme.RaksDesign
import com.example.ui.theme.RaksDesignStyle

@Composable
fun RaksHeroBanner(
    settings: ShopSettingsModel?,
    todayBookingCount: Int,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = RaksDesign.palette
    val style = RaksDesign.style
    val isOpen = settings?.shopOpen ?: true
    val announcement = settings?.announcement.orEmpty()

    val context = LocalContext.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = palette.heroBg,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
        ) {
            when (style) {
                RaksDesignStyle.OBSIDIAN_GOLD -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(R.drawable.img_raks_interior_1796253013873)
                            .size(900, 460)
                            .crossfade(false)
                            .build(),
                        contentDescription = "Raks Berber Salonu",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to palette.heroBg.copy(alpha = 0.55f),
                                        0.55f to palette.heroBg.copy(alpha = 0.72f),
                                        1.0f to palette.heroBg.copy(alpha = 0.96f)
                                    )
                                )
                            )
                    )
                }

                RaksDesignStyle.EMERALD_HERITAGE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        palette.heroBg,
                                        palette.heroCard,
                                        palette.heroBg
                                    )
                                )
                            )
                    )
                    // Classic thin barber-pole trim at top & bottom
                    BarberPoleStrip(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                    BarberPoleStrip(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                }

                RaksDesignStyle.NEO_STUDIO -> {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(R.drawable.img_raks_hero_1796252346095)
                            .size(900, 460)
                            .crossfade(false)
                            .build(),
                        contentDescription = "Raks Studio",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.0f to palette.heroBg.copy(alpha = 0.95f),
                                        0.55f to palette.heroBg.copy(alpha = 0.80f),
                                        1.0f to palette.heroBg.copy(alpha = 0.20f)
                                    )
                                )
                            )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Brand Crest + Design Gallery Pill + Shop Info Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(palette.heroCard)
                                .border(1.3.dp, palette.accent.copy(alpha = 0.8f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCut,
                                contentDescription = "Raks Berber",
                                tint = palette.accentBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "RAKS BERBER",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.accentBright
                            )
                            Text(
                                text = "Canlı Randevu & Sıra",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.heroText.copy(alpha = 0.82f)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onInfoClick,
                            shape = CircleShape,
                            color = palette.heroCard.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("shop_info_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "Dükkan ve Profil Bilgileri",
                                    tint = palette.accentBright,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Status Row + Optional Announcement
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (announcement.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(0.88f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Campaign,
                                contentDescription = "Duyuru",
                                tint = palette.accentBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = announcement,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.heroText.copy(alpha = 0.94f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isOpen) {
                                Color(0xFF143D24).copy(alpha = 0.88f)
                            } else {
                                Color(0xFF5A1818).copy(alpha = 0.9f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isOpen) Color(0xFF4ADE80).copy(alpha = 0.6f)
                                else Color(0xFFF87171).copy(alpha = 0.6f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isOpen) Color(0xFF4ADE80) else Color(0xFFF87171)
                                        )
                                )
                                Text(
                                    text = if (isOpen) "Dükkan Açık" else "Dükkan Kapalı",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.heroCard.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "Bugün $todayBookingCount dolu",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.accentBright,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarberPoleStrip(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stripeWidth = 18.dp.toPx()
        val colors = listOf(
            Color(0xFFB3261E),
            Color(0xFFF7F3EB),
            Color(0xFF15382A),
            Color(0xFFF7F3EB)
        )
        var x = -size.height
        var idx = 0
        while (x < size.width + size.height) {
            drawLine(
                color = colors[idx % colors.size],
                start = Offset(x, size.height),
                end = Offset(x + size.height, 0f),
                strokeWidth = stripeWidth * 0.72f
            )
            x += stripeWidth * 0.7f
            idx++
        }
    }
}

@Composable
fun BookingStepBar(
    currentStep: Int,
    modifier: Modifier = Modifier
) {
    val palette = RaksDesign.palette
    val steps = listOf(
        1 to "Hizmet & Berber",
        2 to "Gün & Saat",
        3 to "Onay"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEachIndexed { index, (stepNum, label) ->
                val isCompleted = stepNum < currentStep
                val isCurrent = stepNum == currentStep

                val circleBg by animateColorAsState(
                    targetValue = when {
                        isCompleted -> palette.success
                        isCurrent -> palette.accent
                        else -> palette.accentSoft
                    },
                    label = "step_bg_$stepNum"
                )
                val textColor by animateColorAsState(
                    targetValue = when {
                        isCurrent -> palette.textPrimary
                        isCompleted -> palette.success
                        else -> palette.textSecondary
                    },
                    label = "step_text_$stepNum"
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(circleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = label,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        } else {
                            Text(
                                text = stepNum.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isCurrent) palette.primaryButtonText else palette.accent
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1
                    )
                }

                if (index < steps.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(1.5.dp)
                            .background(
                                if (isCompleted) palette.success.copy(alpha = 0.55f) else palette.border
                            )
                    )
                }
            }
        }
    }
}
