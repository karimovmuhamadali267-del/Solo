package com.shadow.system

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shadow.system.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.get(app).dao()
    private val day = LocalDate.now().toEpochDay()

    val player = dao.player().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val quests = dao.daily(day).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val history = dao.history().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val events = MutableSharedFlow<String>(extraBufferCapacity = 8)

    init {
        viewModelScope.launch {
            if (dao.playerNow() == null) dao.save(Player())
            if (dao.dailyCount(day) == 0) dao.addQuests(defaults(day))
        }
    }

    fun complete(q: Quest) {
        viewModelScope.launch {
            val cur = dao.quest(q.id) ?: return@launch
            if (cur.isDone) return@launch
            val p = dao.playerNow() ?: return@launch
            dao.update(cur.copy(isDone = true))
            val r = Xp.add(p, cur.xp)
            dao.save(r.player)
            dao.addHistory(History(time = System.currentTimeMillis(), title = cur.title, xp = cur.xp))
            events.emit("Задание выполнено. Вы получили ${cur.xp} XP.")
            if (r.levelsGained > 0) events.emit("Поздравляем. Ваш уровень повышен.")
        }
    }

    fun spend(attr: String) {
        viewModelScope.launch {
            val p = dao.playerNow() ?: return@launch
            if (p.points <= 0) return@launch
            val left = p.points - 1
            dao.save(
                when (attr) {
                    "str" -> p.copy(str = p.str + 1, points = left)
                    "agi" -> p.copy(agi = p.agi + 1, points = left)
                    "intel" -> p.copy(intel = p.intel + 1, points = left)
                    else -> p.copy(vit = p.vit + 1, points = left)
                }
            )
        }
    }

    private fun defaults(day: Long) = listOf(
        Quest(title = "Отжимания", category = "workout", target = 50, unit = "раз", xp = 40, day = day),
        Quest(title = "Приседания", category = "workout", target = 50, unit = "раз", xp = 40, day = day),
        Quest(title = "Бег", category = "running", target = 2, unit = "км", xp = 60, day = day),
        Quest(title = "Чтение", category = "reading", target = 20, unit = "мин", xp = 30, day = day),
        Quest(title = "Программирование", category = "programming", target = 30, unit = "мин", xp = 40, day = day)
    )
}
