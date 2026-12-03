package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.AppointmentModel
import com.example.data.remote.StaffModel
import com.example.ui.theme.RaksDesign
import com.example.util.DateTimeUtils

internal data class LedgerBarberSummary(
    val staffId: String,
    val staffName: String,
    val isAdminBarber: Boolean,
    val todayAppointments: List<AppointmentModel>,
    val selectedDayAppointments: List<AppointmentModel>,
    val monthAppointments: List<AppointmentModel>,
    val allTimeAppointments: List<AppointmentModel>
) {
    val todayCount: Int get() = todayAppointments.size
    val selectedDayCount: Int get() = selectedDayAppointments.size
    val monthCount: Int get() = monthAppointments.size
    val allCount: Int get() = allTimeAppointments.size
    val monthDoneCount: Int get() = monthAppointments.count { it.status == AppointmentModel.STATUS_COMPLETED }
    val todayRevenueTl: Long get() = todayAppointments.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    val selectedDayRevenueTl: Long get() = selectedDayAppointments.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    val monthRevenueTl: Long get() = monthAppointments.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    val allRevenueTl: Long get() = allTimeAppointments.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
}

internal fun buildLedgerBarberSummaries(
    staffList: List<StaffModel>,
    activeOrDoneAppointments: List<AppointmentModel>,
    todayIso: String,
    selectedDateIso: String,
    monthPrefix: String,
    adminEmails: List<String>
): List<LedgerBarberSummary> {
    val normalizedAdmins = adminEmails
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .ifEmpty { listOf("gameboxsiyahmaske@gmail.com", "sinasitokerr.is@gmail.com") }

    val ordered = linkedMapOf<String, Pair<String, Boolean>>()
    staffList.forEach { staff ->
        val isAdmin = staff.isOwnerAdmin ||
            (!staff.email.isNullOrBlank() && normalizedAdmins.any { it.equals(staff.email.trim(), ignoreCase = true) }) ||
            staff.name.contains("Yönetici", ignoreCase = true)
        ordered[staff.id] = staff.name to isAdmin
    }
    activeOrDoneAppointments.forEach { appt ->
        if (appt.staffId.isNotBlank() && !ordered.containsKey(appt.staffId)) {
            val isAdmin = appt.staffName.contains("Yönetici", ignoreCase = true)
            ordered[appt.staffId] = appt.staffName.ifBlank { "Berber" } to isAdmin
        }
    }

    return ordered.entries.map { (staffId, info) ->
        val allForBarber = activeOrDoneAppointments.filter { it.staffId == staffId }
        LedgerBarberSummary(
            staffId = staffId,
            staffName = info.first,
            isAdminBarber = info.second,
            todayAppointments = allForBarber.filter { it.dateIso == todayIso },
            selectedDayAppointments = allForBarber.filter { it.dateIso == selectedDateIso },
            monthAppointments = allForBarber.filter { it.dateIso.startsWith(monthPrefix) },
            allTimeAppointments = allForBarber
        )
    }
}

