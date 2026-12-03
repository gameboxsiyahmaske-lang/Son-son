package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ServiceItem
import com.example.data.remote.ShopSettingsModel
import com.example.data.remote.StaffModel
import com.example.data.remote.UserProfileModel
import com.example.ui.components.BarberIcons
import com.example.ui.components.BookingStepBar
import com.example.ui.components.RaksCard
import com.example.ui.components.RaksPrimaryButton
import com.example.ui.components.RaksSectionLabel
import com.example.ui.components.RaksTopHeader
import com.example.ui.components.StaffAvatar
import com.example.ui.theme.RaksDesign
import com.example.ui.viewmodel.BookingDraftState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookingScreen(
    draft: BookingDraftState,
    activeStaff: List<StaffModel>,
    services: List<ServiceItem>,
    shopSettings: ShopSettingsModel?,
    userProfile: UserProfileModel?,
    visitCount: Long,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onSelectService: (ServiceItem) -> Unit,
    onSelectStaff: (String) -> Unit,
    onToggleFavoriteStaff: (StaffModel) -> Unit,
    onContinueClick: () -> Unit,
    onBack: () -> Unit,
    onOpenShopInfo: () -> Unit
) {
    val palette = RaksDesign.palette
    val shopOpen = shopSettings?.shopOpen ?: true
    val showPrices = shopSettings?.showPrices ?: true
    val loyaltyEnabled = shopSettings?.loyaltyEnabled ?: true
    val loyaltyPoints = (userProfile?.loyaltyPoints ?: 0L).coerceAtLeast(0L)
    val loyaltyTarget = (shopSettings?.loyaltyTargetPoints ?: 50L).coerceAtLeast(10L)
    val pointsPerVisit = (shopSettings?.loyaltyPointsPerVisit ?: 10L).coerceAtLeast(1L)
    val rewardTitle = shopSettings?.loyaltyRewardTitle?.ifBlank { null } ?: "Ücretsiz Hizmet"
    val favoriteStaffId = userProfile?.favoriteStaffId

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        RaksTopHeader(
            title = "Hizmetlerimiz",
            showBack = true,
            onBackClick = onBack,
            onInfoClick = onOpenShopInfo
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BookingStepBar(currentStep = 1)

            if (loyaltyEnabled) {
                val rewardReady = loyaltyPoints >= loyaltyTarget
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(
                        1.dp,
                        if (rewardReady) palette.accentBright else palette.accent.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(palette.card),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CardGiftcard,
                                contentDescription = "Sadakat Puanı",
                                tint = palette.accentBright,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (rewardReady) {
                                    "🎉 $loyaltyPoints / $loyaltyTarget Puan · Ödül Kullanılabilir!"
                                } else {
                                    "Sadakat Puanın: $loyaltyPoints / $loyaltyTarget · +$pointsPerVisit puan/randevu"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Hedef ödül: $rewardTitle",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentBright
                            )
                        }
                    }
                }
            } else if (visitCount > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(palette.card),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.StarOutline,
                                contentDescription = "Ziyaret",
                                tint = palette.accentBright,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "Tekrar hoş geldin! Raks'ta $visitCount randevun kayıtlı.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                    }
                }
            }

            // 1. Müşteri Bilgisi
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RaksSectionLabel(text = "Müşteri Bilgisi")
                RaksCard(contentPadding = PaddingValues(14.dp)) {
                    OutlinedTextField(
                        value = draft.customerName,
                        onValueChange = onNameChange,
                        label = { Text("Ad Soyad *") },
                        placeholder = { Text("Örn. Ahmet Yılmaz") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = "Ad Soyad",
                                tint = palette.accentBright
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedContainerColor = palette.cardAlt,
                            unfocusedContainerColor = palette.card,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_name_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft.customerPhone,
                        onValueChange = onPhoneChange,
                        label = { Text("Telefon (Sadece size ve berbere özel, isteğe bağlı)") },
                        placeholder = { Text("05XX XXX XX XX") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Phone,
                                contentDescription = "Telefon",
                                tint = palette.textSecondary
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedContainerColor = palette.cardAlt,
                            unfocusedContainerColor = palette.card,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_phone_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Kişisel bilgileriniz ve randevu detaylarınız diğer müşterilerden gizli tutulur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            // 2. Berber Seçimi
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RaksSectionLabel(text = "Berber Seçimi")
                if (activeStaff.isEmpty()) {
                    RaksCard {
                        Text(
                            text = "Müsait personel yükleniyor veya tüm personel izinli görünüyor.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        activeStaff.forEach { staff ->
                            val selected = draft.selectedStaffId == staff.id
                            val isFavorite = favoriteStaffId == staff.id
                            val shape = RoundedCornerShape(16.dp)
                            val cardBg by animateColorAsState(
                                targetValue = if (selected) palette.selectedCardBg else palette.card,
                                label = "staff_bg_${staff.id}"
                            )
                            val borderCol by animateColorAsState(
                                targetValue = if (selected) palette.selectedCardBorder else palette.border,
                                label = "staff_border_${staff.id}"
                            )

                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 64.dp)
                                    .clip(shape)
                                    .clickable { onSelectStaff(staff.id) }
                                    .testTag("staff_chip_${staff.id}"),
                                shape = shape,
                                color = cardBg,
                                shadowElevation = if (selected) 4.dp else 1.dp,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderCol)
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StaffAvatar(
                                        name = staff.name,
                                        photoBase64 = staff.photoBase64,
                                        size = 42.dp,
                                        selected = selected
                                    )
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = staff.name,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = if (selected) palette.selectedCardText else palette.textPrimary
                                            )
                                            if (staff.isOwnerAdmin) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = palette.accentSoft,
                                                    border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.6f))
                                                ) {
                                                    Text(
                                                        text = "Yönetici",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = palette.accentBright,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = staff.role,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) palette.selectedCardSubtext else palette.textSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleFavoriteStaff(staff) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                            contentDescription = "Favori Berber",
                                            tint = if (isFavorite) palette.accentBright else palette.textSecondary.copy(alpha = 0.6f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Dinamik Hizmet Seçimi (Yönetici fiyat göster/gizle kontrolü ile)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RaksSectionLabel(text = "Hizmet Seçimi")
                services.forEach { service ->
                    val selected = draft.selectedService.id == service.id
                    val cardBg by animateColorAsState(
                        targetValue = if (selected) palette.selectedCardBg else palette.card,
                        label = "service_bg_${service.id}"
                    )
                    val borderCol by animateColorAsState(
                        targetValue = if (selected) palette.selectedCardBorder else palette.border,
                        label = "service_border_${service.id}"
                    )
                    val elevation by animateDpAsState(
                        targetValue = if (selected) 5.dp else 1.dp,
                        label = "service_elev_${service.id}"
                    )
                    val shape = RoundedCornerShape(18.dp)

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 76.dp)
                            .clip(shape)
                            .clickable { onSelectService(service) }
                            .testTag("service_${service.id}"),
                        shape = shape,
                        color = cardBg,
                        shadowElevation = elevation,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderCol)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                palette.accent.copy(alpha = if (selected) 0.34f else 0.18f),
                                                palette.heroCard
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) palette.accentBright else palette.border,
                                        shape = RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = BarberIcons.iconForService(service.id),
                                    contentDescription = service.name,
                                    tint = palette.accentBright,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = service.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) palette.selectedCardText else palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) palette.accent.copy(alpha = 0.24f) else palette.accentSoft
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Schedule,
                                                contentDescription = "Süre",
                                                tint = palette.accentBright,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "${service.durationMinutes} dk",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.accentBright
                                            )
                                        }
                                    }
                                    if (showPrices && service.priceTl > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = palette.accent.copy(alpha = if (selected) 0.32f else 0.18f),
                                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "${service.priceTl} ₺",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.accentBright,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = service.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) {
                                        palette.selectedCardText.copy(alpha = 0.8f)
                                    } else {
                                        palette.textSecondary
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Seçili",
                                        tint = palette.primaryButtonText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Seç",
                                    tint = palette.accentBright,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quality Badge Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = BarberIcons.Diamond,
                        contentDescription = null,
                        tint = palette.accentBright,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Column {
                        Text(
                            text = "Kaliteli Hizmet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Profesyonel Dokunuş",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            RaksPrimaryButton(
                text = if (shopOpen) "Devam Et" else "Dükkan Kapalı",
                onClick = onContinueClick,
                enabled = activeStaff.isNotEmpty() && shopOpen,
                trailingIcon = if (shopOpen) Icons.AutoMirrored.Rounded.ArrowForward else null,
                testTag = "continue_to_datetime_button"
            )
        }
    }
}
