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
import androidx.compose.material.icons.outlined.ContentCut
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.AppointmentModel
import com.example.data.remote.StaffModel
import com.example.ui.theme.RaksDesign
import com.example.util.DateTimeUtils

@Composable
fun AdminAnalyticsSummarySection(
    allAppointments: List<AppointmentModel>,
    staffList: List<StaffModel>,
    showPrices: Boolean = true,
    openTime: String? = "09:00",
    closeTime: String? = "23:00",
    adminEmails: List<String> = emptyList(),
    onAddManualBooking: (staffId: String?, dateIso: String?, timeSlot: String?) -> Unit = { _, _, _ -> },
    onMarkCompleted: (AppointmentModel) -> Unit = {}
) {
    val palette = RaksDesign.palette
    val todayIso = remember { DateTimeUtils.todayIso() }
    val currentMonth = remember { DateTimeUtils.currentMonthPrefix() }

    var showFullLedger by remember { mutableStateOf(false) }
    var ledgerInitialTab by remember { mutableStateOf(LedgerTab.CALENDAR) }
    var ledgerInitialStaffId by remember { mutableStateOf<String?>(null) }

    val activeOrDone = remember(allAppointments) {
        allAppointments.filter {
            it.status == AppointmentModel.STATUS_CONFIRMED || it.status == AppointmentModel.STATUS_COMPLETED
        }
    }
    val todayAppts = remember(activeOrDone, todayIso) {
        activeOrDone.filter { it.dateIso == todayIso }.sortedBy { it.timeSlot }
    }
    val monthAppts = remember(activeOrDone, currentMonth) {
        activeOrDone.filter { it.dateIso.startsWith(currentMonth) }
    }
    val todayRev = remember(todayAppts) {
        todayAppts.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    }
    val monthRev = remember(monthAppts) {
        monthAppts.filter { !it.loyaltyRewardUsed }.sumOf { it.priceTl }
    }
    val barberSummaries = remember(staffList, activeOrDone, todayIso, currentMonth, adminEmails) {
        buildLedgerBarberSummaries(
            staffList = staffList,
            activeOrDoneAppointments = activeOrDone,
            todayIso = todayIso,
            selectedDateIso = todayIso,
            monthPrefix = currentMonth,
            adminEmails = adminEmails
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RaksSectionLabel(
            text = if (showPrices) "Dükkan Performans, Tıraş Defteri & Ciro" else "Dükkan Performans & Tıraş Defteri"
        )
        RaksCard(contentPadding = PaddingValues(14.dp)) {
            RaksPrimaryButton(
                text = "Manuel / Telefon Müşterisi Ekle",
                leadingIcon = Icons.Outlined.PersonAdd,
                onClick = { onAddManualBooking(null, todayIso, null) },
                testTag = "admin_add_manual_booking_button"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Today & Monthly KPI Row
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
                        label = "Bugün Ciro",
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
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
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
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "${DateTimeUtils.formatMonthYearLabel(currentMonth)} Cirosu",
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

            // Primary Full-Screen Ledger Window Launch Button
            Surface(
                onClick = {
                    ledgerInitialTab = LedgerTab.CALENDAR
                    ledgerInitialStaffId = null
                    showFullLedger = true
                },
                shape = RoundedCornerShape(14.dp),
                color = palette.accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_full_ledger_button")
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
                                text = "Tam Pencere Takvim & Tıraş Defteri",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.primaryButtonText
                            )
                            Text(
                                text = "Gün seç, saat saat müşteri & berber listesini gör",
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

            // Quick Tab Shortcuts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        ledgerInitialTab = LedgerTab.MONTHLY
                        ledgerInitialStaffId = null
                        showFullLedger = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = palette.cardAlt,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.weight(1f).testTag("open_ledger_monthly_shortcut")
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
                        Spacer(modifier = Modifier.size(5.dp))
                        Text(
                            text = "Aylık Rapor",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = {
                        ledgerInitialTab = LedgerTab.BARBERS
                        ledgerInitialStaffId = null
                        showFullLedger = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = palette.cardAlt,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.weight(1f).testTag("open_ledger_barbers_shortcut")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCut,
                            contentDescription = null,
                            tint = palette.accentBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(5.dp))
                        Text(
                            text = "Berberler (Yönetici)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Compact Today Preview & Barber Strip
            if (barberSummaries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = palette.border)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Bugün Kadro Özeti (Detay için berbere dokunun)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    barberSummaries.forEach { b ->
                        Surface(
                            onClick = {
                                ledgerInitialTab = LedgerTab.CALENDAR
                                ledgerInitialStaffId = b.staffId
                                showFullLedger = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = palette.cardAlt,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (b.isAdminBarber) "👑 ${b.staffName}" else b.staffName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (showPrices) {
                                        "Bugün: ${b.todayCount} (${b.todayRevenueTl} ₺) · Ay: ${b.monthCount} ›"
                                    } else {
                                        "Bugün: ${b.todayCount} kişi · Ay: ${b.monthCount} ›"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accentBright
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFullLedger) {
        FullScreenPerformanceLedgerDialog(
            allAppointments = allAppointments,
            staffList = staffList,
            showPrices = showPrices,
            openTime = openTime,
            closeTime = closeTime,
            adminEmails = adminEmails,
            forcedStaffId = null,
            initialTab = ledgerInitialTab,
            initialDateIso = todayIso,
            initialStaffFilterId = ledgerInitialStaffId,
            onAddManualBooking = onAddManualBooking,
            onMarkCompleted = onMarkCompleted,
            onDismiss = { showFullLedger = false }
        )
    }
}
