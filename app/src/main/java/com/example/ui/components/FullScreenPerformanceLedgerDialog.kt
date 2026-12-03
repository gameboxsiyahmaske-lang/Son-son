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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.AppointmentModel
import com.example.data.remote.StaffModel
import com.example.ui.theme.RaksDesign
import com.example.util.DateTimeUtils

enum class LedgerTab(val label: String) {
    CALENDAR("Takvim & Saatler"),
    MONTHLY("Aylık Rapor"),
    BARBERS("Berberler")
}

@Composable
fun FullScreenPerformanceLedgerDialog(
    allAppointments: List<AppointmentModel>,
    staffList: List<StaffModel>,
    showPrices: Boolean,
    openTime: String?,
    closeTime: String?,
    adminEmails: List<String>,
    forcedStaffId: String? = null,
    initialTab: LedgerTab = LedgerTab.CALENDAR,
    initialDateIso: String = DateTimeUtils.todayIso(),
    initialStaffFilterId: String? = forcedStaffId,
    onAddManualBooking: (staffId: String?, dateIso: String?, timeSlot: String?) -> Unit,
    onMarkCompleted: (AppointmentModel) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = RaksDesign.palette
    val todayIso = remember { DateTimeUtils.todayIso() }

    var activeTab by remember(initialTab, forcedStaffId) {
        mutableStateOf(
            if (forcedStaffId != null && initialTab == LedgerTab.BARBERS) LedgerTab.CALENDAR else initialTab
        )
    }
    var selectedDateIso by remember(initialDateIso) { mutableStateOf(initialDateIso) }
    var visibleMonth by remember(initialDateIso) {
        mutableStateOf(initialDateIso.take(7).takeIf { it.length == 7 } ?: DateTimeUtils.currentMonthPrefix())
    }
    var selectedStaffFilterId by remember(forcedStaffId, initialStaffFilterId) {
        mutableStateOf(forcedStaffId ?: initialStaffFilterId)
    }

    val activeOrDone = remember(allAppointments) {
        allAppointments.filter {
            it.status == AppointmentModel.STATUS_CONFIRMED || it.status == AppointmentModel.STATUS_COMPLETED
        }
    }

    val barberSummaries = remember(staffList, activeOrDone, todayIso, selectedDateIso, visibleMonth, adminEmails) {
        buildLedgerBarberSummaries(
            staffList = staffList,
            activeOrDoneAppointments = activeOrDone,
            todayIso = todayIso,
            selectedDateIso = selectedDateIso,
            monthPrefix = visibleMonth,
            adminEmails = adminEmails
        )
    }

    val availableTabs = remember(forcedStaffId) {
        if (forcedStaffId == null) LedgerTab.entries else listOf(LedgerTab.CALENDAR, LedgerTab.MONTHLY)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = palette.background,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("full_screen_ledger_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Full-screen Header Bar
                Surface(
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (forcedStaffId != null) {
                                        "Performansım & Tıraş Defterim"
                                    } else if (showPrices) {
                                        "Dükkan Performans, Tıraş Defteri & Ciro"
                                    } else {
                                        "Dükkan Performans & Tıraş Defteri"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (showPrices) {
                                        "Saat saat müşteri takibi, fiyatlar ve aylık raporlar"
                                    } else {
                                        "Saat saat müşteri ve berber tıraş takibi (Fiyatlar gizli)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = { onAddManualBooking(selectedStaffFilterId, selectedDateIso, null) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.accent,
                                    modifier = Modifier.testTag("ledger_header_add_manual")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PersonAdd,
                                            contentDescription = "Manuel müşteri ekle",
                                            tint = palette.primaryButtonText,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Ekle",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.primaryButtonText
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("close_full_ledger_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Tam pencereyi kapat",
                                        tint = palette.textPrimary
                                    )
                                }
                            }
                        }

                        // Primary Ledger Tabs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            availableTabs.forEach { tab ->
                                val selected = activeTab == tab
                                Surface(
                                    onClick = { activeTab = tab },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) palette.accent else palette.cardAlt,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) palette.accentBright else palette.border
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ledger_tab_${tab.name.lowercase()}")
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) palette.primaryButtonText else palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Scrollable Tab Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        LedgerTab.CALENDAR -> {
                            LedgerCalendarTabContent(
                                activeOrDone = activeOrDone,
                                barberSummaries = barberSummaries,
                                showPrices = showPrices,
                                openTime = openTime,
                                closeTime = closeTime,
                                todayIso = todayIso,
                                visibleMonth = visibleMonth,
                                selectedDateIso = selectedDateIso,
                                selectedStaffFilterId = selectedStaffFilterId,
                                forcedStaffId = forcedStaffId,
                                onChangeMonth = { visibleMonth = it },
                                onSelectDate = { selectedDateIso = it },
                                onSelectStaffFilter = { selectedStaffFilterId = it },
                                onAddManualAtSlot = onAddManualBooking,
                                onMarkCompleted = onMarkCompleted
                            )
                        }

                        LedgerTab.MONTHLY -> {
                            LedgerMonthlyTabContent(
                                allAppointments = allAppointments,
                                activeOrDone = activeOrDone,
                                barberSummaries = barberSummaries,
                                showPrices = showPrices,
                                todayIso = todayIso,
                                visibleMonth = visibleMonth,
                                selectedStaffFilterId = selectedStaffFilterId,
                                forcedStaffId = forcedStaffId,
                                onChangeMonth = { visibleMonth = it },
                                onSelectStaffFilter = { selectedStaffFilterId = it },
                                onOpenDayInCalendar = { dayIso ->
                                    selectedDateIso = dayIso
                                    visibleMonth = dayIso.take(7)
                                    activeTab = LedgerTab.CALENDAR
                                },
                                onMarkCompleted = onMarkCompleted
                            )
                        }

                        LedgerTab.BARBERS -> {
                            LedgerBarbersTabContent(
                                barberSummaries = barberSummaries,
                                showPrices = showPrices,
                                selectedDateIso = selectedDateIso,
                                visibleMonth = visibleMonth,
                                onFilterInCalendar = { staffId ->
                                    selectedStaffFilterId = staffId
                                    activeTab = LedgerTab.CALENDAR
                                },
                                onMarkCompleted = onMarkCompleted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun LedgerMonthlyTabContent(
    allAppointments: List<AppointmentModel>,
    activeOrDone: List<AppointmentModel>,
    barberSummaries: List<LedgerBarberSummary>,
    showPrices: Boolean,
    todayIso: String,
    visibleMonth: String,
    selectedStaffFilterId: String?,
    forcedStaffId: String?,
    onChangeMonth: (String) -> Unit,
    onSelectStaffFilter: (String?) -> Unit,
    onOpenDayInCalendar: (String) -> Unit,
    onMarkCompleted: (AppointmentModel) -> Unit
) {
    val palette = RaksDesign.palette
    var expandedDayIso by remember(visibleMonth) { mutableStateOf<String?>(todayIso) }

    val staffAll = remember(allAppointments, selectedStaffFilterId) {
        if (selectedStaffFilterId == null) allAppointments
        else allAppointments.filter { it.staffId == selectedStaffFilterId }
    }
    val monthAll = remember(staffAll, visibleMonth) {
        staffAll.filter { it.dateIso.startsWith(visibleMonth) }
    }
    val monthActiveOrDone = remember(monthAll) {
        monthAll.filter {
            it.status == AppointmentModel.STATUS_CONFIRMED || it.status == AppointmentModel.STATUS_COMPLETED
        }
    }
    val todayTotal = remember(activeOrDone, selectedStaffFilterId, todayIso) {
        activeOrDone.count {
            it.dateIso == todayIso && (selectedStaffFilterId == null || it.staffId == selectedStaffFilterId)
        }
    }
    val monthDone = monthActiveOrDone.count { it.status == AppointmentModel.STATUS_COMPLETED }
    val monthCancelled = monthAll.count {
        it.status == AppointmentModel.STATUS_CANCELLED || it.status == AppointmentModel.STATUS_NO_SHOW
    }
    val monthManual = monthActiveOrDone.count { it.bookingSource == AppointmentModel.SOURCE_MANUAL }
    val monthApp = monthActiveOrDone.size - monthManual

    val monthRev = monthActiveOrDone.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    val monthDoneRev = monthActiveOrDone.filter { !it.loyaltyRewardUsed && it.status == AppointmentModel.STATUS_COMPLETED }.sumOf { it.priceTl }
    val monthPendingRev = (monthRev - monthDoneRev).coerceAtLeast(0L)

    val dayGroups = remember(monthActiveOrDone) {
        monthActiveOrDone.groupBy { it.dateIso }.entries.sortedByDescending { it.key }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    )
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

        RaksCard(contentPadding = PaddingValues(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onChangeMonth(DateTimeUtils.shiftMonth(visibleMonth, -1)) },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = "Önceki ay",
                        tint = palette.accentBright
                    )
                }
                Text(
                    text = "${DateTimeUtils.formatMonthYearLabel(visibleMonth)} Özeti",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                IconButton(
                    onClick = { onChangeMonth(DateTimeUtils.shiftMonth(visibleMonth, 1)) },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Sonraki ay",
                        tint = palette.accentBright
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LedgerStatBox(
                    label = "Bugün Toplam",
                    value = "$todayTotal",
                    accent = palette.accent,
                    modifier = Modifier.weight(1f)
                )
                LedgerStatBox(
                    label = "Bu Ay Toplam",
                    value = "${monthActiveOrDone.size}",
                    accent = palette.accentBright,
                    modifier = Modifier.weight(1f)
                )
                LedgerStatBox(
                    label = "Tamamlanan",
                    value = "$monthDone",
                    accent = palette.success,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LedgerStatBox(
                    label = "Uyg. / Manuel",
                    value = "$monthApp / $monthManual",
                    accent = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                LedgerStatBox(
                    label = "İptal / Gelmedi",
                    value = "$monthCancelled",
                    accent = palette.danger,
                    modifier = Modifier.weight(1f)
                )
            }

            if (showPrices) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Payments,
                                    contentDescription = null,
                                    tint = palette.accentBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Aylık Toplam Ciro",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                            }
                            Text(
                                text = "$monthRev ₺",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.accentBright
                            )
                        }
                        Text(
                            text = "Tamamlanan: $monthDoneRev ₺ · Onaylı Bekleyen: $monthPendingRev ₺",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        // Day-by-Day Breakdown inside Monthly Tab
        RaksCard(contentPadding = PaddingValues(14.dp)) {
            Text(
                text = "Günlük Döküm (${dayGroups.size} aktif gün)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (dayGroups.isEmpty()) {
                Text(
                    text = "Bu ay için kayıtlı tıraş bulunmuyor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dayGroups.forEach { (dIso, list) ->
                        val isOpen = expandedDayIso == dIso
                        val dRev = list.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
                        val barberLine = list.groupBy { it.staffName }.entries.joinToString(" · ") { "${it.key}: ${it.value.size}" }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardAlt,
                            border = BorderStroke(1.dp, if (isOpen) palette.accent.copy(alpha = 0.6f) else palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedDayIso = if (isOpen) null else dIso }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (showPrices) {
                                                "${DateTimeUtils.formatDisplayDay(dIso)} · ${list.size} Kişi · $dRev ₺"
                                            } else {
                                                "${DateTimeUtils.formatDisplayDay(dIso)} · ${list.size} Kişi"
                                            },
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = barberLine,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentBright,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            onClick = { onOpenDayInCalendar(dIso) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = palette.accentSoft
                                        ) {
                                            Text(
                                                text = "Takvim ›",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.accentBright,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isOpen) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = palette.accent
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = isOpen) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        HorizontalDivider(color = palette.border)
                                        list.sortedBy { it.timeSlot }.forEach { appt ->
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
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerBarbersTabContent(
    barberSummaries: List<LedgerBarberSummary>,
    showPrices: Boolean,
    selectedDateIso: String,
    visibleMonth: String,
    onFilterInCalendar: (String) -> Unit,
    onMarkCompleted: (AppointmentModel) -> Unit
) {
    val palette = RaksDesign.palette
    var expandedBarberId by remember { mutableStateOf<String?>(barberSummaries.firstOrNull()?.staffId) }
    val maxMonthCount = remember(barberSummaries) {
        barberSummaries.maxOfOrNull { it.monthCount }?.coerceAtLeast(1) ?: 1
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Kadro Performansı (Yönetici Dahil · ${DateTimeUtils.formatMonthYearLabel(visibleMonth)})",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.accentBright
        )

        barberSummaries.forEach { b ->
            val isOpen = expandedBarberId == b.staffId
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.card,
                border = BorderStroke(1.dp, if (isOpen) palette.accent else palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedBarberId = if (isOpen) null else b.staffId },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = b.staffName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                if (b.isAdminBarber) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = palette.accentSoft
                                    ) {
                                        Text(
                                            text = "👑 Yönetici",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.accentBright,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (showPrices) {
                                    "Bu Ay: ${b.monthCount} kişi (${b.monthDoneCount} bitti) · ${b.monthRevenueTl} ₺"
                                } else {
                                    "Bu Ay: ${b.monthCount} kişi (${b.monthDoneCount} tamamlandı)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentBright
                            )
                        }
                        Icon(
                            imageVector = if (isOpen) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            tint = palette.accentBright
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val pills = listOf(
                            if (showPrices) "Bugün: ${b.todayCount} (${b.todayRevenueTl} ₺)" else "Bugün: ${b.todayCount} kişi",
                            if (showPrices) "Seçili Gün: ${b.selectedDayCount} (${b.selectedDayRevenueTl} ₺)" else "Seçili Gün: ${b.selectedDayCount} kişi",
                            if (showPrices) "Tüm Zamanlar: ${b.allCount} (${b.allRevenueTl} ₺)" else "Tüm Zamanlar: ${b.allCount} kişi"
                        )
                        pills.forEach { txt ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.cardAlt,
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                Text(
                                    text = txt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (b.monthCount.toFloat() / maxMonthCount.toFloat()).coerceIn(0f, 1f) },
                        color = palette.accent,
                        trackColor = palette.cardAlt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    Surface(
                        onClick = { onFilterInCalendar(b.staffId) },
                        shape = RoundedCornerShape(8.dp),
                        color = palette.accentSoft,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = palette.accentBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = "Takvim & Saatlik Defterde Gör",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentBright
                            )
                        }
                    }

                    AnimatedVisibility(visible = isOpen) {
                        val days = b.monthAppointments.groupBy { it.dateIso }.entries.sortedByDescending { it.key }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(color = palette.border)
                            if (days.isEmpty()) {
                                Text(
                                    text = "${DateTimeUtils.formatMonthYearLabel(visibleMonth)} için kayıtlı tıraş yok.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            } else {
                                days.forEach { (dIso, list) ->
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
                                        LedgerDetailRow(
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