@Composable
internal fun LedgerCalendarTabContent(
    activeOrDone: List<AppointmentModel>,
    barberSummaries: List<LedgerBarberSummary>,
    showPrices: Boolean,
    openTime: String?,
    closeTime: String?,
    todayIso: String,
    visibleMonth: String,
    selectedDateIso: String,
    selectedStaffFilterId: String?,
    forcedStaffId: String?,
    onChangeMonth: (String) -> Unit,
    onSelectDate: (String) -> Unit,
    onSelectStaffFilter: (String?) -> Unit,
    onAddManualAtSlot: (staffId: String?, dateIso: String, timeSlot: String?) -> Unit,
    onMarkCompleted: (AppointmentModel) -> Unit
) {
    val palette = RaksDesign.palette
    var showAllHours by remember { mutableStateOf(false) }

    val staffScoped = remember(activeOrDone, selectedStaffFilterId) {
        if (selectedStaffFilterId == null) activeOrDone
        else activeOrDone.filter { it.staffId == selectedStaffFilterId }
    }

    val monthDayCounts = remember(staffScoped, visibleMonth) {
        staffScoped
            .filter { it.dateIso.startsWith(visibleMonth) }
            .groupingBy { it.dateIso }
            .eachCount()
    }

    val monthGrid = remember(visibleMonth) { DateTimeUtils.monthGridCells(visibleMonth) }
    val selectedDayAppts = remember(staffScoped, selectedDateIso) {
        staffScoped.filter { it.dateIso == selectedDateIso }.sortedBy { it.timeSlot }
    }
    val todayTotalCount = remember(staffScoped, todayIso) {
        staffScoped.count { it.dateIso == todayIso }
    }
    val todayTotalRev = remember(staffScoped, todayIso) {
        staffScoped.filter { it.dateIso == todayIso && !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    }
    val selectedDoneCount = remember(selectedDayAppts) {
        selectedDayAppts.count { it.status == AppointmentModel.STATUS_COMPLETED }
    }
    val selectedDayRev = remember(selectedDayAppts) {
        selectedDayAppts.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    }

    val baseShopSlots = remember(openTime, closeTime) {
        DateTimeUtils.visibleSlotsForShop(openTime, closeTime)
    }
    val dayHourTimeline = remember(baseShopSlots, selectedDayAppts) {
        val allSlots = (baseShopSlots + selectedDayAppts.map { it.timeSlot })
            .distinct()
            .sorted()
        allSlots.map { slot ->
            slot to selectedDayAppts.filter { it.timeSlot == slot }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Barber filter row (Admin mode)
        if (forcedStaffId == null && barberSummaries.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedStaffFilterId == null,
                    onClick = { onSelectStaffFilter(null) },
                    label = { Text("Tüm Kadro") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent,
                        selectedLabelColor = palette.primaryButtonText,
                        containerColor = palette.cardAlt,
                        labelColor = palette.textPrimary
                    ),
                    modifier = Modifier.testTag("ledger_filter_all_barbers")
                )
                barberSummaries.forEach { b ->
                    val selected = selectedStaffFilterId == b.staffId
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectStaffFilter(if (selected) null else b.staffId) },
                        label = { Text(if (b.isAdminBarber) "👑 ${b.staffName}" else b.staffName) },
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

        // Interactive Monthly Calendar Card
        RaksCard(contentPadding = PaddingValues(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onChangeMonth(DateTimeUtils.shiftMonth(visibleMonth, -1)) },
                    modifier = Modifier.size(40.dp).testTag("ledger_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = "Önceki ay",
                        tint = palette.accentBright
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = DateTimeUtils.formatMonthYearLabel(visibleMonth),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    if (visibleMonth != DateTimeUtils.currentMonthPrefix()) {
                        Text(
                            text = "Bu Aya Dön",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentBright,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    onChangeMonth(DateTimeUtils.currentMonthPrefix())
                                    onSelectDate(todayIso)
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { onChangeMonth(DateTimeUtils.shiftMonth(visibleMonth, 1)) },
                    modifier = Modifier.size(40.dp).testTag("ledger_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Sonraki ay",
                        tint = palette.accentBright
                    )
                }
            }

            // Quick Dün / Bugün / Yarın jump row
            val yesterdayIso = remember(todayIso) { DateTimeUtils.shiftDay(todayIso, -1) }
            val tomorrowIso = remember(todayIso) { DateTimeUtils.shiftDay(todayIso, 1) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    yesterdayIso to "Dün",
                    todayIso to "Bugün ($todayTotalCount)",
                    tomorrowIso to "Yarın"
                ).forEach { (iso, label) ->
                    val active = selectedDateIso == iso
                    Surface(
                        onClick = {
                            onSelectDate(iso)
                            if (!iso.startsWith(visibleMonth)) {
                                onChangeMonth(iso.take(7))
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = if (active) palette.accent else palette.cardAlt,
                        border = BorderStroke(1.dp, if (active) palette.accentBright else palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (active) palette.primaryButtonText else palette.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Weekday Headers
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz").forEach { wd ->
                    Text(
                        text = wd,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 7-column calendar cells
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                monthGrid.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { cellIso ->
                            if (cellIso == null) {
                                Spacer(modifier = Modifier.weight(1f).height(46.dp))
                            } else {
                                val dayNum = cellIso.takeLast(2).toIntOrNull()?.toString() ?: cellIso
                                val count = monthDayCounts[cellIso] ?: 0
                                val isSelected = cellIso == selectedDateIso
                                val isToday = cellIso == todayIso

                                Surface(
                                    onClick = { onSelectDate(cellIso) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        isSelected -> palette.accent
                                        count > 0 -> palette.accentSoft
                                        else -> palette.cardAlt
                                    },
                                    border = BorderStroke(
                                        width = if (isToday || isSelected) 1.4.dp else 0.8.dp,
                                        color = when {
                                            isSelected -> palette.accentBright
                                            isToday -> palette.accent
                                            count > 0 -> palette.accent.copy(alpha = 0.4f)
                                            else -> palette.border
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .testTag("calendar_day_$cellIso")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = dayNum,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) palette.primaryButtonText else palette.textPrimary
                                        )
                                        if (count > 0) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isSelected) palette.primaryButtonText.copy(alpha = 0.2f) else palette.accent.copy(alpha = 0.22f)
                                            ) {
                                                Text(
                                                    text = "$count",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isSelected) palette.primaryButtonText else palette.accentBright,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.dp)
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

        // Selected Day + Today KPI Banner
        RaksCard(contentPadding = PaddingValues(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DateTimeUtils.formatShortDayHeader(selectedDateIso),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (showPrices) {
                            "Seçili Gün: ${selectedDayAppts.size} Tıraş · $selectedDayRev ₺  |  Bugün: $todayTotalCount kişi · $todayTotalRev ₺"
                        } else {
                            "Seçili Gün: ${selectedDayAppts.size} Tıraş ($selectedDoneCount bitti)  |  Bugün Toplam: $todayTotalCount kişi"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentBright
                    )
                }
                Surface(
                    onClick = { onAddManualAtSlot(selectedStaffFilterId, selectedDateIso, null) },
                    shape = RoundedCornerShape(10.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Bu güne ekle",
                            tint = palette.accentBright,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Ekle",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentBright
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Toggle between Busy Hours Only vs Full Shop Hourly Ledger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showAllHours,
                    onClick = { showAllHours = false },
                    label = { Text("Dolu Saatler (${selectedDayAppts.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent,
                        selectedLabelColor = palette.primaryButtonText,
                        containerColor = palette.cardAlt,
                        labelColor = palette.textPrimary
                    ),
                    modifier = Modifier.weight(1f).testTag("ledger_busy_hours_chip")
                )
                FilterChip(
                    selected = showAllHours,
                    onClick = { showAllHours = true },
                    label = { Text("Tüm Saatler (${dayHourTimeline.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent,
                        selectedLabelColor = palette.primaryButtonText,
                        containerColor = palette.cardAlt,
                        labelColor = palette.textPrimary
                    ),
                    modifier = Modifier.weight(1f).testTag("ledger_all_hours_chip")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val displayedSlots = if (showAllHours) {
                dayHourTimeline
            } else {
                dayHourTimeline.filter { it.second.isNotEmpty() }
            }

            if (displayedSlots.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "${DateTimeUtils.formatDisplayDay(selectedDateIso)} için kayıtlı tıraş bulunmuyor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Tüm saatleri görmek veya boş saate müşteri eklemek için 'Tüm Saatler' sekmesine geçin.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentBright,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.clickable { showAllHours = true }
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayedSlots.forEach { (slot, slotAppts) ->
                        if (slotAppts.isEmpty()) {
                            Surface(
                                onClick = { onAddManualAtSlot(selectedStaffFilterId, selectedDateIso, slot) },
                                shape = RoundedCornerShape(10.dp),
                                color = palette.cardAlt.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = slot,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textSecondary
                                        )
                                        Text(
                                            text = "Boş Saat",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary.copy(alpha = 0.75f)
                                        )
                                    }
                                    Text(
                                        text = "+ Müşteri Ekle",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accentBright
                                    )
                                }
                            }
                        } else {
                            slotAppts.forEach { appt ->
                                LedgerDetailRow(
                                    appt = appt,
                                    showPrices = showPrices,
                                    showBarberName = forcedStaffId == null,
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

@Composable
internal fun LedgerDetailRow(
    appt: AppointmentModel,
    showPrices: Boolean,
    showBarberName: Boolean,
    onMarkCompleted: (AppointmentModel) -> Unit
) {
    val palette = RaksDesign.palette
    val isDone = appt.status == AppointmentModel.STATUS_COMPLETED
    val isManual = appt.bookingSource == AppointmentModel.SOURCE_MANUAL

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.cardAlt,
        border = BorderStroke(
            1.dp,
            if (isDone) palette.success.copy(alpha = 0.4f) else palette.accent.copy(alpha = 0.4f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Time Badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.accentSoft,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = appt.timeSlot,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.accentBright,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = appt.customerName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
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

                val subLine = buildString {
                    if (showBarberName) {
                        append(appt.staffName)
                        append(" · ")
                    }
                    append(appt.serviceName)
                    if (showPrices) {
                        append(" · ")
                        append(if (appt.loyaltyRewardUsed) "Ücretsiz Ödül" else "${appt.priceTl} ₺")
                    } else if (appt.loyaltyRewardUsed) {
                        append(" · Ücretsiz Ödül")
                    }
                }
                Text(
                    text = subLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!appt.customerPhone.isNullOrBlank()) {
                    Text(
                        text = "Tel: ${appt.customerPhone}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary.copy(alpha = 0.8f)
                    )
                }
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
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else {
                IconButton(
                    onClick = { onMarkCompleted(appt) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Tamamlandı olarak işaretle",
                        tint = palette.accentBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun LedgerStatBox(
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
