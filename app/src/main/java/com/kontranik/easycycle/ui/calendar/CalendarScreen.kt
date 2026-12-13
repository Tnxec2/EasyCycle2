package com.kontranik.easycycle.ui.calendar

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kontranik.easycycle.AppViewModelProvider
import com.kontranik.easycycle.R
import com.kontranik.easycycle.database.CalendarEvent
import com.kontranik.easycycle.helper.TimeHelper
import com.kontranik.easycycle.helper.getTextColorForBackground
import com.kontranik.easycycle.model.Note
import com.kontranik.easycycle.ui.appbar.AppBar
import com.kontranik.easycycle.ui.appbar.AppBarAction
import com.kontranik.easycycle.ui.shared.DatePickerModal
import com.kontranik.easycycle.ui.theme.EasyCycleTheme
import com.kontranik.easycycle.ui.theme.paddingMedium
import com.kontranik.easycycle.ui.theme.paddingSmall
import java.util.Date


@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun CalendarScreen(
    calendarViewModel: CalendarViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val matrix: List<List<CalendarDay>> by calendarViewModel.matrix.collectAsState(initial = emptyList())
    val activeCalendarDay by calendarViewModel.activeCalendarDay.collectAsState()
    val distinctEventTitles by calendarViewModel.distinctEventTitles.collectAsState(initial = emptyList())

    CalendarContent(
        activeDate = activeCalendarDay,
        matrix = matrix,
        existingEventTitles = distinctEventTitles,
        onDay = { date ->
            calendarViewModel.setActiveDate(date)
        },
        onToday = {
            calendarViewModel.activeDateSetToday()
        },
        onPrevMonth = {
            calendarViewModel.activeDateSetToPreviousMonth()
        },
        onNextMonth = {
            calendarViewModel.activeDateSetToNextMonth()
        },
        onSetActiveDate = {
            calendarViewModel.addActiveDateAsCycleStart(Date(it))
        },
        onSaveEvent = { event ->
            calendarViewModel.saveCalendarEvent(event)
        },
        onDeleteEvent = { event ->
            calendarViewModel.deleteCalendarEvent(event)
        }
    )
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun CalendarContent(
    activeDate: CalendarDay,
    matrix: List<List<CalendarDay>>,
    existingEventTitles: List<String> = emptyList(),
    onSetActiveDate: (Long) -> Unit = {},
    onToday: () -> Unit = {},
    onDay: (date: Date) -> Unit = { _ -> },
    onPrevMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onSaveEvent: (CalendarEvent) -> Unit = {},
    onDeleteEvent: (CalendarEvent) -> Unit = {},
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var currentStartDate by remember { mutableStateOf(Date()) }
    var editingEvent by remember { mutableStateOf<CalendarEvent?>(null) }
    var selectedEventForDetail by remember { mutableStateOf<CalendarEvent?>(null) }
    val isFutureDay = TimeHelper.isGreat(activeDate.date, Date())

    Scaffold(
        topBar = {
            AppBar(
                titleRes = R.string.title_calendar,
                appBarActions = listOf {
                    AppBarAction(
                        appBarAction = AppBarAction(
                            vector = Icons.Default.EditCalendar,
                            description = R.string.add_event,
                            onClick = {
                                editingEvent = CalendarEvent(
                                    date = if (isFutureDay) Date() else activeDate.date,
                                    title = ""
                                )
                            }
                        )
                    )
                    AppBarAction(
                        appBarAction = AppBarAction(
                            vector = Icons.Default.Add,
                            description = R.string.add_cycle,
                            onClick = {
                                currentStartDate = Date()
                                showDatePicker = true
                            }
                        )
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(
                    state = rememberScrollState(),
                    enabled = true
                )
        ) {

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = paddingMedium)
                    .padding(bottom = paddingMedium)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    IconButton(
                        onClick = {
                            onPrevMonth()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = CalendarViewModel.formatDateToMonth(activeDate.date),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                showDatePicker = true
                            }
                    )
                    IconButton(
                        onClick = {
                            onToday()
                        }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = Date().date.toString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp)

                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            onNextMonth()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                CalendarComponent(
                    matrix = matrix,
                    onClick = { date -> onDay(date) },
                    modifier = Modifier.fillMaxWidth()
                )

            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = paddingMedium)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(paddingMedium)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    color = activeDate.mark?.color?.let {
                                        Color(it.toColorInt())
                                    } ?: Color.Transparent,
                                )
                        ) {
                            Text(
                                text = activeDate.cycleDay?.toString() ?: "",
                                color = activeDate.mark?.color?.let {
                                    getTextColorForBackground(it)
                                } ?: MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier
                                    .padding(paddingSmall)
                            )
                        }
                        Text(
                            text = CalendarViewModel.formatDateToString(activeDate.date),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeDate.canBeAdded) {
                            IconButton(
                                onClick = {
                                    currentStartDate = activeDate.date
                                    showDatePicker = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = stringResource(R.string.add_cycle),
                                    tint = MaterialTheme.colorScheme.primary
                                )

                            }
                        }
                    }
                    if (activeDate.mark?.note?.notes?.isNotEmpty() == true) {
                        activeDate.mark.note.notes.forEach { note ->
                            Text(
                                text = note,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = paddingSmall)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(paddingMedium))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = paddingMedium)
                    .padding(bottom = paddingMedium)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(paddingMedium)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.EventNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(paddingSmall))
                        Text(
                            text = stringResource(R.string.events_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (!isFutureDay) {
                            IconButton(
                                onClick = {
                                    editingEvent = CalendarEvent(
                                        date = activeDate.date,
                                        title = ""
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = stringResource(R.string.add_event),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(bottom = paddingSmall))

                    if (activeDate.events.isEmpty()) {
                        val emptyModifier = if (!isFutureDay) {
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editingEvent = CalendarEvent(
                                        date = activeDate.date,
                                        title = ""
                                    )
                                }
                                .padding(vertical = paddingSmall)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = paddingSmall)
                        }
                        Text(
                            text = stringResource(R.string.no_events_for_day),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = emptyModifier
                        )
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(paddingSmall),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            activeDate.events.forEach { event ->
                                val dotColor = parseColorOrNull(event.color)
                                    ?: MaterialTheme.colorScheme.primary
                                OutlinedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedEventForDetail = event
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(paddingSmall)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Spacer(modifier = Modifier.width(paddingSmall))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = event.title,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!event.notes.isNullOrBlank()) {
                                                Text(
                                                    text = event.notes!!,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = stringResource(R.string.event_details),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showDatePicker)
                DatePickerModal(
                    title = stringResource(id = R.string.select_date_for_new_cycle_start),
                    startDate = currentStartDate,
                    onDateSelected = {
                        Log.d("CalendarScreen", "onDateSelected: $it")
                        it?.let { time ->
                            onSetActiveDate(time)
                        }
                    },
                    onDismiss = { showDatePicker = false }
                )

            selectedEventForDetail?.let { detailEvent ->
                CalendarEventDetailDialog(
                    event = detailEvent,
                    onEdit = { eventToEdit ->
                        selectedEventForDetail = null
                        editingEvent = eventToEdit
                    },
                    onDelete = { eventToDelete ->
                        selectedEventForDetail = null
                        onDeleteEvent(eventToDelete)
                    },
                    onDismiss = {
                        selectedEventForDetail = null
                    }
                )
            }

            editingEvent?.let { eventToEdit ->
                CalendarEventEditDialog(
                    initialEvent = eventToEdit,
                    existingTitles = existingEventTitles,
                    onSave = { savedEvent ->
                        onSaveEvent(savedEvent)
                        editingEvent = null
                    },
                    onDismiss = {
                        editingEvent = null
                    }
                )
            }
        }
    }
}


@RequiresApi(Build.VERSION_CODES.O)
@Preview
@Composable
private fun CalendarContentPreview() {
    val matrix = CalendarViewModel.generateMatrixFromDate(Date())
    val activeDate = CalendarDay(
        date = Date(),
        cycleDay = 5,
        mark = Mark(
            color = "#FF0000",
            note = Note(
                day = 5,
                notes = mutableListOf("Note 1", "Note 2")
            )
        ),
        events = listOf(
            CalendarEvent(
                id = 1,
                date = Date(),
                title = "Zwischenblutungen",
                notes = "Leicht am Morgen",
                color = "#FFE53935"
            ),
            CalendarEvent(
                id = 2,
                date = Date(),
                title = "Kopfschmerzen",
                color = "#FF8E24AA"
            )
        )
    )

    EasyCycleTheme() {
        CalendarContent(
            activeDate = activeDate,
            matrix = matrix,
        )
    }
}
