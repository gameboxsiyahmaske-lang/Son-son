package com.example.ui.components

import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.BarberCatalog
import com.example.data.remote.ShopSettingsModel
import com.example.ui.theme.RaksDesign
import com.example.ui.theme.RaksDesignStyle
import com.example.util.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest

@Composable
fun RaksLuxuryBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = RaksDesign.palette
    val style = RaksDesign.style
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (style == RaksDesignStyle.OBSIDIAN_GOLD) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val glowBrush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x28D8A444),
                                Color(0x0AD8A444),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.16f),
                            radius = size.maxDimension * 0.55f
                        )
                        val streakTopStart = Offset(0f, size.height * 0.25f)
                        val streakTopEnd = Offset(size.width * 0.7f, 0f)
                        val streakTopBrush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color(0x40F3CE7A), Color.Transparent),
                            start = streakTopStart,
                            end = streakTopEnd
                        )
                        val streakBotStart = Offset(size.width * 0.2f, size.height)
                        val streakBotEnd = Offset(size.width, size.height * 0.58f)
                        val streakBotBrush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color(0x30D8A444), Color.Transparent),
                            start = streakBotStart,
                            end = streakBotEnd
                        )
                        val strokePx = 2.dp.toPx()
                        onDrawBehind {
                            drawCircle(brush = glowBrush)
                            drawLine(
                                brush = streakTopBrush,
                                start = streakTopStart,
                                end = streakTopEnd,
                                strokeWidth = strokePx
                            )
                            drawLine(
                                brush = streakBotBrush,
                                start = streakBotStart,
                                end = streakBotEnd,
                                strokeWidth = strokePx
                            )
                        }
                    }
            )
        }
        content()
    }
}

@Composable
fun RaksCrownWordmark(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    withHalo: Boolean = false
) {
    val palette = RaksDesign.palette
    val innerContent: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = BarberIcons.Crown,
                contentDescription = null,
                tint = palette.accentBright,
                modifier = Modifier.size(if (compact) 16.dp else 30.dp)
            )
            Text(
                text = "Raks",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = if (compact) 21.sp else 40.sp,
                    lineHeight = if (compact) 23.sp else 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = (-0.5).sp
                ),
                color = palette.heroText
            )
            Text(
                text = "BARBER",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.sp else 13.sp,
                    letterSpacing = if (compact) 3.sp else 5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.accentBright
            )
        }
    }

    if (withHalo) {
        Box(
            modifier = modifier
                .size(if (compact) 84.dp else 142.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = 0.24f),
                            palette.heroCard,
                            palette.heroBg
                        )
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        listOf(palette.accentBright, palette.accent, palette.accentBright.copy(alpha = 0.5f))
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            innerContent()
        }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            innerContent()
        }
    }
}

@Composable
fun RaksSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.titleSmall,
        color = RaksDesign.palette.accent,
        modifier = modifier
    )
}

@Composable
fun RaksTopHeader(
    title: String?,
    eyebrow: String = "RAKS BARBER",
    showBack: Boolean = false,
    onBackClick: () -> Unit = {},
    onInfoClick: (() -> Unit)? = null
) {
    val palette = RaksDesign.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (showBack) {
                Surface(
                    onClick = onBackClick,
                    shape = CircleShape,
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = palette.textPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(2.dp)
                            .background(palette.accent)
                    )
                    Text(
                        text = eyebrow.uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.accent
                    )
                }
                if (!title.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (onInfoClick != null) {
            Surface(
                onClick = onInfoClick,
                shape = CircleShape,
                color = palette.card,
                border = BorderStroke(1.dp, palette.border),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("shop_info_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Dükkan ve Profil Bilgileri",
                        tint = palette.accent
                    )
                }
            }
        }
    }
}

