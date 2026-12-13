package com.kontranik.easycycle


import android.content.Context
import com.kontranik.easycycle.database.AppDatabase
import com.kontranik.easycycle.database.CalendarEventRepository
import com.kontranik.easycycle.database.CycleRepository

/**
 * App container for Dependency injection.
 */
interface AppContainer {
    val cycleRepository: CycleRepository
    val calendarEventRepository: CalendarEventRepository
}


class AppDataContainer(private val context: Context) : AppContainer {

    private val database: AppDatabase by lazy {
        AppDatabase.getDatabase(context)
    }

    override val cycleRepository: CycleRepository by lazy {
        CycleRepository(
            database.cycleDao(),
        )
    }

    override val calendarEventRepository: CalendarEventRepository by lazy {
        CalendarEventRepository(
            database.calendarEventDao(),
        )
    }
}
