package com.example.game

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

enum class AppLanguage(val code: String, val flag: String, val displayName: String) {
    EN("en", "🇬🇧", "English"),
    ES("es", "🇪🇸", "Español"),
    FR("fr", "🇫🇷", "Français"),
    DE("de", "🇩🇪", "Deutsch"),
    IT("it", "🇮🇹", "Italiano"),
    PT("pt", "🇧🇷", "Português");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

data class BestScore(
    val letters: Int,
    val grade: GradeLetter,
    val accuracy: Int,
    val wpm: Int,
    val custom: Boolean
)

class GameStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("fast_typer_prefs", Context.MODE_PRIVATE)

    companion object {
        const val KEY_LANGUAGE = "ft_language"
        const val KEY_SOUND = "ft_sound"
        const val KEY_BEST_NORMAL = "ft_best_normal"
        const val KEY_BEST_VERYFAST = "ft_best_veryfast"
        const val KEY_BEST_DAILY = "ft_best_daily"
        const val KEY_BADGE_UNLOCKED = "ft_badge_unlocked"
        const val KEY_CONFIG = "ft_config"
        const val KEY_CLICK_SOUND_PROFILE = "ft_click_sound_profile"
        const val KEY_LAST_ACTIVE_MS = "ft_last_active_ms"
        const val KEY_LAST_PLAYED_DATE = "ft_last_played_date"
        const val KEY_DAILY_STREAK_COUNT = "ft_daily_streak_count"
        const val KEY_DAILY_STREAK_DATE = "ft_daily_streak_date"
        const val KEY_LAST_WELCOMED_UID = "ft_last_welcomed_uid"
        const val KEY_LAST_STREAK_NOTIFIED_DATE = "ft_last_streak_notified_date"
        const val KEY_LAST_INACTIVITY_NOTIFIED_DATE = "ft_last_inactivity_notified_date"
        const val KEY_APP_CUSTOMIZATION = "ft_app_customization"
    }

