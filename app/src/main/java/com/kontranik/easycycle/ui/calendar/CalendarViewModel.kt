package com.kontranik.easycycle.ui.calendar

import android.app.Application
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kontranik.easycycle.database.CalendarEvent
import com.kontranik.easycycle.database.CalendarEventRepository
import com.kontranik.easycycle.database.Cycle
import com.kontranik.easycycle.database.CycleRepository
import com.kontranik.easycycle.helper.PhasesHelper
import com.kontranik.easycycle.helper.TimeHelper
import com.kontranik.easycycle.model.CDay
import com.kontranik.easycycle.model.Note
import com.kontranik.easycycle.service.AlarmScheduler
import com.kontranik.easycycle.storage.SettingsService
import com.kontranik.easycycle.ui.calendar.model.MarkedDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combineTransform
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Calendar.SUNDAY
import java.util.Date
import java.util.Locale


data class Mark(
    val color: String? = null,
    val start: Boolean = false,
    val end: Boolean = false,
    val note: Note?,
)
data class CalendarDay(
    val date: Date,
    val cycleDay: Int? = null,
    val mark: Mark? = null,
    val events: List<CalendarEvent> = emptyList(),
    val sunday: Boolean = false,
    val active: Boolean = false,
    val currentMonth: Boolean = false,
    val canBeAdded: Boolean = false,
)

sealed interface LastCycleState {
    data object Loading : LastCycleState
    data class Loaded(val lastCycle: Cycle?, val cDays: List<CDay>) : LastCycleState
}

