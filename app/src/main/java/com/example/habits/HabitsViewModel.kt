package com.example.habits

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.habits.data.*
import com.example.habits.reminders.Reminders
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HabitUi(val habit: Habit, val todayCount: Int, val streak: Int) {
    val done get() = todayCount >= habit.targetPerDay
}

class HabitsViewModel(private val app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.get(app).dao()

    val items: StateFlow<List<HabitUi>> =
        combine(dao.observeHabits(), dao.observeLogs()) { habits, logs ->
            val today = LocalDate.now().toEpochDay()
            val byHabit = logs.groupBy { it.habitId }
            habits.map { h ->
                val hl = byHabit[h.id].orEmpty()
                val doneDays = hl.filter { it.count >= h.targetPerDay }.map { it.epochDay }.toSet()
                HabitUi(h, hl.firstOrNull { it.epochDay == today }?.count ?: 0, streak(doneDays, today))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun streak(done: Set<Long>, today: Long): Int {
        var d = if (today in done) today else today - 1   // اليوم لسه ماخلصش مايكسرش السلسلة
        var n = 0
        while (d in done) { n++; d-- }
        return n
    }

    fun change(h: Habit, delta: Int) = viewModelScope.launch {
        val day = LocalDate.now().toEpochDay()
        val cur = dao.getCount(h.id, day) ?: 0
        dao.upsertLog(HabitLog(h.id, day, (cur + delta).coerceIn(0, h.targetPerDay * 3)))
    }

    fun add(h: Habit) = viewModelScope.launch {
        val id = dao.insertHabit(h)
        if (h.reminderHour != null) Reminders.schedule(app, h.copy(id = id))
    }

    fun delete(h: Habit) = viewModelScope.launch {
        Reminders.cancel(app, h.id)
        dao.deleteLogs(h.id)
        dao.deleteHabit(h)
    }
}
