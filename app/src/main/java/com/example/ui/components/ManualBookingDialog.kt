package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.ServiceItem
import com.example.data.remote.AppointmentModel
import com.example.data.remote.BarberBlockModel
import com.example.data.remote.ShopSettingsModel
import com.example.data.remote.StaffModel
import com.example.data.remote.UserRole
import com.example.ui.theme.RaksDesign
import com.example.util.DateTimeUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ManualBookingDialog(
    userRole: UserRole,
    staffList: List<StaffModel>,
    currentStaffProfile: StaffModel?,
    services: List<ServiceItem>,
    allAppointments: List<AppointmentModel>,
    barberBlocks: List<BarberBlockModel>,
    shopSettings: ShopSettingsModel?,
    initialStaffId: String? = null,
    initialDateIso: String? = null,
    initialTimeSlot: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        customerName: String,
        customerPhone: String,
        service: ServiceItem,
        staff: StaffModel,
        dateIso: String,
        timeSlot: String,
        note: String,
        markAsCompletedNow: Boolean
    ) -> Unit
) {
    val palette = RaksDesign.palette

    val selectableStaff = remember(userRole, staffList, currentStaffProfile) {
        if (userRole == UserRole.STAFF && currentStaffProfile != null) {
            listOf(currentStaffProfile)
        } else {
            staffList.filter { it.active }.ifEmpty { staffList }
        }
    }

    var selectedStaffId by remember(selectableStaff, currentStaffProfile, initialStaffId) {
        val preferred = initialStaffId?.takeIf { id -> selectableStaff.any { it.id == id } }
        mutableStateOf(
            preferred
                ?: currentStaffProfile?.takeIf { s -> selectableStaff.any { it.id == s.id } }?.id
                ?: selectableStaff.firstOrNull()?.id
                ?: ""
        )
    }
    val todayIso = remember { DateTimeUtils.todayIso() }
    var markAsCompletedNow by remember(initialDateIso) {
        mutableStateOf(!initialDateIso.isNullOrBlank() && initialDateIso < todayIso)
    }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var selectedService by remember(services) { mutableStateOf(services.first()) }

    val availableDays = remember(markAsCompletedNow, initialDateIso) {
        val base = if (markAsCompletedNow) {
            DateTimeUtils.recentDays(pastDays = 3, futureDays = 1).reversed()
        } else {
            DateTimeUtils.upcomingDays(7)
        }
        if (!initialDateIso.isNullOrBlank() && base.none { it.dateIso == initialDateIso }) {
            listOf(
                com.example.util.DayOption(
                    dateIso = initialDateIso,
                    shortDayLabel = DateTimeUtils.formatDisplayDay(initialDateIso),
                    dateLabel = initialDateIso.takeLast(5)
                )
            ) + base
        } else {
            base
        }
    }
    var selectedDateIso by remember(markAsCompletedNow, initialDateIso) {
        val validInitial = initialDateIso?.takeIf { d -> availableDays.any { it.dateIso == d } }
        mutableStateOf(validInitial ?: DateTimeUtils.todayIso())
    }

    val slots = remember(shopSettings?.openTime, shopSettings?.closeTime) {
        DateTimeUtils.visibleSlotsForShop(shopSettings?.openTime, shopSettings?.closeTime)
    }

    val nowHhMm = remember {
        SimpleDateFormat("HH:mm", Locale.US).format(Date())
    }

    var selectedTimeSlot by remember(selectedDateIso, selectedStaffId, markAsCompletedNow, slots, initialTimeSlot) {
        val taken = allAppointments.filter {
            it.staffId == selectedStaffId &&
                it.dateIso == selectedDateIso &&
                it.status == AppointmentModel.STATUS_CONFIRMED
        }.map { it.timeSlot }.toSet()
        val blocked = barberBlocks.filter {
            it.staffId == selectedStaffId && it.dateIso == selectedDateIso
        }.map { it.timeSlot }.toSet()

        val initialMatches = initialTimeSlot?.takeIf {
            it in slots && it !in taken && (markAsCompletedNow || (it !in blocked && !DateTimeUtils.isSlotPast(selectedDateIso, it)))
        }
        val initialSlot = initialMatches ?: if (markAsCompletedNow) {
            slots.lastOrNull { it <= nowHhMm && it !in taken }
                ?: slots.firstOrNull { it !in taken }
                ?: slots.firstOrNull()
                ?: "12:00"
        } else {
            slots.firstOrNull { slot ->
                slot !in taken &&
                    slot !in blocked &&
                    !DateTimeUtils.isSlotPast(selectedDateIso, slot)
            } ?: ""
        }
        mutableStateOf(initialSlot)
    }

    val chosenStaff = selectableStaff.firstOrNull { it.id == selectedStaffId }
    val confirmedSlotsForDay = remember(allAppointments, selectedStaffId, selectedDateIso) {
        allAppointments.filter {
            it.staffId == selectedStaffId &&
                it.dateIso == selectedDateIso &&
                it.status == AppointmentModel.STATUS_CONFIRMED
        }.associateBy { it.timeSlot }
    }
    val blockedSlotsForDay = remember(barberBlocks, selectedStaffId, selectedDateIso) {
        barberBlocks.filter {
            it.staffId == selectedStaffId && it.dateIso == selectedDateIso
        }.map { it.timeSlot }.toSet()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.card,
            border = BorderStroke(1.2.dp, palette.accent.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = null,
                        tint = palette.accentBright
                    )
                    Column {
                        Text(
                            text = "Manuel Müşteri / Randevu Ekle",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Uygulama kullanmayan veya telefonla arayan müşteriyi ekleyin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }

                // Booking mode: Future Confirmed vs Immediate Completed Walk-In
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !markAsCompletedNow,
                        onClick = { markAsCompletedNow = false },
                        label = { Text("İleri Randevu", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent,
                            selectedLabelColor = palette.primaryButtonText,
                            containerColor = palette.cardAlt,
                            labelColor = palette.textPrimary
                        ),
                        modifier = Modifier.weight(1f).testTag("manual_mode_future")
                    )
                    FilterChip(
                        selected = markAsCompletedNow,
                        onClick = { markAsCompletedNow = true },
                        label = { Text("Tıraş Oldu (Anlık)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.success,
                            selectedLabelColor = palette.primaryButtonText,
                            containerColor = palette.cardAlt,
                            labelColor = palette.textPrimary
                        ),
                        modifier = Modifier.weight(1f).testTag("manual_mode_completed")
                    )
                }

                // Staff Selector (Admin chooses any barber; Staff sees themselves)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (userRole == UserRole.ADMIN) "İlgili Berber / Usta" else "Berber (Kendi Adınıza)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectableStaff.forEach { staff ->
                            val selected = staff.id == selectedStaffId
                            FilterChip(
                                selected = selected,
                                onClick = { selectedStaffId = staff.id },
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

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Müşteri Adı Soyadı *") },
                    placeholder = { Text("Örn: Murat Demir") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.cardAlt,
                        unfocusedContainerColor = palette.card,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("manual_customer_name_input")
                )

                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("Telefon (İsteğe Bağlı)") },
                    placeholder = { Text("05XX XXX XX XX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.cardAlt,
                        unfocusedContainerColor = palette.card,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("manual_customer_phone_input")
                )

                // Service chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Hizmet Seçin",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        services.forEach { svc ->
                            val selected = svc.id == selectedService.id
                            FilterChip(
                                selected = selected,
                                onClick = { selectedService = svc },
                                label = { Text("${svc.name} · ${svc.priceTl} ₺") },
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

                // Date chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Tarih",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableDays.forEach { day ->
                            val selected = day.dateIso == selectedDateIso
                            FilterChip(
                                selected = selected,
                                onClick = { selectedDateIso = day.dateIso },
                                label = { Text("${day.shortDayLabel} · ${day.dateLabel}") },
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

                // Time slot grid
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (markAsCompletedNow) "Saat (Hangi Saatte Tıraş Oldu)" else "Müsait Saat Seçin",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        slots.chunked(4).forEach { rowSlots ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowSlots.forEach { slot ->
                                    val taken = confirmedSlotsForDay.containsKey(slot)
                                    val blocked = blockedSlotsForDay.contains(slot)
                                    val past = !markAsCompletedNow && DateTimeUtils.isSlotPast(selectedDateIso, slot)
                                    val enabled = !taken && (!blocked || markAsCompletedNow) && !past
                                    val selected = selectedTimeSlot == slot

                                    Surface(
                                        onClick = { if (enabled) selectedTimeSlot = slot },
                                        shape = RoundedCornerShape(8.dp),
                                        color = when {
                                            selected -> palette.accent
                                            taken -> palette.danger.copy(alpha = 0.16f)
                                            blocked -> palette.accentSoft
                                            !enabled -> palette.cardAlt.copy(alpha = 0.45f)
                                            else -> palette.cardAlt
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                selected -> palette.accentBright
                                                taken -> palette.danger.copy(alpha = 0.45f)
                                                else -> palette.border
                                            }
                                        ),
                                        modifier = Modifier.weight(1f).height(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (taken) "$slot✕" else slot,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = when {
                                                    selected -> palette.primaryButtonText
                                                    taken -> palette.danger
                                                    !enabled -> palette.textSecondary.copy(alpha = 0.45f)
                                                    else -> palette.textPrimary
                                                }
                                            )
                                        }
                                    }
                                }
                                repeat(4 - rowSlots.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Not (İsteğe Bağlı)") },
                    placeholder = { Text("Telefonla aradı, fade kesim istedi...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.cardAlt,
                        unfocusedContainerColor = palette.card,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                val canSave = customerName.trim().length >= 3 &&
                    chosenStaff != null &&
                    selectedTimeSlot.isNotBlank()

                RaksPrimaryButton(
                    text = if (markAsCompletedNow) "Tıraş Kaydını Ekle" else "Randevuyu Oluştur",
                    enabled = canSave,
                    onClick = {
                        if (chosenStaff != null && selectedTimeSlot.isNotBlank()) {
                            onConfirm(
                                customerName,
                                customerPhone,
                                selectedService,
                                chosenStaff,
                                selectedDateIso,
                                selectedTimeSlot,
                                noteInput,
                                markAsCompletedNow
                            )
                        }
                    },
                    testTag = "confirm_manual_booking_button"
                )

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Vazgeç", color = palette.textSecondary)
                }
            }
        }
    }
}
