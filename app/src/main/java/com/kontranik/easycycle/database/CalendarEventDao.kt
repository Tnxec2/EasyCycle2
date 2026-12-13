package com.kontranik.easycycle.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY event_date DESC, _id DESC")
    fun getAllAsFlow(): Flow<List<CalendarEvent>>

    @Query("SELECT * FROM calendar_events ORDER BY event_date DESC, _id DESC LIMIT :limit")
    fun getEventsTopAsFlow(limit: Int): Flow<List<CalendarEvent>>

    @Query("SELECT COUNT(*) FROM calendar_events")
    fun getTotalCountAsFlow(): Flow<Int>

    @Query("SELECT * FROM calendar_events WHERE event_date BETWEEN :startDate AND :endDate ORDER BY event_date ASC, _id ASC")
    fun getEventsBetweenAsFlow(startDate: Date, endDate: Date): Flow<List<CalendarEvent>>

    @Query("SELECT * FROM calendar_events WHERE event_date = :date ORDER BY _id ASC")
    fun getByDateAsFlow(date: Date): Flow<List<CalendarEvent>>

    @Query("SELECT DISTINCT title FROM calendar_events ORDER BY title ASC")
    fun getDistinctTitlesAsFlow(): Flow<List<String>>

    @Query("SELECT * FROM calendar_events WHERE _id = :id")
    fun getById(id: Long): CalendarEvent?

    @Insert
    fun insert(event: CalendarEvent): Long

    @Update
    fun update(event: CalendarEvent)

    @Delete
    fun delete(event: CalendarEvent)

    @Query("DELETE FROM calendar_events WHERE _id = :id")
    fun deleteById(id: Long)
}
