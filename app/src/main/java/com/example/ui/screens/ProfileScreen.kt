package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.UserRole
import com.example.ui.components.RaksCard
import com.example.ui.components.RaksPrimaryButton
import com.example.ui.components.ShopQuickContactCard
import com.example.ui.theme.RaksDesign

@Composable
fun ProfileScreen(
    displayName: String,
    phone: String,
    userEmail: String?,
    visitCount: Long,
    loyaltyEnabled: Boolean = true,
    loyaltyPoints: Long = 0L,
    loyaltyTargetPoints: Long = 50L,
    favoriteStaffName: String? = null,
    staffCount: Int,
    reviewCount: Int,
    isAdmin: Boolean,
    userRole: UserRole = UserRole.CUSTOMER,
    isDeletingAccount: Boolean = false,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onSaveProfileInfo: () -> Unit = {},
    onGoToAppointments: () -> Unit,
    onGoToStaff: () -> Unit,
    onGoToReviews: () -> Unit,
    onOpenGoogleReviews: () -> Unit,
    onGoToAbout: () -> Unit,
    onOpenShopInfo: () -> Unit,
    onCallShop: () -> Unit,
    onWhatsAppShop: () -> Unit,
    onGoToDownload: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onDeleteAccountClick: () -> Unit = {},
    onSignOutClick: () -> Unit
) {
    val palette = RaksDesign.palette
    var showEditInfo by remember { mutableStateOf(false) }
    var showContactCard by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteAccountDialog = false },
            containerColor = palette.card,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = null,
                    tint = palette.danger,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text(
                    text = "Hesabımı ve Verilerimi Sil",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            },
            text = {
                Text(
                    text = "Profil bilgileriniz (ad soyad, telefon), sadakat puanlarınız, yorumlarınız ve Google kimlik kaydınız kalıcı olarak silinecek; gelecekteki aktif randevularınız iptal edilecektir. Bu işlem geri alınamaz.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isDeletingAccount,
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccountClick()
                    },
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text(
                        text = if (isDeletingAccount) "Siliniyor..." else "Evet, Kalıcı Olarak Sil",
                        color = palette.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeletingAccount,
                    onClick = { showDeleteAccountDialog = false }
                ) {
                    Text(
                        text = "Vazgeç",
                        color = palette.textSecondary
                    )
                }
            }
        )
    }

    val roleTitle = when (userRole) {
        UserRole.ADMIN -> "👑 Yönetici Hesabı · Tam Yetkili"
        UserRole.STAFF -> "✂️ Personel Hesabı · Mesai & İzin Yetkisi"
        UserRole.CUSTOMER -> "Müşteri · $visitCount Randevu"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.size(48.dp))
            Text(
                text = "Profilim",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.size(48.dp))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(palette.card)
                    .border(2.dp, palette.accentBright, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (userRole) {
                        UserRole.ADMIN -> Icons.Outlined.AdminPanelSettings
                        UserRole.STAFF -> Icons.Outlined.Badge
                        UserRole.CUSTOMER -> Icons.Outlined.Person
                    },
                    contentDescription = "Profil",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(48.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = displayName.ifBlank { "Raks Misafiri" },
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
            if (phone.isNotBlank() || !userEmail.isNullOrBlank()) {
                Text(
                    text = phone.ifBlank { userEmail.orEmpty() },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.accentSoft,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = roleTitle,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.accentBright,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            if (loyaltyEnabled && userRole == UserRole.CUSTOMER) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "🎁 Sadakat Puanı: $loyaltyPoints / $loyaltyTargetPoints",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (userRole == UserRole.CUSTOMER) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileKpiChip(
                    title = "Randevu",
                    value = visitCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                ProfileKpiChip(
                    title = if (loyaltyEnabled) "Puan" else "Yorumlar",
                    value = if (loyaltyEnabled) "$loyaltyPoints/$loyaltyTargetPoints" else "$reviewCount",
                    modifier = Modifier.weight(1f)
                )
                ProfileKpiChip(
                    title = "Favori Usta",
                    value = favoriteStaffName ?: "Seçilmedi",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        RaksCard(contentPadding = PaddingValues(vertical = 4.dp)) {
            ProfileMenuRow(
                icon = Icons.Outlined.Person,
                title = "Bilgilerim",
                subtitle = if (showEditInfo) "Ad soyad ve telefonu düzenle" else null,
                onClick = { showEditInfo = !showEditInfo },
                testTag = "profile_my_info"
            )
            AnimatedVisibility(visible = showEditInfo) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = onNameChange,
                        label = { Text("Ad Soyad") },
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
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = onPhoneChange,
                        label = { Text("Telefon") },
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
                        modifier = Modifier.fillMaxWidth()
                    )
                    RaksPrimaryButton(
                        text = "Bilgileri Kaydet",
                        onClick = {
                            onSaveProfileInfo()
                            showEditInfo = false
                        },
                        testTag = "save_profile_info_button"
                    )
                }
            }
            HorizontalDivider(color = palette.border, modifier = Modifier.padding(horizontal = 16.dp))

            ProfileMenuRow(
                icon = Icons.Outlined.EventNote,
                title = "Randevu Geçmişim",
                onClick = onGoToAppointments,
                testTag = "profile_appointments"
            )
            HorizontalDivider(color = palette.border, modifier = Modifier.padding(horizontal = 16.dp))

            ProfileMenuRow(
                icon = when (userRole) {
                    UserRole.ADMIN -> Icons.Outlined.AdminPanelSettings
                    UserRole.STAFF -> Icons.Outlined.Badge
                    UserRole.CUSTOMER -> Icons.Outlined.ContentCut
                },
                title = when (userRole) {
                    UserRole.ADMIN -> "Yönetici Paneli (Dükkan, Kadro, İzinler)"
                    UserRole.STAFF -> "Personel Paneli (Çalışma & İzin Saatlerim)"
                    UserRole.CUSTOMER -> "Ustalarımız & Kadro ($staffCount Berber)"
                },
                subtitle = when (userRole) {
                    UserRole.ADMIN -> "$staffCount personel · Dükkan ayarları"
                    UserRole.STAFF -> "Kendi mesai ve izin durumunuz"
                    UserRole.CUSTOMER -> "Çalışma saatleri ve randevu"
                },
                onClick = onGoToStaff,
                testTag = "profile_staff_management"
            )
            HorizontalDivider(color = palette.border, modifier = Modifier.padding(horizontal = 16.dp))

            ProfileMenuRow(
                icon = Icons.Outlined.RateReview,
                title = "Google Yorum Asistanı",
                subtitle = "Google Haritalar değerlendirmeleri",
                onClick = onGoToReviews,
                testTag = "profile_reviews"
            )
            HorizontalDivider(color = palette.border, modifier = Modifier.padding(horizontal = 16.dp))

            ProfileMenuRow(
                icon = Icons.Outlined.StarOutline,
                title = "Google'da Doğrudan Yorum Yap",
                subtitle = "Google Haritalar inceleme sayfası",
                onClick = onOpenGoogleReviews,
                testTag = "profile_google_reviews"
            )
            HorizontalDivider(color = palette.border, modifier = Modifier.padding(horizontal = 16.dp))

            ProfileMenuRow(
                icon = Icons.Outlined.QrCode2,
                title = "Uygulamayı Paylaş (Web & iOS QR)",
                subtitle = "Müşterileriniz için Web App, iOS ve Google Play QR",
                onClick = onGoToDownload,
                testTag = "profile_download_qr"
            )
            HorizontalDivider(color = palette.border, modifier = Modifier.padding(horizontal = 16.dp))

            ProfileMenuRow(
                icon = Icons.Outlined.Call,
                title = "İletişim",
                onClick = { showContactCard = !showContactCard },
                testTag = "profile_contact"
            )
            HorizontalDivider(color = palette.border, modifier = Modifier.padding(horizontal = 16.dp))

            ProfileMenuRow(
                icon = Icons.Outlined.Info,
                title = "Dükkan Hakkında",
                onClick = onGoToAbout,
                testTag = "profile_about_app"
            )
            HorizontalDivider(color = palette.border, modifier = Modifier.padding(horizontal = 16.dp))

            ProfileMenuRow(
                icon = Icons.Outlined.Shield,
                title = "Gizlilik Politikası",
                subtitle = "Veri güvenliği ve hesap silme politikası",
                onClick = onOpenPrivacyPolicy,
                testTag = "profile_privacy_policy"
            )
            HorizontalDivider(color = palette.border, modifier = Modifier.padding(horizontal = 16.dp))

            ProfileMenuRow(
                icon = Icons.AutoMirrored.Outlined.Logout,
                title = "Çıkış Yap",
                tintDanger = true,
                onClick = onSignOutClick,
                testTag = "sign_out_button"
            )
            HorizontalDivider(color = palette.border, modifier = Modifier.padding(horizontal = 16.dp))

            ProfileMenuRow(
                icon = Icons.Outlined.DeleteForever,
                title = if (isDeletingAccount) "Hesap Siliniyor..." else "Hesabımı ve Verilerimi Sil",
                subtitle = "Profil, yorum ve kimlik kaydını kalıcı sil",
                tintDanger = true,
                onClick = {
                    if (!isDeletingAccount) {
                        showDeleteAccountDialog = true
                    }
                },
                testTag = "profile_delete_account_button"
            )
        }

        if (isDeletingAccount) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = palette.danger,
                    strokeWidth = 2.dp
                )
                Text(
                    text = "Hesabınız ve verileriniz siliniyor...",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.danger
                )
            }
        }

        AnimatedVisibility(visible = showContactCard) {
            ShopQuickContactCard(
                onCallClick = onCallShop,
                onWhatsAppClick = onWhatsAppShop
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tintDanger: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = RaksDesign.palette
    val iconTint = if (tintDanger) palette.danger else palette.textPrimary
    val textTint = if (tintDanger) palette.danger else palette.textPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = textTint
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun ProfileKpiChip(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = RaksDesign.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
