package com.kontranik.easycycle.database

import com.kontranik.easycycle.helper.TimeHelper
import com.kontranik.easycycle.ui.calendar.CalendarViewModel.Companion.sdfISO
import kotlinx.coroutines.flow.Flow
import java.util.Date

class CalendarEventRepository(private val calendarEventDao: CalendarEventDao) {

    fun getAllEventsAsFlow(): Flow<List<CalendarEvent>> {
        return calendarEventDao.getAllAsFlow()
    }

    fun getEventsTopAsFlow(limit: Int): Flow<List<CalendarEvent>> {
        return calendarEventDao.getEventsTopAsFlow(limit)
    }

    fun getTotalCountAsFlow(): Flow<Int> {
        return calendarEventDao.getTotalCountAsFlow()
    }

    fun getEventsBetweenAsFlow(startDate: Date, endDate: Date): Flow<List<CalendarEvent>> {
        return calendarEventDao.getEventsBetweenAsFlow(startDate, endDate)
    }

    fun getDistinctTitlesAsFlow(): Flow<List<String>> {
        return calendarEventDao.getDistinctTitlesAsFlow()
    }

    fun getById(id: Long): CalendarEvent? {
        return calendarEventDao.getById(id)
    }

    fun save(event: CalendarEvent): Boolean {
        val normalizedDate = sdfISO.parse(sdfISO.format(event.date)) ?: event.date
        if (TimeHelper.isGreat(normalizedDate, Date())) {
            return false
        }
        val normalizedEvent = event.copy(
            date = normalizedDate,
            title = event.title.trim(),
            notes = event.notes?.trim()?.takeIf { it.isNotEmpty() }
        )
        if (normalizedEvent.id == null) {
            calendarEventDao.insert(normalizedEvent)
        } else {
            calendarEventDao.update(normalizedEvent)
        }
        return true
    }

    fun delete(event: CalendarEvent) {
        event.id?.let { calendarEventDao.deleteById(it) }
            ?: calendarEventDao.delete(event)
    }

    fun deleteById(id: Long) {
        calendarEventDao.deleteById(id)
    }
}
