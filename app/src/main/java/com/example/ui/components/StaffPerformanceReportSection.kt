package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.AppointmentModel
import com.example.data.remote.StaffModel
import com.example.ui.theme.RaksDesign
import com.example.util.DateTimeUtils

@Composable
fun StaffPerformanceReportSection(
    staff: StaffModel,
    allAppointments: List<AppointmentModel>,
    showPrices: Boolean = true,
    openTime: String? = "09:00",
    closeTime: String? = "23:00",
    onAddManualCustomer: (staffId: String?, dateIso: String?, timeSlot: String?) -> Unit,
    onMarkCompleted: (AppointmentModel) -> Unit
) {
    val palette = RaksDesign.palette
    val todayIso = remember { DateTimeUtils.todayIso() }
    val currentMonth = remember { DateTimeUtils.currentMonthPrefix() }

    var showFullLedger by remember { mutableStateOf(false) }
    var ledgerInitialTab by remember { mutableStateOf(LedgerTab.CALENDAR) }

    val myActiveOrDone = remember(allAppointments, staff.id) {
        allAppointments.filter {
            it.staffId == staff.id &&
                (it.status == AppointmentModel.STATUS_COMPLETED || it.status == AppointmentModel.STATUS_CONFIRMED)
        }
    }
    val todayAppts = remember(myActiveOrDone, todayIso) {
        myActiveOrDone.filter { it.dateIso == todayIso }.sortedBy { it.timeSlot }
    }
    val monthAppts = remember(myActiveOrDone, currentMonth) {
        myActiveOrDone.filter { it.dateIso.startsWith(currentMonth) }
    }
    val todayRev = remember(todayAppts) {
        todayAppts.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    }
    val monthRev = remember(monthAppts) {
        monthAppts.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RaksSectionLabel(text = "Performansım & Tıraş Defterim")
        RaksCard(contentPadding = PaddingValues(14.dp)) {
            RaksPrimaryButton(
                text = "Manuel / Telefon Müşterisi Ekle (Kendi Adıma)",
                leadingIcon = Icons.Outlined.PersonAdd,
                onClick = { onAddManualCustomer(staff.id, todayIso, null) },
                testTag = "staff_add_manual_booking_button"
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LedgerStatBox(
                    label = "Bugün Toplam",
                    value = "${todayAppts.size} kişi",
                    accent = palette.accentBright,
                    modifier = Modifier.weight(1f)
                )
                LedgerStatBox(
                    label = "Bu Ay Toplam",
                    value = "${monthAppts.size} kişi",
                    accent = palette.success,
                    modifier = Modifier.weight(1f)
                )
                if (showPrices) {
                    LedgerStatBox(
                        label = "Bugün Kazanç",
                        value = "$todayRev ₺",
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
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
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
                                text = "${DateTimeUtils.formatMonthYearLabel(currentMonth)} Kazancım",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                        }
                        Text(
                            text = "$monthRev ₺",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.accentBright
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                onClick = {
                    ledgerInitialTab = LedgerTab.CALENDAR
                    showFullLedger = true
                },
                shape = RoundedCornerShape(14.dp),
                color = palette.accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("staff_open_full_ledger_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = palette.primaryButtonText,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Tam Pencere Takvim & Tıraş Defterim",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.primaryButtonText
                            )
                            Text(
                                text = "Saat saat müşteri listemi ve geçmiş günleri gör",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primaryButtonText.copy(alpha = 0.85f)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = "Tam pencere aç",
                        tint = palette.primaryButtonText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                onClick = {
                    ledgerInitialTab = LedgerTab.MONTHLY
                    showFullLedger = true
                },
                shape = RoundedCornerShape(10.dp),
                color = palette.cardAlt,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BarChart,
                        contentDescription = null,
                        tint = palette.accentBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "Aylık Performans Raporumu Aç",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }
            }

            if (todayAppts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = palette.border)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Bugünün Tıraşları (${todayAppts.size} kişi)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.accentBright
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    todayAppts.take(4).forEach { appt ->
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

    if (showFullLedger) {
        FullScreenPerformanceLedgerDialog(
            allAppointments = allAppointments,
            staffList = listOf(staff),
            showPrices = showPrices,
            openTime = openTime,
            closeTime = closeTime,
            adminEmails = emptyList(),
            forcedStaffId = staff.id,
            initialTab = ledgerInitialTab,
            initialDateIso = todayIso,
            initialStaffFilterId = staff.id,
            onAddManualBooking = onAddManualCustomer,
            onMarkCompleted = onMarkCompleted,
            onDismiss = { showFullLedger = false }
        )
    }
}
