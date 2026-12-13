package com.kontranik.easycycle.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.toColorInt
import com.kontranik.easycycle.R
import com.kontranik.easycycle.database.CalendarEvent
import com.kontranik.easycycle.helper.TimeHelper
import com.kontranik.easycycle.ui.settings.elements.SettingsCard
import com.kontranik.easycycle.ui.settings.elements.SettingsColor
import com.kontranik.easycycle.ui.settings.elements.toHexCodeWithAlpha
import com.kontranik.easycycle.ui.shared.DatePickerModal
import com.kontranik.easycycle.ui.theme.EasyCycleTheme
import com.kontranik.easycycle.ui.theme.paddingMedium
import com.kontranik.easycycle.ui.theme.paddingSmall
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

private data class EventPreset(
    val titleRes: Int,
    val defaultColor: String
)

private val defaultEventPresets = listOf(
    EventPreset(R.string.event_preset_spotting, "#FFE53935"),
    EventPreset(R.string.event_preset_headache, "#FF8E24AA"),
    EventPreset(R.string.event_preset_abdominal_pain, "#FFFB8C00"),
    EventPreset(R.string.event_preset_mood_swings, "#FF1E88E5"),
    EventPreset(R.string.event_preset_fatigue, "#FF546E7A"),
    EventPreset(R.string.event_preset_medication, "#FF00897B")
)

internal fun parseColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return try {
        Color(hex.toColorInt())
    } catch (_: IllegalArgumentException) {
        null
    }
}

@Composable
fun CalendarEventEditDialog(
    initialEvent: CalendarEvent,
    existingTitles: List<String> = emptyList(),
    onSave: (CalendarEvent) -> Unit = {},
    onDismiss: () -> Unit = {}
) {
    var title by remember(initialEvent) { mutableStateOf(initialEvent.title) }
    var notes by remember(initialEvent) { mutableStateOf(initialEvent.notes.orEmpty()) }
    var selectedDate by remember(initialEvent) {
        mutableStateOf(
            if (TimeHelper.isGreat(initialEvent.date, Date())) Date() else initialEvent.date
        )
    }
    var selectedColor by remember(initialEvent) { mutableStateOf(initialEvent.color) }
    var showDatePicker by remember { mutableStateOf(false) }
    val isFutureDate = TimeHelper.isGreat(selectedDate, Date())

    val resolvedPresets = defaultEventPresets.map { preset ->
        stringResource(preset.titleRes) to preset.defaultColor
    }
    val customSuggestions = remember(existingTitles, resolvedPresets) {
        val presetLower = resolvedPresets.map { it.first.lowercase() }.toSet()
        existingTitles
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.lowercase() !in presetLower }
            .distinctBy { it.lowercase() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SettingsCard(
            title = stringResource(
                if (initialEvent.id == null) R.string.add_event else R.string.edit_event
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(paddingMedium)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(paddingMedium)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.event_date),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CalendarViewModel.formatDateToString(selectedDate),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = stringResource(R.string.event_date),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(paddingSmall))

                Text(
                    text = stringResource(R.string.event_suggestions),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(paddingSmall),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    resolvedPresets.forEach { (presetTitle, presetColor) ->
                        val isSelected = title.trim().equals(presetTitle, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                title = presetTitle
                                selectedColor = presetColor
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(parseColorOrNull(presetColor) ?: MaterialTheme.colorScheme.primary)
                                )
                            },
                            label = { Text(presetTitle) }
                        )
                    }

                    customSuggestions.forEach { customTitle ->
                        val isSelected = title.trim().equals(customTitle, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                title = customTitle
                            },
                            label = { Text(customTitle) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(paddingSmall))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.event_title)) },
                    placeholder = { Text(stringResource(R.string.event_title_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(paddingSmall))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.event_notes)) },
                    placeholder = { Text(stringResource(R.string.event_notes_placeholder)) },
                    minLines = 3,
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Default
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(paddingSmall))

                SettingsColor(
                    text = stringResource(R.string.event_color),
                    color = parseColorOrNull(selectedColor) ?: Color.Transparent,
                    onColorChanged = { color ->
                        selectedColor = color.toHexCodeWithAlpha()
                    },
                    selectNoneButtonText = stringResource(R.string.remove_color),
                    onSelectDefaultColor = {
                        selectedColor = null
                    }
                )

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = paddingMedium)
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text(text = stringResource(R.string.cancel))
                    }
                    Spacer(modifier = Modifier.width(paddingSmall))
                    Button(
                        enabled = title.isNotBlank() && !isFutureDate,
                        onClick = {
                            onSave(
                                initialEvent.copy(
                                    date = selectedDate,
                                    title = title.trim(),
                                    notes = notes.trim().takeIf { it.isNotEmpty() },
                                    color = selectedColor
                                )
                            )
                        }
                    ) {
                        Text(text = stringResource(R.string.save))
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val todayCal = Calendar.getInstance()
        val maxUtcDate = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                todayCal.get(Calendar.YEAR),
                todayCal.get(Calendar.MONTH),
                todayCal.get(Calendar.DAY_OF_MONTH),
                23,
                59,
                59
            )
            set(Calendar.MILLISECOND, 999)
        }.time
        DatePickerModal(
            title = stringResource(R.string.event_date),
            startDate = selectedDate,
            maxDate = maxUtcDate,
            onDateSelected = { millis ->
                if (millis != null) {
                    val picked = Date(millis)
                    if (!TimeHelper.isGreat(picked, Date())) {
                        selectedDate = picked
                    }
                }
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Preview
@Composable
private fun CalendarEventEditDialogPreview() {
    EasyCycleTheme {
        Surface {
            CalendarEventEditDialog(
                initialEvent = CalendarEvent(
                    date = Date(),
                    title = "Kopfschmerzen",
                    notes = "Leicht am Morgen",
                    color = "#FF8E24AA"
                ),
                existingTitles = listOf("Sport", "Arzttermin")
            )
        }
    }
}
