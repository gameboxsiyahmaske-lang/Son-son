package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.BuildConfig
import com.example.R
import com.example.data.model.BarberCatalog
import com.example.data.remote.AppointmentModel
import com.example.data.remote.ShopReviewModel
import com.example.data.remote.ShopSettingsModel
import com.example.data.remote.StaffModel
import com.example.data.remote.UserProfileModel
import com.example.data.remote.UserRole
import com.example.ui.components.RaksCard
import com.example.ui.components.RaksCrownWordmark
import com.example.ui.components.RaksPrimaryButton
import com.example.ui.components.RaksSectionLabel
import com.example.ui.components.ShopQuickContactCard
import com.example.ui.components.StaffAvatar
import com.example.ui.theme.RaksDesign
import com.example.ui.theme.RaksDesignStyle
import com.example.util.DateTimeUtils
import com.example.util.WebAppUpdateInfo

@Composable
fun HomeScreen(
    userRole: UserRole,
    activeStaff: List<StaffModel>,
    currentStaffProfile: StaffModel?,
    allAppointments: List<AppointmentModel>,
    userProfile: UserProfileModel?,
    shopSettings: ShopSettingsModel?,
    reviews: List<ShopReviewModel>,
    todayBookingCount: Int,
    onStartBooking: () -> Unit,
    onSelectFavoriteStaffAndBook: (String) -> Unit,
    onGoToAppointments: () -> Unit,
    onGoToAbout: () -> Unit,
    onGoToProfile: () -> Unit,
    onGoToStaff: () -> Unit,
    onGoToReviews: () -> Unit,
    onGoToDownload: () -> Unit,
    onOpenGoogleReviews: () -> Unit,
    onOpenShopInfo: () -> Unit,
    onCallShop: () -> Unit,
    onWhatsAppShop: () -> Unit,
    onOpenManualBooking: (() -> Unit)? = null,
    webAppUpdateInfo: WebAppUpdateInfo? = null
) {
    val palette = RaksDesign.palette
    val style = RaksDesign.style
    val context = LocalContext.current
    val shopOpen = shopSettings?.shopOpen ?: true
    val announcement = shopSettings?.announcement.orEmpty()
    val todayIso = remember { DateTimeUtils.todayIso() }
    val nowMillis = remember { System.currentTimeMillis() }

    val webCode = webAppUpdateInfo?.versionCode ?: 0L
    val fsCode = shopSettings?.latestVersionCode ?: 0L
    val effectiveLatestCode = maxOf(webCode, fsCode)
    var showUpdatePopupDialog by remember(effectiveLatestCode) { mutableStateOf(true) }

    val favoriteStaff = remember(activeStaff, userProfile?.favoriteStaffId) {
        val favId = userProfile?.favoriteStaffId
        if (favId.isNullOrBlank()) null else activeStaff.firstOrNull { it.id == favId }
    }

    val effectiveApkUrl = remember(webAppUpdateInfo, shopSettings) {
        val candidate = if (webCode >= fsCode && !webAppUpdateInfo?.apkUrl.isNullOrBlank()) {
            webAppUpdateInfo?.apkUrl
        } else {
            shopSettings?.apkDownloadUrl
        }
        BarberCatalog.resolveDirectApkUrl(candidate)
    }

    val updateAvailable = effectiveLatestCode > BuildConfig.VERSION_CODE.toLong() && effectiveApkUrl.isNotBlank()

    if (updateAvailable && showUpdatePopupDialog) {
        val latestVerName = (if (webCode >= fsCode) webAppUpdateInfo?.versionName else shopSettings?.latestVersionName)
            ?.ifBlank { null } ?: "Yeni"
        val note = (if (webCode >= fsCode) webAppUpdateInfo?.releaseNotes else shopSettings?.updateNotes)
            ?.ifBlank { null }
            ?: "Uygulamanın en yeni özelliklerini ve performans iyileştirmelerini kullanmak için güncelleyebilirsiniz."

        AlertDialog(
            onDismissRequest = { showUpdatePopupDialog = false },
            containerColor = palette.card,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.SystemUpdate,
                    contentDescription = null,
                    tint = palette.accentBright,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Yeni Güncelleme Mevcut (v$latestVerName)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    Text(
                        text = "Web App üzerinden yeni sürüm algılandı. Mevcut randevularınız ve verileriniz kaybolmadan doğrudan APK indirilir.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentBright
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUpdatePopupDialog = false
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(effectiveApkUrl))
                        runCatching { context.startActivity(intent) }.onFailure {
                            onGoToDownload()
                        }
                    }
                ) {
                    Text(
                        text = "APK'yı İndir ve Güncelle",
                        color = palette.accentBright,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdatePopupDialog = false }) {
                    Text(
                        text = "Daha Sonra",
                        color = palette.textSecondary
                    )
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onGoToStaff,
                shape = CircleShape,
                color = palette.card,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("home_menu_staff_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Personel ve Yönetim",
                        tint = palette.heroText.takeIf { palette.isDark } ?: palette.textPrimary
                    )
                }
            }

            RaksCrownWordmark(compact = true)

            Surface(
                onClick = onOpenShopInfo,
                shape = CircleShape,
                color = palette.card,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("shop_info_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (announcement.isNotBlank()) Icons.Outlined.Notifications else Icons.Outlined.Info,
                        contentDescription = "Dükkan Bilgileri",
                        tint = palette.accentBright
                    )
                }
            }
        }

        // Luxury Hero Section
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = palette.heroBg,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp)
            ) {
                if (style != RaksDesignStyle.EMERALD_HERITAGE) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(R.drawable.img_raks_interior_1796253013873)
                            .size(900, 460)
                            .crossfade(false)
                            .build(),
                        contentDescription = "Raks Barber Salonu",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.0f to palette.heroBg.copy(alpha = 0.96f),
                                        0.52f to palette.heroBg.copy(alpha = 0.80f),
                                        1.0f to palette.heroBg.copy(alpha = 0.24f)
                                    )
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Her Zaman\nEn İyi Sen",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 27.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = palette.heroText
                        )

                        Canvas(
                            modifier = Modifier
                                .width(156.dp)
                                .height(10.dp)
                        ) {
                            val path = Path().apply {
                                moveTo(0f, size.height * 0.7f)
                                quadraticTo(
                                    size.width * 0.52f,
                                    0f,
                                    size.width,
                                    size.height * 0.55f
                                )
                            }
                            drawPath(
                                path = path,
                                brush = Brush.horizontalGradient(
                                    listOf(palette.accentBright, palette.accent, Color.Transparent)
                                ),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        Text(
                            text = "Profesyonel berber hizmeti\nşimdi daha yakında.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.heroText.copy(alpha = 0.82f)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (announcement.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Campaign,
                                    contentDescription = "Duyuru",
                                    tint = palette.accentBright,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = announcement,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accentBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (shopOpen) {
                                    Color(0xFF143D24).copy(alpha = 0.9f)
                                } else {
                                    Color(0xFF5A1818).copy(alpha = 0.9f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (shopOpen) Color(0xFF4ADE80).copy(alpha = 0.65f)
                                    else Color(0xFFF87171).copy(alpha = 0.65f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (shopOpen) Color(0xFF4ADE80) else Color(0xFFF87171)
                                            )
                                    )
                                    Text(
                                        text = if (shopOpen) "Dükkan Açık" else "Dükkan Kapalı",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.heroCard.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable {
                                    if (userRole == UserRole.CUSTOMER) onStartBooking() else onGoToAppointments()
                                }
                            ) {
                                Text(
                                    text = if (userRole == UserRole.CUSTOMER) {
                                        "Bugün $todayBookingCount dolu"
                                    } else {
                                        "Bugün $todayBookingCount randevu"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.accentBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Main CTA Gold Pill
        RaksPrimaryButton(
            text = if (shopOpen) "Randevu Al" else "Dükkan Kapalı",
            enabled = shopOpen && activeStaff.isNotEmpty(),
            leadingIcon = Icons.Outlined.CalendarMonth,
            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            onClick = onStartBooking,
            testTag = "home_book_now_button"
        )

        if (updateAvailable) {
            RaksCard(
                borderColor = palette.accentBright,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.clickable { onGoToDownload() }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = "Güncelleme Mevcut",
                        tint = palette.accentBright,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Yeni Uygulama Güncellemesi (v${shopSettings?.latestVersionName.orEmpty()})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        val noteText = shopSettings?.updateNotes?.takeIf { it.isNotBlank() }
                            ?: "Yeni özellikleri kullanmak için dokunup güncel APK'yı indirin."
                        Text(
                            text = noteText,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accentBright,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = palette.accentBright
                    )
                }
            }
        }

        // ROLE-SPECIFIC DASHBOARD CARDS
        when (userRole) {
            UserRole.ADMIN -> {
                val todayRevenue = remember(allAppointments, todayIso) {
                    allAppointments
                        .filter {
                            it.dateIso == todayIso &&
                                (it.status == AppointmentModel.STATUS_CONFIRMED || it.status == AppointmentModel.STATUS_COMPLETED) &&
                                !it.loyaltyRewardUsed
                        }
                        .sumOf { it.priceTl }
                }
                RaksCard(
                    borderColor = palette.accent.copy(alpha = 0.7f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AdminPanelSettings,
                                contentDescription = "Yönetici",
                                tint = palette.accentBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Yönetici Komuta Özeti",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                        }
                        Text(
                            text = "Panel >",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentBright,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onGoToStaff() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoleStatPill(
                            label = "Bugün",
                            value = "$todayBookingCount randevu",
                            modifier = Modifier.weight(1f)
                        )
                        RoleStatPill(
                            label = "Günlük Ciro",
                            value = "$todayRevenue ₺",
                            modifier = Modifier.weight(1f)
                        )
                        RoleStatPill(
                            label = "Aktif Usta",
                            value = "${activeStaff.size} kişi",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickRoleChip(
                            icon = Icons.Outlined.PersonAdd,
                            label = "Müşteri Ekle",
                            onClick = { onOpenManualBooking?.invoke() ?: onGoToStaff() },
                            modifier = Modifier.weight(1f)
                        )
                        QuickRoleChip(
                            icon = Icons.Outlined.AdminPanelSettings,
                            label = "Rapor & Kadro",
                            onClick = onGoToStaff,
                            modifier = Modifier.weight(1f)
                        )
                        QuickRoleChip(
                            icon = Icons.Outlined.QrCode2,
                            label = "QR & İndir",
                            onClick = onGoToDownload,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            UserRole.STAFF -> {
                val myStaff = currentStaffProfile
                val myTodayAppointments = remember(allAppointments, myStaff?.id, todayIso) {
                    if (myStaff == null) emptyList()
                    else allAppointments
                        .filter {
                            it.staffId == myStaff.id &&
                                it.dateIso == todayIso &&
                                it.status == AppointmentModel.STATUS_CONFIRMED
                        }
                        .sortedBy { it.timeSlot }
                }
                val nextAppt = remember(myTodayAppointments, nowMillis) {
                    myTodayAppointments.firstOrNull { it.startEpochMillis >= nowMillis - 15 * 60_000L }
                }
                RaksCard(
                    borderColor = palette.accent.copy(alpha = 0.65f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Badge,
                                contentDescription = "Ajandam",
                                tint = palette.accentBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Bugünkü Ajandam",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.accentSoft
                        ) {
                            Text(
                                text = "${myTodayAppointments.size} randevu",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentBright,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (nextAppt != null) {
                        Text(
                            text = "Sıradaki: ${nextAppt.timeSlot} · ${nextAppt.customerName}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = nextAppt.serviceName + if (!nextAppt.note.isNullOrBlank()) " · Not: ${nextAppt.note}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accentBright,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = if (myStaff != null) {
                                "Bugün sıradaki bekleyen randevunuz yok. Toplam ${myTodayAppointments.size} kayıt."
                            } else {
                                "Personel kaydınız eşleştirildiğinde bugünkü randevularınız burada görünür."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickRoleChip(
                            icon = Icons.Outlined.PersonAdd,
                            label = "Müşteri Ekle",
                            onClick = { onOpenManualBooking?.invoke() ?: onGoToStaff() },
                            modifier = Modifier.weight(1f)
                        )
                        QuickRoleChip(
                            icon = Icons.Outlined.CalendarMonth,
                            label = "Ajandam",
                            onClick = onGoToAppointments,
                            modifier = Modifier.weight(1f)
                        )
                        QuickRoleChip(
                            icon = Icons.Outlined.Badge,
                            label = "Raporum",
                            onClick = onGoToStaff,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            UserRole.CUSTOMER -> {
                val loyaltyEnabled = shopSettings?.loyaltyEnabled ?: true
                if (loyaltyEnabled) {
                    val points = (userProfile?.loyaltyPoints ?: 0L).coerceAtLeast(0L)
                    val target = (shopSettings?.loyaltyTargetPoints ?: 50L).coerceAtLeast(10L)
                    val rewardTitle = shopSettings?.loyaltyRewardTitle?.ifBlank { null }
                        ?: "Ücretsiz Saç veya Cilt Bakımı"
                    val perVisit = (shopSettings?.loyaltyPointsPerVisit ?: 10L).coerceAtLeast(1L)
                    val progress = (points.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                    val rewardReady = points >= target

                    RaksCard(
                        borderColor = if (rewardReady) palette.accentBright else palette.accent.copy(alpha = 0.5f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CardGiftcard,
                                    contentDescription = "Sadakat Puanı",
                                    tint = palette.accentBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Raks Sadakat Puanım",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (rewardReady) palette.accent else palette.accentSoft
                            ) {
                                Text(
                                    text = "$points / $target Puan",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (rewardReady) palette.primaryButtonText else palette.accentBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = palette.accentBright,
                            trackColor = palette.cardAlt
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = if (rewardReady) {
                                "🎉 Ödülün hazır: $rewardTitle! Randevu özetinde kullanabilirsin."
                            } else {
                                "Hedef ödül: $rewardTitle · Her randevuda +$perVisit puan"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (rewardReady) palette.accentBright else palette.textSecondary
                        )
                    }
                }

                if (favoriteStaff != null) {
                    RaksCard(
                        borderColor = palette.accent.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.clickable {
                            if (shopOpen) onSelectFavoriteStaffAndBook(favoriteStaff.id)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                StaffAvatar(
                                    name = favoriteStaff.name,
                                    photoBase64 = favoriteStaff.photoBase64,
                                    size = 40.dp,
                                    selected = true
                                )
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = "Favori",
                                            tint = palette.accentBright,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Favori Ustam · ${favoriteStaff.name}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                    }
                                    Text(
                                        text = "Tek dokunuşla hızlı randevu al (${favoriteStaff.workingHours})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Randevu Al",
                                tint = palette.accentBright
                            )
                        }
                    }
                }
            }
        }

        // Quick Feature Tiles Grid
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeShortcutTile(
                    icon = Icons.Rounded.ContentCut,
                    title = "Hizmetler",
                    onClick = onStartBooking,
                    testTag = "home_tile_services",
                    modifier = Modifier.weight(1f)
                )
                HomeShortcutTile(
                    icon = Icons.Outlined.RateReview,
                    title = "Yorum Yap",
                    onClick = onGoToReviews,
                    testTag = "home_tile_reviews",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeShortcutTile(
                    icon = Icons.Outlined.Shield,
                    title = "Hakkımızda",
                    onClick = onGoToAbout,
                    testTag = "home_tile_about",
                    modifier = Modifier.weight(1f)
                )
                HomeShortcutTile(
                    icon = Icons.Outlined.Call,
                    title = "İletişim",
                    onClick = onCallShop,
                    testTag = "home_tile_contact",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeShortcutTile(
                    icon = Icons.Outlined.Person,
                    title = "Profilim",
                    onClick = onGoToProfile,
                    testTag = "home_tile_profile",
                    modifier = Modifier.weight(1f)
                )
                HomeShortcutTile(
                    icon = when (userRole) {
                        UserRole.ADMIN -> Icons.Outlined.AdminPanelSettings
                        UserRole.STAFF -> Icons.Outlined.Badge
                        UserRole.CUSTOMER -> Icons.Outlined.Group
                    },
                    title = when (userRole) {
                        UserRole.ADMIN -> "Yönetim"
                        UserRole.STAFF -> "Panelim"
                        UserRole.CUSTOMER -> "Ustalarımız"
                    },
                    onClick = onGoToStaff,
                    testTag = "home_tile_staff",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Customer Reviews Showcase right on Home Screen
        ReviewSummaryShowcaseCard(
            reviews = reviews,
            onWriteReviewClick = onGoToReviews,
            onOpenGoogleClick = onOpenGoogleReviews
        )

        // Active Barbers Quick Strip
        if (activeStaff.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RaksSectionLabel(text = "Berberlerimiz")
                    Text(
                        text = when (userRole) {
                            UserRole.ADMIN -> "Yönetim >"
                            UserRole.STAFF -> "Panelim >"
                            UserRole.CUSTOMER -> "Tümü >"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onGoToStaff() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    activeStaff.forEach { staff ->
                        RaksCard(
                            modifier = Modifier
                                .width(192.dp)
                                .clickable { onSelectFavoriteStaffAndBook(staff.id) },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StaffAvatar(
                                    name = staff.name,
                                    photoBase64 = staff.photoBase64,
                                    size = 42.dp,
                                    selected = true
                                )
                                Column {
                                    Text(
                                        text = staff.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (staff.isOwnerAdmin) {
                                        Text(
                                            text = "Yönetici Usta",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.accentBright,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = staff.workingHours,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        ShopQuickContactCard(
            onCallClick = onCallShop,
            onWhatsAppClick = onWhatsAppShop
        )
    }
}

@Composable
private fun RoleStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = RaksDesign.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = palette.cardAlt,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.accentBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickRoleChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = RaksDesign.palette
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = palette.accentSoft,
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.accentBright,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeShortcutTile(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = RaksDesign.palette
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier
            .height(92.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = palette.card,
        shadowElevation = 3.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    palette.accent.copy(alpha = 0.55f),
                    palette.border
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = palette.accentBright,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
