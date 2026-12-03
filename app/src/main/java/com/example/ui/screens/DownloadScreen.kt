package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhoneIphone
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SystemUpdate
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.BarberCatalog
import com.example.data.remote.ShopSettingsModel
import com.example.ui.components.RaksCard
import com.example.ui.components.RaksPrimaryButton
import com.example.ui.components.RaksSecondaryButton
import com.example.ui.components.RaksTopHeader
import com.example.ui.theme.RaksDesign
import com.example.util.AppShareHelper
import com.example.util.QrCodeGenerator
import com.example.util.WebAppUpdateInfo

@Composable
fun DownloadScreen(
    shopSettings: ShopSettingsModel?,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    onOpenShopInfo: () -> Unit,
    webAppUpdateInfo: WebAppUpdateInfo? = null,
    isCheckingUpdate: Boolean = false,
    onCheckWebAppUpdate: () -> Unit = {}
) {
    val palette = RaksDesign.palette
    val context = LocalContext.current

    fun normalizeWebUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val fullUrl = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return if (fullUrl.contains("raksberber.com", ignoreCase = true)) "" else fullUrl
    }

    val defaultWebUrl = BarberCatalog.WEB_APP_URL
    val pageUrl = normalizeWebUrl(shopSettings?.downloadPageUrl.orEmpty()).ifBlank { defaultWebUrl }
    val webCode = webAppUpdateInfo?.versionCode ?: 0L
    val fsCode = shopSettings?.latestVersionCode ?: 0L
    val apkUrl = BarberCatalog.resolveDirectApkUrl(
        if (webCode >= fsCode && !webAppUpdateInfo?.apkUrl.isNullOrBlank()) webAppUpdateInfo?.apkUrl
        else shopSettings?.apkDownloadUrl
    )
    val iosUrl = normalizeWebUrl(shopSettings?.iosDownloadUrl.orEmpty()).ifBlank { BarberCatalog.IOS_PWA_URL }

    var selectedQrMode by remember { mutableStateOf(0) } // 0: Web App, 1: iPhone / iOS, 2: Android APK
    val qrContentUrl = when (selectedQrMode) {
        1 -> iosUrl
        2 -> apkUrl
        else -> pageUrl
    }

    val qrBitmap = remember(qrContentUrl) {
        QrCodeGenerator.generateQrBitmap(qrContentUrl, sizePx = 560)
    }

    var copiedMessage by remember { mutableStateOf(false) }

    fun openExternalUrl(rawUrl: String, errorMsg: String) {
        val normalized = normalizeWebUrl(rawUrl)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
        runCatching { context.startActivity(intent) }.onFailure {
            onShowMessage(errorMsg)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RaksTopHeader(
            title = "Uygulama İndir & QR",
            showBack = true,
            onBackClick = onBack,
            onInfoClick = onOpenShopInfo
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Raks Berber Uygulama Paylaşımı",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = palette.accentSoft,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "Yüklü Sürüm: v${BuildConfig.VERSION_NAME} (Kod ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.accentBright,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            val effectiveLatestCode = maxOf(webCode, fsCode)
            val effectiveVerName = (if (webCode >= fsCode) webAppUpdateInfo?.versionName else shopSettings?.latestVersionName)
                ?.ifBlank { null } ?: BuildConfig.VERSION_NAME
            val effectiveNotes = (if (webCode >= fsCode) webAppUpdateInfo?.releaseNotes else shopSettings?.updateNotes)
                .orEmpty()
            val hasNewerApk = effectiveLatestCode > BuildConfig.VERSION_CODE.toLong() && apkUrl.isNotBlank()

            if (hasNewerApk) {
                RaksCard(
                    borderColor = palette.accentBright,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SystemUpdate,
                            contentDescription = "Güncelleme Mevcut",
                            tint = palette.accentBright
                        )
                        Text(
                            text = "Yeni Güncelleme Hazır: v$effectiveVerName",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                    }
                    if (effectiveNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = effectiveNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    RaksPrimaryButton(
                        text = "Güncel APK'yı Doğrudan İndir ve Yükle",
                        onClick = {
                            openExternalUrl(apkUrl, "Güncelleme bağlantısı açılamadı.")
                        },
                        testTag = "btn_update_now"
                    )
                }
            }

            RaksSecondaryButton(
                text = if (isCheckingUpdate) "Web App Sürümü Kontrol Ediliyor..." else "Web App'ten Güncelleme Kontrol Et",
                onClick = onCheckWebAppUpdate,
                borderColor = palette.accentBright,
                textColor = palette.accentBright,
                testTag = "btn_check_webapp_update"
            )

            // QR Mode Selector Tabs (Web App, iPhone iOS, Android APK)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = { selectedQrMode = 0 },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedQrMode == 0) palette.accent else palette.card,
                    border = BorderStroke(1.dp, if (selectedQrMode == 0) palette.accentBright else palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("qr_tab_webapp")
                ) {
                    Text(
                        text = "🌐 Web App",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (selectedQrMode == 0) Color(0xFF120F0A) else palette.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                    )
                }

                Surface(
                    onClick = { selectedQrMode = 1 },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedQrMode == 1) palette.accent else palette.card,
                    border = BorderStroke(1.dp, if (selectedQrMode == 1) palette.accentBright else palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("qr_tab_ios")
                ) {
                    Text(
                        text = "🍏 iPhone / iOS",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (selectedQrMode == 1) Color(0xFF120F0A) else palette.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                    )
                }

                Surface(
                    onClick = { selectedQrMode = 2 },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedQrMode == 2) palette.accent else palette.card,
                    border = BorderStroke(1.dp, if (selectedQrMode == 2) palette.accentBright else palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("qr_tab_apk")
                ) {
                    Text(
                        text = "🤖 Android APK",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (selectedQrMode == 2) Color(0xFF120F0A) else palette.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                    )
                }
            }

            Text(
                text = when (selectedQrMode) {
                    1 -> "iPhone kamerası bu koda tutulduğunda Safari'de doğrudan 'Ana Ekrana Ekle' kurulum penceresi açılır; iOS'ta APK ile birebir uygulama gibi çalışır."
                    2 -> "Kamerayı bu koda tutan Android kullanıcıları en güncel Raks Berber APK dosyasını doğrudan telefonuna indirir.\n(Kurulumda Play Protect uyarısı çıkarsa: 'Daha fazla ayrıntı' ➔ 'Yine de yükle' seçeneğine dokunulur)."
                    else -> "Müşteriler kamerayı bu koda tuttuğunda Raks Berber Web App anında açılır."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )

            // Real Scannable ZXing QR Code Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(2.dp, palette.accent),
                modifier = Modifier.size(236.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "Raks Berber gerçek QR kodu",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(182.dp)
                                .testTag("real_qr_image")
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(182.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "QR oluşturulamadı",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Black
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (selectedQrMode) {
                            1 -> "RAKS BERBER · İPHONE / İOS QR"
                            2 -> "RAKS BERBER · ANDROID APK QR"
                            else -> "RAKS BERBER · WEB APP QR"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.Black
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.cardAlt,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "QR Hedef Adresi:\n$qrContentUrl",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Quick Actions
            RaksSecondaryButton(
                text = "WhatsApp ile Müşteriye Paylaş",
                onClick = {
                    val shareText = when (selectedQrMode) {
                        1 -> "💈 Raks Berber iPhone (iOS) Uygulama Kurulumu:\n$qrContentUrl\n(Safari ile açıp 'Ana Ekrana Ekle' diyerek tam ekran uygulama olarak kurabilirsiniz)"
                        2 -> "💈 Raks Berber Güncel Android APK İndirme Bağlantısı:\n$qrContentUrl"
                        else -> "💈 Raks Berber Online Randevu & Web Uygulaması:\n$qrContentUrl"
                    }
                    val sendIntent = Intent(Intent.ACTION_VIEW).apply {
                        data = Uri.parse("https://wa.me/?text=${Uri.encode(shareText)}")
                    }
                    runCatching { context.startActivity(sendIntent) }
                },
                borderColor = palette.accentBright,
                textColor = palette.accentBright,
                testTag = "btn_share_whatsapp"
            )

            RaksSecondaryButton(
                text = "Web Uygulamasını Tarayıcıda Aç",
                onClick = {
                    openExternalUrl(pageUrl, "Web uygulaması açılamadı.")
                },
                borderColor = palette.accent,
                textColor = palette.accent,
                testTag = "btn_open_web_app"
            )

            // 1. Share Download Link (WhatsApp, SMS, etc.)
            RaksPrimaryButton(
                text = "İndirme Bağlantısını Paylaş (WhatsApp / SMS)",
                onClick = {
                    val target = apkUrl.ifBlank { pageUrl }
                    AppShareHelper.shareDownloadLink(context, target).onFailure { error ->
                        onShowMessage(error.localizedMessage ?: "Bağlantı paylaşılamadı.")
                    }
                },
                testTag = "btn_share_download_link"
            )

            // 2. Android APK Web Link Button
            RaksSecondaryButton(
                text = "Android APK Doğrudan İndir",
                onClick = {
                    val target = apkUrl.ifBlank { pageUrl }
                    if (target.isNotBlank()) {
                        openExternalUrl(target, "APK indirme bağlantısı tarayıcıda açılamadı.")
                    } else {
                        onShowMessage("Web APK linki henüz hazır değil. Üstteki butonla APK dosyasını doğrudan gönderebilirsiniz.")
                    }
                },
                borderColor = palette.accent,
                textColor = palette.accent,
                testTag = "btn_download_apk"
            )

            // 3. iOS / iPhone Link Button
            RaksSecondaryButton(
                text = "iOS / iPhone (Web App & Ana Ekrana Ekle)",
                onClick = {
                    val target = iosUrl.ifBlank { pageUrl }
                    openExternalUrl(target, "iOS bağlantısı tarayıcıda açılamadı.")
                },
                borderColor = palette.textSecondary,
                textColor = palette.textPrimary,
                testTag = "btn_download_ios"
            )

            // 4. Copy Shareable Link Button
            RaksSecondaryButton(
                text = if (copiedMessage) "Link Kopyalandı (Paylaşmaya Hazır)" else "Seçili Bağlantıyı Kopyala",
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Raks Berber Bağlantı", qrContentUrl))
                    copiedMessage = true
                    onShowMessage("Bağlantı panoya kopyalandı.")
                },
                borderColor = palette.success,
                textColor = palette.success,
                testTag = "btn_copy_download_link"
            )

            RaksCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Otomatik Senkronizasyon & Güncelleme",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Mobil uygulama her açıldığında Web App üzerindeki sürüm bilgisini otomatik kontrol eder; yeni APK yayınlandığında güncelleme bildirimi otomatik görünür ve tüm randevular anlık eşzamanlanır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}
