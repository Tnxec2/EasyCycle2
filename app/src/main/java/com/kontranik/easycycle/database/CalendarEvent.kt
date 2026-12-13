package com.kontranik.easycycle.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "calendar_events")
data class CalendarEvent(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "_id")
    var id: Long? = null,

    @ColumnInfo(name = "event_date")
    var date: Date,

    @ColumnInfo(name = "title")
    var title: String,

    @ColumnInfo(name = "notes")
    var notes: String? = null,

    @ColumnInfo(name = "color")
    var color: String? = null
)
