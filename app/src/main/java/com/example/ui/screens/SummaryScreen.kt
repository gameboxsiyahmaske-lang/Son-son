package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ReminderOption
import com.example.data.remote.ShopSettingsModel
import com.example.data.remote.StaffModel
import com.example.data.remote.UserProfileModel
import com.example.ui.components.BarberIcons
import com.example.ui.components.BookingStepBar
import com.example.ui.components.RaksCard
import com.example.ui.components.RaksOptionChip
import com.example.ui.components.RaksPrimaryButton
import com.example.ui.components.RaksSectionLabel
import com.example.ui.components.RaksTopHeader
import com.example.ui.components.StaffAvatar
import com.example.ui.theme.RaksDesign
import com.example.ui.viewmodel.BookingDraftState
import com.example.util.DateTimeUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SummaryScreen(
    draft: BookingDraftState,
    staff: StaffModel?,
    shopSettings: ShopSettingsModel?,
    userProfile: UserProfileModel?,
    onSelectReminder: (ReminderOption) -> Unit,
    onToggleRedeemLoyaltyReward: (Boolean) -> Unit,
    onNoteChange: (String) -> Unit,
    onConfirmBooking: () -> Unit,
    onBack: () -> Unit
) {
    val palette = RaksDesign.palette
    val context = LocalContext.current
    val showPrices = shopSettings?.showPrices ?: true
    val loyaltyEnabled = shopSettings?.loyaltyEnabled ?: true
    val currentPoints = (userProfile?.loyaltyPoints ?: 0L).coerceAtLeast(0L)
    val targetPoints = (shopSettings?.loyaltyTargetPoints ?: 50L).coerceAtLeast(10L)
    val pointsPerVisit = (shopSettings?.loyaltyPointsPerVisit ?: 10L).coerceAtLeast(1L)
    val rewardTitle = shopSettings?.loyaltyRewardTitle?.ifBlank { null } ?: "Ücretsiz Hizmet"
    val rewardNote = shopSettings?.loyaltyRewardNote.orEmpty()
    val canRedeemReward = loyaltyEnabled && currentPoints >= targetPoints

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { _ -> }
    )

    fun handleReminderSelect(option: ReminderOption) {
        if (option != ReminderOption.NONE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        onSelectReminder(option)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        RaksTopHeader(
            title = "Randevu Özeti",
            showBack = true,
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BookingStepBar(currentStep = 3)

            // Ticket-style Summary Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.heroBg)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.heroCard),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = BarberIcons.iconForService(draft.selectedService.id),
                                contentDescription = draft.selectedService.name,
                                tint = palette.accentBright,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = draft.selectedService.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.heroText
                            )
                            Text(
                                text = "${draft.selectedService.durationMinutes} dk · ${DateTimeUtils.formatDisplayDay(draft.selectedDateIso)} · ${draft.selectedTimeSlot ?: "—"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accentBright
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryRow(label = "Ad Soyad", value = draft.customerName)
                        if (draft.customerPhone.isNotBlank()) {
                            SummaryRow(label = "Telefon", value = draft.customerPhone)
                        }
                        if (showPrices && draft.selectedService.priceTl > 0) {
                            SummaryRow(
                                label = "Hizmet Ücreti",
                                value = if (draft.redeemLoyaltyReward && canRedeemReward) {
                                    "Ödül Kullanıldı (${draft.selectedService.priceTl} ₺)"
                                } else {
                                    "${draft.selectedService.priceTl} ₺"
                                }
                            )
                        }
                        if (loyaltyEnabled) {
                            SummaryRow(
                                label = "Sadakat Puanı",
                                value = if (draft.redeemLoyaltyReward && canRedeemReward) {
                                    "-$targetPoints Puan ($rewardTitle)"
                                } else {
                                    "+$pointsPerVisit Puan Kazanılacak"
                                }
                            )
                        }
                        HorizontalDivider(color = palette.border)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Berber",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (staff != null) {
                                    StaffAvatar(
                                        name = staff.name,
                                        photoBase64 = staff.photoBase64,
                                        size = 28.dp,
                                        selected = true
                                    )
                                }
                                Text(
                                    text = staff?.name ?: "—",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            if (canRedeemReward) {
                RaksCard(
                    borderColor = if (draft.redeemLoyaltyReward) palette.accentBright else palette.accent.copy(alpha = 0.5f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CardGiftcard,
                                contentDescription = "Sadakat Ödülü",
                                tint = palette.accentBright,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Sadakat Ödülünü Kullan",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "$rewardTitle ($currentPoints / $targetPoints puan)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.accentBright
                                )
                                if (rewardNote.isNotBlank()) {
                                    Text(
                                        text = rewardNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                        Switch(
                            checked = draft.redeemLoyaltyReward,
                            onCheckedChange = onToggleRedeemLoyaltyReward,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.primaryButtonText,
                                checkedTrackColor = palette.accent
                            ),
                            modifier = Modifier.testTag("redeem_loyalty_switch")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = "Hatırlatıcı",
                        tint = palette.accent
                    )
                    RaksSectionLabel(text = "Randevu Hatırlatıcısı")
                }
                RaksCard(contentPadding = PaddingValues(14.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReminderOption.entries.forEach { option ->
                            RaksOptionChip(
                                label = option.label,
                                selected = draft.reminderOption == option,
                                onClick = { handleReminderSelect(option) },
                                testTag = "reminder_${option.name}"
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (draft.reminderOption == ReminderOption.NONE) {
                            "Bildirim hatırlatıcısı kapalı. İstersen daha sonra Randevular sekmesinden açabilirsin."
                        } else {
                            "Randevudan ${draft.reminderOption.label} telefonuna hatırlatma bildirimi gönderilir."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            OutlinedTextField(
                value = draft.customerNote,
                onValueChange = onNoteChange,
                label = { Text("Berbere Not (İsteğe bağlı)") },
                placeholder = { Text("Örn. Ense doğal kalsın, yanlar 2 numara") },
                shape = RoundedCornerShape(14.dp),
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
                    .testTag("customer_note_input")
            )

            Text(
                text = "Randevuya 1 saatten fazla varsa istediğin zaman iptal edebilirsin. 1 saatten az kaldığında iptal edilemez.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            RaksPrimaryButton(
                text = if (draft.isSubmitting) "Kaydediliyor..." else "Randevuyu Onayla",
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    onConfirmBooking()
                },
                enabled = !draft.isSubmitting,
                trailingIcon = if (!draft.isSubmitting) Icons.Filled.Check else null,
                testTag = "confirm_booking_button"
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String
) {
    val palette = RaksDesign.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary
        )
    }
}
