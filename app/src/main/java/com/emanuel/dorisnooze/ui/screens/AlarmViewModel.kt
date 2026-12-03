package com.emanuel.dorisnooze.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.emanuel.dorisnooze.alarm.AlarmScheduler
import com.emanuel.dorisnooze.data.Alarm
import com.emanuel.dorisnooze.data.AppDatabase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlarmViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.get(application).alarmDao()

    val alarms: StateFlow<List<Alarm>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggle(alarm: Alarm, enabled: Boolean) = viewModelScope.launch {
        val updated = alarm.copy(enabled = enabled)
        dao.update(updated)
        if (enabled) AlarmScheduler.schedule(getApplication(), updated) else AlarmScheduler.cancel(getApplication(), updated.id)
    }

    fun delete(alarm: Alarm) = viewModelScope.launch {
        AlarmScheduler.cancel(getApplication(), alarm.id)
        dao.delete(alarm)
    }

    suspend fun getById(id: Long): Alarm? = dao.getById(id)

    fun save(alarm: Alarm) = viewModelScope.launch {
        val id = if (alarm.id == 0L) dao.insert(alarm) else { dao.update(alarm); alarm.id }
        val saved = alarm.copy(id = id)
        if (saved.enabled) AlarmScheduler.schedule(getApplication(), saved) else AlarmScheduler.cancel(getApplication(), saved.id)
    }
}
