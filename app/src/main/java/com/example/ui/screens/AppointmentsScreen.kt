package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.ReminderOption
import com.example.data.remote.AppointmentModel
import com.example.data.remote.StaffModel
import com.example.data.remote.UserRole
import com.example.reminder.ReminderScheduler
import com.example.ui.components.RaksCard
import com.example.ui.components.RaksSecondaryButton
import com.example.ui.components.RaksTopHeader
import com.example.ui.components.StaffAvatar
import com.example.ui.theme.RaksDesign
import com.example.ui.viewmodel.AppointmentsFilter
import com.example.ui.viewmodel.UiState
import com.example.util.DateTimeUtils
import java.text.SimpleDateFormat
import java.util.Locale

private data class DateBadgeParts(
    val dayNumber: String,
    val monthShort: String,
    val weekdayShort: String
)

private fun parseDateBadgeParts(dateIso: String): DateBadgeParts {
    val trLocale = Locale("tr", "TR")
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso)
        if (parsed != null) {
            DateBadgeParts(
                dayNumber = SimpleDateFormat("dd", trLocale).format(parsed),
                monthShort = SimpleDateFormat("MMM", trLocale)
                    .format(parsed)
                    .replace(".", "")
                    .replaceFirstChar { it.titlecase(trLocale) },
                weekdayShort = SimpleDateFormat("EEE", trLocale)
                    .format(parsed)
                    .replace(".", "")
                    .replaceFirstChar { it.titlecase(trLocale) }
            )
        } else {
            DateBadgeParts(dayNumber = dateIso.takeLast(2), monthShort = "", weekdayShort = "")
        }
    }.getOrDefault(DateBadgeParts(dayNumber = dateIso.takeLast(2), monthShort = "", weekdayShort = ""))
}

