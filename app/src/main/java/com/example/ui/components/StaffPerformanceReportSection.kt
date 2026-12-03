package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.AppointmentModel
import com.example.data.remote.StaffModel
import com.example.ui.theme.RaksDesign
import com.example.util.DateTimeUtils

private enum class StaffReportPeriod(val label: String) {
    TODAY("Bugün"),
    DAY("Gün Seç"),
    MONTH("Aylık"),
    ALL("Tümü")
}

@Composable
fun StaffPerformanceReportSection(
    staff: StaffModel,
    allAppointments: List<AppointmentModel>,
    onAddManualCustomer: () -> Unit,
    onMarkCompleted: (AppointmentModel) -> Unit
) {
    val palette = RaksDesign.palette
    val todayIso = remember { DateTimeUtils.todayIso() }
    val currentMonth = remember { DateTimeUtils.currentMonthPrefix() }
    val dayChoices = remember { DateTimeUtils.recentDays(pastDays = 14, futureDays = 7).reversed() }

    val myAppointments = remember(allAppointments, staff.id) {
        allAppointments
            .filter { it.staffId == staff.id }
            .sortedByDescending { it.startEpochMillis }
    }

    val availableMonths = remember(myAppointments, currentMonth) {
        (listOf(currentMonth) + myAppointments.map { it.dateIso.take(7) }.filter { it.length == 7 })
            .distinct()
            .sortedDescending()
    }

    var period by remember { mutableStateOf(StaffReportPeriod.TODAY) }
    var selectedDayIso by remember { mutableStateOf(todayIso) }
    var selectedMonthPrefix by remember(availableMonths) { mutableStateOf(availableMonths.first()) }

    val scopedAppointments = remember(myAppointments, period, todayIso, selectedDayIso, selectedMonthPrefix) {
        when (period) {
            StaffReportPeriod.TODAY -> myAppointments.filter { it.dateIso == todayIso }
            StaffReportPeriod.DAY -> myAppointments.filter { it.dateIso == selectedDayIso }
            StaffReportPeriod.MONTH -> myAppointments.filter { it.dateIso.startsWith(selectedMonthPrefix) }
            StaffReportPeriod.ALL -> myAppointments
        }
    }

    val activeOrCompleted = remember(scopedAppointments) {
        scopedAppointments.filter {
            it.status == AppointmentModel.STATUS_COMPLETED || it.status == AppointmentModel.STATUS_CONFIRMED
        }
    }
    val completedCount = remember(scopedAppointments) {
        scopedAppointments.count { it.status == AppointmentModel.STATUS_COMPLETED }
    }
    val confirmedCount = remember(scopedAppointments) {
        scopedAppointments.count { it.status == AppointmentModel.STATUS_CONFIRMED }
    }
    val appCount = remember(activeOrCompleted) {
        activeOrCompleted.count { it.bookingSource != AppointmentModel.SOURCE_MANUAL }
    }
    val manualCount = remember(activeOrCompleted) {
        activeOrCompleted.count { it.bookingSource == AppointmentModel.SOURCE_MANUAL }
    }
    val totalRevenueTl = remember(activeOrCompleted) {
        activeOrCompleted.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    }

    val groupedByDay = remember(scopedAppointments) {
        scopedAppointments
            .filter { it.status != AppointmentModel.STATUS_CANCELLED && it.status != AppointmentModel.STATUS_NO_SHOW }
            .groupBy { it.dateIso }
            .entries
            .sortedByDescending { it.key }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RaksSectionLabel(text = "Performansım & Tıraş Defterim")
        RaksCard(contentPadding = PaddingValues(14.dp)) {
            RaksPrimaryButton(
                text = "Manuel / Telefon Müşterisi Ekle (Kendi Adıma)",
                leadingIcon = Icons.Outlined.PersonAdd,
                onClick = onAddManualCustomer,
                testTag = "staff_add_manual_booking_button"
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StaffReportPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = { Text(p.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent,
                            selectedLabelColor = palette.primaryButtonText,
                            containerColor = palette.cardAlt,
                            labelColor = palette.textPrimary
                        )
                    )
                }
            }

            if (period == StaffReportPeriod.DAY) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dayChoices.forEach { day ->
                        val dayCount = myAppointments.count {
                            it.dateIso == day.dateIso &&
                                (it.status == AppointmentModel.STATUS_COMPLETED || it.status == AppointmentModel.STATUS_CONFIRMED)
                        }
                        FilterChip(
                            selected = selectedDayIso == day.dateIso,
                            onClick = { selectedDayIso = day.dateIso },
                            label = {
                                Text(
                                    if (dayCount > 0) "${day.shortDayLabel} ${day.dateLabel} ($dayCount)"
                                    else "${day.shortDayLabel} ${day.dateLabel}"
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentBright,
                                selectedLabelColor = palette.primaryButtonText,
                                containerColor = palette.cardAlt,
                                labelColor = palette.textPrimary
                            )
                        )
                    }
                }
            } else if (period == StaffReportPeriod.MONTH && availableMonths.size > 1) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableMonths.forEach { m ->
                        FilterChip(
                            selected = selectedMonthPrefix == m,
                            onClick = { selectedMonthPrefix = m },
                            label = { Text(DateTimeUtils.formatMonthYearLabel(m)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentBright,
                                selectedLabelColor = palette.primaryButtonText,
                                containerColor = palette.cardAlt,
                                labelColor = palette.textPrimary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StaffStatMiniCard(
                    label = "Toplam Kişi",
                    value = "${activeOrCompleted.size}",
                    accent = palette.accentBright,
                    modifier = Modifier.weight(1f)
                )
                StaffStatMiniCard(
                    label = "Tamamlanan",
                    value = "$completedCount",
                    accent = palette.success,
                    modifier = Modifier.weight(1f)
                )
                StaffStatMiniCard(
                    label = "Tutar",
                    value = "$totalRevenueTl ₺",
                    accent = palette.accent,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.accentSoft,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Kaynak: $appCount Uygulama · $manualCount Manuel/Telefon · $confirmedCount Bekleyen",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.accentBright,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (groupedByDay.isEmpty()) {
                Text(
                    text = "Seçilen dönemde kayıtlı tıraş veya randevu bulunmuyor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    groupedByDay.forEach { (dateIso, dayAppts) ->
                        val dayRevenue = dayAppts.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardAlt,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = DateTimeUtils.formatDisplayDay(dateIso),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "${dayAppts.size} Kişi · $dayRevenue ₺",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accentBright
                                    )
                                }
                                HorizontalDivider(color = palette.border)
                                dayAppts.sortedBy { it.timeSlot }.forEach { appt ->
                                    val isDone = appt.status == AppointmentModel.STATUS_COMPLETED
                                    val isManual = appt.bookingSource == AppointmentModel.SOURCE_MANUAL
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "${appt.timeSlot} · ${appt.customerName}",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = if (isManual) palette.accentSoft else palette.card
                                                ) {
                                                    Text(
                                                        text = if (isManual) "Manuel" else "Uyg.",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isManual) palette.accentBright else palette.textSecondary,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${appt.serviceName} · ${appt.priceTl} ₺" +
                                                    if (!appt.customerPhone.isNullOrBlank()) " · ${appt.customerPhone}" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isDone) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = palette.successSoft
                                            ) {
                                                Text(
                                                    text = "Kesti",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.success,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = { onMarkCompleted(appt) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircle,
                                                    contentDescription = "Tamamlandı olarak işaretle",
                                                    tint = palette.accentBright,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffStatMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = RaksDesign.palette
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.cardAlt,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