class CalendarViewModel(
    val app: Application,
    private val cycleRepository: CycleRepository,
    private val calendarEventRepository: CalendarEventRepository
): AndroidViewModel(app) {

    private val activeDate = MutableStateFlow(Date())
    val activeDateFlow: StateFlow<Date> = activeDate.asStateFlow()

    private val _activeCalendarDay = MutableStateFlow(CalendarDay(date = Date()))
    val activeCalendarDay: StateFlow<CalendarDay> = _activeCalendarDay.asStateFlow()

    val lastCycle = cycleRepository.getLastOneAsFlow()

    val lastCycleState: Flow<LastCycleState> = lastCycle
        .map<Cycle?, LastCycleState> { lc ->
            LastCycleState.Loaded(lc, loadCycleDays(lc))
        }
        .flowOn(Dispatchers.IO)

    val cDays = lastCycle.transform { lc ->
        emit(loadCycleDays(lc))
    }

    val averageLength = cycleRepository.getAverageLength()

    val allEvents = calendarEventRepository.getAllEventsAsFlow()

    val distinctEventTitles = calendarEventRepository.getDistinctTitlesAsFlow()

    private val _matrix = combineTransform(
        activeDate,
        lastCycle,
        averageLength,
        allEvents
    ) { activeDate, lastCycle, averageLength, allEvents ->
        val baseMatrix = generateMatrixFromDate(activeDate)
        val cycleMatrix = if (lastCycle != null && averageLength != null) {
            loadCycleData(activeDate, lastCycle, averageLength, baseMatrix)
        } else {
            baseMatrix
        }

        val eventsByDate = allEvents.groupBy { sdfISO.format(it.date) }
        val result = cycleMatrix.map { row ->
            row.map { cell ->
                val dayKey = sdfISO.format(cell.date)
                val dayEvents = eventsByDate[dayKey].orEmpty()
                if (dayEvents.isNotEmpty()) cell.copy(events = dayEvents) else cell
            }
        }

        result.flatten().find { calendarDay ->
            calendarDay.date.date == activeDate.date &&
            calendarDay.date.month == activeDate.month &&
            calendarDay.date.year == activeDate.year
        }?.let {
            _activeCalendarDay.value = it
        }

        emit(result)
    }

    val matrix: Flow<List<List<CalendarDay>>> = _matrix

    init {
        viewModelScope.launch(Dispatchers.IO) {
            cycleRepository.clearOldStatistic()


            val alarmScheduler = AlarmScheduler(app.applicationContext)
            val allPhases = PhasesHelper.getPhases(app)
            alarmScheduler.logAllScheduledAlarms(allPhases)

        }
    }

    fun setActiveDate(date: Date) {
        activeDate.value = date
    }

    fun activeDateSetToPreviousMonth() {
        Log.d("CalendarViewModel", "activeDateSetToPreviousMonth")

        activeDate.value = Calendar.getInstance().apply {
                time = activeDate.value
                add(Calendar.MONTH, -1)
            }.time
    }

    fun activeDateSetToNextMonth() {
        Log.d("CalendarViewModel", "activeDateSetToNextMonth")

        activeDate.value = Calendar.getInstance().apply {
            time = activeDate.value
            add(Calendar.MONTH, 1)
        }.time
    }

    fun activeDateSetToday() {
        activeDate.value = Date()
    }

    fun loadCycleData(
        activeDate: Date,
        lastCycle: Cycle?,
        averageLength: Int,
        matrix: List<List<CalendarDay>>): List<List<CalendarDay>> {

        if ( lastCycle == null ) {
            return matrix
        }

        val workCalendar = Calendar.getInstance()
        workCalendar.time = lastCycle.cycleStart

        val tempCalendar = Calendar.getInstance()
        tempCalendar.time = activeDate
        tempCalendar.set(Calendar.DAY_OF_MONTH, 0)

        val maxDateCalendar = Calendar.getInstance()
        maxDateCalendar.time = tempCalendar.time

        maxDateCalendar.add(Calendar.DAY_OF_YEAR, Companion.MAX_DAYS_IN_CALENDAR)

        val tempMarkDate: HashMap<String, MarkedDate> = hashMapOf()
        val tempNotes: HashMap<String, Note> = hashMapOf()
        var lastCycleStart = lastCycle.cycleStart
        var repeated = false
        while (workCalendar.timeInMillis < maxDateCalendar.timeInMillis) {
            var dayCycle: Int = TimeHelper.getDifferenceInDays(workCalendar.time, lastCycleStart!!) + 1
            val markedData = MarkedDate()
            val key: String = sdfISO.format(workCalendar.time)
            var prevColor: String? = null
            var color: String? = null
            var start: Boolean = false
            var end: Boolean = false
            if (dayCycle > 0) {
                if (dayCycle > averageLength) {
                    dayCycle = 1
                    lastCycleStart = workCalendar.time
                    repeated = true
                }
                val dayPhases = PhasesHelper.getPhasesByDay(app, dayCycle)
                tempNotes[key] = Note(
                    day = dayCycle,
                    notes = mutableListOf())

                dayPhases.forEachIndexed{ index, dayPhase ->
                    tempNotes[key]!!.notes.add(dayPhase.desc)

                    val tempColor = if (repeated) dayPhase.colorP  else dayPhase.color
                    if (tempColor != null) {
                        if (dayPhase.markwholephase) {
                            if ( dayCycle >= dayPhase.from && (dayPhase.to == null || dayCycle <= dayPhase.to!!)) {
                                prevColor = color
                                color = tempColor
                            }
                        } else if (dayCycle == dayPhase.from.toInt()) {
                            prevColor = color
                            color = tempColor
                        }
                    }
                    if (color != null) {
                        start = dayCycle == dayPhase.from.toInt()
                        end =  (dayCycle == dayPhase.to?.toInt() || dayPhase.markwholephase.not())
                    }
                }
            }
            if ( color != null ) {
                markedData.marked = true
                markedData.color = color
                markedData.start = start
                markedData.end = end
            }
            // if (markedData.marked) tempMarkDate[key] = markedData
            markedData.day = dayCycle
            tempMarkDate[key] = markedData
            workCalendar.add(Calendar.DAY_OF_MONTH, 1)
        }

        return matrix.map { row -> row.map { cell ->
            val f = sdfISO.format(cell.date)
            val prev = sdfISO.format(Calendar.getInstance().apply {
                time = cell.date
                add(Calendar.DAY_OF_MONTH, -1)
            }.time)
            val next = sdfISO.format(Calendar.getInstance().apply {
                time = cell.date
                add(Calendar.DAY_OF_MONTH, 1)
            }.time)
            if (tempMarkDate.containsKey(f)) {
                cell.copy(
                    cycleDay = tempMarkDate[f]?.day,
                    canBeAdded = !( (TimeHelper.isLess(activeDate, lastCycle.cycleStart!!)
                            || TimeHelper.isEqual(activeDate, lastCycle.cycleStart!!)
                                )
                            || TimeHelper.isGreat(activeDate, Date())  ),
                    mark = Mark(
                        color = tempMarkDate[f]?.color,
                        start = tempMarkDate[f]?.start == true && (tempMarkDate[prev]?.marked != true || tempMarkDate[prev]?.end == true),
                        end = tempMarkDate[f]?.end == true && (tempMarkDate[next]?.marked != true || tempMarkDate[next]?.start == true),
                        note = tempNotes[f]
                ))
            } else {
                cell
            }
        } }

    }

    fun loadCycleDays(lastCycle: Cycle?): List<CDay> {
        val daysOnHome = SettingsService.loadSettings(app).daysOnHome
        return if ( lastCycle != null) {
            PhasesHelper.getDaysInfo(
                app,
                daysOnHome,
                lastCycle
            )
        } else {
            emptyList()
        }
    }

    fun addActiveDateAsCycleStart(time: Date) {
        viewModelScope.launch(Dispatchers.IO) {
            Log.d("CalendarViewModel", "addActiveDateAsCycleStart: ${time.toString()}")
            val lastCycle = cycleRepository.getLastOne()

            val lengthOfLastCycle = if ( lastCycle == null ) {
                0
            } else {
                (time.time - lastCycle.cycleStart!!.time) / (1000 * 60 * 60 * 24)
            }

            Log.d("CalendarViewModel", "addActiveDateAsCycleStart: $lengthOfLastCycle")

            cycleRepository.add(
                Cycle(
                    month = time.month,
                    year = time.year,
                    cycleStart = time,
                    lengthOfLastCycle = lengthOfLastCycle.toInt()
                )
            )

            setSheduler(time)
        }
    }

    fun addCycle(cycleStart: Date, length: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            cycleRepository.add(
                Cycle(
                    month = cycleStart.month,
                    year = cycleStart.year,
                    cycleStart = cycleStart,
                    lengthOfLastCycle = length
                )
            )
            setSheduler(cycleStart)
        }
    }

    fun saveCalendarEvent(event: CalendarEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            calendarEventRepository.save(event)
        }
    }

    fun deleteCalendarEvent(event: CalendarEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            calendarEventRepository.delete(event)
        }
    }

    private fun setSheduler(time: Date) {
        val alarmScheduler = AlarmScheduler(app.applicationContext)
        val allPhases = PhasesHelper.getPhases(app)

        alarmScheduler.schedulePhaseNotifications(time, allPhases)
    }



    companion object {

        const val MyCalendarTitleFormat: String = "MMM yyyy"
        const val MyCalendarTitleDayFormat: String = "dd. MMM yyyy"
        const val MyCalendarWeekdayFormat: String = "EE"

        private const val MAX_DAYS_IN_CALENDAR = 42 // maximal 6 Rows by 7 Days
        private const val ROWS_IN_CALENDAR = 6
        private const val DAYS_IN_ROW = 7

        const val sdfIsoPattern = "yyyy-MM-dd"
        val sdfISO = SimpleDateFormat(sdfIsoPattern, Locale.US)

        const val sdfIsoShortPattern = "yy-MM-dd"
        val sdfIsoShort = SimpleDateFormat(sdfIsoShortPattern, Locale.US)

        val map = hashMapOf<String, SimpleDateFormat>(
            sdfIsoPattern to sdfISO,
            sdfIsoShortPattern to sdfIsoShort
        )

        fun formatDateToDayOfWeek(date: Date): String {
            val formatter = SimpleDateFormat(MyCalendarWeekdayFormat, java.util.Locale.getDefault())
            return formatter.format(date)
        }

        fun formatDateToString(date: Date): String {
            val formatter = SimpleDateFormat(MyCalendarTitleDayFormat, java.util.Locale.getDefault())
            return formatter.format(date)
        }

        fun formatDateToMonth(date: Date): String {
            val formatter = SimpleDateFormat(MyCalendarTitleFormat, java.util.Locale.getDefault())
            return formatter.format(date)
        }

        fun isActiveDay(calendar: Calendar, activeDate: Calendar) =
            calendar.get(Calendar.YEAR) == activeDate.get(Calendar.YEAR) && calendar.get(Calendar.MONTH) == activeDate.get(
                Calendar.MONTH
            ) && calendar.get(Calendar.DAY_OF_MONTH) == activeDate.get(Calendar.DAY_OF_MONTH)

        fun isCurrentMonth(calendar: Calendar, activeDate: Calendar) =
            calendar.get(Calendar.YEAR) == activeDate.get(Calendar.YEAR) && calendar.get(Calendar.MONTH) == activeDate.get(
                Calendar.MONTH
            )

        fun generateMatrixFromDate(date: Date): List<List<CalendarDay>> {
            val matrix: MutableList<MutableList<CalendarDay>> = mutableListOf()

            val activeDateCal = Calendar.getInstance()
            activeDateCal.time = date

            val curMonthDate = Calendar.getInstance()
            curMonthDate.time = date
            curMonthDate.set(Calendar.DAY_OF_MONTH, 1)

            val firstDayWeekday = curMonthDate.get(Calendar.DAY_OF_WEEK)

            val prevMonthDate = Calendar.getInstance()
            prevMonthDate.time = date
            prevMonthDate.add(Calendar.MONTH, -1)

            val prevMonthLastDay = prevMonthDate.getActualMaximum(Calendar.DAY_OF_MONTH)

            prevMonthDate.set(Calendar.DAY_OF_MONTH, prevMonthLastDay - firstDayWeekday + 3)

            for (row in 0 until ROWS_IN_CALENDAR) {
                matrix.add(mutableListOf())
                for (col in 0 until DAYS_IN_ROW) {
                    val calDay = CalendarDay(
                        date = prevMonthDate.time,
                        sunday = prevMonthDate.get(Calendar.DAY_OF_WEEK) == SUNDAY,
                        active = isActiveDay(prevMonthDate, activeDateCal),
                        currentMonth = isCurrentMonth(prevMonthDate, activeDateCal),
                    )
                    matrix[row].add(calDay)
                    prevMonthDate.add(Calendar.DAY_OF_MONTH, 1)
                }
            }

            return matrix
        }
    }
}