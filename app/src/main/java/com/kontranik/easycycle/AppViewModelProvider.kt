package com.kontranik.easycycle


import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kontranik.easycycle.ui.calendar.CalendarViewModel
import com.kontranik.easycycle.ui.events.EventsViewModel
import com.kontranik.easycycle.ui.phases.PhasesViewModel
import com.kontranik.easycycle.ui.settings.SettingsViewModel
import com.kontranik.easycycle.ui.statistic.StatisticViewModel


/**
 * Provides Factory to create instance of ViewModel for the entire Inventory app
 */
object AppViewModelProvider {
    val Factory = viewModelFactory {

        initializer {
            SettingsViewModel(
                application().applicationContext,
                application().container.cycleRepository
            )
        }

        initializer {
            PhasesViewModel(
                application().applicationContext,
                application().container.cycleRepository
            )
        }

        initializer {
            CalendarViewModel(
                application(),
                application().container.cycleRepository,
                application().container.calendarEventRepository
            )
        }

        initializer {
            EventsViewModel(
                application().container.calendarEventRepository
            )
        }

        initializer {
            StatisticViewModel(
                application(),
                application().container.cycleRepository
            )
        }

    }
}

/**
 * Extension function to queries for [EasyCylceApplication] object and returns an instance of
 * [EasyCylceApplication].
 */
fun CreationExtras.application(): EasyCylceApplication =
    (this[AndroidViewModelFactory.APPLICATION_KEY] as EasyCylceApplication)
