package com.kontranik.easycycle.ui.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kontranik.easycycle.database.CalendarEvent
import com.kontranik.easycycle.database.CalendarEventRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EventsUiState(
    val events: List<CalendarEvent> = emptyList(),
    val totalCount: Int = 0,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val existingTitles: List<String> = emptyList(),
)

class EventsViewModel(
    private val calendarEventRepository: CalendarEventRepository,
    private val pageSize: Int = DEFAULT_PAGE_SIZE,
) : ViewModel() {

    private val _limit = MutableStateFlow(pageSize)
    private val _isLoadingMore = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val pagedEvents = _limit.flatMapLatest { limit ->
        calendarEventRepository.getEventsTopAsFlow(limit)
    }

    val uiState: StateFlow<EventsUiState> = combine(
        pagedEvents,
        calendarEventRepository.getTotalCountAsFlow(),
        _limit,
        _isLoadingMore,
        calendarEventRepository.getDistinctTitlesAsFlow(),
    ) { events, totalCount, limit, isLoadingMore, titles ->
        val stillLoadingMore = isLoadingMore && events.size < limit && events.size < totalCount
        if (!stillLoadingMore && isLoadingMore) {
            _isLoadingMore.value = false
        }
        EventsUiState(
            events = events,
            totalCount = totalCount,
            isLoading = false,
            isLoadingMore = stillLoadingMore,
            hasMore = events.size < totalCount,
            existingTitles = titles,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = EventsUiState(isLoading = true),
    )

    fun loadMore() {
        val state = uiState.value
        if (!state.hasMore || state.isLoadingMore) return
        _isLoadingMore.value = true
        _limit.value += pageSize
    }

    fun saveEvent(event: CalendarEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            calendarEventRepository.save(event)
        }
    }

    fun deleteEvent(event: CalendarEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            calendarEventRepository.delete(event)
        }
    }

    companion object {
        const val DEFAULT_PAGE_SIZE = 20
    }
}
