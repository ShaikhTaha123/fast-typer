package com.example.game

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

data class DailyChallengePreset(
    val dateKey: String,
    val themeId: String,
    val title: String,
    val subtitle: String,
    val items: List<String>,
    val startSeconds: Int = DailyChallengeProvider.START_SECONDS,
    val streakTarget: Int = DailyChallengeProvider.STREAK_TARGET,
    val streakBonusSeconds: Int = DailyChallengeProvider.STREAK_BONUS_SECONDS,
    val hasSpaces: Boolean = items.any { it.contains(' ') }
)

private data class DailyThemeTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val items: List<String>
)

object DailyChallengeProvider {
    const val START_SECONDS = 35
    const val STREAK_TARGET = 4
    const val STREAK_BONUS_SECONDS = 6
    const val BASE_STREAK_POINTS = 25

    const val BADGE_FIRST_SPARK = "FIRST_SPARK"
    const val BADGE_STREAK_3 = "STREAK_3"
    const val BADGE_STREAK_7 = "STREAK_7"
    const val BADGE_STREAK_14 = "STREAK_14"
    const val BADGE_STREAK_30 = "STREAK_30"
    const val BADGE_PACK_FINISHER = "PACK_FINISHER"

    private val THEME_TEMPLATES = listOf(
        DailyThemeTemplate(
            id = "cyber_sprint",
            title = "Cybernetic Sprint",
            subtitle = "Futuristic tech & high-tempo phrases",
            items = listOf(
                "neural", "circuit", "hyperdrive", "telemetry", "uplink", "mainframe",
                "data pulse", "neon grid", "core dump", "synth wave", "turbo boost", "zero latency"
            )
        ),
        DailyThemeTemplate(
            id = "cosmic_voyage",
            title = "Cosmic Voyage",
            subtitle = "Deep space navigation & orbital speed",
            items = listOf(
                "nebula", "pulsar", "quasar", "eclipse", "apogee", "starlight",
                "solar flare", "orbit lock", "lunar base", "warp core", "comet tail", "deep space"
            )
        ),
        DailyThemeTemplate(
            id = "kotlin_forge",
            title = "Kotlin Forge",
            subtitle = "Developer syntax & clean code bursts",
            items = listOf(
                "val score", "fun run()", "data class", "stateFlow", "viewModel", "coroutine",
                "when (mode)", "emit(true)", "lazy list", "remember", "modifier", "return ok"
            )
        ),
        DailyThemeTemplate(
            id = "ocean_drift",
            title = "Oceanic Drift",
            subtitle = "Smooth rhythm inspired by sea currents",
            items = listOf(
                "lagoon", "trident", "current", "abyssal", "monsoon", "breaker",
                "tidal wave", "coral reef", "sea breeze", "deep blue", "harbor glow", "sail fast"
            )
        ),
        DailyThemeTemplate(
            id = "mountain_peak",
            title = "Alpine Rush",
            subtitle = "Crisp summit air & rapid climbs",
            items = listOf(
                "glacier", "summit", "granite", "horizon", "avalanche", "timberline",
                "high ridge", "snow drift", "base camp", "north face", "pine trail", "clear sky"
            )
        ),
        DailyThemeTemplate(
            id = "thunder_pulse",
            title = "Thunder Pulse",
            subtitle = "Electric pace with sharp transitions",
            items = listOf(
                "voltage", "dynamo", "sparkle", "kinetic", "surge", "discharge",
                "flash arc", "storm front", "shock wave", "tesla coil", "live wire", "peak power"
            )
        ),
        DailyThemeTemplate(
            id = "ancient_library",
            title = "Arcane Archive",
            subtitle = "Timeless words & poetic cadence",
            items = listOf(
                "parchment", "chronicle", "labyrinth", "alchemy", "oracle", "script",
                "golden ink", "lost scroll", "silent hall", "star chart", "stone gate", "mythic tale"
            )
        ),
        DailyThemeTemplate(
            id = "pixel_arcade",
            title = "Pixel Arcade",
            subtitle = "Retro gaming combos & power-ups",
            items = listOf(
                "combo", "respawn", "joystick", "hitbox", "speedrun", "bossfight",
                "extra life", "high score", "pixel art", "power up", "bonus stage", "level clear"
            )
        ),
        DailyThemeTemplate(
            id = "emerald_trail",
            title = "Emerald Trail",
            subtitle = "Lush forest cadence & steady focus",
            items = listOf(
                "canopy", "sequoia", "cascade", "firefly", "mossy", "wildwood",
                "fern leaf", "river bend", "amber mist", "cedar grove", "sun beam", "swift fox"
            )
        ),
        DailyThemeTemplate(
            id = "aurora_matrix",
            title = "Aurora Matrix",
            subtitle = "Polar lights & precision keystrokes",
            items = listOf(
                "shimmer", "prism", "borealis", "crystal", "spectrum", "radiant",
                "frost glow", "sky ribbon", "polar arc", "ice mirror", "night halo", "vivid beam"
            )
        ),
        DailyThemeTemplate(
            id = "clockwork_tempo",
            title = "Clockwork Tempo",
            subtitle = "Mechanical precision & steady rhythm",
            items = listOf(
                "pendulum", "ratchet", "balance", "gearbox", "flywheel", "cadence",
                "brass cog", "tick tock", "fine spring", "timepiece", "exact beat", "chronos"
            )
        ),
        DailyThemeTemplate(
            id = "desert_mirage",
            title = "Solar Mirage",
            subtitle = "Warm dunes & blazing finger speed",
            items = listOf(
                "sirocco", "canyon", "oasis", "sundial", "sandstone", "zenith",
                "red mesa", "heat wave", "gold dune", "cactus bloom", "sun burst", "vast sky"
            )
        ),
        DailyThemeTemplate(
            id = "acoustic_wave",
            title = "Synth Studio",
            subtitle = "Audio engineering & rhythmic flow",
            items = listOf(
                "oscillator", "harmonics", "tremolo", "reverb", "waveform", "octave",
                "bass line", "drum beat", "clean tone", "pitch bend", "fade out", "sound check"
            )
        ),
        DailyThemeTemplate(
            id = "velocity_core",
            title = "Velocity Core",
            subtitle = "Pure sprint drills for top WPM",
            items = listOf(
                "throttle", "momentum", "overdrive", "reflex", "ignition", "sprint",
                "fast lane", "apex turn", "finish line", "rapid fire", "sharp mind", "full speed"
            )
        )
    )

    fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(nowMs))
    }

    fun yesterdayDateKey(dateKey: String): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return try {
            val parsed = fmt.parse(dateKey) ?: return ""
            val cal = Calendar.getInstance(Locale.US).apply {
                time = parsed
                add(Calendar.DAY_OF_YEAR, -1)
            }
            fmt.format(cal.time)
        } catch (_: Throwable) {
            ""
        }
    }

    fun isSameLocalDay(timestampMs: Long, dateKey: String): Boolean {
        if (dateKey.length != 10) return false
        return todayDateKey(timestampMs) == dateKey
    }

    fun isBeforeLocalDay(timestampMs: Long, todayDateKey: String): Boolean {
        if (todayDateKey.length != 10) return false
        return todayDateKey(timestampMs) < todayDateKey
    }

    fun millisUntilNextMidnight(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance(Locale.US).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }
        return (cal.timeInMillis - nowMs).coerceAtLeast(1_000L)
    }

    fun presetForDate(
        dateKey: String,
        @Suppress("UNUSED_PARAMETER") language: AppLanguage = AppLanguage.EN
    ): DailyChallengePreset {
        val daySeed = dateSeed(dateKey)
        val templateIdx = abs((daySeed % THEME_TEMPLATES.size).toInt())
        val template = THEME_TEMPLATES[templateIdx]
        val shuffledItems = template.items.shuffled(Random(daySeed xor 0x5A17C0DE5L))
        return DailyChallengePreset(
            dateKey = dateKey,
            themeId = template.id,
            title = template.title,
            subtitle = template.subtitle,
            items = shuffledItems
        )
    }

    fun streakPointsForTrigger(triggerNumber: Int): Int =
        BASE_STREAK_POINTS * triggerNumber.coerceAtLeast(1)

    fun dailyMultiplierBonus(projectedStreak: Long, completedAllWords: Boolean): Long {
        val streakPart = projectedStreak.coerceIn(1L, 10L) * 40L
        val completionPart = if (completedAllWords) 100L else 0L
        return streakPart + completionPart
    }

    private fun dateSeed(dateKey: String): Long {
        val parts = dateKey.split("-")
        if (parts.size == 3) {
            val y = parts[0].toLongOrNull()
            val m = parts[1].toLongOrNull()
            val d = parts[2].toLongOrNull()
            if (y != null && m != null && d != null) {
                return y * 372L + m * 31L + d
            }
        }
        return dateKey.hashCode().toLong()
    }
}
