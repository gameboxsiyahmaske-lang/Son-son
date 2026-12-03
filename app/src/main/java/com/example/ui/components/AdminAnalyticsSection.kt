package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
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
import androidx.compose.material3.LinearProgressIndicator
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

private data class BarberAnalyticsSummary(
    val staffId: String,
    val staffName: String,
    val isAdminBarber: Boolean,
    val todayAppointments: List<AppointmentModel>,
    val monthAppointments: List<AppointmentModel>,
    val periodAppointments: List<AppointmentModel>,
    val allTimeAppointments: List<AppointmentModel>
) {
    val todayCount: Int get() = todayAppointments.size
    val monthCount: Int get() = monthAppointments.size
    val periodCount: Int get() = periodAppointments.size
    val periodDoneCount: Int get() = periodAppointments.count { it.status == AppointmentModel.STATUS_COMPLETED }
    val periodConfirmedCount: Int get() = periodAppointments.count { it.status == AppointmentModel.STATUS_CONFIRMED }
    val periodManualCount: Int get() = periodAppointments.count { it.bookingSource == AppointmentModel.SOURCE_MANUAL }
    val periodAppCount: Int get() = periodCount - periodManualCount
    val todayRevenueTl: Long get() = todayAppointments.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    val monthRevenueTl: Long get() = monthAppointments.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    val periodRevenueTl: Long get() = periodAppointments.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    val allTimeRevenueTl: Long get() = allTimeAppointments.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAnalyticsSummarySection(
    allAppointments: List<AppointmentModel>,
    staffList: List<StaffModel>,
    showPrices: Boolean = true,
    adminEmails: List<String> = emptyList(),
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

    // Expandable inline accordions
    var expandedDateIso by remember { mutableStateOf<String?>(todayIso) }
    var expandedBarberId by remember { mutableStateOf<String?>(null) }
    var revenueExpanded by remember { mutableStateOf(false) }

    // Popup detail modals ("Açılır Pencereler")
    var modalBarber by remember { mutableStateOf<BarberAnalyticsSummary?>(null) }
    var modalDayIso by remember { mutableStateOf<String?>(null) }
    var showRevenueModal by remember { mutableStateOf(false) }

    val normalizedAdminEmails = remember(adminEmails) {
        adminEmails.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.ifEmpty {
            listOf("gameboxsiyahmaske@gmail.com", "sinasitokerr.is@gmail.com")
        }
    }

    val allActiveOrDone = remember(allAppointments) {
        allAppointments.filter {
            it.status == AppointmentModel.STATUS_CONFIRMED || it.status == AppointmentModel.STATUS_COMPLETED
        }
    }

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

    // Build complete barber summaries (including Admin/Manager + any barber with appointments)
    val barberSummaries = remember(staffList, allActiveOrDone, period, todayIso, selectedDayIso, selectedMonthPrefix, normalizedAdminEmails) {
        val orderedEntries = linkedMapOf<String, Pair<String, Boolean>>()
        staffList.forEach { staff ->
            val isAdmin = staff.isOwnerAdmin ||
                (!staff.email.isNullOrBlank() && normalizedAdminEmails.any { it.equals(staff.email.trim(), ignoreCase = true) }) ||
                staff.name.contains("Yönetici", ignoreCase = true)
            orderedEntries[staff.id] = staff.name to isAdmin
        }
        allActiveOrDone.forEach { appt ->
            if (appt.staffId.isNotBlank() && !orderedEntries.containsKey(appt.staffId)) {
                val isAdmin = appt.staffName.contains("Yönetici", ignoreCase = true)
                orderedEntries[appt.staffId] = appt.staffName.ifBlank { "Berber" } to isAdmin
            }
        }

        orderedEntries.entries.map { (staffId, info) ->
            val (staffName, isAdminBarber) = info
            val barberAll = allActiveOrDone.filter { it.staffId == staffId }
            val barberToday = barberAll.filter { it.dateIso == todayIso }
            val barberMonth = barberAll.filter { it.dateIso.startsWith(currentMonth) }
            val barberPeriod = when (period) {
                AnalyticsPeriod.TODAY -> barberToday
                AnalyticsPeriod.DAY -> barberAll.filter { it.dateIso == selectedDayIso }
                AnalyticsPeriod.MONTH -> barberAll.filter { it.dateIso.startsWith(selectedMonthPrefix) }
                AnalyticsPeriod.ALL -> barberAll
            }
            BarberAnalyticsSummary(
                staffId = staffId,
                staffName = staffName,
                isAdminBarber = isAdminBarber,
                todayAppointments = barberToday,
                monthAppointments = barberMonth,
                periodAppointments = barberPeriod,
                allTimeAppointments = barberAll
            )
        }
    }

    val maxBarberCount = remember(barberSummaries) {
        barberSummaries.maxOfOrNull { it.periodCount }?.coerceAtLeast(1) ?: 1
    }

    val dailyGrouped = remember(activeOrCompleted) {
        activeOrCompleted
            .groupBy { it.dateIso }
            .entries
            .sortedByDescending { it.key }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RaksSectionLabel(
            text = if (showPrices) "Dükkan Performans, Tıraş Defteri & Ciro" else "Dükkan Performans & Tıraş Defteri"
        )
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

            // Staff filter chips (including Admin)
            if (barberSummaries.isNotEmpty()) {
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
                    barberSummaries.forEach { summary ->
                        val selected = selectedStaffFilterId == summary.staffId
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedStaffFilterId = if (selected) null else summary.staffId
                            },
                            label = {
                                Text(
                                    if (summary.isAdminBarber) "👑 ${summary.staffName}"
                                    else summary.staffName
                                )
                            },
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

            // Expandable Revenue & Earnings Card (ONLY visible when showPrices == true)
            if (showPrices) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_expandable_revenue_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { revenueExpanded = !revenueExpanded }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Payments,
                                    contentDescription = "Tahmini ciro",
                                    tint = palette.accentBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Tahmini Ciro (${period.label})",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Kaynak: $appCount Uygulama · $manualCount Manuel/Telefon",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "$estimatedRevenueTl ₺",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.accentBright
                                )
                                Icon(
                                    imageVector = if (revenueExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = "Ciro detayını aç/kapat",
                                    tint = palette.accentBright,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = revenueExpanded) {
                            val appRev = activeOrCompleted.filter { !it.loyaltyRewardUsed && it.bookingSource != AppointmentModel.SOURCE_MANUAL }.sumOf { it.priceTl }
                            val manRev = activeOrCompleted.filter { !it.loyaltyRewardUsed && it.bookingSource == AppointmentModel.SOURCE_MANUAL }.sumOf { it.priceTl }
                            val doneRev = activeOrCompleted.filter { !it.loyaltyRewardUsed && it.status == AppointmentModel.STATUS_COMPLETED }.sumOf { it.priceTl }
                            val pendingRev = (estimatedRevenueTl - doneRev).coerceAtLeast(0L)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HorizontalDivider(color = palette.accent.copy(alpha = 0.25f))
                                Text(
                                    text = "Tamamlanan: $doneRev ₺ · Bekleyen Onaylı: $pendingRev ₺",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Uygulama Geliri: $appRev ₺ · Manuel Gelir: $manRev ₺",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                                barberSummaries.forEach { b ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { modalBarber = b }
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (b.isAdminBarber) "👑 ${b.staffName}" else b.staffName,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${b.periodCount} kişi · ${b.periodRevenueTl} ₺ ›",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.accentBright
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { showRevenueModal = true },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("open_revenue_modal_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.OpenInNew,
                                        contentDescription = null,
                                        tint = palette.accentBright,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        text = "Ciro & Kazanç Penceresini Aç",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accentBright
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.cardAlt,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Kaynak: $appCount Uygulama · $manualCount Manuel/Telefon (Fiyat gösterimi şu an kapalı)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // ==========================================================
            // PER-BARBER DETAILED BREAKDOWN (YÖNETİCİ DAHİL, AÇILIR PENCERELİ)
            // ==========================================================
            if (barberSummaries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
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
                        text = "Berber Bazlı Detaylı Performans (Yönetici Dahil)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    barberSummaries.forEach { summary ->
                        val isInlineExpanded = expandedBarberId == summary.staffId
                        val isFiltered = selectedStaffFilterId == summary.staffId

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardAlt,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isFiltered -> palette.accentBright
                                    isInlineExpanded -> palette.accent.copy(alpha = 0.65f)
                                    else -> palette.border
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("barber_analytics_card_${summary.staffId}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedBarberId = if (isInlineExpanded) null else summary.staffId
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = summary.staffName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (summary.isAdminBarber) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = palette.accentSoft
                                                ) {
                                                    Text(
                                                        text = "👑 Yönetici",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.accentBright,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = if (showPrices) {
                                                "Dönem (${period.label}): ${summary.periodCount} kişi (${summary.periodDoneCount} bitti) · ${summary.periodRevenueTl} ₺"
                                            } else {
                                                "Dönem (${period.label}): ${summary.periodCount} kişi (${summary.periodDoneCount} bitti · ${summary.periodAppCount} uyg/${summary.periodManualCount} man)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentBright
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isInlineExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = "Personel özetini aç/kapat",
                                        tint = palette.accent
                                    )
                                }

                                // Quick "Bugün / Bu Ay / Toplam" counters
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BarberMiniPill(
                                        text = if (showPrices) "Bugün: ${summary.todayCount} kişi (${summary.todayRevenueTl} ₺)"
                                        else "Bugün: ${summary.todayCount} kişi"
                                    )
                                    BarberMiniPill(
                                        text = if (showPrices) "Bu Ay: ${summary.monthCount} kişi (${summary.monthRevenueTl} ₺)"
                                        else "Bu Ay: ${summary.monthCount} kişi"
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = { (summary.periodCount.toFloat() / maxBarberCount.toFloat()).coerceIn(0f, 1f) },
                                    color = if (isFiltered) palette.accentBright else palette.accent,
                                    trackColor = palette.card,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = { modalBarber = summary },
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.accentSoft,
                                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("open_barber_modal_${summary.staffId}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.OpenInNew,
                                                contentDescription = null,
                                                tint = palette.accentBright,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.size(5.dp))
                                            Text(
                                                text = "Detay Penceresini Aç",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.accentBright
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            selectedStaffFilterId = if (isFiltered) null else summary.staffId
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isFiltered) palette.accent else palette.card,
                                        border = BorderStroke(1.dp, if (isFiltered) palette.accentBright else palette.border),
                                        modifier = Modifier.weight(0.7f)
                                    ) {
                                        Text(
                                            text = if (isFiltered) "✓ Filtreli" else "Filtrele",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isFiltered) palette.primaryButtonText else palette.textPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            maxLines = 1
                                        )
                                    }
                                }

                                // Inline Expandable Accordion inside Barber Card
                                AnimatedVisibility(visible = isInlineExpanded) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        HorizontalDivider(color = palette.border)
                                        if (summary.periodAppointments.isEmpty()) {
                                            Text(
                                                text = "Seçili dönemde (${period.label}) kayıtlı tıraş bulunmuyor. Tüm ayları görmek için 'Detay Penceresini Aç' butonuna dokunun.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary
                                            )
                                        } else {
                                            val byDay = summary.periodAppointments
                                                .groupBy { it.dateIso }
                                                .entries
                                                .sortedByDescending { it.key }
                                            byDay.forEach { (dIso, list) ->
                                                val dRev = list.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
                                                Text(
                                                    text = if (showPrices) {
                                                        "${DateTimeUtils.formatDisplayDay(dIso)} · ${list.size} kişi · $dRev ₺"
                                                    } else {
                                                        "${DateTimeUtils.formatDisplayDay(dIso)} · ${list.size} kişi"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.accentBright
                                                )
                                                list.sortedBy { it.timeSlot }.forEach { appt ->
                                                    AppointmentDetailRow(
                                                        appt = appt,
                                                        showPrices = showPrices,
                                                        showBarberName = false,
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

            // ==========================================================
            // EXPANDABLE DAILY TIMELINE (GÜNLÜK TIRAŞ & MÜŞTERİ DETAYI)
            // ==========================================================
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
                            .joinToString(" · ") { "${it.key}: ${it.value.size} kişi" }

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
                                            text = if (showPrices) {
                                                "${DateTimeUtils.formatDisplayDay(dateIso)} · ${dayList.size} Kişi · $dayRev ₺"
                                            } else {
                                                "${DateTimeUtils.formatDisplayDay(dateIso)} · ${dayList.size} Kişi"
                                            },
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
                                            imageVector = if (isExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                            contentDescription = if (isExpanded) "Daralt" else "Detayı Gör",
                                            tint = palette.accent
                                        )
                                    }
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
                                            AppointmentDetailRow(
                                                appt = appt,
                                                showPrices = showPrices,
                                                showBarberName = true,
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

    // =====================================================================
    // MODAL 1: BERBER BAZLI DETAY PENCERESİ (AÇILIR PENCERE)
    // =====================================================================
    if (modalBarber != null) {
        val currentSummary = barberSummaries.firstOrNull { it.staffId == modalBarber!!.staffId } ?: modalBarber!!
        BarberDetailModalDialog(
            summary = currentSummary,
            showPrices = showPrices,
            currentMonth = currentMonth,
            onMarkCompleted = onMarkCompleted,
            onDismiss = { modalBarber = null }
        )
    }

    // =====================================================================
    // MODAL 2: GÜNLÜK DETAY PENCERESİ
    // =====================================================================
    if (modalDayIso != null) {
        val targetDate = modalDayIso!!
        val dayAppts = allActiveOrDone.filter {
            it.dateIso == targetDate && (selectedStaffFilterId == null || it.staffId == selectedStaffFilterId)
        }
        DayDetailModalDialog(
            dateIso = targetDate,
            appointments = dayAppts,
            showPrices = showPrices,
            onMarkCompleted = onMarkCompleted,
            onDismiss = { modalDayIso = null }
        )
    }

    // =====================================================================
    // MODAL 3: FİYAT & CİRO KAZANÇ PENCERESİ (showPrices == true)
    // =====================================================================
    if (showRevenueModal && showPrices) {
        RevenueBreakdownModalDialog(
            periodLabel = period.label,
            totalRevenueTl = estimatedRevenueTl,
            appointments = activeOrCompleted,
            barberSummaries = barberSummaries,
            onOpenBarber = { b ->
                showRevenueModal = false
                modalBarber = b
            },
            onDismiss = { showRevenueModal = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BarberDetailModalDialog(
    summary: BarberAnalyticsSummary,
    showPrices: Boolean,
    currentMonth: String,
    onMarkCompleted: (AppointmentModel) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = RaksDesign.palette
    val todayIso = remember { DateTimeUtils.todayIso() }
    var modalFilter by remember { mutableStateOf("MONTH") } // TODAY | MONTH | ALL
    var expandedDay by remember(modalFilter, summary.staffId) { mutableStateOf<String?>(todayIso) }

    val filteredAppts = remember(summary, modalFilter) {
        when (modalFilter) {
            "TODAY" -> summary.todayAppointments
            "MONTH" -> summary.monthAppointments
            else -> summary.allTimeAppointments
        }
    }
    val grouped = remember(filteredAppts) {
        filteredAppts
            .groupBy { it.dateIso }
            .entries
            .sortedByDescending { it.key }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (summary.isAdminBarber) "👑 ${summary.staffName}" else summary.staffName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = if (summary.isAdminBarber) "Yönetici Berber Tıraş & Müşteri Raporu"
                    else "Personel Tıraş & Müşteri Raporu",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentBright
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Bugün / Bu Ay / Toplam KPI summary inside modal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnalyticsStatBox(
                        label = "Bugün",
                        value = "${summary.todayCount} kişi",
                        accent = palette.accentBright,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsStatBox(
                        label = "Bu Ay",
                        value = "${summary.monthCount} kişi",
                        accent = palette.success,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsStatBox(
                        label = "Toplam",
                        value = "${summary.allTimeAppointments.size}",
                        accent = palette.accent,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (showPrices) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accentSoft,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Bugün Kazanç: ${summary.todayRevenueTl} ₺ · Bu Ay Kazanç: ${summary.monthRevenueTl} ₺",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentBright
                            )
                            Text(
                                text = "Tüm Zamanlar Toplamı: ${summary.allTimeRevenueTl} ₺",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                // Modal period filter chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "TODAY" to "Bugün (${summary.todayCount})",
                        "MONTH" to "Bu Ay (${summary.monthCount})",
                        "ALL" to "Tümü (${summary.allTimeAppointments.size})"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = modalFilter == key,
                            onClick = { modalFilter = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent,
                                selectedLabelColor = palette.primaryButtonText,
                                containerColor = palette.cardAlt,
                                labelColor = palette.textPrimary
                            )
                        )
                    }
                }

                if (grouped.isEmpty()) {
                    Text(
                        text = "Bu dönem için kayıtlı tıraş bulunmuyor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                } else {
                    grouped.forEach { (dateIso, dayList) ->
                        val isOpen = expandedDay == dateIso || grouped.size == 1
                        val dayRev = dayList.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.cardAlt,
                            border = BorderStroke(1.dp, if (isOpen) palette.accent.copy(alpha = 0.55f) else palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedDay = if (expandedDay == dateIso) null else dateIso
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarMonth,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (showPrices) {
                                                "${DateTimeUtils.formatDisplayDay(dateIso)} · ${dayList.size} kişi · $dayRev ₺"
                                            } else {
                                                "${DateTimeUtils.formatDisplayDay(dateIso)} · ${dayList.size} kişi"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isOpen) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                AnimatedVisibility(visible = isOpen) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        HorizontalDivider(color = palette.border)
                                        dayList.sortedBy { it.timeSlot }.forEach { appt ->
                                            AppointmentDetailRow(
                                                appt = appt,
                                                showPrices = showPrices,
                                                showBarberName = false,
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = palette.accentBright, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun DayDetailModalDialog(
    dateIso: String,
    appointments: List<AppointmentModel>,
    showPrices: Boolean,
    onMarkCompleted: (AppointmentModel) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = RaksDesign.palette
    val totalRev = appointments.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    val byBarber = appointments.groupBy { it.staffName }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Column {
                Text(
                    text = "${DateTimeUtils.formatDisplayDay(dateIso)} ($dateIso)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = if (showPrices) "${appointments.size} Müşteri · $totalRev ₺" else "${appointments.size} Müşteri",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentBright
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                byBarber.forEach { (barberName, list) ->
                    val bRev = list.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.cardAlt,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = barberName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (showPrices) "${list.size} kişi · $bRev ₺" else "${list.size} kişi",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentBright
                            )
                        }
                    }
                }

                HorizontalDivider(color = palette.border)

                appointments.sortedBy { it.timeSlot }.forEach { appt ->
                    AppointmentDetailRow(
                        appt = appt,
                        showPrices = showPrices,
                        showBarberName = true,
                        onMarkCompleted = onMarkCompleted
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = palette.accentBright, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun RevenueBreakdownModalDialog(
    periodLabel: String,
    totalRevenueTl: Long,
    appointments: List<AppointmentModel>,
    barberSummaries: List<BarberAnalyticsSummary>,
    onOpenBarber: (BarberAnalyticsSummary) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = RaksDesign.palette
    val doneRev = appointments.filter { !it.loyaltyRewardUsed && it.status == AppointmentModel.STATUS_COMPLETED }.sumOf { it.priceTl }
    val pendingRev = (totalRevenueTl - doneRev).coerceAtLeast(0L)
    val appRev = appointments.filter { !it.loyaltyRewardUsed && it.bookingSource != AppointmentModel.SOURCE_MANUAL }.sumOf { it.priceTl }
    val manualRev = appointments.filter { !it.loyaltyRewardUsed && it.bookingSource == AppointmentModel.SOURCE_MANUAL }.sumOf { it.priceTl }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Column {
                Text(
                    text = "Ciro & Kazanç Dökümü ($periodLabel)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = "Toplam: $totalRevenueTl ₺ · ${appointments.size} Tıraş",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentBright
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsStatBox(
                        label = "Tamamlanan",
                        value = "$doneRev ₺",
                        accent = palette.success,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsStatBox(
                        label = "Bekleyen",
                        value = "$pendingRev ₺",
                        accent = palette.accentBright,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "Uygulamadan: $appRev ₺ · Manuel/Telefondan: $manualRev ₺",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                HorizontalDivider(color = palette.border)
                Text(
                    text = "Berber Bazlı Kazanç (Detay için dokunun)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                barberSummaries.forEach { b ->
                    Surface(
                        onClick = { onOpenBarber(b) },
                        shape = RoundedCornerShape(10.dp),
                        color = palette.cardAlt,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (b.isAdminBarber) "👑 ${b.staffName}" else b.staffName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "${b.periodRevenueTl} ₺",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.accentBright
                                )
                            }
                            Text(
                                text = "Dönem: ${b.periodCount} kişi · Bugün: ${b.todayCount} (${b.todayRevenueTl} ₺) · Bu Ay: ${b.monthCount} (${b.monthRevenueTl} ₺)",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = palette.accentBright, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun AppointmentDetailRow(
    appt: AppointmentModel,
    showPrices: Boolean,
    showBarberName: Boolean,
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
            val subText = buildString {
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

@Composable
private fun BarberMiniPill(text: String) {
    val palette = RaksDesign.palette
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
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
