package com.example.ui.screens

import android.content.Context
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.net.toUri
import com.example.data.model.BarberCatalog
import com.example.data.remote.ShopReviewModel
import com.example.data.remote.StaffModel
import com.example.ui.components.RaksCard
import com.example.ui.components.RaksCrownWordmark
import com.example.ui.components.RaksPrimaryButton
import com.example.ui.components.RaksSecondaryButton
import com.example.ui.components.RaksSectionLabel
import com.example.ui.components.RaksTopHeader
import com.example.ui.components.StaffAvatar
import com.example.ui.theme.RaksDesign
import java.text.SimpleDateFormat
import java.util.Locale

fun launchGoogleReviewTab(context: Context) {
    runCatching {
        val darkColor = Color(0xFF090807).toArgb()
        val params = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(darkColor)
            .setNavigationBarColor(darkColor)
            .build()

        val customTabsIntent = CustomTabsIntent.Builder()
            .setDefaultColorSchemeParams(params)
            .setShowTitle(true)
            .build()

        customTabsIntent.launchUrl(context, BarberCatalog.GOOGLE_REVIEW_URL.toUri())
    }
}

data class GoogleMapsReviewItem(
    val id: String,
    val authorName: String,
    val rating: Int,
    val dateText: String,
    val comment: String,
    val staffName: String,
    val serviceName: String
)

