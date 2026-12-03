package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.BarberCatalog
import com.example.data.model.ServiceItem
import com.example.data.remote.AppointmentModel
import com.example.data.remote.BarberBlockModel
import com.example.data.remote.ShopSettingsModel
import com.example.data.remote.StaffModel
import com.example.data.remote.UserRole
import com.example.ui.components.AdminAnalyticsSummarySection
import com.example.ui.components.AdminLoyaltyProgramSection
import com.example.ui.components.AdminServicesAndPricingSection
import com.example.ui.components.ManualBookingDialog
import com.example.ui.components.RaksCard
import com.example.ui.components.RaksPrimaryButton
import com.example.ui.components.RaksSecondaryButton
import com.example.ui.components.RaksSectionLabel
import com.example.ui.components.RaksTopHeader
import com.example.ui.components.StaffAvatar
import com.example.ui.components.StaffPerformanceReportSection
import com.example.ui.components.WorkSchedulePickerDialog
import com.example.ui.theme.RaksDesign
import com.example.ui.viewmodel.UiState
import com.example.util.DateTimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffScreen(
    userRole: UserRole,
    staffUiState: UiState<List<StaffModel>>,
    staffList: List<StaffModel>,
    services: List<ServiceItem>,
    currentStaffProfile: StaffModel?,
    favoriteStaffId: String?,
    allAppointments: List<AppointmentModel>,
    barberBlocks: List<BarberBlockModel>,
    shopSettings: ShopSettingsModel?,
    currentUserEmail: String,
    onAddStaff: (name: String, role: String, hours: String, photoUri: Uri?, email: String?, isOwnerAdmin: Boolean) -> Unit,
    onUpdateStaffPhoto: (StaffModel, Uri) -> Unit,
    onUpdateStaffHours: (StaffModel, String) -> Unit,
    onUpdateStaffDetails: (StaffModel, String, String, String, String?, Boolean) -> Unit,
    onToggleStaffActive: (StaffModel) -> Unit,
    onRemoveStaff: (StaffModel, alsoRemoveAdminAccess: Boolean) -> Unit,
    onPromoteStaffToAdmin: (StaffModel) -> Unit = {},
    onDemoteAdminToStaff: (email: String) -> Unit = {},
    onAddCurrentAdminAsStaff: () -> Unit,
    onToggleBarberBreak: (staff: StaffModel, dateIso: String, timeSlot: String, existingBlock: BarberBlockModel?) -> Unit,
    onBlockStaffFullDay: (staff: StaffModel, dateIso: String) -> Unit,
    onUnblockStaffFullDay: (staff: StaffModel, dateIso: String) -> Unit,
    onAddAdminEmail: (email: String) -> Unit,
    onRemoveAdminEmail: (email: String, alsoRemoveFromStaff: Boolean) -> Unit,
    onUpdateShopHoursAndSettings: (openTime: String, closeTime: String, workingDays: String, shopAddress: String, announcement: String, shopOpen: Boolean) -> Unit,
    onTogglePriceVisibility: (Boolean) -> Unit,
    onAddService: (name: String, subtitle: String, durationMinutes: Int, priceTl: Int) -> Unit,
    onUpdateService: (serviceId: String, name: String, subtitle: String, durationMinutes: Int, priceTl: Int, active: Boolean) -> Unit,
    onDeleteService: (serviceId: String) -> Unit,
    onUpdateLoyaltySettings: (enabled: Boolean, pointsPerVisit: Long, targetPoints: Long, rewardTitle: String, rewardNote: String) -> Unit,
    onUpdateDownloadLinks: (pageUrl: String, apkUrl: String, iosUrl: String, latestVersionCode: Long, latestVersionName: String, updateNotes: String) -> Unit,
    onCreateManualBooking: (customerName: String, customerPhone: String, service: ServiceItem, staff: StaffModel, dateIso: String, timeSlot: String, note: String, markAsCompletedNow: Boolean, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onMarkAppointmentCompleted: (AppointmentModel) -> Unit = {},
    onToggleFavoriteStaff: (StaffModel) -> Unit,
    onSelectStaffAndBook: (StaffModel) -> Unit,
    onOpenShopInfo: () -> Unit,
    showBack: Boolean = true,
    onBack: () -> Unit = {}
) {
    val palette = RaksDesign.palette
    val todayIso = DateTimeUtils.todayIso()
    val upcomingDays = remember { DateTimeUtils.upcomingDays(7) }

    // Admin state
    var openTimeInput by remember { mutableStateOf(shopSettings?.openTime ?: "09:00") }
    var closeTimeInput by remember { mutableStateOf(shopSettings?.closeTime ?: "23:00") }
    var workingDaysInput by remember { mutableStateOf(shopSettings?.workingDays ?: "Her Gün") }
    var shopAddressInput by remember {
        mutableStateOf(shopSettings?.shopAddress?.ifBlank { BarberCatalog.SHOP_ADDRESS } ?: BarberCatalog.SHOP_ADDRESS)
    }
    var announcementInput by remember { mutableStateOf(shopSettings?.announcement.orEmpty()) }
    var shopOpenInput by remember { mutableStateOf(shopSettings?.shopOpen ?: true) }
    var newAdminEmailInput by remember { mutableStateOf("") }
    var downloadPageUrlInput by remember { mutableStateOf(shopSettings?.downloadPageUrl.orEmpty()) }
    var apkDownloadUrlInput by remember { mutableStateOf(shopSettings?.apkDownloadUrl.orEmpty()) }
    var iosDownloadUrlInput by remember { mutableStateOf(shopSettings?.iosDownloadUrl.orEmpty()) }
    var latestVersionCodeInput by remember {
        mutableStateOf(
            (shopSettings?.latestVersionCode ?: BuildConfig.VERSION_CODE.toLong()).toString()
        )
    }
    var latestVersionNameInput by remember {
        mutableStateOf(
            shopSettings?.latestVersionName?.ifBlank { BuildConfig.VERSION_NAME } ?: BuildConfig.VERSION_NAME
        )
    }
    var updateNotesInput by remember { mutableStateOf(shopSettings?.updateNotes.orEmpty()) }

    // New staff form state
    var newName by remember { mutableStateOf("") }
    var newRole by remember { mutableStateOf("") }
    var newHours by remember { mutableStateOf("Her Gün · 09:00 - 23:00") }
    var newStaffEmail by remember { mutableStateOf("") }
    var newStaffIsAdmin by remember { mutableStateOf(false) }
    var pendingNewStaffPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var editingPhotoForStaffId by remember { mutableStateOf<String?>(null) }

    // Staff self-service state
    var myWorkingHoursInput by remember {
        mutableStateOf(currentStaffProfile?.workingHours ?: "Her Gün · 09:00 - 23:00")
    }
    var selectedLeaveDateIso by remember { mutableStateOf(todayIso) }

    // Visual schedule pickers & Admin sheets/dialogs
    var showShopHoursPicker by remember { mutableStateOf(false) }
    var showMySchedulePicker by remember { mutableStateOf(false) }
    var showNewStaffSchedulePicker by remember { mutableStateOf(false) }
    var showManualBookingDialog by remember { mutableStateOf(false) }
    var editingScheduleForStaff by remember { mutableStateOf<StaffModel?>(null) }
    var editingDetailsForStaff by remember { mutableStateOf<StaffModel?>(null) }
    var managingLeaveForStaff by remember { mutableStateOf<StaffModel?>(null) }
    var pendingRemoveAdminEmail by remember { mutableStateOf<String?>(null) }
    var pendingDemoteAdminEmail by remember { mutableStateOf<String?>(null) }
    var pendingPromoteStaff by remember { mutableStateOf<StaffModel?>(null) }
    var pendingRemoveStaff by remember { mutableStateOf<StaffModel?>(null) }

    LaunchedEffect(
        shopSettings?.announcement,
        shopSettings?.shopOpen,
        shopSettings?.shopAddress,
        shopSettings?.openTime,
        shopSettings?.closeTime,
        shopSettings?.workingDays,
        shopSettings?.downloadPageUrl,
        shopSettings?.apkDownloadUrl,
        shopSettings?.iosDownloadUrl,
        shopSettings?.latestVersionCode,
        shopSettings?.latestVersionName,
        shopSettings?.updateNotes
    ) {
        if (shopSettings != null) {
            announcementInput = shopSettings.announcement
            shopOpenInput = shopSettings.shopOpen
            shopAddressInput = shopSettings.shopAddress.ifBlank { BarberCatalog.SHOP_ADDRESS }
            openTimeInput = shopSettings.openTime
            closeTimeInput = shopSettings.closeTime
            workingDaysInput = shopSettings.workingDays.ifBlank { "Her Gün" }
            downloadPageUrlInput = shopSettings.downloadPageUrl
            apkDownloadUrlInput = shopSettings.apkDownloadUrl
            iosDownloadUrlInput = shopSettings.iosDownloadUrl
            latestVersionCodeInput = shopSettings.latestVersionCode.toString()
            latestVersionNameInput = shopSettings.latestVersionName
            updateNotesInput = shopSettings.updateNotes
        }
    }

    LaunchedEffect(currentStaffProfile?.workingHours) {
        if (currentStaffProfile != null) {
            myWorkingHoursInput = currentStaffProfile.workingHours
        }
    }

    val newStaffPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) pendingNewStaffPhotoUri = uri }
    )

    val existingStaffPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            val targetId = editingPhotoForStaffId
            editingPhotoForStaffId = null
            val targetStaff = staffList.firstOrNull { it.id == targetId }
            if (uri != null && targetStaff != null) {
                onUpdateStaffPhoto(targetStaff, uri)
            }
        }
    )

    val switchThumbColor = if (palette.isDark) Color(0xFF0A140E) else Color.White

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp)
    ) {
        RaksTopHeader(
            title = when (userRole) {
                UserRole.ADMIN -> "Yönetici Paneli"
                UserRole.STAFF -> "Personel Paneli"
                UserRole.CUSTOMER -> "Berberlerimiz"
            },
            showBack = showBack,
            onBackClick = onBack,
            onInfoClick = onOpenShopInfo
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Role Identification Badge
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when (userRole) {
                    UserRole.ADMIN -> palette.accent.copy(alpha = 0.15f)
                    UserRole.STAFF -> palette.cardAlt
                    UserRole.CUSTOMER -> palette.card
                },
                border = BorderStroke(
                    1.dp,
                    if (userRole == UserRole.ADMIN) palette.accent else palette.border
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = when (userRole) {
                            UserRole.ADMIN -> Icons.Outlined.AdminPanelSettings
                            UserRole.STAFF -> Icons.Outlined.Badge
                            UserRole.CUSTOMER -> Icons.Outlined.Person
                        },
                        contentDescription = null,
                        tint = if (userRole == UserRole.ADMIN) palette.accent else palette.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userRole.badge,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (userRole == UserRole.ADMIN) palette.accent else palette.textPrimary
                        )
                        Text(
                            text = when (userRole) {
                                UserRole.ADMIN -> "Aktif Hesap: $currentUserEmail (Tam Yetkili)"
                                UserRole.STAFF -> "Aktif Personel: ${currentStaffProfile?.name ?: currentUserEmail}"
                                UserRole.CUSTOMER -> "Raks Berber Misafir Hesabı"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            // ==============================================================
            // 1. ADMIN EXCLUSIVE: DÜKKAN SAATLERİ & AÇILIŞ/KAPANIŞ AYARLARI
            // ==============================================================
            if (userRole == UserRole.ADMIN) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RaksSectionLabel(text = "Dükkan Adresi, Çalışma Saatleri & Durumu")
                    RaksCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dükkan Randevuya Açık",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (shopOpenInput) "Müşteriler randevu alabilir." else "Randevu alma geçici olarak durduruldu.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = shopOpenInput,
                                onCheckedChange = { shopOpenInput = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = switchThumbColor,
                                    checkedTrackColor = palette.success
                                ),
                                modifier = Modifier.testTag("shop_open_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            onClick = { showShopHoursPicker = true },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardAlt,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_hours_picker_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = "Açılış ve kapanış saati seç",
                                        tint = palette.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Çalışma Günleri & Saatleri",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                        Text(
                                            text = "$workingDaysInput · $openTimeInput - $closeTimeInput",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                    }
                                }
                                Text(
                                    text = "Panelden Seç",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accent
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = shopAddressInput,
                            onValueChange = { shopAddressInput = it },
                            label = { Text("Dükkan Adresi") },
                            placeholder = { Text("Örn: Merkez Mah. Atatürk Cad. No: 24") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = palette.accent
                                )
                            },
                            maxLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.cardAlt,
                                unfocusedContainerColor = palette.card,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("shop_address_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = announcementInput,
                            onValueChange = { announcementInput = it },
                            label = { Text("Dükkan Duyurusu") },
                            placeholder = { Text("Örn: Bayram haftası gece 01:00'e kadar açığız.") },
                            maxLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.cardAlt,
                                unfocusedContainerColor = palette.card,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("shop_announcement_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        RaksPrimaryButton(
                            text = "Adres, Gün, Saat & Ayarları Kaydet",
                            onClick = {
                                onUpdateShopHoursAndSettings(
                                    openTimeInput,
                                    closeTimeInput,
                                    workingDaysInput,
                                    shopAddressInput,
                                    announcementInput,
                                    shopOpenInput
                                )
                            },
                            testTag = "save_shop_settings_button"
                        )
                    }
                }

                // ==============================================================
                // 2. ADMIN EXCLUSIVE: YÖNETİCİ GMAIL YETKİLENDİRME & ROL ÇEVİRME
                // ==============================================================
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RaksSectionLabel(text = "Yönetici Gmail Hesapları")
                    RaksCard(contentPadding = PaddingValues(14.dp)) {
                        val adminEmails = shopSettings?.adminEmails
                            ?.map { it.trim().lowercase() }
                            ?.filter { it.isNotEmpty() }
                            ?.ifEmpty { null }
                            ?: listOf(
                                "gameboxsiyahmaske@gmail.com",
                                "sinasitokerr.is@gmail.com"
                            )

                        Text(
                            text = "Yöneticiler başka bir yöneticiyi silebilir (normal kullanıcıya döner) veya doğrudan personele çevirebilir. En az 1 yönetici hesabı aktif kalmalıdır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        adminEmails.forEach { email ->
                            val isCurrentAccount = email.equals(currentUserEmail.trim(), ignoreCase = true)
                            val matchingStaff = staffList.firstOrNull {
                                it.email?.trim()?.lowercase() == email
                            }
                            val canModify = adminEmails.size > 1

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.cardAlt,
                                border = BorderStroke(
                                    1.dp,
                                    if (isCurrentAccount) palette.accent.copy(alpha = 0.6f) else palette.border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                                imageVector = Icons.Outlined.Security,
                                                contentDescription = null,
                                                tint = if (isCurrentAccount) palette.accent else palette.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = email,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.textPrimary
                                                )
                                                val roleSubtitle = buildString {
                                                    append(if (isCurrentAccount) "Aktif Yönetici (Siz)" else "Yönetici")
                                                    if (matchingStaff != null) {
                                                        append(" · Berber: ${matchingStaff.name}")
                                                    }
                                                }
                                                Text(
                                                    text = roleSubtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isCurrentAccount) palette.accent else palette.textSecondary
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                if (canModify) {
                                                    pendingDemoteAdminEmail = email
                                                }
                                            },
                                            enabled = canModify,
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (canModify) palette.accentSoft else palette.card,
                                            border = BorderStroke(
                                                1.dp,
                                                if (canModify) palette.accent.copy(alpha = 0.55f) else palette.border
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("demote_admin_$email")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.SwapHoriz,
                                                    contentDescription = "Personele çevir",
                                                    tint = if (canModify) palette.accent else palette.textSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "Personele Çevir",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (canModify) palette.accent else palette.textSecondary
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = {
                                                if (canModify) {
                                                    pendingRemoveAdminEmail = email
                                                }
                                            },
                                            enabled = canModify,
                                            shape = RoundedCornerShape(8.dp),
                                            color = palette.card,
                                            border = BorderStroke(
                                                1.dp,
                                                if (canModify) palette.danger.copy(alpha = 0.65f) else palette.border
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("remove_admin_$email")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Delete,
                                                    contentDescription = "Yöneticiyi kaldır",
                                                    tint = if (canModify) palette.danger else palette.textSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "Kaldır",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (canModify) palette.danger else palette.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newAdminEmailInput,
                                onValueChange = { newAdminEmailInput = it },
                                label = { Text("Yeni Yönetici Gmail") },
                                placeholder = { Text("ornek@gmail.com") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Done
                                ),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.accent,
                                    unfocusedBorderColor = palette.border,
                                    focusedContainerColor = palette.cardAlt,
                                    unfocusedContainerColor = palette.card,
                                    focusedTextColor = palette.textPrimary,
                                    unfocusedTextColor = palette.textPrimary
                                ),
                                modifier = Modifier.weight(1f).testTag("new_admin_email_input")
                            )

                            RaksSecondaryButton(
                                text = "Ekle",
                                onClick = {
                                    if (newAdminEmailInput.isNotBlank()) {
                                        onAddAdminEmail(newAdminEmailInput)
                                        newAdminEmailInput = ""
                                    }
                                },
                                borderColor = palette.accent,
                                textColor = palette.accent,
                                testTag = "add_admin_button"
                            )
                        }
                    }
                }

                // ==============================================================
                // 2B. ADMIN EXCLUSIVE: UYGULAMA İNDİRME & QR LİNKLERİ
                // ==============================================================
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RaksSectionLabel(text = "Uygulama İndirme & QR Linkleri")
                    RaksCard(contentPadding = PaddingValues(14.dp)) {
                        Text(
                            text = "Hazırladığınız indirme sayfasını (ör. Vercel/Netlify/alan adınız) ve Android APK / iOS linklerini buradan tanımlayın; QR kod otomatik güncellenir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = downloadPageUrlInput,
                            onValueChange = { downloadPageUrlInput = it },
                            label = { Text("İndirme Sayfası Linki (QR Koda İşlenir)") },
                            placeholder = { Text("https://raksberber.com/indir") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.cardAlt,
                                unfocusedContainerColor = palette.card,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("download_page_url_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = apkDownloadUrlInput,
                            onValueChange = { apkDownloadUrlInput = it },
                            label = { Text("Doğrudan Android APK Linki (İsteğe Bağlı)") },
                            placeholder = { Text("https://.../raks-berber.apk") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.cardAlt,
                                unfocusedContainerColor = palette.card,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("apk_download_url_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = iosDownloadUrlInput,
                            onValueChange = { iosDownloadUrlInput = it },
                            label = { Text("iOS / iPhone İndirme Linki (İsteğe Bağlı)") },
                            placeholder = { Text("https://apps.apple.com/...") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Done
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.cardAlt,
                                unfocusedContainerColor = palette.card,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("ios_download_url_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = latestVersionCodeInput,
                                onValueChange = { latestVersionCodeInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Sürüm Kodu (Şu an: ${BuildConfig.VERSION_CODE})") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.accent,
                                    unfocusedBorderColor = palette.border,
                                    focusedContainerColor = palette.cardAlt,
                                    unfocusedContainerColor = palette.card,
                                    focusedTextColor = palette.textPrimary,
                                    unfocusedTextColor = palette.textPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = latestVersionNameInput,
                                onValueChange = { latestVersionNameInput = it },
                                label = { Text("Sürüm Adı") },
                                placeholder = { Text("1.2") },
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
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = updateNotesInput,
                            onValueChange = { updateNotesInput = it },
                            label = { Text("Güncelleme Notu (Kullanıcılara Gösterilir)") },
                            placeholder = { Text("Örn: Yeni performans ekranı ve hız iyileştirmeleri") },
                            maxLines = 2,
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

                        Spacer(modifier = Modifier.height(10.dp))

                        RaksPrimaryButton(
                            text = "Sürüm, QR & İndirme Linklerini Kaydet",
                            onClick = {
                                val parsedCode = latestVersionCodeInput.toLongOrNull()
                                    ?: BuildConfig.VERSION_CODE.toLong()
                                onUpdateDownloadLinks(
                                    downloadPageUrlInput,
                                    apkDownloadUrlInput,
                                    iosDownloadUrlInput,
                                    parsedCode,
                                    latestVersionNameInput,
                                    updateNotesInput
                                )
                            },
                            testTag = "save_download_links_button"
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RaksSecondaryButton(
                                text = "🧪 Test Güncellemesi (v99)",
                                onClick = {
                                    onUpdateDownloadLinks(
                                        downloadPageUrlInput,
                                        apkDownloadUrlInput,
                                        iosDownloadUrlInput,
                                        99L,
                                        "9.9-test",
                                        "🧪 Test güncellemesi başarılı! Otomatik APK güncelleme penceresi çalışıyor."
                                    )
                                },
                                borderColor = palette.accentBright,
                                textColor = palette.accentBright,
                                modifier = Modifier.weight(1f),
                                testTag = "trigger_test_update_button"
                            )
                            RaksSecondaryButton(
                                text = "Normal Sürüme Dön",
                                onClick = {
                                    onUpdateDownloadLinks(
                                        downloadPageUrlInput,
                                        apkDownloadUrlInput,
                                        iosDownloadUrlInput,
                                        BuildConfig.VERSION_CODE.toLong(),
                                        BuildConfig.VERSION_NAME,
                                        "Doğrudan APK indirme ve tam canlı senkronizasyon."
                                    )
                                },
                                borderColor = palette.border,
                                textColor = palette.textSecondary,
                                modifier = Modifier.weight(1f),
                                testTag = "reset_test_update_button"
                            )
                        }
                    }
                }

                // ==============================================================
                // 2C. ADMIN EXCLUSIVE: HİZMETLER & FİYAT GİZLEME
                // ==============================================================
                AdminServicesAndPricingSection(
                    services = services,
                    showPrices = shopSettings?.showPrices ?: true,
                    onTogglePriceVisibility = onTogglePriceVisibility,
                    onAddService = onAddService,
                    onUpdateService = onUpdateService,
                    onDeleteService = onDeleteService
                )

                // ==============================================================
                // 2D. ADMIN EXCLUSIVE: SADAKAT & PUAN PROGRAMI
                // ==============================================================
                AdminLoyaltyProgramSection(
                    shopSettings = shopSettings,
                    onSaveLoyaltySettings = onUpdateLoyaltySettings
                )

                // ==============================================================
                // 2E. ADMIN EXCLUSIVE: DÜKKAN PERFORMANS & CİRO ÖZETİ
                // ==============================================================
                AdminAnalyticsSummarySection(
                    allAppointments = allAppointments,
                    staffList = staffList,
                    onAddManualBooking = { showManualBookingDialog = true },
                    onMarkCompleted = onMarkAppointmentCompleted
                )
            }

            // ==============================================================
            // 3. STAFF EXCLUSIVE: PERFORMANS, MANUEL KAYIT & İZİN PANELİ
            // ==============================================================
            if (userRole == UserRole.STAFF && currentStaffProfile != null) {
                val staff = currentStaffProfile

                StaffPerformanceReportSection(
                    staff = staff,
                    allAppointments = allAppointments,
                    onAddManualCustomer = { showManualBookingDialog = true },
                    onMarkCompleted = onMarkAppointmentCompleted
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RaksSectionLabel(text = "Kendi Çalışma Gün ve Saatlerim")
                    RaksCard(contentPadding = PaddingValues(14.dp)) {
                        Text(
                            text = "Dokunarak açılan panelden çalıştığınız günleri ve mesai saatlerinizi seçebilirsiniz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            onClick = { showMySchedulePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardAlt,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("staff_own_schedule_picker")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                        contentDescription = "Gün ve saat seç",
                                        tint = palette.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Çalışma Gün & Saatlerim",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                        Text(
                                            text = myWorkingHoursInput,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                    }
                                }
                                Text(
                                    text = "Panelden Seç",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accent
                                )
                            }
                        }
                    }
                }

                // Staff Hourly Break & Full Day Leave Controls
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RaksSectionLabel(text = "İzin ve Mola Yönetimim (Saatlik veya Günlük)")
                    RaksCard(contentPadding = PaddingValues(14.dp)) {
                        Text(
                            text = "İşiniz çıktığında ilgili saatleri veya tüm günü randevuya kapatabilirsiniz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Date selector
                        Text(
                            text = "Tarih Seçin:",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(upcomingDays) { day ->
                                val isSelected = day.dateIso == selectedLeaveDateIso
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedLeaveDateIso = day.dateIso },
                                    label = { Text("${day.shortDayLabel} ${day.dateLabel}") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accent,
                                        selectedLabelColor = palette.primaryButtonText,
                                        containerColor = palette.cardAlt,
                                        labelColor = palette.textPrimary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Full day leave check
                        val isDayBlocked = BarberCatalog.timeSlots.all { slot ->
                            barberBlocks.any { it.staffId == staff.id && it.dateIso == selectedLeaveDateIso && it.timeSlot == slot }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isDayBlocked) "Bu Gün Tam Gün İzinlisiniz" else "Tam Gün İzin Al",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isDayBlocked) palette.accent else palette.textPrimary
                                )
                                Text(
                                    text = if (isDayBlocked) "Tüm saatler müşterilere kapalıdır." else "Günün tamamını randevuya kapatır.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            if (isDayBlocked) {
                                RaksSecondaryButton(
                                    text = "İzni Kaldır",
                                    onClick = { onUnblockStaffFullDay(staff, selectedLeaveDateIso) },
                                    borderColor = palette.accent,
                                    textColor = palette.accent,
                                    testTag = "unblock_day_button"
                                )
                            } else {
                                RaksSecondaryButton(
                                    text = "Tam Gün İzin Al",
                                    onClick = { onBlockStaffFullDay(staff, selectedLeaveDateIso) },
                                    borderColor = palette.danger,
                                    textColor = palette.danger,
                                    testTag = "block_day_button"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Saatlik Mola / İzin Seçimi (Dokunarak Kapatın/Açın):",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Slot grid
                        val slots = BarberCatalog.timeSlots
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            slots.chunked(4).forEach { rowSlots ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowSlots.forEach { slot ->
                                        val existingBlock = barberBlocks.firstOrNull {
                                            it.staffId == staff.id && it.dateIso == selectedLeaveDateIso && it.timeSlot == slot
                                        }
                                        val isBlocked = existingBlock != null

                                        Surface(
                                            onClick = {
                                                onToggleBarberBreak(
                                                    staff,
                                                    selectedLeaveDateIso,
                                                    slot,
                                                    existingBlock
                                                )
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isBlocked) palette.danger.copy(alpha = 0.2f) else palette.cardAlt,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isBlocked) palette.danger else palette.border
                                            ),
                                            modifier = Modifier.weight(1f).height(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = slot,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isBlocked) palette.danger else palette.textPrimary
                                                )
                                            }
                                        }
                                    }
                                    // Fill remaining row space if last chunk < 4
                                    repeat(4 - rowSlots.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==============================================================
            // 4. PERSONEL LİSTESİ / EKİBİMİZ (Tüm roller görür, müşteri için Randevu Al butonu var)
            // ==============================================================
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RaksSectionLabel(
                    text = when (userRole) {
                        UserRole.ADMIN -> "Personel & Berber Kadrosu (${staffList.size})"
                        UserRole.STAFF -> "Çalışma Arkadaşlarım (${staffList.size})"
                        UserRole.CUSTOMER -> "Ustalarımız (${staffList.size})"
                    }
                )

                if (userRole == UserRole.ADMIN && currentStaffProfile == null) {
                    RaksCard(
                        borderColor = palette.accent.copy(alpha = 0.65f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = "Müşteriler Sizi Berber Olarak Seçebilsin",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Yönetici hesabınız henüz aktif berber kadrosunda değil. Tek dokunuşla kendinizi kadroya ekleyip müşterilerden randevu alabilirsiniz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        RaksPrimaryButton(
                            text = "Beni Berber Kadrosuna Ekle",
                            onClick = onAddCurrentAdminAsStaff,
                            testTag = "add_current_admin_as_staff_button"
                        )
                    }
                } else if (userRole == UserRole.ADMIN && currentStaffProfile != null && !currentStaffProfile.active) {
                    RaksCard(
                        borderColor = palette.accent.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(
                            text = "Yönetici berber kartınız şu an pasif (izinli). Normal kullanıcıların sizi seçebilmesi için kartınızdaki anahtarı aktif hale getirin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accentBright
                        )
                    }
                }

                when (staffUiState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = palette.accent)
                        }
                    }

                    is UiState.Error -> {
                        RaksCard(borderColor = palette.danger) {
                            Text(
                                text = "Personel listesi yüklenemedi: ${staffUiState.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.danger
                            )
                        }
                    }

                    is UiState.Success -> {
                        staffList.forEach { staff ->
                            val todayCount = allAppointments.count {
                                it.staffId == staff.id &&
                                    it.dateIso == todayIso &&
                                    it.status == AppointmentModel.STATUS_CONFIRMED
                            }

                            RaksCard(contentPadding = PaddingValues(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .then(
                                                    if (userRole == UserRole.ADMIN) {
                                                        Modifier.clickable {
                                                            editingPhotoForStaffId = staff.id
                                                            existingStaffPhotoPicker.launch(
                                                                PickVisualMediaRequest(
                                                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                                                )
                                                            )
                                                        }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .testTag("change_photo_${staff.id}")
                                        ) {
                                            StaffAvatar(
                                                name = staff.name,
                                                photoBase64 = staff.photoBase64,
                                                size = 56.dp,
                                                selected = staff.active
                                            )
                                            if (userRole == UserRole.ADMIN) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .align(Alignment.BottomEnd)
                                                        .clip(CircleShape)
                                                        .background(palette.accent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.CameraAlt,
                                                        contentDescription = "Fotoğraf değiştir",
                                                        tint = palette.primaryButtonText,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Column {
                                            val adminEmailsList = shopSettings?.adminEmails
                                                ?.map { it.trim().lowercase() }
                                                ?.filter { it.isNotEmpty() }
                                                ?: listOf("gameboxsiyahmaske@gmail.com", "sinasitokerr.is@gmail.com")
                                            val isStaffAdmin = staff.isOwnerAdmin || (
                                                !staff.email.isNullOrBlank() &&
                                                    adminEmailsList.any { it.equals(staff.email.trim(), ignoreCase = true) }
                                                )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = staff.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = palette.textPrimary
                                                )
                                                if (isStaffAdmin) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = palette.accentSoft
                                                    ) {
                                                        Text(
                                                            text = "Yönetici Berber",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = palette.accent,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Text(
                                                text = staff.role,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Schedule,
                                                    contentDescription = "Çalışma saati",
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "${staff.workingHours} · Bugün $todayCount randevu",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = palette.accent
                                                )
                                            }

                                            if (userRole == UserRole.ADMIN && !staff.email.isNullOrBlank()) {
                                                Text(
                                                    text = "Gmail: ${staff.email}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textSecondary
                                                )
                                            }
                                        }
                                    }

                                    // Admin Active/Passive Switch or Customer Favorite Star
                                    if (userRole == UserRole.ADMIN) {
                                        Switch(
                                            checked = staff.active,
                                            onCheckedChange = { onToggleStaffActive(staff) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = switchThumbColor,
                                                checkedTrackColor = palette.success
                                            ),
                                            modifier = Modifier.testTag("staff_active_switch_${staff.id}")
                                        )
                                    } else if (userRole == UserRole.CUSTOMER) {
                                        val isFav = favoriteStaffId == staff.id
                                        IconButton(
                                            onClick = { onToggleFavoriteStaff(staff) },
                                            modifier = Modifier.testTag("favorite_staff_${staff.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                                contentDescription = if (isFav) "Favori Usta" else "Favoriye Ekle",
                                                tint = if (isFav) palette.accentBright else palette.textSecondary
                                            )
                                        }
                                    }
                                }

                                // Role-specific Action Buttons below staff card
                                when (userRole) {
                                    UserRole.CUSTOMER -> {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        RaksPrimaryButton(
                                            text = "${staff.name} İçin Randevu Al",
                                            onClick = { onSelectStaffAndBook(staff) },
                                            enabled = staff.active,
                                            testTag = "book_with_staff_${staff.id}"
                                        )
                                    }

                                    UserRole.ADMIN -> {
                                        val adminEmailsList = shopSettings?.adminEmails
                                            ?.map { it.trim().lowercase() }
                                            ?.filter { it.isNotEmpty() }
                                            ?: listOf("gameboxsiyahmaske@gmail.com", "sinasitokerr.is@gmail.com")
                                        val isStaffAdmin = staff.isOwnerAdmin || (
                                            !staff.email.isNullOrBlank() &&
                                                adminEmailsList.any { it.equals(staff.email.trim(), ignoreCase = true) }
                                            )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            RaksSecondaryButton(
                                                text = "Gün & Saat",
                                                onClick = { editingScheduleForStaff = staff },
                                                borderColor = palette.textSecondary,
                                                textColor = palette.textPrimary,
                                                modifier = Modifier.weight(1f),
                                                testTag = "edit_schedule_${staff.id}"
                                            )
                                            RaksSecondaryButton(
                                                text = "İzin / Mola",
                                                onClick = { managingLeaveForStaff = staff },
                                                borderColor = palette.accent,
                                                textColor = palette.accent,
                                                modifier = Modifier.weight(1f),
                                                testTag = "manage_leave_${staff.id}"
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            RaksSecondaryButton(
                                                text = "Bilgileri Düzenle",
                                                onClick = { editingDetailsForStaff = staff },
                                                borderColor = palette.accentBright,
                                                textColor = palette.accentBright,
                                                modifier = Modifier.weight(1f),
                                                testTag = "edit_details_${staff.id}"
                                            )
                                            if (isStaffAdmin) {
                                                val targetEmail = staff.email?.trim()?.lowercase().orEmpty()
                                                RaksSecondaryButton(
                                                    text = "Personele Çevir",
                                                    onClick = {
                                                        if (targetEmail.isNotBlank()) {
                                                            pendingDemoteAdminEmail = targetEmail
                                                        } else {
                                                            onUpdateStaffDetails(
                                                                staff,
                                                                staff.name,
                                                                staff.role,
                                                                staff.workingHours,
                                                                staff.email,
                                                                false
                                                            )
                                                        }
                                                    },
                                                    enabled = adminEmailsList.size > 1 || targetEmail.isBlank(),
                                                    borderColor = palette.accent,
                                                    textColor = palette.accent,
                                                    modifier = Modifier.weight(1f),
                                                    testTag = "demote_staff_${staff.id}"
                                                )
                                            } else {
                                                RaksSecondaryButton(
                                                    text = "Yönetici Yap",
                                                    onClick = { pendingPromoteStaff = staff },
                                                    borderColor = palette.success,
                                                    textColor = palette.success,
                                                    modifier = Modifier.weight(1f),
                                                    testTag = "promote_staff_${staff.id}"
                                                )
                                            }
                                            RaksSecondaryButton(
                                                text = "Çıkar",
                                                onClick = { pendingRemoveStaff = staff },
                                                enabled = staffList.size > 1,
                                                borderColor = palette.danger,
                                                textColor = palette.danger,
                                                testTag = "remove_staff_${staff.id}"
                                            )
                                        }
                                    }

                                    UserRole.STAFF -> {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (staff.active) "Durum: Müsait · Randevuya Açık" else "Durum: İzinli",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (staff.active) palette.success else palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==============================================================
            // 5. ADMIN EXCLUSIVE: YENİ PERSONEL VEYA YÖNETİCİ EKLEME FORMU
            // ==============================================================
            if (userRole == UserRole.ADMIN) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RaksSectionLabel(text = "Yeni Personel / Yönetici Berber Ekle")
                    RaksCard(contentPadding = PaddingValues(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                onClick = {
                                    newStaffPhotoPicker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                },
                                shape = CircleShape,
                                color = palette.accentSoft,
                                border = BorderStroke(1.5.dp, palette.accent),
                                modifier = Modifier
                                    .size(68.dp)
                                    .testTag("new_staff_photo_picker")
                            ) {
                                if (pendingNewStaffPhotoUri != null) {
                                    StaffAvatar(
                                        name = newName.ifBlank { "P" },
                                        photoUriModel = pendingNewStaffPhotoUri,
                                        size = 68.dp,
                                        selected = true
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.AddAPhoto,
                                            contentDescription = "Personel fotoğrafı seç",
                                            tint = palette.accent,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (pendingNewStaffPhotoUri == null) {
                                        "Personel Fotoğrafı Ekle"
                                    } else {
                                        "Fotoğraf Seçildi"
                                    },
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Yüklenen fotoğraf buluta kaydedilir ve tüm müşterilerde görünür.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            label = { Text("Personel Adı Soyadı *") },
                            placeholder = { Text("Örn: Ahmet Usta") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.cardAlt,
                                unfocusedContainerColor = palette.card,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("new_staff_name_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = newRole,
                            onValueChange = { newRole = it },
                            label = { Text("Uzmanlık / Rol") },
                            placeholder = { Text("Fade & Sakal") },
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
                            modifier = Modifier.fillMaxWidth().testTag("new_staff_role_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            onClick = { showNewStaffSchedulePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardAlt,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_staff_hours_picker")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                        contentDescription = "Gün ve saat seç",
                                        tint = palette.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Çalışma Gün & Saatleri",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                        Text(
                                            text = newHours,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                    }
                                }
                                Text(
                                    text = "Panelden Seç",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accent
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = newStaffEmail,
                            onValueChange = { newStaffEmail = it },
                            label = { Text("Personel Giriş Gmail Adresi") },
                            placeholder = { Text("personel@gmail.com") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Done
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.cardAlt,
                                unfocusedContainerColor = palette.card,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("new_staff_email_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Yönetici Yetkisi Ver",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Bu personel randevu için seçilebilirken dükkanı da yönetebilir.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = newStaffIsAdmin,
                                onCheckedChange = { newStaffIsAdmin = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = switchThumbColor,
                                    checkedTrackColor = palette.accent
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        RaksPrimaryButton(
                            text = "+ Personeli Kadroya Ekle",
                            onClick = {
                                if (newName.isNotBlank()) {
                                    onAddStaff(
                                        newName,
                                        newRole,
                                        newHours,
                                        pendingNewStaffPhotoUri,
                                        newStaffEmail.ifBlank { null },
                                        newStaffIsAdmin
                                    )
                                    newName = ""
                                    newRole = ""
                                    newStaffEmail = ""
                                    newStaffIsAdmin = false
                                    pendingNewStaffPhotoUri = null
                                }
                            },
                            testTag = "add_staff_button"
                        )
                    }
                }
            }
        }
    }

    // ==============================================================
    // 6. ADMIN LEAVE / BREAK BOTTOM SHEET FOR ANY STAFF MEMBER
    // ==============================================================
    if (managingLeaveForStaff != null) {
        val staff = managingLeaveForStaff!!
        var sheetSelectedDate by remember { mutableStateOf(todayIso) }

        ModalBottomSheet(
            onDismissRequest = { managingLeaveForStaff = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.card
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "${staff.name} — İzin & Mola Yönetimi",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "Seçtiğiniz tarihte saatlik mola verebilir veya tüm günü izinli yapabilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(upcomingDays) { day ->
                        val isSelected = day.dateIso == sheetSelectedDate
                        FilterChip(
                            selected = isSelected,
                            onClick = { sheetSelectedDate = day.dateIso },
                            label = { Text("${day.shortDayLabel} ${day.dateLabel}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent,
                                selectedLabelColor = palette.primaryButtonText,
                                containerColor = palette.cardAlt,
                                labelColor = palette.textPrimary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val isDayBlocked = BarberCatalog.timeSlots.all { slot ->
                    barberBlocks.any { it.staffId == staff.id && it.dateIso == sheetSelectedDate && it.timeSlot == slot }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isDayBlocked) "Bu Gün Tam Gün İzinli" else "Tam Gün İzinli Göster",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    if (isDayBlocked) {
                        RaksSecondaryButton(
                            text = "İzni Kaldır",
                            onClick = { onUnblockStaffFullDay(staff, sheetSelectedDate) },
                            borderColor = palette.accent,
                            textColor = palette.accent
                        )
                    } else {
                        RaksSecondaryButton(
                            text = "Günü Kapat",
                            onClick = { onBlockStaffFullDay(staff, sheetSelectedDate) },
                            borderColor = palette.danger,
                            textColor = palette.danger
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Saatlik Slotlar (Dokunarak Kapatın/Açın):",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))

                val slots = BarberCatalog.timeSlots
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    slots.chunked(4).forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowSlots.forEach { slot ->
                                val existingBlock = barberBlocks.firstOrNull {
                                    it.staffId == staff.id && it.dateIso == sheetSelectedDate && it.timeSlot == slot
                                }
                                val isBlocked = existingBlock != null

                                Surface(
                                    onClick = {
                                        onToggleBarberBreak(
                                            staff,
                                            sheetSelectedDate,
                                            slot,
                                            existingBlock
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isBlocked) palette.danger.copy(alpha = 0.2f) else palette.cardAlt,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isBlocked) palette.danger else palette.border
                                    ),
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = slot,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isBlocked) palette.danger else palette.textPrimary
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

                Spacer(modifier = Modifier.height(20.dp))
                RaksPrimaryButton(
                    text = "Tamam",
                    onClick = { managingLeaveForStaff = null }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // ==============================================================
    // 7. VISUAL WORK SCHEDULE PICKER & STAFF DETAILS DIALOGS
    // ==============================================================
    if (showShopHoursPicker) {
        WorkSchedulePickerDialog(
            title = "Dükkan Çalışma Gün & Saatleri",
            initialSchedule = "$workingDaysInput · $openTimeInput - $closeTimeInput",
            showDaySelector = true,
            onDismiss = { showShopHoursPicker = false },
            onConfirm = { _, dayPart, start, end ->
                workingDaysInput = dayPart
                openTimeInput = start
                closeTimeInput = end
                showShopHoursPicker = false
            }
        )
    }

    if (showMySchedulePicker && currentStaffProfile != null) {
        WorkSchedulePickerDialog(
            title = "Çalışma Gün ve Saatlerim",
            initialSchedule = myWorkingHoursInput,
            showDaySelector = true,
            onDismiss = { showMySchedulePicker = false },
            onConfirm = { formatted, _, _, _ ->
                myWorkingHoursInput = formatted
                onUpdateStaffHours(currentStaffProfile, formatted)
                showMySchedulePicker = false
            }
        )
    }

    if (editingScheduleForStaff != null) {
        val targetStaff = editingScheduleForStaff!!
        WorkSchedulePickerDialog(
            title = "${targetStaff.name} — Gün & Saat Seçimi",
            initialSchedule = targetStaff.workingHours,
            showDaySelector = true,
            onDismiss = { editingScheduleForStaff = null },
            onConfirm = { formatted, _, _, _ ->
                onUpdateStaffHours(targetStaff, formatted)
                editingScheduleForStaff = null
            }
        )
    }

    if (showNewStaffSchedulePicker) {
        WorkSchedulePickerDialog(
            title = "Yeni Personel Gün & Saat Seçimi",
            initialSchedule = newHours,
            showDaySelector = true,
            onDismiss = { showNewStaffSchedulePicker = false },
            onConfirm = { formatted, _, _, _ ->
                newHours = formatted
                showNewStaffSchedulePicker = false
            }
        )
    }

    if (editingDetailsForStaff != null) {
        val targetStaff = editingDetailsForStaff!!
        var editName by remember(targetStaff.id) { mutableStateOf(targetStaff.name) }
        var editRole by remember(targetStaff.id) { mutableStateOf(targetStaff.role) }
        var editEmail by remember(targetStaff.id) { mutableStateOf(targetStaff.email.orEmpty()) }
        var editIsAdmin by remember(targetStaff.id) { mutableStateOf(targetStaff.isOwnerAdmin) }

        AlertDialog(
            onDismissRequest = { editingDetailsForStaff = null },
            containerColor = palette.card,
            title = {
                Text(
                    text = "Personel Bilgilerini Düzenle",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Ad Soyad *") },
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
                    OutlinedTextField(
                        value = editRole,
                        onValueChange = { editRole = it },
                        label = { Text("Uzmanlık / Unvan") },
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
                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { editEmail = it },
                        label = { Text("Giriş Gmail Adresi") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Yönetici Berber Rozeti",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        Switch(
                            checked = editIsAdmin,
                            onCheckedChange = { editIsAdmin = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = switchThumbColor,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (editName.isNotBlank()) {
                            onUpdateStaffDetails(
                                targetStaff,
                                editName,
                                editRole,
                                targetStaff.workingHours,
                                editEmail.ifBlank { null },
                                editIsAdmin
                            )
                            editingDetailsForStaff = null
                        }
                    }
                ) {
                    Text("Kaydet", color = palette.accentBright, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingDetailsForStaff = null }) {
                    Text("İptal", color = palette.textSecondary)
                }
            }
        )
    }

    if (showManualBookingDialog) {
        val activeServices = services.filter { it.active }.ifEmpty { services }
        ManualBookingDialog(
            userRole = userRole,
            staffList = staffList,
            currentStaffProfile = currentStaffProfile,
            services = activeServices,
            allAppointments = allAppointments,
            barberBlocks = barberBlocks,
            shopSettings = shopSettings,
            onDismiss = { showManualBookingDialog = false },
            onConfirm = { name, phone, service, staff, dateIso, timeSlot, note, completedNow ->
                onCreateManualBooking(
                    name,
                    phone,
                    service,
                    staff,
                    dateIso,
                    timeSlot,
                    note,
                    completedNow
                ) {
                    showManualBookingDialog = false
                }
            }
        )
    }

    if (pendingDemoteAdminEmail != null) {
        val targetEmail = pendingDemoteAdminEmail!!
        AlertDialog(
            onDismissRequest = { pendingDemoteAdminEmail = null },
            containerColor = palette.card,
            title = {
                Text(
                    text = "Yöneticiyi Personele Çevir",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            },
            text = {
                Text(
                    text = "$targetEmail yönetici yetkisinden çıkarılıp Personel rolüne geçirilsin mi? Berber kadrosunda kalmaya devam eder ve sadece kendi ajanda/kesim raporlarını görür.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDemoteAdminToStaff(targetEmail)
                        pendingDemoteAdminEmail = null
                    }
                ) {
                    Text("Personele Çevir", color = palette.accentBright, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDemoteAdminEmail = null }) {
                    Text("Vazgeç", color = palette.textSecondary)
                }
            }
        )
    }

    if (pendingRemoveAdminEmail != null) {
        val targetEmail = pendingRemoveAdminEmail!!
        val hasMatchingStaff = staffList.any { it.email?.trim()?.lowercase() == targetEmail.lowercase() }
        AlertDialog(
            onDismissRequest = { pendingRemoveAdminEmail = null },
            containerColor = palette.card,
            title = {
                Text(
                    text = "Yöneticiyi Kaldır",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (hasMatchingStaff) {
                            "$targetEmail hem yönetici listesinde hem de berber kadrosunda yer alıyor. Nasıl kaldırmak istersiniz?"
                        } else {
                            "$targetEmail yöneticilikten çıkarılsın mı? Gmail kaldırıldığında normal müşteri hesabına dönüşecektir."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    if (hasMatchingStaff) {
                        RaksSecondaryButton(
                            text = "Sadece Yöneticilikten Çıkar (Berber Kalsın)",
                            onClick = {
                                onRemoveAdminEmail(targetEmail, false)
                                pendingRemoveAdminEmail = null
                            },
                            borderColor = palette.accent,
                            textColor = palette.accent
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveAdminEmail(targetEmail, hasMatchingStaff)
                        pendingRemoveAdminEmail = null
                    }
                ) {
                    Text(
                        text = if (hasMatchingStaff) "Normal Kullanıcı Yap (Hepsini Sil)" else "Yöneticiyi Sil",
                        color = palette.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveAdminEmail = null }) {
                    Text("Vazgeç", color = palette.textSecondary)
                }
            }
        )
    }

    if (pendingPromoteStaff != null) {
        val target = pendingPromoteStaff!!
        AlertDialog(
            onDismissRequest = { pendingPromoteStaff = null },
            containerColor = palette.card,
            title = {
                Text(
                    text = "Personeli Yönetici Yap",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            },
            text = {
                Text(
                    text = if (target.email.isNullOrBlank()) {
                        "${target.name} için henüz giriş Gmail adresi tanımlanmamış. Yönetici yapabilmek için önce 'Bilgileri Düzenle' kısmından Gmail adresi ekleyin."
                    } else {
                        "${target.name} (${target.email}) tam yetkili Yönetici yapılsın mı? Dükkan saatlerini, fiyatları ve diğer personelleri yönetebilecektir."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                if (target.email.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            pendingPromoteStaff = null
                            editingDetailsForStaff = target
                        }
                    ) {
                        Text("Bilgileri Düzenle", color = palette.accentBright, fontWeight = FontWeight.Bold)
                    }
                } else {
                    TextButton(
                        onClick = {
                            onPromoteStaffToAdmin(target)
                            pendingPromoteStaff = null
                        }
                    ) {
                        Text("Yönetici Yap", color = palette.success, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPromoteStaff = null }) {
                    Text("Vazgeç", color = palette.textSecondary)
                }
            }
        )
    }

    if (pendingRemoveStaff != null) {
        val target = pendingRemoveStaff!!
        val adminEmailsList = shopSettings?.adminEmails
            ?.map { it.trim().lowercase() }
            ?.filter { it.isNotEmpty() }
            ?: listOf("gameboxsiyahmaske@gmail.com", "sinasitokerr.is@gmail.com")
        val targetEmail = target.email?.trim()?.lowercase().orEmpty()
        val isAlsoAdmin = targetEmail.isNotBlank() && adminEmailsList.any { it == targetEmail }
        val canAlsoDropAdmin = isAlsoAdmin && adminEmailsList.size > 1

        AlertDialog(
            onDismissRequest = { pendingRemoveStaff = null },
            containerColor = palette.card,
            title = {
                Text(
                    text = "Personeli Çıkar",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (canAlsoDropAdmin) {
                            "${target.name} (${target.email}) aynı zamanda yönetici yetkisine sahip. Tamamen kaldırıp normal kullanıcıya dönüştürebilir veya sadece berber listesinden çıkarabilirsiniz."
                        } else {
                            "${target.name} berber kadrosundan çıkarılsın mı? Giriş Gmail adresi varsa normal müşteri hesabına dönüşür."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    if (canAlsoDropAdmin) {
                        RaksSecondaryButton(
                            text = "Sadece Berber Listesinden Çıkar (Yönetici Kalsın)",
                            onClick = {
                                onRemoveStaff(target, false)
                                pendingRemoveStaff = null
                            },
                            borderColor = palette.accent,
                            textColor = palette.accent
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveStaff(target, canAlsoDropAdmin)
                        pendingRemoveStaff = null
                    }
                ) {
                    Text(
                        text = if (canAlsoDropAdmin) "Normal Kullanıcı Yap (Hepsini Çıkar)" else "Kadrodan Çıkar",
                        color = palette.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveStaff = null }) {
                    Text("Vazgeç", color = palette.textSecondary)
                }
            }
        )
    }
}