    fun getLanguage(): AppLanguage = try {
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.EN.code))
    } catch (_: Throwable) {
        AppLanguage.EN
    }

    fun setLanguage(language: AppLanguage) {
        try {
            prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        } catch (_: Throwable) {
        }
    }

    fun getSoundEnabled(): Boolean = try {
        prefs.getBoolean(KEY_SOUND, true)
    } catch (_: Throwable) {
        true
    }

    fun setSoundEnabled(enabled: Boolean) {
        try {
            prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
        } catch (_: Throwable) {
        }
    }

    fun getBadgeUnlocked(): Boolean = try {
        prefs.getBoolean(KEY_BADGE_UNLOCKED, false)
    } catch (_: Throwable) {
        false
    }

    fun setBadgeUnlocked(unlocked: Boolean) {
        try {
            prefs.edit().putBoolean(KEY_BADGE_UNLOCKED, unlocked).apply()
        } catch (_: Throwable) {
        }
    }

    fun getClickSoundProfile(): ClickSoundProfile = try {
        ClickSoundProfile.fromName(prefs.getString(KEY_CLICK_SOUND_PROFILE, ClickSoundProfile.CRISP_ACK.name))
    } catch (_: Throwable) {
        ClickSoundProfile.CRISP_ACK
    }

    fun setClickSoundProfile(profile: ClickSoundProfile) {
        try {
            prefs.edit().putString(KEY_CLICK_SOUND_PROFILE, profile.name).apply()
        } catch (_: Throwable) {
        }
    }

    fun getCustomization(): AppCustomization = try {
        AppCustomization.fromJsonString(prefs.getString(KEY_APP_CUSTOMIZATION, null))
    } catch (_: Throwable) {
        AppCustomization.DEFAULT
    }

    fun setCustomization(customization: AppCustomization) {
        try {
            prefs.edit().putString(KEY_APP_CUSTOMIZATION, customization.sanitized().toJsonString()).apply()
        } catch (_: Throwable) {
        }
    }

    fun recordAppUsageNow(nowMs: Long = System.currentTimeMillis()) {
        try {
            prefs.edit().putLong(KEY_LAST_ACTIVE_MS, nowMs).apply()
        } catch (_: Throwable) {
        }
    }

    fun getLastActiveMs(): Long = try {
        prefs.getLong(KEY_LAST_ACTIVE_MS, 0L)
    } catch (_: Throwable) {
        0L
    }

    fun recordGamePlayedToday(
        dateKey: String = DailyChallengeProvider.todayDateKey(),
        nowMs: Long = System.currentTimeMillis()
    ) {
        try {
            prefs.edit()
                .putString(KEY_LAST_PLAYED_DATE, dateKey)
                .putLong(KEY_LAST_ACTIVE_MS, nowMs)
                .apply()
        } catch (_: Throwable) {
        }
    }

    fun getLastPlayedDateKey(): String = try {
        prefs.getString(KEY_LAST_PLAYED_DATE, "") ?: ""
    } catch (_: Throwable) {
        ""
    }

    fun setDailyStreakSnapshot(streakCount: Long, lastCompletedDate: String) {
        try {
            prefs.edit()
                .putLong(KEY_DAILY_STREAK_COUNT, streakCount)
                .putString(KEY_DAILY_STREAK_DATE, lastCompletedDate)
                .apply()
        } catch (_: Throwable) {
        }
    }

    fun getDailyStreakCountSnapshot(): Long = try {
        prefs.getLong(KEY_DAILY_STREAK_COUNT, 0L)
    } catch (_: Throwable) {
        0L
    }

    fun getDailyStreakDateSnapshot(): String = try {
        prefs.getString(KEY_DAILY_STREAK_DATE, "") ?: ""
    } catch (_: Throwable) {
        ""
    }

    fun getLastWelcomedUid(): String? = try {
        prefs.getString(KEY_LAST_WELCOMED_UID, null)
    } catch (_: Throwable) {
        null
    }

    fun setLastWelcomedUid(uid: String?) {
        try {
            if (uid == null) {
                prefs.edit().remove(KEY_LAST_WELCOMED_UID).apply()
            } else {
                prefs.edit().putString(KEY_LAST_WELCOMED_UID, uid).apply()
            }
        } catch (_: Throwable) {
        }
    }

    fun getLastStreakNotifiedDate(): String = try {
        prefs.getString(KEY_LAST_STREAK_NOTIFIED_DATE, "") ?: ""
    } catch (_: Throwable) {
        ""
    }

    fun setLastStreakNotifiedDate(dateKey: String) {
        try {
            prefs.edit().putString(KEY_LAST_STREAK_NOTIFIED_DATE, dateKey).apply()
        } catch (_: Throwable) {
        }
    }

    fun getLastInactivityNotifiedDate(): String = try {
        prefs.getString(KEY_LAST_INACTIVITY_NOTIFIED_DATE, "") ?: ""
    } catch (_: Throwable) {
        ""
    }

    fun setLastInactivityNotifiedDate(dateKey: String) {
        try {
            prefs.edit().putString(KEY_LAST_INACTIVITY_NOTIFIED_DATE, dateKey).apply()
        } catch (_: Throwable) {
        }
    }

    fun getBestScore(mode: Mode): BestScore? {
        val key = when (mode) {
            Mode.NORMAL -> KEY_BEST_NORMAL
            Mode.VERY_FAST -> KEY_BEST_VERYFAST
            Mode.DAILY_CHALLENGE -> KEY_BEST_DAILY
        }
        return try {
            val raw = prefs.getString(key, null) ?: return null
            val json = JSONObject(raw)
            val grade = GradeLetter.valueOf(json.getString("grade"))
            BestScore(
                letters = json.getInt("letters"),
                grade = grade,
                accuracy = json.getInt("accuracy"),
                wpm = json.getInt("wpm"),
                custom = json.optBoolean("custom", false)
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun setBestScore(mode: Mode, best: BestScore) {
        val key = when (mode) {
            Mode.NORMAL -> KEY_BEST_NORMAL
            Mode.VERY_FAST -> KEY_BEST_VERYFAST
            Mode.DAILY_CHALLENGE -> KEY_BEST_DAILY
        }
        try {
            val json = JSONObject().apply {
                put("letters", best.letters)
                put("grade", best.grade.name)
                put("accuracy", best.accuracy)
                put("wpm", best.wpm)
                put("custom", best.custom)
            }
            prefs.edit().putString(key, json.toString()).apply()
        } catch (_: Throwable) {
        }
    }

    fun getConfig(): GameConfig = try {
        val raw = prefs.getString(KEY_CONFIG, null) ?: return GameConfigDefaults.DEFAULT_CONFIG
        val root = JSONObject(raw)
        val normalObj = root.getJSONObject("normal")
        val veryFastObj = root.getJSONObject("veryFast")
        val gradesObj = root.getJSONObject("grades")
        val normalGrades = parseCutoffs(gradesObj.getJSONObject("normal"))
        val veryFastGrades = parseCutoffs(gradesObj.getJSONObject("veryFast"))
        val parsed = GameConfig(
            normal = ModeTiming(
                startTime = normalObj.getInt("startTime")
                    .coerceIn(GameConfigDefaults.START_TIME_LIMITS.min, GameConfigDefaults.START_TIME_LIMITS.max),
                streakBonus = normalObj.getInt("streakBonus")
                    .coerceIn(GameConfigDefaults.STREAK_BONUS_LIMITS.min, GameConfigDefaults.STREAK_BONUS_LIMITS.max)
            ),
            veryFast = ModeTiming(
                startTime = veryFastObj.getInt("startTime")
                    .coerceIn(GameConfigDefaults.START_TIME_LIMITS.min, GameConfigDefaults.START_TIME_LIMITS.max),
                streakBonus = veryFastObj.getInt("streakBonus")
                    .coerceIn(GameConfigDefaults.STREAK_BONUS_LIMITS.min, GameConfigDefaults.STREAK_BONUS_LIMITS.max)
            ),
            grades = ModeGrades(normal = normalGrades, veryFast = veryFastGrades)
        )
        if (GameConfigDefaults.cutoffsValid(parsed.grades.normal) &&
            GameConfigDefaults.cutoffsValid(parsed.grades.veryFast)
        ) {
            parsed
        } else {
            GameConfigDefaults.DEFAULT_CONFIG
        }
    } catch (_: Throwable) {
        GameConfigDefaults.DEFAULT_CONFIG
    }

    fun setConfig(config: GameConfig) {
        try {
            val root = JSONObject().apply {
                put("normal", JSONObject().apply {
                    put("startTime", config.normal.startTime)
                    put("streakBonus", config.normal.streakBonus)
                })
                put("veryFast", JSONObject().apply {
                    put("startTime", config.veryFast.startTime)
                    put("streakBonus", config.veryFast.streakBonus)
                })
                put("grades", JSONObject().apply {
                    put("normal", cutoffsToJson(config.grades.normal))
                    put("veryFast", cutoffsToJson(config.grades.veryFast))
                })
            }
            prefs.edit().putString(KEY_CONFIG, root.toString()).apply()
        } catch (_: Throwable) {
        }
    }

    private fun parseCutoffs(obj: JSONObject): Cutoffs = Cutoffs(
        s = obj.getInt("S"),
        a = obj.getInt("A"),
        b = obj.getInt("B"),
        c = obj.getInt("C"),
        d = obj.getInt("D")
    )

    private fun cutoffsToJson(c: Cutoffs): JSONObject = JSONObject().apply {
        put("S", c.s)
        put("A", c.a)
        put("B", c.b)
        put("C", c.c)
        put("D", c.d)
    }
}
