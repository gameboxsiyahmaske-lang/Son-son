package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CleanHands
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.BarberCatalog
import com.example.data.remote.ShopReviewModel
import com.example.data.remote.ShopSettingsModel
import com.example.ui.components.RaksCard
import com.example.ui.components.RaksCrownWordmark
import com.example.ui.components.RaksTopHeader
import com.example.ui.components.ShopQuickContactCard
import com.example.ui.theme.RaksDesign
import com.example.util.DateTimeUtils

@Composable
fun AboutScreen(
    reviews: List<ShopReviewModel>,
    shopSettings: ShopSettingsModel? = null,
    onGoToReviews: () -> Unit,
    onOpenGoogleReviews: () -> Unit,
    onOpenShopInfo: () -> Unit,
    onCallShop: () -> Unit,
    onWhatsAppShop: () -> Unit,
    onGoToDownload: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {}
) {
    val palette = RaksDesign.palette
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        RaksTopHeader(
            title = "Hakkımızda",
            onInfoClick = onOpenShopInfo
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            RaksCrownWordmark(withHalo = true)

            Text(
                text = "Raks Barber olarak, her zaman daha iyi bir görünüm ve daha özgüvenli bir siz için buradayız.",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            // 3 Pillars matching reference Screen 7
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AboutPillar(
                    icon = Icons.Outlined.Shield,
                    label = "Profesyonel\nHizmet",
                    modifier = Modifier.weight(1f)
                )
                AboutPillar(
                    icon = Icons.Outlined.CleanHands,
                    label = "Hijyenik\nOrtam",
                    modifier = Modifier.weight(1f)
                )
                AboutPillar(
                    icon = Icons.Outlined.AutoAwesome,
                    label = "Modern\nSalon",
                    modifier = Modifier.weight(1f)
                )
            }

            // Salon interior showcase banner
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
                shape = RoundedCornerShape(18.dp),
                color = palette.heroCard,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(R.drawable.img_raks_interior_1796253013873)
                            .size(900, 420)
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
                                Brush.verticalGradient(
                                    listOf(
                                        palette.heroBg.copy(alpha = 0.12f),
                                        palette.heroBg.copy(alpha = 0.65f)
                                    )
                                )
                            )
                    )
                }
            }

            RaksCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccessTime,
                        contentDescription = "Çalışma Saatleri",
                        tint = palette.accentBright
                    )
                    Column {
                        Text(
                            text = "Çalışma Saatleri",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = DateTimeUtils.formatShopHoursLabel(shopSettings),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.border)
                val currentAddress = shopSettings?.shopAddress?.ifBlank { BarberCatalog.SHOP_ADDRESS }
                    ?: BarberCatalog.SHOP_ADDRESS
                val context = LocalContext.current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val mapUri = Uri.parse(
                                "https://www.google.com/maps/search/?api=1&query=${Uri.encode(currentAddress)}"
                            )
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, mapUri))
                            }
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = "Adres",
                        tint = palette.accentBright
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Adres",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = currentAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.accentSoft
                    ) {
                        Text(
                            text = "Haritada Aç",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.accentBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            ReviewSummaryShowcaseCard(
                reviews = reviews,
                onWriteReviewClick = onGoToReviews,
                onOpenGoogleClick = onOpenGoogleReviews
            )

            // Web App & QR Sharing Card
            RaksCard(
                borderColor = palette.accentBright,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCode2,
                        contentDescription = "Web App & QR",
                        tint = palette.accentBright,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Web App & iPhone QR Paylaşımı",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Müşterileriniz iPhone veya Android'den tarayıcıyla hemen randevu alabilir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Surface(
                        onClick = onGoToDownload,
                        shape = RoundedCornerShape(8.dp),
                        color = palette.accentSoft
                    ) {
                        Text(
                            text = "QR Aç >",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Privacy Policy Card
            RaksCard(
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .clickable(onClick = onOpenPrivacyPolicy)
                    .testTag("about_privacy_policy_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = "Gizlilik Politikası",
                        tint = palette.accentBright,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gizlilik Politikası & Hesap Silme",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Kişisel verilerinizin korunması ve veri silme haklarınız",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.accentSoft
                    ) {
                        Text(
                            text = "Görüntüle >",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            ShopQuickContactCard(
                onCallClick = onCallShop,
                onWhatsAppClick = onWhatsAppShop
            )
        }
    }
}

@Composable
private fun AboutPillar(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = RaksDesign.palette
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(palette.card)
                .border(1.3.dp, palette.accent.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.accentBright,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )
    }
}