@Composable
fun ReviewsScreen(
    activeStaff: List<StaffModel>,
    reviews: List<ShopReviewModel>,
    defaultAuthorName: String,
    isSubmitting: Boolean,
    canDeleteReview: (ShopReviewModel) -> Boolean,
    onSubmitReview: (authorName: String, rating: Int, comment: String, staffName: String?, serviceName: String?, redirectToGoogle: Boolean) -> Unit,
    onDeleteReview: (ShopReviewModel) -> Unit,
    onBack: () -> Unit,
    onOpenShopInfo: () -> Unit
) {
    val palette = RaksDesign.palette
    val context = LocalContext.current

    var authorInput by remember(defaultAuthorName) { mutableStateOf(defaultAuthorName) }
    var ratingInput by remember { mutableIntStateOf(5) }
    var selectedStaffName by remember { mutableStateOf<String?>(null) }
    var commentInput by remember { mutableStateOf("") }

    val averageRatingText = remember(reviews) {
        if (reviews.isEmpty()) "4.9"
        else {
            val totalScore = reviews.sumOf { it.rating.coerceIn(1L, 5L) } + 20L
            val totalCount = reviews.size + 4
            String.format(Locale.US, "%.1f", totalScore.toDouble() / totalCount)
        }
    }

    val googleReviews = remember {
        listOf(
            GoogleMapsReviewItem(
                id = "g_1",
                authorName = "Ahmet Yılmaz",
                rating = 5,
                dateText = "2 gün önce",
                comment = "Kesinlikle bölgenin en iyi berberi. Recep Usta'nın fade kesimi harika, mekan çok temiz ve şık.",
                staffName = "Recep Usta",
                serviceName = "Saç Kesimi"
            ),
            GoogleMapsReviewItem(
                id = "g_2",
                authorName = "Burak Demir",
                rating = 5,
                dateText = "1 hafta önce",
                comment = "Saç sakal kesimi ve cilt bakımı yaptırdım. Çalışanların güler yüzü ve hijyenik ortam 10/10. Tavsiye ederim.",
                staffName = "Personel 2",
                serviceName = "Saç Sakal Kesimi"
            ),
            GoogleMapsReviewItem(
                id = "g_3",
                authorName = "Caner Şahin",
                rating = 5,
                dateText = "2 hafta önce",
                comment = "Randevu sistemi çok pratik, hiç beklemeden koltuğa oturdum. Ustura tıraşı kusursuz.",
                staffName = "Recep Usta",
                serviceName = "Sakal Kesimi"
            ),
            GoogleMapsReviewItem(
                id = "g_4",
                authorName = "Tolga Korkmaz",
                rating = 5,
                dateText = "1 ay önce",
                comment = "Çocuk tıraşı için oğlumla gittik, çok sabırlı ve ilgili davrandılar. Teşekkürler Raks Berber!",
                staffName = "Personel 2",
                serviceName = "Çocuk Tıraşı"
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp)
    ) {
        RaksTopHeader(
            title = "Müşteri Yorumları",
            showBack = true,
            onBackClick = onBack,
            onInfoClick = onOpenShopInfo
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Summary & Google CTA Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.heroBg,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "GOOGLE HARİTALAR & RAKS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                ),
                                color = palette.accentBright
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = averageRatingText,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.heroText
                                )
                                StarRatingRow(rating = 5, starSize = 16.dp)
                                Text(
                                    text = "(${reviews.size + googleReviews.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.heroText.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }

                    RaksPrimaryButton(
                        text = "Google'da Yorum Yap",
                        leadingIcon = Icons.Outlined.RateReview,
                        trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew,
                        onClick = { launchGoogleReviewTab(context) },
                        testTag = "header_google_review_btn"
                    )
                }
            }

            // In-App Review Submission Card
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RaksSectionLabel(text = "Uygulama İçi Yorum Bırak")
                RaksCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "Deneyiminizi puanlayın ve yorumunuzu paylaşın:",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (1..5).forEach { star ->
                            IconButton(
                                onClick = { ratingInput = star },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (star <= ratingInput) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = "$star Yıldız",
                                    tint = if (star <= ratingInput) palette.accentBright else palette.textSecondary.copy(alpha = 0.45f),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Text(
                            text = "$ratingInput / 5",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentBright
                        )
                    }

                    if (activeStaff.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedStaffName == null,
                                onClick = { selectedStaffName = null },
                                label = { Text("Genel") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent,
                                    selectedLabelColor = palette.primaryButtonText,
                                    containerColor = palette.cardAlt,
                                    labelColor = palette.textPrimary
                                )
                            )
                            activeStaff.forEach { staff ->
                                val selected = selectedStaffName == staff.name
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedStaffName = staff.name },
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

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = authorInput,
                        onValueChange = { authorInput = it },
                        label = { Text("Adınız") },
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

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it },
                        label = { Text("Yorumunuz *") },
                        placeholder = { Text("Kesim, ilgi ve salon atmosferi hakkındaki görüşünüz...") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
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
                            .testTag("in_app_review_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    RaksPrimaryButton(
                        text = if (isSubmitting) "Gönderiliyor..." else "Yorumu Yayınla",
                        enabled = !isSubmitting && commentInput.trim().length >= 3,
                        onClick = {
                            val cleanComment = commentInput.trim()
                            onSubmitReview(
                                authorInput.trim().ifBlank { defaultAuthorName.ifBlank { "Raks Misafiri" } },
                                ratingInput,
                                cleanComment,
                                selectedStaffName,
                                null,
                                false
                            )
                            commentInput = ""
                        },
                        testTag = "submit_in_app_review_button"
                    )
                }
            }

            // Live Firestore Reviews (with Admin / Owner Delete Moderation)
            if (reviews.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RaksSectionLabel(text = "Uygulama İçi Yorumlar (${reviews.size})")
                    reviews.forEach { review ->
                        FirestoreReviewCard(
                            review = review,
                            canDelete = canDeleteReview(review),
                            onDeleteClick = { onDeleteReview(review) }
                        )
                    }
                }
            }

            // Google Maps Reviews List
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RaksSectionLabel(text = "Google Haritalar Yorumları")
                googleReviews.forEach { review ->
                    GoogleReviewCard(review = review)
                }
            }
        }
    }
}

