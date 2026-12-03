package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.AppointmentModel
import com.example.data.remote.StaffModel
import com.example.ui.theme.RaksDesign
import com.example.util.DateTimeUtils

private enum class AnalyticsPeriod(val label: String) {
    TODAY("Bugün"),
    DAY("Gün Seç"),
    MONTH("Aylık"),
    ALL("Tümü")
}

@Composable
fun AdminAnalyticsSummarySection(
    allAppointments: List<AppointmentModel>,
    staffList: List<StaffModel>,
    onAddManualBooking: () -> Unit = {},
    onMarkCompleted: (AppointmentModel) -> Unit = {}
) {
    val palette = RaksDesign.palette
    val todayIso = remember { DateTimeUtils.todayIso() }
    val currentMonth = remember { DateTimeUtils.currentMonthPrefix() }
    val dayChoices = remember { DateTimeUtils.recentDays(pastDays = 14, futureDays = 7).reversed() }

    val availableMonths = remember(allAppointments, currentMonth) {
        (listOf(currentMonth) + allAppointments.map { it.dateIso.take(7) }.filter { it.length == 7 })
            .distinct()
            .sortedDescending()
    }

    var period by remember { mutableStateOf(AnalyticsPeriod.TODAY) }
    var selectedDayIso by remember { mutableStateOf(todayIso) }
    var selectedMonthPrefix by remember(availableMonths) { mutableStateOf(availableMonths.first()) }
    var selectedStaffFilterId by remember { mutableStateOf<String?>(null) }
    var expandedDateIso by remember { mutableStateOf<String?>(todayIso) }

    val periodScoped = remember(allAppointments, period, todayIso, selectedDayIso, selectedMonthPrefix) {
        when (period) {
            AnalyticsPeriod.TODAY -> allAppointments.filter { it.dateIso == todayIso }
            AnalyticsPeriod.DAY -> allAppointments.filter { it.dateIso == selectedDayIso }
            AnalyticsPeriod.MONTH -> allAppointments.filter { it.dateIso.startsWith(selectedMonthPrefix) }
            AnalyticsPeriod.ALL -> allAppointments
        }
    }

    val scopedAppointments = remember(periodScoped, selectedStaffFilterId) {
        if (selectedStaffFilterId == null) periodScoped
        else periodScoped.filter { it.staffId == selectedStaffFilterId }
    }

    val activeOrCompleted = remember(scopedAppointments) {
        scopedAppointments.filter {
            it.status == AppointmentModel.STATUS_CONFIRMED || it.status == AppointmentModel.STATUS_COMPLETED
        }
    }
    val completedCount = remember(scopedAppointments) {
        scopedAppointments.count { it.status == AppointmentModel.STATUS_COMPLETED }
    }
    val cancelledOrNoShowCount = remember(scopedAppointments) {
        scopedAppointments.count {
            it.status == AppointmentModel.STATUS_CANCELLED || it.status == AppointmentModel.STATUS_NO_SHOW
        }
    }
    val appCount = remember(activeOrCompleted) {
        activeOrCompleted.count { it.bookingSource != AppointmentModel.SOURCE_MANUAL }
    }
    val manualCount = remember(activeOrCompleted) {
        activeOrCompleted.count { it.bookingSource == AppointmentModel.SOURCE_MANUAL }
    }
    val estimatedRevenueTl = remember(activeOrCompleted) {
        activeOrCompleted.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    }

    // Overall barber counts in the selected period (for comparison chart)
    val periodActiveOrCompleted = remember(periodScoped) {
        periodScoped.filter {
            it.status == AppointmentModel.STATUS_CONFIRMED || it.status == AppointmentModel.STATUS_COMPLETED
        }
    }
    val maxBarberCount = remember(staffList, periodActiveOrCompleted) {
        staffList.maxOfOrNull { s ->
            periodActiveOrCompleted.count { it.staffId == s.id }
        }?.coerceAtLeast(1) ?: 1
    }

    val dailyGrouped = remember(activeOrCompleted) {
        activeOrCompleted
            .groupBy { it.dateIso }
            .entries
            .sortedByDescending { it.key }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RaksSectionLabel(text = "Dükkan Performans, Tıraş Defteri & Ciro")
        RaksCard(contentPadding = PaddingValues(14.dp)) {
            RaksPrimaryButton(
                text = "Manuel / Telefon Müşterisi Ekle",
                leadingIcon = Icons.Outlined.PersonAdd,
                onClick = onAddManualBooking,
                testTag = "admin_add_manual_booking_button"
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnalyticsPeriod.entries.forEach { p ->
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

            if (period == AnalyticsPeriod.DAY) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dayChoices.forEach { day ->
                        val count = allAppointments.count {
                            it.dateIso == day.dateIso &&
                                (selectedStaffFilterId == null || it.staffId == selectedStaffFilterId) &&
                                (it.status == AppointmentModel.STATUS_CONFIRMED || it.status == AppointmentModel.STATUS_COMPLETED)
                        }
                        FilterChip(
                            selected = selectedDayIso == day.dateIso,
                            onClick = {
                                selectedDayIso = day.dateIso
                                expandedDateIso = day.dateIso
                            },
                            label = {
                                Text(
                                    if (count > 0) "${day.shortDayLabel} ${day.dateLabel} ($count)"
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
            } else if (period == AnalyticsPeriod.MONTH && availableMonths.size > 1) {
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

            // Staff filter chips
            if (staffList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedStaffFilterId == null,
                        onClick = { selectedStaffFilterId = null },
                        label = { Text("Tüm Kadro") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent,
                            selectedLabelColor = palette.primaryButtonText,
                            containerColor = palette.cardAlt,
                            labelColor = palette.textPrimary
                        )
                    )
                    staffList.forEach { staff ->
                        val selected = selectedStaffFilterId == staff.id
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedStaffFilterId = if (selected) null else staff.id
                            },
                            label = { Text(staff.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent,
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
                AnalyticsStatBox(
                    label = "Toplam Tıraş",
                    value = "${activeOrCompleted.size}",
                    accent = palette.accentBright,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsStatBox(
                    label = "Tamamlanan",
                    value = "$completedCount",
                    accent = palette.success,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsStatBox(
                    label = "İptal / Gelmedi",
                    value = "$cancelledOrNoShowCount",
                    accent = palette.danger,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.accentSoft,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Payments,
                                contentDescription = "Tahmini ciro",
                                tint = palette.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Tahmini Ciro (${period.label})",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                        }
                        Text(
                            text = "$estimatedRevenueTl ₺",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.accentBright
                        )
                    }
                    Text(
                        text = "Kaynak: $appCount Uygulama · $manualCount Manuel / Telefon",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }

            if (staffList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BarChart,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Berber Bazlı Dağılım (Filtrelemek için dokunun)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    staffList.forEach { staff ->
                        val staffAppts = periodActiveOrCompleted.filter { it.staffId == staff.id }
                        val count = staffAppts.size
                        val doneCount = staffAppts.count { it.status == AppointmentModel.STATUS_COMPLETED }
                        val manualC = staffAppts.count { it.bookingSource == AppointmentModel.SOURCE_MANUAL }
                        val appC = count - manualC
                        val rev = staffAppts.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
                        val isHighlighted = selectedStaffFilterId == staff.id
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedStaffFilterId = if (isHighlighted) null else staff.id
                                }
                                .padding(vertical = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isHighlighted) "✓ ${staff.name}" else staff.name,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isHighlighted) palette.accentBright else palette.textPrimary
                                )
                                Text(
                                    text = "$count kişi ($doneCount bitti · $appC uyg/$manualC man) · $rev ₺",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accent
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (count.toFloat() / maxBarberCount.toFloat()).coerceIn(0f, 1f) },
                                color = if (isHighlighted) palette.accentBright else palette.accent,
                                trackColor = palette.cardAlt,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Günlük Tıraş & Müşteri Detayı (${dailyGrouped.size} gün)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))

            if (dailyGrouped.isEmpty()) {
                Text(
                    text = "Seçilen filtrede gösterilecek kayıt bulunmuyor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dailyGrouped.forEach { (dateIso, dayList) ->
                        val isExpanded = expandedDateIso == dateIso
                        val dayRev = dayList.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
                        val barberBreakdown = dayList
                            .groupBy { it.staffName }
                            .entries
                            .joinToString(" · ") { "${it.key}: ${it.value.size}" }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardAlt,
                            border = BorderStroke(
                                1.dp,
                                if (isExpanded) palette.accent.copy(alpha = 0.6f) else palette.border
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedDateIso = if (isExpanded) null else dateIso
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${DateTimeUtils.formatDisplayDay(dateIso)} · ${dayList.size} Kişi · $dayRev ₺",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = barberBreakdown,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentBright,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = if (isExpanded) "Daralt" else "Detayı Gör",
                                        tint = palette.accent
                                    )
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        HorizontalDivider(color = palette.border)
                                        dayList.sortedBy { it.timeSlot }.forEach { appt ->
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
                                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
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
                                                        text = "${appt.staffName} · ${appt.serviceName} · ${appt.priceTl} ₺" +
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
                                                            text = "Tamamlandı",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = palette.success,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                } else {
                                                    IconButton(
                                                        onClick = { onMarkCompleted(appt) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.CheckCircle,
                                                            contentDescription = "Tamamlandı olarak işaretle",
                                                            tint = palette.accentBright,
                                                            modifier = Modifier.size(18.dp)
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
    }
}

@Composable
private fun AnalyticsStatBox(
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = accent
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
