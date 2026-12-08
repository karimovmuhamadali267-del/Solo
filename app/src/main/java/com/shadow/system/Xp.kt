package com.shadow.system

import com.shadow.system.data.Player

object Xp {
    fun need(level: Int) = 100 + (level - 1) * 50

    fun rank(level: Int) = when {
        level < 10 -> "E"
        level < 20 -> "D"
        level < 30 -> "C"
        level < 45 -> "B"
        level < 60 -> "A"
        else -> "S"
    }

    class Result(val player: Player, val levelsGained: Int)

    fun add(p: Player, gain: Int): Result {
        var level = p.level
        var xp = p.xp + gain
        var points = p.points
        var up = 0
        while (xp >= need(level)) {
            xp -= need(level); level++; points += 3; up++
        }
        return Result(p.copy(level = level, xp = xp, points = points), up)
    }
}