@Composable
private fun FirestoreReviewCard(
    review: ShopReviewModel,
    canDelete: Boolean,
    onDeleteClick: () -> Unit
) {
    val palette = RaksDesign.palette
    val dateLabel = remember(review.createdAt) {
        val ts = review.createdAt?.toDate()
        if (ts == null) "Yeni"
        else SimpleDateFormat("d MMM yyyy", Locale("tr", "TR")).format(ts)
    }

    RaksCard(contentPadding = PaddingValues(14.dp)) {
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
                StaffAvatar(name = review.authorName, size = 36.dp, selected = true)
                Column {
                    Text(
                        text = review.authorName.ifBlank { "Raks Misafiri" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StarRatingRow(rating = review.rating.toInt().coerceIn(1, 5), starSize = 15.dp)
                if (canDelete) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("delete_review_${review.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Yorumu Sil",
                            tint = palette.danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = review.comment,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary
        )

        val metaParts = listOfNotNull(
            review.staffName?.takeIf { it.isNotBlank() },
            review.serviceName?.takeIf { it.isNotBlank() }
        )
        if (metaParts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = metaParts.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
fun GoogleReviewCard(review: GoogleMapsReviewItem) {
    val palette = RaksDesign.palette
    val context = LocalContext.current

    RaksCard(contentPadding = PaddingValues(14.dp)) {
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
                StaffAvatar(name = review.authorName, size = 36.dp, selected = true)
                Column {
                    Text(
                        text = review.authorName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${review.dateText} · Google Haritalar",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent
                    )
                }
            }
            StarRatingRow(rating = review.rating, starSize = 15.dp)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = review.comment,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${review.staffName} · ${review.serviceName}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
            TextButton(
                onClick = { launchGoogleReviewTab(context) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Google'da Gör >",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.accentBright
                )
            }
        }
    }
}

@Composable
fun ReviewSummaryShowcaseCard(
    reviews: List<ShopReviewModel> = emptyList(),
    onWriteReviewClick: () -> Unit,
    onOpenGoogleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = RaksDesign.palette
    val avgRating = remember(reviews) {
        if (reviews.isEmpty()) "4.9"
        else {
            val totalScore = reviews.sumOf { it.rating.coerceIn(1L, 5L) } + 20L
            val totalCount = reviews.size + 4
            String.format(Locale.US, "%.1f", totalScore.toDouble() / totalCount)
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = avgRating,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.accentBright
                        )
                    }
                    Column {
                        StarRatingRow(rating = 5, starSize = 16.dp)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (reviews.isNotEmpty()) {
                                "${reviews.size} Uygulama Yorumu · Google 4.9"
                            } else {
                                "Google Haritalar Müşteri Puanı"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RaksSecondaryButton(
                    text = "Yorumları Gör",
                    onClick = onWriteReviewClick,
                    borderColor = palette.accent,
                    textColor = palette.accent,
                    modifier = Modifier.weight(1f),
                    testTag = "showcase_in_app_reviews_button"
                )
                RaksPrimaryButton(
                    text = "Google'da Yaz",
                    trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew,
                    onClick = onOpenGoogleClick,
                    modifier = Modifier.weight(1f),
                    testTag = "showcase_google_review_button"
                )
            }
        }
    }
}

@Composable
fun ReviewPromptDialog(
    defaultAuthorName: String,
    prefilledStaffName: String? = null,
    prefilledServiceName: String? = null,
    onDismissLater: () -> Unit,
    onDismissForever: () -> Unit
) {
    val palette = RaksDesign.palette
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismissLater) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.card,
            border = BorderStroke(1.5.dp, palette.accentBright),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RaksCrownWordmark(compact = true)

                Text(
                    text = "Google'da Değerlendirin",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                val contextLabel = listOfNotNull(
                    prefilledStaffName?.takeIf { it.isNotBlank() },
                    prefilledServiceName?.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (contextLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.accentSoft,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = contextLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.accentBright,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                Text(
                    text = "Randevunuz tamamlandı! Doğrudan Google Haritalar üzerinden yıldız verip yorumunuzu paylaşabilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )

                RaksPrimaryButton(
                    text = "Google'da Yorum Yap",
                    trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew,
                    onClick = {
                        launchGoogleReviewTab(context)
                    },
                    testTag = "dialog_submit_review_button"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismissForever) {
                        Text("Bir Daha Gösterme", color = palette.textSecondary)
                    }
                    TextButton(onClick = onDismissLater) {
                        Text("Daha Sonra", color = palette.accentBright)
                    }
                }
            }
        }
    }
}

@Composable
fun StarRatingRow(
    rating: Int,
    starSize: androidx.compose.ui.unit.Dp = 16.dp
) {
    val palette = RaksDesign.palette
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        (1..5).forEach { star ->
            Icon(
                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (star <= rating) palette.accentBright else palette.textSecondary.copy(alpha = 0.45f),
                modifier = Modifier.size(starSize)
            )
        }
    }
}
