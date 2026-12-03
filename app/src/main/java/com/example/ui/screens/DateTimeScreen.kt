package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.AppointmentModel
import com.example.data.remote.BarberBlockModel
import com.example.data.remote.ShopSettingsModel
import com.example.data.remote.StaffModel
import com.example.data.remote.UserRole
import com.example.ui.components.BookingStepBar
import com.example.ui.components.RaksCard
import com.example.ui.components.RaksPrimaryButton
import com.example.ui.components.RaksSectionLabel
import com.example.ui.components.RaksTopHeader
import com.example.ui.components.StaffAvatar
import com.example.ui.theme.RaksDesign
import com.example.ui.viewmodel.BookingDraftState
import com.example.util.DateTimeUtils
import com.example.util.DayOption
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class CalendarCell(
    val dayNumber: Int?,
    val dateIso: String?,
    val bookableDay: DayOption?
)

@Composable
fun DateTimeScreen(
    draft: BookingDraftState,
    days: List<DayOption>,
    activeStaff: List<StaffModel>,
    bookedSlotsMap: Map<String, AppointmentModel>,
    blockedSlotsMap: Map<String, BarberBlockModel>,
    dayOccupiedAppointments: List<AppointmentModel>,
    userRole: UserRole,
    shopSettings: ShopSettingsModel?,
    onSelectDate: (String) -> Unit,
    onSelectStaff: (String) -> Unit,
    onSelectTimeSlot: (String) -> Unit,
    onToggleBarberBreak: (StaffModel, String, String, BarberBlockModel?) -> Unit,
    onContinueToSummary: () -> Unit,
    onBack: () -> Unit
) {
    val palette = RaksDesign.palette
    val isAdmin = userRole == UserRole.ADMIN
    val isCustomer = userRole == UserRole.CUSTOMER
    val selectedStaff = activeStaff.firstOrNull { it.id == draft.selectedStaffId }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    var adminBreakMode by remember { mutableStateOf(false) }

    val monthGrids = remember(days) {
        buildMonthCalendarGrids(days)
    }
    var activeMonthIndex by remember(draft.selectedDateIso, monthGrids) {
        val idx = monthGrids.indexOfFirst { (_, weeks) ->
            weeks.flatten().any { it.dateIso == draft.selectedDateIso }
        }
        mutableStateOf(if (idx >= 0) idx else 0)
    }
    val currentMonthGrid = monthGrids.getOrElse(activeMonthIndex) { monthGrids.first() }
    val monthTitle = currentMonthGrid.first
    val calendarWeeks = currentMonthGrid.second

    val visibleSlots = remember(shopSettings?.openTime, shopSettings?.closeTime) {
        DateTimeUtils.visibleSlotsForShop(shopSettings?.openTime, shopSettings?.closeTime)
    }
    val shopWorksToday = remember(shopSettings?.workingDays, draft.selectedDateIso) {
        DateTimeUtils.isShopOpenOnDate(shopSettings?.workingDays, draft.selectedDateIso)
    }
    val staffWorksToday = remember(selectedStaff?.workingHours, draft.selectedDateIso) {
        selectedStaff == null || DateTimeUtils.isStaffWorkingOnDate(selectedStaff.workingHours, draft.selectedDateIso)
    }
    val earliestAvailableSlot = remember(
        visibleSlots,
        bookedSlotsMap,
        blockedSlotsMap,
        selectedStaff,
        draft.selectedDateIso,
        nowMillis,
        shopWorksToday,
        staffWorksToday
    ) {
        if (!shopWorksToday || !staffWorksToday || selectedStaff == null) null
        else visibleSlots.firstOrNull { slot ->
            bookedSlotsMap[slot] == null &&
                blockedSlotsMap[slot] == null &&
                !DateTimeUtils.isSlotPast(draft.selectedDateIso, slot, nowMillis) &&
                DateTimeUtils.isSlotWithinStaffSchedule(selectedStaff.workingHours, draft.selectedDateIso, slot)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        RaksTopHeader(
            title = "Tarih ve Saat",
            showBack = true,
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            BookingStepBar(currentStep = 2)

            if (activeStaff.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RaksSectionLabel(text = "Personel")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeStaff.forEach { staff ->
                            val isSelected = staff.id == draft.selectedStaffId
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) palette.selectedCardBg else palette.card,
                                label = "dt_staff_bg_${staff.id}"
                            )
                            Surface(
                                onClick = { onSelectStaff(staff.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                shadowElevation = if (isSelected) 3.dp else 1.dp,
                                border = BorderStroke(
                                    if (isSelected) 1.5.dp else 1.dp,
                                    if (isSelected) palette.selectedCardBorder else palette.border
                                ),
                                modifier = Modifier
                                    .heightIn(min = 50.dp)
                                    .testTag("dt_staff_${staff.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StaffAvatar(
                                        name = staff.name,
                                        photoBase64 = staff.photoBase64,
                                        size = 30.dp,
                                        selected = isSelected
                                    )
                                    Text(
                                        text = staff.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (isSelected) palette.selectedCardText else palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick 7-Day Strip (works seamlessly across month boundaries)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                days.forEach { day ->
                    val isSelected = day.dateIso == draft.selectedDateIso
                    val isShopOpenDay = DateTimeUtils.isShopOpenOnDate(shopSettings?.workingDays, day.dateIso)
                    Surface(
                        onClick = { onSelectDate(day.dateIso) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) palette.accent else palette.card,
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            when {
                                isSelected -> palette.accentBright
                                !isShopOpenDay -> palette.danger.copy(alpha = 0.4f)
                                else -> palette.border
                            }
                        ),
                        modifier = Modifier.testTag("quick_day_${day.dateIso}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = day.shortDayLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    isSelected -> palette.primaryButtonText
                                    !isShopOpenDay -> palette.danger
                                    else -> palette.textPrimary
                                }
                            )
                            Text(
                                text = day.dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) palette.primaryButtonText.copy(alpha = 0.9f) else palette.textSecondary
                            )
                        }
                    }
                }
            }

            // Month Calendar Card
            RaksCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    if (monthGrids.size > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            monthGrids.forEachIndexed { idx, (label, _) ->
                                val active = idx == activeMonthIndex
                                Surface(
                                    onClick = { activeMonthIndex = idx },
                                    shape = RoundedCornerShape(50),
                                    color = if (active) palette.accentSoft else palette.cardAlt,
                                    border = BorderStroke(1.dp, if (active) palette.accent else palette.border)
                                ) {
                                    Text(
                                        text = label.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) palette.accentBright else palette.textSecondary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                val weekdays = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekdays.forEach { wd ->
                        Text(
                            text = wd,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    calendarWeeks.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            week.forEach { cell ->
                                val isBookable = cell.bookableDay != null
                                val isSelected = cell.dateIso != null && cell.dateIso == draft.selectedDateIso
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isBookable && cell.dateIso != null) {
                                                Modifier
                                                    .clickable { onSelectDate(cell.dateIso) }
                                                    .testTag("day_${cell.dateIso}")
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (cell.dayNumber != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .then(
                                                    when {
                                                        isSelected -> Modifier.background(
                                                            Brush.linearGradient(
                                                                listOf(palette.accentBright, palette.accent)
                                                            )
                                                        )
                                                        isBookable -> Modifier.background(palette.accentSoft)
                                                        else -> Modifier
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = cell.dayNumber.toString(),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected || isBookable) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = when {
                                                    isSelected -> palette.primaryButtonText
                                                    isBookable -> palette.textPrimary
                                                    else -> palette.textSecondary.copy(alpha = 0.35f)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isAdmin && selectedStaff != null) {
                RaksCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Berber Mola / Kapalı Saat Modu",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Açıkken bir saate dokunarak mola/kapalı saat ekleyip kaldırabilirsiniz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Switch(
                            checked = adminBreakMode,
                            onCheckedChange = { adminBreakMode = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.primaryButtonText,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }
                }
            }

            if (!shopWorksToday) {
                RaksCard(
                    borderColor = palette.danger.copy(alpha = 0.5f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EventBusy,
                            contentDescription = "Dükkan Kapalı",
                            tint = palette.danger,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Dükkan seçilen günde kapalı",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Çalışma günleri: ${shopSettings?.workingDays ?: "Her Gün"}. Lütfen açık olan başka bir gün seçin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            } else if (!staffWorksToday && selectedStaff != null) {
                RaksCard(
                    borderColor = palette.danger.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EventBusy,
                            contentDescription = "İzinli Gün",
                            tint = palette.danger,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "${selectedStaff.name} seçilen günde çalışmıyor",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Çalışma takvimi: ${selectedStaff.workingHours}. Başka bir gün veya berber seçebilirsiniz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            if (earliestAvailableSlot != null && !adminBreakMode && draft.selectedTimeSlot != earliestAvailableSlot) {
                Surface(
                    onClick = { onSelectTimeSlot(earliestAvailableSlot) },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("earliest_slot_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bolt,
                                contentDescription = "En yakın saat",
                                tint = palette.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "En Yakın Müsait Saat: $earliestAvailableSlot",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                        }
                        Text(
                            text = "Hemen Seç",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentBright
                        )
                    }
                }
            }

            // 3-column pill time slots grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RaksSectionLabel(
                        text = if (selectedStaff != null) "Saat Seçin · ${selectedStaff.name}" else "Saat Seçin"
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.dangerSoft
                    ) {
                        Text(
                            text = "${bookedSlotsMap.size} dolu",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.danger,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SlotLegendDot(
                        color = palette.card,
                        borderColor = palette.textPrimary,
                        labelColor = palette.textSecondary,
                        label = "Müsait"
                    )
                    SlotLegendDot(
                        color = palette.accent,
                        borderColor = palette.accentBright,
                        labelColor = palette.textSecondary,
                        label = "Seçili"
                    )
                    SlotLegendDot(
                        color = palette.dangerSoft,
                        borderColor = palette.danger,
                        labelColor = palette.textSecondary,
                        label = "Dolu"
                    )
                }

                val rows = visibleSlots.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSlots.forEach { slot ->
                                val bookedBy = bookedSlotsMap[slot]
                                val blocked = blockedSlotsMap[slot]
                                val isPast = DateTimeUtils.isSlotPast(draft.selectedDateIso, slot, nowMillis)
                                val isWithinSchedule = shopWorksToday && (selectedStaff == null ||
                                    DateTimeUtils.isSlotWithinStaffSchedule(
                                        selectedStaff.workingHours,
                                        draft.selectedDateIso,
                                        slot
                                    ))
                                val isWithinOneHour = DateTimeUtils.isWithinOneHour(
                                    draft.selectedDateIso,
                                    slot,
                                    nowMillis
                                )
                                val canAdminToggle = adminBreakMode && isAdmin && selectedStaff != null &&
                                    bookedBy == null && !isPast && isWithinSchedule
                                val isDisabled = !shopWorksToday || isPast || !isWithinSchedule || bookedBy != null ||
                                    (blocked != null && !canAdminToggle)
                                val isSelected = draft.selectedTimeSlot == slot && !isDisabled && !adminBreakMode

                                TimeSlotCell(
                                    slot = slot,
                                    bookedCustomerName = bookedBy?.customerName,
                                    hideCustomerName = isCustomer,
                                    blockedReason = blocked?.reason,
                                    isOutsideSchedule = !isWithinSchedule,
                                    isPast = isPast,
                                    isWithinOneHour = isWithinOneHour,
                                    isSelected = isSelected,
                                    clickableOverride = canAdminToggle,
                                    onClick = {
                                        if (canAdminToggle && selectedStaff != null) {
                                            onToggleBarberBreak(selectedStaff, draft.selectedDateIso, slot, blocked)
                                        } else if (!isDisabled) {
                                            onSelectTimeSlot(slot)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowSlots.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Occupied Appointments Detail Card: ONLY visible to Admin and Staff for privacy
            if (!isCustomer) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RaksSectionLabel(
                        text = "${DateTimeUtils.formatDisplayDay(draft.selectedDateIso)} · Dolu Randevular (${dayOccupiedAppointments.size})"
                    )
                    if (dayOccupiedAppointments.isEmpty()) {
                        RaksCard(contentPadding = PaddingValues(14.dp)) {
                            Text(
                                text = "Seçilen gün için henüz dolu randevu yok.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    } else {
                        RaksCard(contentPadding = PaddingValues(14.dp)) {
                            dayOccupiedAppointments.forEachIndexed { idx, appt ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        color = palette.border
                                    )
                                }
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
                                        Surface(
                                            color = palette.dangerSoft,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.3f))
                                        ) {
                                            Text(
                                                text = appt.timeSlot,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = palette.danger,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                            )
                                        }
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Person,
                                                    contentDescription = "Müşteri",
                                                    tint = palette.textPrimary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = appt.customerName,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "${appt.serviceName} · ${appt.staffName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            RaksPrimaryButton(
                text = if (draft.selectedTimeSlot != null) {
                    "Devam Et (${draft.selectedTimeSlot})"
                } else {
                    "Saat Seçin"
                },
                onClick = onContinueToSummary,
                enabled = draft.selectedTimeSlot != null,
                trailingIcon = if (draft.selectedTimeSlot != null) Icons.AutoMirrored.Rounded.ArrowForward else null,
                testTag = "continue_to_summary_button"
            )
        }
    }
}

private fun buildMonthCalendarGrids(days: List<DayOption>): List<Pair<String, List<List<CalendarCell>>>> {
    val trLocale = Locale("tr", "TR")
    val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val monthTitleFormat = SimpleDateFormat("MMMM yyyy", trLocale)
    val bookableByIso = days.associateBy { it.dateIso }

    val monthKeys = days.map { it.dateIso.take(7) }.distinct()
        .ifEmpty { listOf(DateTimeUtils.currentMonthPrefix()) }

    return monthKeys.map { monthKey ->
        val parsedMonth = runCatching { SimpleDateFormat("yyyy-MM", Locale.US).parse(monthKey) }.getOrNull()
        val cal = Calendar.getInstance().apply {
            if (parsedMonth != null) time = parsedMonth
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val title = monthTitleFormat.format(cal.time)
            .replaceFirstChar { it.titlecase(trLocale) }

        val maxDaysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOfWeekOffset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7

        val cells = mutableListOf<CalendarCell>()
        repeat(firstDayOfWeekOffset) {
            cells.add(CalendarCell(dayNumber = null, dateIso = null, bookableDay = null))
        }
        for (day in 1..maxDaysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            val iso = isoFormat.format(cal.time)
            cells.add(
                CalendarCell(
                    dayNumber = day,
                    dateIso = iso,
                    bookableDay = bookableByIso[iso]
                )
            )
        }
        while (cells.size % 7 != 0) {
            cells.add(CalendarCell(dayNumber = null, dateIso = null, bookableDay = null))
        }
        title to cells.chunked(7)
    }
}

@Composable
private fun SlotLegendDot(
    color: Color,
    borderColor: Color,
    labelColor: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            modifier = Modifier.size(11.dp),
            shape = CircleShape,
            color = color,
            border = BorderStroke(1.2.dp, borderColor)
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor
        )
    }
}

@Composable
private fun TimeSlotCell(
    slot: String,
    bookedCustomerName: String?,
    hideCustomerName: Boolean,
    blockedReason: String?,
    isOutsideSchedule: Boolean,
    isPast: Boolean,
    isWithinOneHour: Boolean,
    isSelected: Boolean,
    clickableOverride: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = RaksDesign.palette
    val isBooked = bookedCustomerName != null
    val isBlocked = blockedReason != null
    val isDisabled = isPast || isOutsideSchedule || isBooked || (isBlocked && !clickableOverride)
    val shape = RoundedCornerShape(50)

    val bgColor = when {
        isSelected -> palette.accent
        isBooked -> palette.dangerSoft.copy(alpha = 0.85f)
        isBlocked -> palette.cardAlt
        isOutsideSchedule || isPast -> palette.cardAlt.copy(alpha = 0.45f)
        else -> palette.card
    }
    val borderColor = when {
        isSelected -> palette.accentBright
        isBooked -> palette.danger.copy(alpha = 0.45f)
        isBlocked -> palette.accent.copy(alpha = 0.55f)
        isOutsideSchedule || isPast -> palette.border.copy(alpha = 0.45f)
        else -> palette.border
    }
    val textColor = when {
        isSelected -> palette.primaryButtonText
        isBooked -> palette.danger
        isBlocked -> palette.accent
        isOutsideSchedule || isPast -> palette.textSecondary.copy(alpha = 0.45f)
        else -> palette.textPrimary
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .then(
                if (!isDisabled || clickableOverride) Modifier.clickable(onClick = onClick) else Modifier
            )
            .testTag("slot_$slot")
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = shape,
            color = bgColor,
            shadowElevation = if (isSelected) 4.dp else if (!isDisabled) 1.dp else 0.dp,
            border = if (!isDisabled && !isBlocked && isWithinOneHour && !isSelected) {
                null
            } else {
                BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
            }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = slot,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (isPast || isBooked || isBlocked || isOutsideSchedule) {
                                TextDecoration.LineThrough
                            } else {
                                TextDecoration.None
                            }
                        ),
                        color = textColor,
                        maxLines = 1
                    )
                    if (isBooked && bookedCustomerName != null) {
                        val slotSubtitle = if (hideCustomerName) {
                            "Dolu"
                        } else {
                            bookedCustomerName.split(" ").let { parts ->
                                if (parts.size >= 2) "${parts.first()} ${parts.last().first()}."
                                else parts.first()
                            }
                        }
                        Text(
                            text = slotSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.danger,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (isBlocked) {
                        Text(
                            text = "Mola",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            maxLines = 1
                        )
                    } else if (isOutsideSchedule && !isPast) {
                        Text(
                            text = "Mesai Dışı",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary.copy(alpha = 0.6f),
                            maxLines = 1
                        )
                    } else if (!isPast && isWithinOneHour && !isSelected) {
                        Text(
                            text = "<1 sa",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (!isDisabled && !isBlocked && isWithinOneHour && !isSelected) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRoundRect(
                    color = palette.accent,
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }
        }
    }
}