@Composable
fun AppointmentsScreen(
    userRole: UserRole,
    currentUserId: String,
    currentStaffId: String?,
    showPrices: Boolean,
    loyaltyEnabled: Boolean,
    appointmentsUiState: UiState<List<AppointmentModel>>,
    filteredAppointments: List<AppointmentModel>,
    staffList: List<StaffModel>,
    remindersMap: Map<String, Int>,
    selectedFilter: AppointmentsFilter,
    searchQuery: String,
    canCancelAppointment: (AppointmentModel) -> Boolean,
    onFilterChange: (AppointmentsFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onCancelAppointment: (AppointmentModel) -> Unit,
    onUpdateStatus: (AppointmentModel, String) -> Unit,
    onUpdateReminder: (AppointmentModel, ReminderOption) -> Unit,
    onRebook: (AppointmentModel) -> Unit,
    onReviewAppointment: (AppointmentModel) -> Unit,
    onWhatsAppReminder: ((AppointmentModel) -> Unit)? = null,
    onOpenManualBooking: (() -> Unit)? = null,
    onOpenShopInfo: () -> Unit
) {
    val palette = RaksDesign.palette
    val context = LocalContext.current
    var pendingConfirmCancelId by remember { mutableStateOf<String?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { _ -> }
    )

    val visibleFilters = remember(userRole) {
        when (userRole) {
            UserRole.CUSTOMER -> listOf(
                AppointmentsFilter.BOOKED,
                AppointmentsFilter.ALL,
                AppointmentsFilter.CANCELLED
            )
            UserRole.STAFF, UserRole.ADMIN -> AppointmentsFilter.entries.toList()
        }
    }

    fun filterLabel(filter: AppointmentsFilter): String = when (userRole) {
        UserRole.CUSTOMER -> when (filter) {
            AppointmentsFilter.BOOKED -> "Yaklaşanlar"
            AppointmentsFilter.MINE -> "Benim"
            AppointmentsFilter.ALL -> "Tümü"
            AppointmentsFilter.CANCELLED -> "İptal Edilenler"
        }
        UserRole.STAFF -> when (filter) {
            AppointmentsFilter.BOOKED -> "Ajandam (Aktif)"
            AppointmentsFilter.MINE -> "Kendi Aldıklarım"
            AppointmentsFilter.ALL -> "Tüm Dükkan"
            AppointmentsFilter.CANCELLED -> "İptaller"
        }
        UserRole.ADMIN -> filter.label
    }

    Column(modifier = Modifier.fillMaxSize()) {
        RaksTopHeader(
            title = when (userRole) {
                UserRole.ADMIN -> "Tüm Randevular"
                UserRole.STAFF -> "Personel Ajandası"
                UserRole.CUSTOMER -> "Randevularım"
            },
            onInfoClick = onOpenShopInfo
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if ((userRole == UserRole.ADMIN || userRole == UserRole.STAFF) && onOpenManualBooking != null) {
                Button(
                    onClick = onOpenManualBooking,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.primaryButtonText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag("appointments_add_manual_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = "Manuel Müşteri Ekle",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (userRole == UserRole.STAFF) {
                            "Manuel / Telefon Müşterisi Ekle (Kendi Adıma)"
                        } else {
                            "Manuel / Telefon Müşterisi Ekle"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visibleFilters.forEach { filter ->
                    val selected = selectedFilter == filter
                    val pillShape = RoundedCornerShape(50)
                    Surface(
                        shape = pillShape,
                        color = if (selected) Color.Transparent else palette.card,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) palette.accentBright else palette.border
                        ),
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clip(pillShape)
                            .clickable { onFilterChange(filter) }
                            .testTag("filter_${filter.name}")
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (selected) {
                                        Modifier.background(
                                            Brush.horizontalGradient(
                                                listOf(palette.accentBright, palette.accent)
                                            )
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = filterLabel(filter),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.primaryButtonText else palette.textPrimary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        if (userRole == UserRole.CUSTOMER) "Berber veya hizmet ara..."
                        else "Ad soyad, berber veya hizmet ara..."
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Ara",
                        tint = palette.accentBright
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.cardAlt,
                    unfocusedContainerColor = palette.card,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("appointments_search_input")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (appointmentsUiState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = palette.accent)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RaksCard(borderColor = palette.danger) {
                        Text(
                            text = "Randevular yüklenemedi",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.danger
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = appointmentsUiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (filteredAppointments.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EventAvailable,
                                contentDescription = "Randevu yok",
                                tint = palette.accent.copy(alpha = 0.7f),
                                modifier = Modifier.size(54.dp)
                            )
                            Text(
                                text = if (userRole == UserRole.CUSTOMER) {
                                    "Henüz kayıtlı randevunuz yok."
                                } else {
                                    "Bu filtrede randevu bulunamadı."
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (userRole == UserRole.CUSTOMER) {
                                    "Yeni randevu oluşturduğunuzda kendi randevularınızı burada görebilir, yönetebilir ve iptal edebilirsiniz."
                                } else {
                                    "Seçilen filtrede veya arama sonucunda gösterilecek randevu bulunmuyor."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredAppointments, key = { it.id }) { appt ->
                            val isCancelled = appt.status == AppointmentModel.STATUS_CANCELLED
                            val isCompleted = appt.status == AppointmentModel.STATUS_COMPLETED
                            val isNoShow = appt.status == AppointmentModel.STATUS_NO_SHOW
                            val isConfirmed = appt.status == AppointmentModel.STATUS_CONFIRMED
                            val staffObj = staffList.firstOrNull { it.id == appt.staffId }
                            val withinOneHour = DateTimeUtils.isWithinOneHour(appt.startEpochMillis)
                            val isPast = appt.startEpochMillis <= nowMillis
                            val isConfirmingCancel = pendingConfirmCancelId == appt.id
                            val canCancel = isConfirmed && canCancelAppointment(appt)
                            val canManageStatus = isConfirmed && (
                                userRole == UserRole.ADMIN ||
                                    (userRole == UserRole.STAFF && currentStaffId != null && appt.staffId == currentStaffId)
                                )
                            val isOwner = appt.userId == currentUserId
                            val reminderMinutes = remindersMap[appt.id]
                            val dateParts = remember(appt.dateIso) { parseDateBadgeParts(appt.dateIso) }

                            var reminderMenuExpanded by remember { mutableStateOf(false) }

                            RaksCard(
                                modifier = Modifier
                                    .alpha(if (isCancelled || isNoShow) 0.78f else 1f)
                                    .testTag("appointment_card_${appt.id}"),
                                borderColor = if (isConfirmingCancel) palette.danger else palette.border
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(62.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(palette.heroCard)
                                            .border(
                                                1.dp,
                                                if (isCancelled || isNoShow) palette.danger.copy(alpha = 0.45f)
                                                else palette.accent.copy(alpha = 0.55f),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = dateParts.dayNumber,
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontSize = 21.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = palette.textPrimary
                                            )
                                            if (dateParts.monthShort.isNotEmpty()) {
                                                Text(
                                                    text = dateParts.monthShort,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = palette.accentBright
                                                )
                                            }
                                            if (dateParts.weekdayShort.isNotEmpty()) {
                                                Text(
                                                    text = dateParts.weekdayShort,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Saat: ${appt.timeSlot}",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = palette.textPrimary
                                            )
                                            val (statusText, statusBg, statusFg) = when {
                                                isCancelled -> Triple("İptal edildi", palette.dangerSoft, palette.danger)
                                                isNoShow -> Triple("Gelmedi", palette.dangerSoft, palette.danger)
                                                isCompleted -> Triple("Tamamlandı", palette.successSoft, palette.success)
                                                isPast && userRole != UserRole.CUSTOMER -> Triple("Süresi Geçti", palette.accentSoft, palette.accent)
                                                isPast -> Triple("Tamamlandı", palette.accentSoft, palette.accent)
                                                else -> Triple("Onaylandı", palette.successSoft, palette.success)
                                            }
                                            Surface(
                                                color = statusBg,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = statusText,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = statusFg,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = appt.serviceName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.accentBright,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (showPrices && appt.priceTl > 0L) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = palette.accentSoft
                                                ) {
                                                    Text(
                                                        text = "${appt.priceTl} ₺",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = palette.accentBright,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Person,
                                                contentDescription = "Müşteri adı",
                                                tint = palette.accent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = appt.customerName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (appt.bookingSource == AppointmentModel.SOURCE_MANUAL) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = palette.accentSoft
                                                ) {
                                                    Text(
                                                        text = "Manuel",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.accentBright,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        if (userRole != UserRole.CUSTOMER && !appt.customerPhone.isNullOrBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Phone,
                                                    contentDescription = "Telefon",
                                                    tint = palette.textSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = appt.customerPhone,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            StaffAvatar(
                                                name = appt.staffName,
                                                photoBase64 = staffObj?.photoBase64,
                                                size = 22.dp
                                            )
                                            Text(
                                                text = appt.staffName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }
                                }

                                if (loyaltyEnabled && (appt.loyaltyRewardUsed || appt.loyaltyPointsAwarded > 0L)) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        color = palette.accentSoft,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CardGiftcard,
                                                contentDescription = "Sadakat",
                                                tint = palette.accentBright,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (appt.loyaltyRewardUsed) {
                                                    "Ödül kullanıldı: ${appt.loyaltyRewardTitle ?: "Sadakat Ödülü"}"
                                                } else {
                                                    "+${appt.loyaltyPointsAwarded} Sadakat Puanı"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.accentBright
                                            )
                                        }
                                    }
                                }

                                if (!appt.note.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Not: ${appt.note}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary
                                    )
                                }

                                // Staff / Admin attendance status actions
                                if (canManageStatus) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onUpdateStatus(appt, AppointmentModel.STATUS_COMPLETED) },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, palette.success.copy(alpha = 0.6f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 42.dp)
                                                .testTag("complete_appt_${appt.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = "Tamamlandı",
                                                tint = palette.success,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Tamamlandı",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.success
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onUpdateStatus(appt, AppointmentModel.STATUS_NO_SHOW) },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 42.dp)
                                                .testTag("noshow_appt_${appt.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PersonOff,
                                                contentDescription = "Gelmedi",
                                                tint = palette.danger,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Gelmedi",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.danger
                                            )
                                        }
                                    }
                                }

                                if (isConfirmed && !isPast && (isOwner || userRole == UserRole.ADMIN)) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        color = palette.border
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box {
                                            val reminderOpt = ReminderOption.fromMinutes(reminderMinutes)
                                            Surface(
                                                onClick = { reminderMenuExpanded = true },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (reminderMinutes != null) palette.accentSoft else Color.Transparent,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (reminderMinutes != null) palette.accent else palette.border
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("reminder_button_${appt.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (reminderMinutes != null) {
                                                            Icons.Outlined.NotificationsActive
                                                        } else {
                                                            Icons.Outlined.NotificationsOff
                                                        },
                                                        contentDescription = "Hatırlatıcı",
                                                        tint = if (reminderMinutes != null) palette.accent else palette.textSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = if (reminderMinutes != null) {
                                                            "Hatırlatıcı: ${reminderOpt.label}"
                                                        } else {
                                                            "Hatırlatıcı Ekle"
                                                        },
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = palette.textPrimary
                                                    )
                                                }
                                            }

                                            DropdownMenu(
                                                expanded = reminderMenuExpanded,
                                                onDismissRequest = { reminderMenuExpanded = false }
                                            ) {
                                                ReminderOption.entries.forEach { opt ->
                                                    DropdownMenuItem(
                                                        text = { Text(opt.label) },
                                                        onClick = {
                                                            reminderMenuExpanded = false
                                                            if (opt != ReminderOption.NONE &&
                                                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                                            ) {
                                                                val granted = ContextCompat.checkSelfPermission(
                                                                    context,
                                                                    Manifest.permission.POST_NOTIFICATIONS
                                                                ) == PackageManager.PERMISSION_GRANTED
                                                                if (!granted) {
                                                                    notificationPermissionLauncher.launch(
                                                                        Manifest.permission.POST_NOTIFICATIONS
                                                                    )
                                                                }
                                                            }
                                                            onUpdateReminder(appt, opt)
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (userRole != UserRole.CUSTOMER && onWhatsAppReminder != null) {
                                                IconButton(
                                                    onClick = { onWhatsAppReminder(appt) },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("whatsapp_reminder_${appt.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Chat,
                                                        contentDescription = "WhatsApp Hatırlatma",
                                                        tint = palette.success
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    val intent = ReminderScheduler.buildCalendarInsertIntent(appt)
                                                    runCatching { context.startActivity(intent) }
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("calendar_export_${appt.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CalendarMonth,
                                                    contentDescription = "Takvime Ekle",
                                                    tint = palette.accent
                                                )
                                            }
                                        }
                                    }

                                    if (canCancel) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        if (withinOneHour && userRole != UserRole.ADMIN) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                RaksSecondaryButton(
                                                    text = "İptal edilemez",
                                                    onClick = {},
                                                    enabled = false,
                                                    borderColor = palette.border,
                                                    textColor = palette.textSecondary
                                                )
                                                Text(
                                                    text = "1 saatten az kaldı.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textSecondary
                                                )
                                            }
                                        } else if (isConfirmingCancel) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    text = "Randevu iptal edilsin mi?",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    color = palette.textPrimary
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    RaksSecondaryButton(
                                                        text = "Vazgeç",
                                                        onClick = { pendingConfirmCancelId = null },
                                                        modifier = Modifier.weight(1f),
                                                        testTag = "cancel_abort_${appt.id}"
                                                    )
                                                    Button(
                                                        onClick = {
                                                            pendingConfirmCancelId = null
                                                            onCancelAppointment(appt)
                                                        },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = palette.danger,
                                                            contentColor = if (palette.isDark) Color(0xFF1A0909) else Color.White
                                                        ),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("cancel_confirm_${appt.id}")
                                                    ) {
                                                        Text("İptal et")
                                                    }
                                                }
                                            }
                                        } else {
                                            RaksSecondaryButton(
                                                text = "Randevuyu iptal et",
                                                onClick = { pendingConfirmCancelId = appt.id },
                                                borderColor = palette.danger,
                                                textColor = palette.danger,
                                                modifier = Modifier.fillMaxWidth(),
                                                testTag = "cancel_request_${appt.id}"
                                            )
                                        }
                                    }
                                } else if (!isConfirmed || isPast) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        RaksSecondaryButton(
                                            text = "Tekrar Al",
                                            onClick = { onRebook(appt) },
                                            borderColor = palette.accent,
                                            textColor = palette.accent,
                                            modifier = Modifier.weight(1f),
                                            testTag = "rebook_${appt.id}"
                                        )
                                        if (!isCancelled && !isNoShow) {
                                            RaksSecondaryButton(
                                                text = "Yorum Yap",
                                                onClick = { onReviewAppointment(appt) },
                                                borderColor = palette.accentBright,
                                                textColor = palette.accentBright,
                                                modifier = Modifier.weight(1f),
                                                testTag = "review_appt_${appt.id}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}
