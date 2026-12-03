package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RaksDesign

private val ALL_DAYS = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
private val START_TIME_OPTIONS = listOf(
    "07:00", "08:00", "08:30", "09:00", "09:30",
    "10:00", "10:30", "11:00", "12:00", "13:00"
)
private val END_TIME_OPTIONS = listOf(
    "17:00", "18:00", "19:00", "20:00", "21:00",
    "21:30", "22:00", "22:30", "23:00", "23:30", "00:00", "01:00"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkSchedulePickerDialog(
    title: String,
    initialSchedule: String,
    showDaySelector: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (formattedSchedule: String, dayPart: String, startTime: String, endTime: String) -> Unit
) {
    val palette = RaksDesign.palette

    val parsedInitialTimes = remember(initialSchedule) {
        val regex = Regex("""(\d{2}:\d{2})\s*-\s*(\d{2}:\d{2})""")
        val match = regex.find(initialSchedule)
        val start = match?.groupValues?.getOrNull(1) ?: "09:00"
        val end = match?.groupValues?.getOrNull(2) ?: "23:00"
        start to end
    }

    val initialDays = remember(initialSchedule) {
        when {
            initialSchedule.contains("Pzt-Cmt", ignoreCase = true) ->
                setOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt")
            initialSchedule.contains("Hafta İçi", ignoreCase = true) ->
                setOf("Pzt", "Sal", "Çar", "Per", "Cum")
            else -> {
                val matched = ALL_DAYS.filter { initialSchedule.contains(it, ignoreCase = true) }.toSet()
                if (matched.isNotEmpty()) matched else ALL_DAYS.toSet()
            }
        }
    }

    var selectedDays by remember { mutableStateOf(initialDays) }
    var selectedStart by remember { mutableStateOf(parsedInitialTimes.first) }
    var selectedEnd by remember { mutableStateOf(parsedInitialTimes.second) }

    val dayPartResult = remember(selectedDays) {
        val ordered = ALL_DAYS.filter { it in selectedDays }
        when {
            ordered.size == 7 || ordered.isEmpty() -> "Her Gün"
            ordered == listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt") -> "Pzt-Cmt"
            ordered == listOf("Pzt", "Sal", "Çar", "Per", "Cum") -> "Hafta İçi"
            else -> ordered.joinToString(",")
        }
    }

    val formattedResult = remember(dayPartResult, selectedStart, selectedEnd, showDaySelector) {
        if (!showDaySelector) {
            "$selectedStart - $selectedEnd"
        } else {
            val full = "$dayPartResult · $selectedStart - $selectedEnd"
            if (full.length <= 40) full else "$dayPartResult $selectedStart-$selectedEnd".take(40)
        }
    }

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
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "Seçilen Program",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = formattedResult,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentBright
                        )
                    }
                }

                if (showDaySelector) {
                    Text(
                        text = "Çalışma Günleri",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Her Gün" to ALL_DAYS.toSet(),
                            "Pzt-Cmt" to setOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt"),
                            "Hafta İçi" to setOf("Pzt", "Sal", "Çar", "Per", "Cum")
                        ).forEach { (label, preset) ->
                            val active = selectedDays == preset
                            FilterChip(
                                selected = active,
                                onClick = { selectedDays = preset },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent,
                                    selectedLabelColor = palette.primaryButtonText,
                                    containerColor = palette.cardAlt,
                                    labelColor = palette.textPrimary
                                )
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ALL_DAYS.forEach { day ->
                            val isSelected = day in selectedDays
                            Surface(
                                onClick = {
                                    selectedDays = if (isSelected && selectedDays.size > 1) {
                                        selectedDays - day
                                    } else {
                                        selectedDays + day
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) palette.accent else palette.cardAlt,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) palette.accent else palette.border
                                ),
                                modifier = Modifier.testTag("day_chip_$day")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = day,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isSelected) palette.primaryButtonText else palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = if (showDaySelector) "Başlangıç Saati" else "Dükkan Açılış Saati",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    START_TIME_OPTIONS.forEach { time ->
                        val isSelected = selectedStart == time
                        Surface(
                            onClick = { selectedStart = time },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) palette.accent else palette.cardAlt,
                            border = BorderStroke(1.dp, if (isSelected) palette.accent else palette.border)
                        ) {
                            Text(
                                text = time,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSelected) palette.primaryButtonText else palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Text(
                    text = if (showDaySelector) "Bitiş Saati" else "Dükkan Kapanış Saati",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    END_TIME_OPTIONS.forEach { time ->
                        val isSelected = selectedEnd == time
                        Surface(
                            onClick = { selectedEnd = time },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) palette.accent else palette.cardAlt,
                            border = BorderStroke(1.dp, if (isSelected) palette.accent else palette.border)
                        ) {
                            Text(
                                text = time,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSelected) palette.primaryButtonText else palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(formattedResult, dayPartResult, selectedStart, selectedEnd) },
                modifier = Modifier.testTag("confirm_schedule_picker")
            ) {
                Text("Seç & Uygula", color = palette.accentBright, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal", color = palette.textSecondary)
            }
        }
    )
}
