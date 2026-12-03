package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.ReminderOption
import com.example.data.remote.AppointmentModel
import com.example.reminder.ReminderScheduler
import com.example.ui.components.BarberIcons
import com.example.ui.components.RaksPrimaryButton
import com.example.ui.components.RaksSecondaryButton
import com.example.ui.components.ShopQuickContactCard
import com.example.ui.theme.RaksDesign
import com.example.util.DateTimeUtils
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun SuccessScreen(
    bookedPair: Pair<AppointmentModel, ReminderOption>?,
    showPrices: Boolean = true,
    loyaltyEnabled: Boolean = true,
    onGoToAppointments: () -> Unit,
    onNewBooking: () -> Unit,
    onCallShop: () -> Unit,
    onWhatsAppShop: (AppointmentModel?) -> Unit
) {
    val palette = RaksDesign.palette
    val context = LocalContext.current
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }

    val badgeScale by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0.6f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "success_badge_scale"
    )

    val appointment = bookedPair?.first
    val reminderOption = bookedPair?.second ?: ReminderOption.NONE

    val fullTurkishDate = remember(appointment?.dateIso) {
        val iso = appointment?.dateIso ?: return@remember ""
        runCatching {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso)
            if (parsed != null) {
                SimpleDateFormat("d MMMM yyyy EEEE", Locale("tr", "TR"))
                    .format(parsed)
                    .replaceFirstChar { it.titlecase(Locale("tr", "TR")) }
            } else {
                DateTimeUtils.formatDisplayDay(iso)
            }
        }.getOrDefault(DateTimeUtils.formatDisplayDay(iso))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .scale(badgeScale),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accentBright.copy(alpha = 0.35f),
                            palette.accent.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    ),
                    radius = size.minDimension * 0.5f
                )
                val particles = listOf(
                    Offset(0.18f, 0.22f),
                    Offset(0.82f, 0.19f),
                    Offset(0.12f, 0.58f),
                    Offset(0.88f, 0.52f),
                    Offset(0.24f, 0.84f),
                    Offset(0.76f, 0.82f),
                    Offset(0.50f, 0.08f)
                )
                particles.forEachIndexed { idx, p ->
                    drawCircle(
                        color = if (idx % 2 == 0) palette.accentBright.copy(alpha = 0.75f)
                        else palette.accent.copy(alpha = 0.55f),
                        radius = if (idx % 2 == 0) 3.dp.toPx() else 2.dp.toPx(),
                        center = Offset(size.width * p.x, size.height * p.y)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(106.dp)
                    .clip(CircleShape)
                    .background(palette.heroCard)
                    .border(
                        width = 3.dp,
                        brush = Brush.linearGradient(
                            listOf(palette.accentBright, palette.accent, palette.accentBright)
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Randevu onaylandı",
                    tint = palette.accentBright,
                    modifier = Modifier.size(52.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Randevunuz\nBaşarıyla Oluşturuldu!",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )

        if (appointment != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = fullTurkishDate,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Saat: ${appointment.timeSlot}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.accentBright,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.heroBg)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.heroCard)
                                .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = BarberIcons.iconForService(appointment.serviceId),
                                contentDescription = appointment.serviceName,
                                tint = palette.accentBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appointment.serviceName,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.heroText
                            )
                            Text(
                                text = "${appointment.staffName} · ${appointment.customerName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accentBright
                            )
                        }
                        if (showPrices && appointment.priceTl > 0L) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.accentSoft
                            ) {
                                Text(
                                    text = "${appointment.priceTl} ₺",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accentBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (reminderOption != ReminderOption.NONE ||
                        (loyaltyEnabled && (appointment.loyaltyRewardUsed || appointment.loyaltyPointsAwarded > 0L))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (reminderOption != ReminderOption.NONE) {
                                Surface(
                                    color = palette.successSoft,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.NotificationsActive,
                                            contentDescription = "Hatırlatıcı aktif",
                                            tint = palette.success,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Hatırlatıcı aktif (${reminderOption.label})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.success
                                        )
                                    }
                                }
                            }
                            if (loyaltyEnabled && (appointment.loyaltyRewardUsed || appointment.loyaltyPointsAwarded > 0L)) {
                                Surface(
                                    color = palette.accentSoft,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CardGiftcard,
                                            contentDescription = "Sadakat Puanı",
                                            tint = palette.accentBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (appointment.loyaltyRewardUsed) {
                                                "🎉 ${appointment.loyaltyRewardTitle ?: "Sadakat Ödülü"} uygulandı!"
                                            } else {
                                                "+${appointment.loyaltyPointsAwarded} Sadakat Puanı eklendi!"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.accentBright
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        } else {
            Spacer(modifier = Modifier.height(18.dp))
        }

        RaksPrimaryButton(
            text = "Tamam",
            onClick = onGoToAppointments,
            testTag = "go_to_appointments_button"
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (appointment != null) {
            RaksSecondaryButton(
                text = "Cihaz Takvimine Ekle",
                onClick = {
                    val intent = ReminderScheduler.buildCalendarInsertIntent(appointment)
                    runCatching { context.startActivity(intent) }
                },
                modifier = Modifier.fillMaxWidth(),
                borderColor = palette.accent,
                textColor = palette.accent,
                testTag = "add_to_calendar_button"
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        RaksSecondaryButton(
            text = "Yeni Randevu Al",
            onClick = onNewBooking,
            modifier = Modifier.fillMaxWidth(),
            testTag = "new_booking_button"
        )

        Spacer(modifier = Modifier.height(14.dp))

        ShopQuickContactCard(
            subtitle = "Değişiklik veya yol tarifi için WhatsApp'tan yazabilir ya da arayabilirsiniz.",
            onCallClick = onCallShop,
            onWhatsAppClick = { onWhatsAppShop(appointment) }
        )

        Spacer(modifier = Modifier.height(18.dp))

        Icon(
            imageVector = Icons.Rounded.ContentCut,
            contentDescription = null,
            tint = palette.accent.copy(alpha = 0.55f),
            modifier = Modifier.size(28.dp)
        )
    }
}
