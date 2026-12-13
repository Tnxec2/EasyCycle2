package com.kontranik.easycycle.ui.events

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kontranik.easycycle.AppViewModelProvider
import com.kontranik.easycycle.R
import com.kontranik.easycycle.database.CalendarEvent
import com.kontranik.easycycle.ui.appbar.AppBar
import com.kontranik.easycycle.ui.appbar.AppBarAction
import com.kontranik.easycycle.ui.calendar.CalendarEventDetailDialog
import com.kontranik.easycycle.ui.calendar.CalendarEventEditDialog
import com.kontranik.easycycle.ui.calendar.CalendarViewModel
import com.kontranik.easycycle.ui.calendar.parseColorOrNull
import com.kontranik.easycycle.ui.shared.ConfirmDialog
import com.kontranik.easycycle.ui.shared.ConfirmDialogData
import com.kontranik.easycycle.ui.theme.EasyCycleTheme
import com.kontranik.easycycle.ui.theme.paddingMedium
import com.kontranik.easycycle.ui.theme.paddingSmall
import java.util.Date

@Composable
fun EventsScreen(
    eventsViewModel: EventsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by eventsViewModel.uiState.collectAsState()

    EventsContent(
        uiState = uiState,
        onLoadMore = { eventsViewModel.loadMore() },
        onSaveEvent = { eventsViewModel.saveEvent(it) },
        onDeleteEvent = { eventsViewModel.deleteEvent(it) },
    )
}

@Composable
fun EventsContent(
    uiState: EventsUiState,
    onLoadMore: () -> Unit = {},
    onSaveEvent: (CalendarEvent) -> Unit = {},
    onDeleteEvent: (CalendarEvent) -> Unit = {},
) {
    var selectedEventForDetail by remember { mutableStateOf<CalendarEvent?>(null) }
    var editingEvent by remember { mutableStateOf<CalendarEvent?>(null) }
    var eventPendingDelete by remember { mutableStateOf<CalendarEvent?>(null) }
    val listState = rememberLazyListState()

    val shouldLoadMore by remember(uiState.hasMore, uiState.isLoadingMore, uiState.events.size) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            uiState.hasMore && !uiState.isLoadingMore && uiState.events.isNotEmpty() &&
                lastVisible >= uiState.events.size - 3
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    Scaffold(
        topBar = {
            AppBar(
                titleRes = R.string.events_title,
                appBarActions = listOf {
                    AppBarAction(
                        appBarAction = AppBarAction(
                            vector = Icons.Default.Add,
                            description = R.string.add_event,
                            onClick = {
                                editingEvent = CalendarEvent(
                                    date = Date(),
                                    title = "",
                                )
                            },
                        )
                    )
                },
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        CircularProgressIndicator()
                    }
                }
                uiState.events.isEmpty() -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingMedium),
                    ) {
                        Text(
                            text = stringResource(R.string.no_events_yet),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(paddingMedium))
                        OutlinedButton(
                            onClick = {
                                editingEvent = CalendarEvent(
                                    date = Date(),
                                    title = "",
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(paddingSmall))
                            Text(text = stringResource(R.string.add_event))
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(paddingSmall),
                        contentPadding = PaddingValues(
                            horizontal = paddingMedium,
                            vertical = paddingSmall,
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            items = uiState.events,
                            key = { event -> event.id ?: "${event.date.time}_${event.title}" },
                        ) { event ->
                            EventListItem(
                                event = event,
                                onClick = { selectedEventForDetail = event },
                                onEdit = { editingEvent = event },
                                onDelete = { eventPendingDelete = event },
                            )
                        }

                        item(key = "pagination_footer") {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = paddingSmall),
                            ) {
                                when {
                                    uiState.isLoadingMore -> {
                                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                    }
                                    uiState.hasMore -> {
                                        OutlinedButton(onClick = onLoadMore) {
                                            Text(
                                                text = "${stringResource(R.string.load_more)} (${
                                                    stringResource(
                                                        R.string.events_count_summary,
                                                        uiState.events.size,
                                                        uiState.totalCount,
                                                    )
                                                })"
                                            )
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = stringResource(
                                                R.string.events_count_summary,
                                                uiState.events.size,
                                                uiState.totalCount,
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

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
            },
        )
    }

    editingEvent?.let { eventToEdit ->
        CalendarEventEditDialog(
            initialEvent = eventToEdit,
            existingTitles = uiState.existingTitles,
            onSave = { savedEvent ->
                onSaveEvent(savedEvent)
                editingEvent = null
            },
            onDismiss = {
                editingEvent = null
            },
        )
    }

    eventPendingDelete?.let { eventToDelete ->
        ConfirmDialog(
            data = ConfirmDialogData(
                show = true,
                title = stringResource(R.string.delete_event),
                text = stringResource(R.string.are_you_sure_to_delete_event),
                onConfirm = {
                    onDeleteEvent(eventToDelete)
                    eventPendingDelete = null
                },
                onDismiss = {
                    eventPendingDelete = null
                },
            )
        )
    }
}

@Composable
private fun EventListItem(
    event: CalendarEvent,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dotColor = parseColorOrNull(event.color) ?: MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = paddingMedium, top = paddingSmall, bottom = paddingSmall, end = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(modifier = Modifier.width(paddingSmall))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp),
            ) {
                Text(
                    text = CalendarViewModel.formatDateToString(event.date),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!event.notes.isNullOrBlank()) {
                    Text(
                        text = event.notes!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.edit_event),
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete_event),
                )
            }
        }
    }
}

@Preview
@Composable
private fun EventsContentPreview() {
    EasyCycleTheme {
        EventsContent(
            uiState = EventsUiState(
                events = listOf(
                    CalendarEvent(
                        id = 1L,
                        date = Date(),
                        title = "Zwischenblutungen",
                        notes = "Leicht am Morgen",
                        color = "#FFE53935",
                    ),
                    CalendarEvent(
                        id = 2L,
                        date = Date(),
                        title = "Kopfschmerzen",
                        color = "#FF8E24AA",
                    ),
                ),
                totalCount = 5,
                isLoading = false,
                hasMore = true,
            )
        )
    }
}