@Composable
fun RaksCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    containerColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = RaksDesign.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor ?: palette.card,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, borderColor ?: palette.border)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun RaksOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val palette = RaksDesign.palette
    val bgColor = if (selected) palette.selectedCardBg else palette.card
    val contentColor = if (selected) palette.selectedCardText else palette.textPrimary
    val borderColor = if (selected) palette.selectedCardBorder else palette.border
    val shape = RoundedCornerShape(12.dp)

    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it },
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RaksPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    testTag: String = "primary_button"
) {
    val palette = RaksDesign.palette
    val style = RaksDesign.style
    val isGoldPill = style == RaksDesignStyle.OBSIDIAN_GOLD
    val shape = if (isGoldPill) RoundedCornerShape(50) else RoundedCornerShape(16.dp)

    if (isGoldPill) {
        val brush = if (enabled) {
            Brush.horizontalGradient(
                listOf(
                    Color(0xFFF3CE7A),
                    Color(0xFFDAA441),
                    Color(0xFFB98227)
                )
            )
        } else {
            Brush.horizontalGradient(listOf(palette.cardAlt, palette.cardAlt))
        }
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clip(shape)
                .clickable(enabled = enabled, onClick = onClick)
                .testTag(testTag),
            shape = shape,
            color = Color.Transparent,
            shadowElevation = if (enabled) 6.dp else 0.dp,
            border = BorderStroke(
                1.dp,
                if (enabled) Color(0x88FFF0C2) else palette.border
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .background(brush),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = if (enabled) palette.primaryButtonText else palette.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (enabled) palette.primaryButtonText else palette.textSecondary
                    )
                    if (trailingIcon != null) {
                        Icon(
                            imageVector = trailingIcon,
                            contentDescription = null,
                            tint = if (enabled) palette.primaryButtonText else palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag(testTag),
            shape = shape,
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 3.dp,
                pressedElevation = 1.dp,
                disabledElevation = 0.dp
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primaryButtonBg,
                contentColor = palette.primaryButtonText,
                disabledContainerColor = palette.cardAlt,
                disabledContentColor = palette.textSecondary
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (enabled) palette.primaryButtonText else palette.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge
                )
                if (trailingIcon != null) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = if (enabled) palette.primaryButtonText else palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RaksSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    textColor: Color? = null,
    enabled: Boolean = true,
    testTag: String = "secondary_button"
) {
    val palette = RaksDesign.palette
    val resolvedBorder = borderColor ?: palette.border
    val resolvedText = textColor ?: palette.textPrimary
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, if (enabled) resolvedBorder else palette.border),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = resolvedText,
            disabledContentColor = palette.textSecondary
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StaffAvatar(
    name: String,
    photoBase64: String? = null,
    photoUriModel: Any? = null,
    size: Dp = 44.dp,
    selected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = RaksDesign.palette
    val context = LocalContext.current
    val initials = name
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "R" }

    val decodedBytes by produceState<ByteArray?>(initialValue = null, key1 = photoBase64) {
        value = if (photoBase64.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.Default) {
                runCatching { Base64.decode(photoBase64, Base64.DEFAULT) }.getOrNull()
            }
        }
    }

    val rawModel: Any? = photoUriModel ?: decodedBytes
    val imageModel = androidx.compose.runtime.remember(rawModel, photoBase64) {
        when {
            rawModel == null -> null
            decodedBytes != null && photoUriModel == null -> ImageRequest.Builder(context)
                .data(decodedBytes)
                .size(160)
                .memoryCacheKey("staff_${name}_${photoBase64.hashCode()}")
                .build()
            else -> rawModel
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (selected) palette.accent else palette.accentSoft)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) palette.accentBright else palette.border,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = "$name fotoğrafı",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) palette.primaryButtonText else palette.accent
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopInfoBottomSheet(
    userEmail: String?,
    visitCount: Long,
    isAdmin: Boolean,
    shopSettings: ShopSettingsModel? = null,
    onDismiss: () -> Unit,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onOpenReviews: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val palette = RaksDesign.palette
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RaksSectionLabel(text = "Dükkan ve Hesap")
            Text(
                text = BarberCatalog.SHOP_NAME,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )

            RaksCard {
                if (!userEmail.isNullOrBlank()) {
                    ShopInfoRow(
                        icon = Icons.Outlined.Verified,
                        title = if (isAdmin) "Yönetici Hesabı ($userEmail)" else userEmail,
                        subtitle = "Raks Ziyaret Sayısı: $visitCount randevu"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.border)
                }
                ShopInfoRow(
                    icon = Icons.Outlined.AccessTime,
                    title = "Çalışma Saatleri",
                    subtitle = DateTimeUtils.formatShopHoursLabel(shopSettings)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.border)
                ShopInfoRow(
                    icon = Icons.Outlined.LocationOn,
                    title = "Adres",
                    subtitle = shopSettings?.shopAddress?.ifBlank { BarberCatalog.SHOP_ADDRESS }
                        ?: BarberCatalog.SHOP_ADDRESS
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.border)
                ShopInfoRow(
                    icon = Icons.Outlined.Phone,
                    title = "Telefon & WhatsApp",
                    subtitle = BarberCatalog.SHOP_PHONE
                )
            }

            OutlinedButton(
                onClick = onOpenReviews,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.accentBright),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.accentBright),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("sheet_open_reviews_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.RateReview,
                    contentDescription = "Yorum Yap",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Google Müşteri Yorumları")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCallClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryButtonBg,
                        contentColor = palette.primaryButtonText
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("call_shop_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Call,
                        contentDescription = "Ara",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Dükkanı Ara", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onWhatsAppClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, palette.success),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.success),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("whatsapp_shop_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Chat,
                        contentDescription = "WhatsApp",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp", maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = onSignOutClick,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.danger),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = "Çıkış yap",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Google Hesabından Çıkış Yap")
            }
        }
    }
}

@Composable
private fun ShopInfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val palette = RaksDesign.palette
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = palette.accent,
            modifier = Modifier.padding(top = 2.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
fun ShopQuickContactCard(
    subtitle: String = "Sorularınız veya özel talepleriniz için doğrudan ulaşın (${BarberCatalog.SHOP_PHONE})",
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = RaksDesign.palette
    RaksCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        RaksSectionLabel(text = "Hızlı İletişim")
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCallClick,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textPrimary),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("quick_call_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Call,
                    contentDescription = "Ara",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Hemen Ara",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onWhatsAppClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.success,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("quick_whatsapp_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Chat,
                    contentDescription = "WhatsApp Sohbet",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "WhatsApp",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
