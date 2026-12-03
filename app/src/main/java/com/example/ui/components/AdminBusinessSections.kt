package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ServiceItem
import com.example.data.remote.ShopSettingsModel
import com.example.ui.theme.RaksDesign

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminServicesAndPricingSection(
    services: List<ServiceItem>,
    showPrices: Boolean,
    onTogglePriceVisibility: (Boolean) -> Unit,
    onAddService: (name: String, subtitle: String, durationMinutes: Int, priceTl: Int) -> Unit,
    onUpdateService: (serviceId: String, name: String, subtitle: String, durationMinutes: Int, priceTl: Int, active: Boolean) -> Unit,
    onDeleteService: (serviceId: String) -> Unit
) {
    val palette = RaksDesign.palette
    val switchThumbColor = if (palette.isDark) Color(0xFF0A140E) else Color.White

    var editingService by remember { mutableStateOf<ServiceItem?>(null) }
    var showAddServiceDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RaksSectionLabel(text = "Hizmetler & Fiyat Yönetimi (${services.size})")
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
                    Icon(
                        imageVector = if (showPrices) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = "Fiyat görünürlüğü",
                        tint = if (showPrices) palette.accent else palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Fiyatları Müşterilere Göster",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = if (showPrices) {
                                "Müşteriler hizmet fiyatlarını (₺) görebilir."
                            } else {
                                "Fiyatlar müşterilerden gizlendi; yalnızca süre görünür."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
                Switch(
                    checked = showPrices,
                    onCheckedChange = onTogglePriceVisibility,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = switchThumbColor,
                        checkedTrackColor = palette.success
                    ),
                    modifier = Modifier.testTag("toggle_price_visibility_switch")
                )
            }

            HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 10.dp))

            services.forEachIndexed { idx, service ->
                if (idx > 0) {
                    HorizontalDivider(
                        color = palette.border.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = service.name,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (service.active) palette.textPrimary else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.accentSoft
                            ) {
                                Text(
                                    text = "${service.priceTl} ₺ · ${service.durationMinutes} dk",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accentBright,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (service.subtitle.isNotBlank()) {
                            Text(
                                text = service.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { editingService = service },
                            modifier = Modifier.size(38.dp).testTag("edit_service_${service.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Hizmeti düzenle",
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (services.size > 1) {
                            IconButton(
                                onClick = { onDeleteService(service.id) },
                                modifier = Modifier.size(38.dp).testTag("delete_service_${service.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Hizmeti sil",
                                    tint = palette.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            RaksSecondaryButton(
                text = "+ Yeni Hizmet Ekle",
                onClick = { showAddServiceDialog = true },
                borderColor = palette.accent,
                textColor = palette.accent,
                modifier = Modifier.fillMaxWidth(),
                testTag = "add_new_service_button"
            )
        }
    }

    if (showAddServiceDialog) {
        ServiceEditorDialog(
            title = "Yeni Hizmet Ekle",
            initialService = null,
            onDismiss = { showAddServiceDialog = false },
            onSave = { name, subtitle, duration, price, _ ->
                onAddService(name, subtitle, duration, price)
                showAddServiceDialog = false
            }
        )
    }

    if (editingService != null) {
        val target = editingService!!
        ServiceEditorDialog(
            title = "${target.name} — Düzenle",
            initialService = target,
            onDismiss = { editingService = null },
            onSave = { name, subtitle, duration, price, active ->
                onUpdateService(target.id, name, subtitle, duration, price, active)
                editingService = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServiceEditorDialog(
    title: String,
    initialService: ServiceItem?,
    onDismiss: () -> Unit,
    onSave: (name: String, subtitle: String, durationMinutes: Int, priceTl: Int, active: Boolean) -> Unit
) {
    val palette = RaksDesign.palette
    val switchThumbColor = if (palette.isDark) Color(0xFF0A140E) else Color.White
    var name by remember { mutableStateOf(initialService?.name.orEmpty()) }
    var subtitle by remember { mutableStateOf(initialService?.subtitle.orEmpty()) }
    var duration by remember { mutableStateOf((initialService?.durationMinutes ?: 30).toString()) }
    var price by remember { mutableStateOf((initialService?.priceTl ?: 250).toString()) }
    var active by remember { mutableStateOf(initialService?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Hizmet Adı *") },
                    placeholder = { Text("Örn. Saç & Sakal VIP") },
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
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Açıklama") },
                    placeholder = { Text("Yıkama, fön ve maske dahil") },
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Ücret (₺)") },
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
                        value = duration,
                        onValueChange = { duration = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Süre (dk)") },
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
                }
                if (initialService != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hizmet Randevuya Açık",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        Switch(
                            checked = active,
                            onCheckedChange = { active = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = switchThumbColor,
                                checkedTrackColor = palette.success
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val dur = duration.toIntOrNull()?.coerceIn(5, 240) ?: 30
                    val pr = price.toIntOrNull()?.coerceIn(0, 50000) ?: 0
                    if (name.trim().length >= 2) {
                        onSave(name.trim(), subtitle.trim(), dur, pr, active)
                    }
                }
            ) {
                Text("Kaydet", color = palette.accentBright, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal", color = palette.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminLoyaltyProgramSection(
    shopSettings: ShopSettingsModel?,
    onSaveLoyaltySettings: (
        enabled: Boolean,
        pointsPerVisit: Long,
        targetPoints: Long,
        rewardTitle: String,
        rewardNote: String
    ) -> Unit
) {
    val palette = RaksDesign.palette
    val switchThumbColor = if (palette.isDark) Color(0xFF0A140E) else Color.White

    var enabled by remember { mutableStateOf(shopSettings?.loyaltyEnabled ?: true) }
    var perVisitInput by remember {
        mutableStateOf((shopSettings?.loyaltyPointsPerVisit ?: 10L).toString())
    }
    var targetInput by remember {
        mutableStateOf((shopSettings?.loyaltyTargetPoints ?: 50L).toString())
    }
    var rewardTitleInput by remember {
        mutableStateOf(shopSettings?.loyaltyRewardTitle ?: "Ücretsiz Saç veya Cilt Bakımı")
    }
    var rewardNoteInput by remember {
        mutableStateOf(
            shopSettings?.loyaltyRewardNote
                ?: "Hedef puana ulaşınca randevu özetinde ödülünüzü kullanabilirsiniz."
        )
    }

    LaunchedEffect(
        shopSettings?.loyaltyEnabled,
        shopSettings?.loyaltyPointsPerVisit,
        shopSettings?.loyaltyTargetPoints,
        shopSettings?.loyaltyRewardTitle,
        shopSettings?.loyaltyRewardNote
    ) {
        if (shopSettings != null) {
            enabled = shopSettings.loyaltyEnabled
            perVisitInput = shopSettings.loyaltyPointsPerVisit.toString()
            targetInput = shopSettings.loyaltyTargetPoints.toString()
            rewardTitleInput = shopSettings.loyaltyRewardTitle
            rewardNoteInput = shopSettings.loyaltyRewardNote
        }
    }

    val perVisitNum = perVisitInput.toLongOrNull()?.coerceIn(1L, 1000L) ?: 10L
    val targetNum = targetInput.toLongOrNull()?.coerceIn(1L, 10000L) ?: 50L

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RaksSectionLabel(text = "Sadakat & Puan Sistemi (Detaylı Ayar)")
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
                    Icon(
                        imageVector = Icons.Outlined.CardGiftcard,
                        contentDescription = "Sadakat Sistemi",
                        tint = if (enabled) palette.accentBright else palette.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = if (enabled) "Sadakat & Puan Aktif" else "Sadakat & Puan Kapalı",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (enabled) palette.accentBright else palette.textPrimary
                        )
                        Text(
                            text = if (enabled) {
                                "Müşteriler randevu aldıkça puan biriktirir."
                            } else {
                                "Kapalı: Puan sayılmaz ve müşterilere puan kartı gösterilmez."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { next ->
                        enabled = next
                        onSaveLoyaltySettings(
                            next,
                            perVisitNum,
                            targetNum,
                            rewardTitleInput,
                            rewardNoteInput
                        )
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = switchThumbColor,
                        checkedTrackColor = palette.success
                    ),
                    modifier = Modifier.testTag("loyalty_enabled_switch")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Her Randevuda Verilecek Puan:",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(5L, 10L, 15L, 20L, 25L, 50L).forEach { pts ->
                    FilterChip(
                        selected = perVisitNum == pts,
                        onClick = { perVisitInput = pts.toString() },
                        label = { Text("+$pts Puan") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent,
                            selectedLabelColor = palette.primaryButtonText,
                            containerColor = palette.cardAlt,
                            labelColor = palette.textPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = perVisitInput,
                    onValueChange = { perVisitInput = it.filter { c -> c.isDigit() } },
                    label = { Text("Randevu Puanı") },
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
                    modifier = Modifier.weight(1f).testTag("loyalty_per_visit_input")
                )
                OutlinedTextField(
                    value = targetInput,
                    onValueChange = { targetInput = it.filter { c -> c.isDigit() } },
                    label = { Text("Ödül Hedefi (Puan)") },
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
                    modifier = Modifier.weight(1f).testTag("loyalty_target_input")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Hızlı Hedef Seçimi:",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(30L, 50L, 100L, 150L, 200L).forEach { target ->
                    FilterChip(
                        selected = targetNum == target,
                        onClick = { targetInput = target.toString() },
                        label = { Text("$target Puan") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accent,
                            selectedLabelColor = palette.primaryButtonText,
                            containerColor = palette.cardAlt,
                            labelColor = palette.textPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = rewardTitleInput,
                onValueChange = { rewardTitleInput = it },
                label = { Text("Kazanılacak Ödül Adı") },
                placeholder = { Text("Örn. Ücretsiz Saç Kesimi veya Cilt Bakımı") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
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
                modifier = Modifier.fillMaxWidth().testTag("loyalty_reward_title_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = rewardNoteInput,
                onValueChange = { rewardNoteInput = it },
                label = { Text("Müşteriye Görünen Açıklama") },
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
                modifier = Modifier.fillMaxWidth().testTag("loyalty_reward_note_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.accentSoft,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                val visitsNeeded = ((targetNum + perVisitNum - 1) / perVisitNum).coerceAtLeast(1L)
                Text(
                    text = if (enabled) {
                        "Önizleme: Her randevuda +$perVisitNum puan kazanılır ($visitsNeeded randevuda \"$rewardTitleInput\" kazanılır)."
                    } else {
                        "Önizleme: Sadakat sistemi şu an KAPALI. Açtığınızda bu kurallar geçerli olur."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentBright,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            RaksPrimaryButton(
                text = "Sadakat & Puan Ayarlarını Kaydet",
                onClick = {
                    onSaveLoyaltySettings(
                        enabled,
                        perVisitNum,
                        targetNum,
                        rewardTitleInput,
                        rewardNoteInput
                    )
                },
                testTag = "save_loyalty_settings_button"
            )
        }
    }
}
