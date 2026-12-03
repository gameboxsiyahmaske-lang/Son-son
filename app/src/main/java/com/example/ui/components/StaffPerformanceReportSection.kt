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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    showPrices: Boolean = true,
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

    val myActiveOrDone = remember(myAppointments) {
        myAppointments.filter {
            it.status == AppointmentModel.STATUS_COMPLETED || it.status == AppointmentModel.STATUS_CONFIRMED
        }
    }
    val todayTotalCount = remember(myActiveOrDone, todayIso) {
        myActiveOrDone.count { it.dateIso == todayIso }
    }
    val monthTotalCount = remember(myActiveOrDone, currentMonth) {
        myActiveOrDone.count { it.dateIso.startsWith(currentMonth) }
    }
    val todayRevenueTl = remember(myActiveOrDone, todayIso) {
        myActiveOrDone.filter { it.dateIso == todayIso && !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    }
    val monthRevenueTl = remember(myActiveOrDone, currentMonth) {
        myActiveOrDone.filter { it.dateIso.startsWith(currentMonth) && !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    }

    val availableMonths = remember(myAppointments, currentMonth) {
        (listOf(currentMonth) + myAppointments.map { it.dateIso.take(7) }.filter { it.length == 7 })
            .distinct()
            .sortedDescending()
    }

    var period by remember { mutableStateOf(StaffReportPeriod.TODAY) }
    var selectedDayIso by remember { mutableStateOf(todayIso) }
    var selectedMonthPrefix by remember(availableMonths) { mutableStateOf(availableMonths.first()) }
    var expandedDayIso by remember(period, selectedDayIso) {
        mutableStateOf<String?>(if (period == StaffReportPeriod.DAY) selectedDayIso else todayIso)
    }
    var earningsExpanded by remember { mutableStateOf(false) }
    var modalDayIso by remember { mutableStateOf<String?>(null) }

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

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Today & This Month Summary Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.cardAlt,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (showPrices) "Bugün: $todayTotalCount kişi · $todayRevenueTl ₺" else "Bugün: $todayTotalCount kişi",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.cardAlt,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (showPrices) "Bu Ay: $monthTotalCount kişi · $monthRevenueTl ₺" else "Bu Ay: $monthTotalCount kişi",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.success,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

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
                            onClick = {
                                selectedDayIso = day.dateIso
                                expandedDayIso = day.dateIso
                            },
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
                    label = "Seçili Dönem",
                    value = "${activeOrCompleted.size} kişi",
                    accent = palette.accentBright,
                    modifier = Modifier.weight(1f)
                )
                StaffStatMiniCard(
                    label = "Tamamlanan",
                    value = "$completedCount",
                    accent = palette.success,
                    modifier = Modifier.weight(1f)
                )
                if (showPrices) {
                    StaffStatMiniCard(
                        label = "Tutar",
                        value = "$totalRevenueTl ₺",
                        accent = palette.accent,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    StaffStatMiniCard(
                        label = "Bekleyen",
                        value = "$confirmedCount",
                        accent = palette.accent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (showPrices) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { earningsExpanded = !earningsExpanded }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Payments,
                                    contentDescription = null,
                                    tint = palette.accentBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Kazanç Detayım (${period.label}): $totalRevenueTl ₺",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accentBright
                                )
                            }
                            Icon(
                                imageVector = if (earningsExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Kazanç detayını aç/kapat",
                                tint = palette.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = earningsExpanded) {
                            val doneRev = activeOrCompleted.filter { !it.loyaltyRewardUsed && it.status == AppointmentModel.STATUS_COMPLETED }.sumOf { it.priceTl }
                            val pendingRev = (totalRevenueTl - doneRev).coerceAtLeast(0L)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                HorizontalDivider(color = palette.accent.copy(alpha = 0.25f))
                                Text(
                                    text = "Tamamlanan Tıraşlar: $doneRev ₺ · Onaylı Bekleyen: $pendingRev ₺",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Bugün Toplam: $todayRevenueTl ₺ · Bu Ay Toplam: $monthRevenueTl ₺",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.cardAlt,
                border = BorderStroke(1.dp, palette.border),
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
                        val isDayExpanded = expandedDayIso == dateIso || groupedByDay.size == 1
                        val dayRevenue = dayAppts.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardAlt,
                            border = BorderStroke(
                                1.dp,
                                if (isDayExpanded) palette.accent.copy(alpha = 0.55f) else palette.border
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedDayIso = if (expandedDayIso == dateIso) null else dateIso
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = DateTimeUtils.formatDisplayDay(dateIso),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = if (showPrices) "${dayAppts.size} Kişi · $dayRevenue ₺" else "${dayAppts.size} Kişi",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.accentBright
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { modalDayIso = dateIso },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.OpenInNew,
                                                contentDescription = "Günü pencerede aç",
                                                tint = palette.accentBright,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isDayExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                            contentDescription = if (isDayExpanded) "Daralt" else "Genişlet",
                                            tint = palette.accent
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = isDayExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        HorizontalDivider(color = palette.border)
                                        dayAppts.sortedBy { it.timeSlot }.forEach { appt ->
                                            StaffAppointmentDetailRow(
                                                appt = appt,
                                                showPrices = showPrices,
                                                onMarkCompleted = onMarkCompleted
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

    if (modalDayIso != null) {
        val targetDate = modalDayIso!!
        val modalAppts = myActiveOrDone.filter { it.dateIso == targetDate }.sortedBy { it.timeSlot }
        val dayRev = modalAppts.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
        AlertDialog(
            onDismissRequest = { modalDayIso = null },
            containerColor = palette.card,
            title = {
                Column {
                    Text(
                        text = "${staff.name} — ${DateTimeUtils.formatDisplayDay(targetDate)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (showPrices) "${modalAppts.size} Kişi · $dayRev ₺" else "${modalAppts.size} Kişi",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentBright
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    modalAppts.forEach { appt ->
                        StaffAppointmentDetailRow(
                            appt = appt,
                            showPrices = showPrices,
                            onMarkCompleted = onMarkCompleted
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { modalDayIso = null }) {
                    Text("Kapat", color = palette.accentBright, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun StaffAppointmentDetailRow(
    appt: AppointmentModel,
    showPrices: Boolean,
    onMarkCompleted: (AppointmentModel) -> Unit
) {
    val palette = RaksDesign.palette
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
            val subText = buildString {
                append(appt.serviceName)
                if (showPrices) {
                    append(" · ")
                    append(if (appt.loyaltyRewardUsed) "Ücretsiz Ödül" else "${appt.priceTl} ₺")
                } else if (appt.loyaltyRewardUsed) {
                    append(" · Ücretsiz Ödül")
                }
                if (!appt.customerPhone.isNullOrBlank()) {
                    append(" · ${appt.customerPhone}")
                }
            }
            Text(
                text = subText,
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
