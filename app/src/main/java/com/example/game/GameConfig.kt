package com.example.game

import kotlin.math.roundToInt

enum class Mode {
    NORMAL,
    VERY_FAST,
    DAILY_CHALLENGE
}

enum class GradeLetter {
    S, A, B, C, D, F
}

data class Cutoffs(
    val s: Int,
    val a: Int,
    val b: Int,
    val c: Int,
    val d: Int
)

data class ModeTiming(
    val startTime: Int,
    val streakBonus: Int
)

data class ModeGrades(
    val normal: Cutoffs,
    val veryFast: Cutoffs
)

data class GameConfig(
    val normal: ModeTiming,
    val veryFast: ModeTiming,
    val grades: ModeGrades
) {
    fun timingFor(mode: Mode): ModeTiming = when (mode) {
        Mode.NORMAL -> normal
        Mode.VERY_FAST -> veryFast
        Mode.DAILY_CHALLENGE -> GameConfigDefaults.DAILY_CHALLENGE_TIMING
    }

    fun cutoffsFor(mode: Mode): Cutoffs = when (mode) {
        Mode.NORMAL -> grades.normal
        Mode.VERY_FAST -> grades.veryFast
        Mode.DAILY_CHALLENGE -> GameConfigDefaults.DAILY_CHALLENGE_CUTOFFS
    }
}

data class LimitRange(val min: Int, val max: Int, val step: Int)

object GameConfigDefaults {
    val DEFAULT_CONFIG = GameConfig(
        normal = ModeTiming(startTime = 30, streakBonus = 5),
        veryFast = ModeTiming(startTime = 20, streakBonus = 3),
        grades = ModeGrades(
            normal = Cutoffs(s = 400, a = 250, b = 150, c = 80, d = 30),
            veryFast = Cutoffs(s = 500, a = 350, b = 220, c = 120, d = 50)
        )
    )

    val DAILY_CHALLENGE_TIMING = ModeTiming(startTime = 35, streakBonus = 6)
    val DAILY_CHALLENGE_CUTOFFS = Cutoffs(s = 75, a = 55, b = 40, c = 25, d = 10)

    val START_TIME_LIMITS = LimitRange(min = 10, max = 120, step = 5)
    val STREAK_BONUS_LIMITS = LimitRange(min = 1, max = 15, step = 1)

    const val STREAK_TARGET = 6
    const val WORDS_PER_LEVEL = 6

    fun startMinLength(mode: Mode): Int = when (mode) {
        Mode.NORMAL -> 3
        Mode.VERY_FAST -> 6
        Mode.DAILY_CHALLENGE -> 4
    }

    private val GRADE_ORDER = listOf(
        GradeLetter.S,
        GradeLetter.A,
        GradeLetter.B,
        GradeLetter.C,
        GradeLetter.D,
        GradeLetter.F
    )

    fun cutoffsValid(c: Cutoffs): Boolean =
        c.s > c.a && c.a > c.b && c.b > c.c && c.c > c.d && c.d > 0

    fun isDefaultConfig(c: GameConfig): Boolean = c == DEFAULT_CONFIG

    fun gradeFor(letters: Int, accuracy: Int, c: Cutoffs): GradeLetter {
        val thresholds = listOf(c.s, c.a, c.b, c.c, c.d)
        var idx = thresholds.indexOfFirst { letters >= it }
        if (idx == -1) idx = 5
        if (accuracy < 80 && idx < 5) idx += 1
        return GRADE_ORDER[idx]
    }

    fun lengthRange(mode: Mode, completed: Int): IntRange {
        val min = startMinLength(mode) + (completed / WORDS_PER_LEVEL)
        return if (min > 14) 12..15 else min..(min + 1)
    }

    fun wpm(letters: Int, seconds: Int): Int {
        if (seconds <= 0) return 0
        return ((letters / 5.0) / (seconds / 60.0)).roundToInt()
    }
}
