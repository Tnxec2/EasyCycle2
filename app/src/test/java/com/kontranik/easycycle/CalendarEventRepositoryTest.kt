package com.kontranik.easycycle

import com.kontranik.easycycle.database.CalendarEvent
import com.kontranik.easycycle.database.CalendarEventDao
import com.kontranik.easycycle.database.CalendarEventRepository
import com.kontranik.easycycle.ui.calendar.CalendarViewModel.Companion.sdfISO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class CalendarEventRepositoryTest {

    private class FakeCalendarEventDao : CalendarEventDao {
        private val eventsFlow = MutableStateFlow<List<CalendarEvent>>(emptyList())
        private var nextId = 1L

        override fun getAllAsFlow(): Flow<List<CalendarEvent>> = eventsFlow

        override fun getEventsTopAsFlow(limit: Int): Flow<List<CalendarEvent>> {
            return eventsFlow.map { list ->
                list.sortedWith(
                    compareByDescending<CalendarEvent> { sdfISO.format(it.date) }
                        .thenByDescending { it.id ?: 0L }
                ).take(limit)
            }
        }

        override fun getTotalCountAsFlow(): Flow<Int> = eventsFlow.map { it.size }

        override fun getEventsBetweenAsFlow(startDate: Date, endDate: Date): Flow<List<CalendarEvent>> {
            val start = sdfISO.format(startDate)
            val end = sdfISO.format(endDate)
            return eventsFlow.map { list ->
                list.filter {
                    val key = sdfISO.format(it.date)
                    key in start..end
                }
            }
        }

        override fun getByDateAsFlow(date: Date): Flow<List<CalendarEvent>> {
            val key = sdfISO.format(date)
            return eventsFlow.map { list -> list.filter { sdfISO.format(it.date) == key } }
        }

        override fun getDistinctTitlesAsFlow(): Flow<List<String>> {
            return eventsFlow.map { list -> list.map { it.title }.distinct().sorted() }
        }

        override fun getById(id: Long): CalendarEvent? = eventsFlow.value.find { it.id == id }

        override fun insert(event: CalendarEvent): Long {
            val id = nextId++
            eventsFlow.value = eventsFlow.value + event.copy(id = id)
            return id
        }

        override fun update(event: CalendarEvent) {
            eventsFlow.value = eventsFlow.value.map {
                if (it.id == event.id) event else it
            }
        }

        override fun delete(event: CalendarEvent) {
            eventsFlow.value = eventsFlow.value.filterNot { it.id == event.id }
        }

        override fun deleteById(id: Long) {
            eventsFlow.value = eventsFlow.value.filterNot { it.id == id }
        }
    }

    @Test
    fun save_normalizesTitleNotesAndDate_andUpdatesExistingEvent() = runBlocking {
        val dao = FakeCalendarEventDao()
        val repository = CalendarEventRepository(dao)

        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 13, 15, 42, 10)
            set(Calendar.MILLISECOND, 123)
        }

        val savedResult = repository.save(
            CalendarEvent(
                date = cal.time,
                title = "  Zwischenblutungen  ",
                notes = "   ",
                color = "#FFE53935"
            )
        )
        assertTrue(savedResult)

        val saved = repository.getAllEventsAsFlow().first()
        assertEquals(1, saved.size)
        assertEquals("Zwischenblutungen", saved.first().title)
        assertNull(saved.first().notes)
        assertEquals("2026-12-13", sdfISO.format(saved.first().date))

        val savedId = saved.first().id!!
        val updatedResult = repository.save(
            saved.first().copy(
                title = "Kopfschmerzen",
                notes = "  Abends stark  "
            )
        )
        assertTrue(updatedResult)

        val updated = repository.getById(savedId)!!
        assertEquals("Kopfschmerzen", updated.title)
        assertEquals("Abends stark", updated.notes)

        repository.delete(updated)
        assertEquals(0, repository.getAllEventsAsFlow().first().size)
    }

    @Test
    fun save_rejectsFutureDate() = runBlocking {
        val dao = FakeCalendarEventDao()
        val repository = CalendarEventRepository(dao)

        val tomorrow = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }.time

        val result = repository.save(
            CalendarEvent(
                date = tomorrow,
                title = "Kopfschmerzen"
            )
        )

        assertFalse(result)
        assertEquals(0, repository.getAllEventsAsFlow().first().size)
    }

    @Test
    fun distinctTitles_returnsUniqueSortedTitles() = runBlocking {
        val dao = FakeCalendarEventDao()
        val repository = CalendarEventRepository(dao)
        val today = Date()

        repository.save(CalendarEvent(date = today, title = "Kopfschmerzen"))
        repository.save(CalendarEvent(date = today, title = "Zwischenblutungen"))
        repository.save(CalendarEvent(date = today, title = "Kopfschmerzen", notes = "Tag 2"))

        val titles = repository.getDistinctTitlesAsFlow().first()
        assertEquals(listOf("Kopfschmerzen", "Zwischenblutungen"), titles)
    }

    @Test
    fun getEventsTopAsFlow_returnsNewestToOldestAndRespectsLimit() = runBlocking {
        val dao = FakeCalendarEventDao()
        val repository = CalendarEventRepository(dao)

        val day1 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -3) }.time
        val day2 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -2) }.time
        val day3 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time

        repository.save(CalendarEvent(date = day1, title = "Alt"))
        repository.save(CalendarEvent(date = day3, title = "Neu 1"))
        repository.save(CalendarEvent(date = day2, title = "Mittel"))
        repository.save(CalendarEvent(date = day3, title = "Neu 2"))

        assertEquals(4, repository.getTotalCountAsFlow().first())

        val page1 = repository.getEventsTopAsFlow(2).first()
        assertEquals(listOf("Neu 2", "Neu 1"), page1.map { it.title })

        val page2 = repository.getEventsTopAsFlow(4).first()
        assertEquals(listOf("Neu 2", "Neu 1", "Mittel", "Alt"), page2.map { it.title })
    }
}
