package com.example.game

import org.json.JSONObject
import java.net.URI
import java.util.Locale

enum class ButtonRole {
    PRIMARY,
    SECONDARY
}

enum class ButtonTarget(
    val id: String,
    val label: String,
    val defaultRole: ButtonRole,
    val isGlobal: Boolean = false
) {
    PRIMARY_ALL("primary_all", "All Primary", ButtonRole.PRIMARY, isGlobal = true),
    SECONDARY_ALL("secondary_all", "All Secondary", ButtonRole.SECONDARY, isGlobal = true),
    PLAY("play", "Play", ButtonRole.PRIMARY),
    VERY_FAST("very_fast", "Very Fast", ButtonRole.PRIMARY),
    DAILY("daily", "Daily", ButtonRole.SECONDARY),
    LANGUAGE("language", "Language", ButtonRole.SECONDARY),
    SETTINGS("settings", "Settings", ButtonRole.SECONDARY),
    WORD_PACKS("word_packs", "Word Packs", ButtonRole.SECONDARY),
    LEADERBOARD("leaderboard", "Leaderboard", ButtonRole.SECONDARY),
    STATISTICS("statistics", "Stats", ButtonRole.SECONDARY),
    DEV("dev", "Dev", ButtonRole.SECONDARY),
    RESTART("restart", "Restart", ButtonRole.PRIMARY),
    SHARE("share", "Share", ButtonRole.PRIMARY),
    MENU_BACK("menu_back", "Menu / Back", ButtonRole.SECONDARY);

    companion object {
        val individualTargets: List<ButtonTarget> = entries.filter { !it.isGlobal }
        val individualIds: Set<String> = individualTargets.map { it.id }.toSet()

        fun fromId(id: String?): ButtonTarget? = entries.firstOrNull { it.id == id }
    }
}

enum class AppPage(val id: String, val label: String) {
    ALL("all", "All Pages"),
    MENU("menu", "Home"),
    GAME("game", "Play"),
    RESULTS("results", "Results"),
    DAILY_CHALLENGE("daily", "Daily"),
    STATISTICS("stats", "Stats"),
    LEADERBOARD("leaderboard", "Leaderboard"),
    WORD_PACKS("word_packs", "Word Packs"),
    SETTINGS("settings", "Settings"),
    DEVELOPER("developer", "Dev"),
    CUSTOMIZE("customize", "Studio");

    companion object {
        val specificIds: Set<String> = entries.filter { it != ALL }.map { it.id }.toSet()

        fun fromScreen(screen: Screen): AppPage = when (screen) {
            Screen.MENU -> MENU
            Screen.GAME -> GAME
            Screen.RESULTS -> RESULTS
            Screen.WORD_PACKS -> WORD_PACKS
            Screen.LEADERBOARD -> LEADERBOARD
            Screen.STATISTICS -> STATISTICS
            Screen.DAILY_CHALLENGE -> DAILY_CHALLENGE
            Screen.DEVELOPER -> DEVELOPER
            Screen.CUSTOMIZE -> CUSTOMIZE
        }
    }
}

enum class ButtonCornerStyle(val id: String, val label: String, val radiusDp: Int) {
    SHARP("sharp", "Sharp", 4),
    SOFT("soft", "Soft", 11),
    ROUNDED("rounded", "Rounded", 16),
    PILL("pill", "Pill", 999);

    companion object {
        fun fromId(id: String?): ButtonCornerStyle = entries.firstOrNull { it.id == id } ?: ROUNDED
    }
}

enum class BackgroundPreset(val id: String, val label: String, val colorsHex: List<String>) {
    ANIMATED("animated", "Dynamic", listOf("#F64F59", "#C471ED", "#12C2E9")),
    OCEAN("ocean", "Ocean", listOf("#1E88E5", "#0D47A1", "#08265C")),
    SUNSET("sunset", "Sunset", listOf("#FF512F", "#DD2476", "#3A1C71")),
    MIDNIGHT("midnight", "Midnight", listOf("#0F0C29", "#302B63", "#24243E")),
    EMERALD("emerald", "Matcha", listOf("#134E5E", "#3B8D73", "#71B280")),
    AURORA("aurora", "Aurora", listOf("#0F2027", "#203A43", "#2C9E8F", "#64DFDF")),
    BERRY("berry", "Berry", listOf("#4A00E0", "#8E2DE2", "#E10098")),
    ESPRESSO("espresso", "Warm Ink", listOf("#231712", "#5C3D2E", "#B88655")),
    ROSE("rose", "Sakura", listOf("#5C258D", "#C84E89", "#FF7EB3"));

    companion object {
        fun fromId(id: String?): BackgroundPreset = entries.firstOrNull { it.id == id } ?: ANIMATED
    }
}

enum class FontCategory(val label: String) {
    ALL("All"),
    ROUNDED("Rounded"),
    SANS("Sans"),
    DISPLAY("Display"),
    SERIF("Serif"),
    FUN("Fun"),
    MONO("Mono")
}

enum class AppFont(
    val id: String,
    val displayName: String,
    val category: FontCategory
) {
    FREDOKA("fredoka", "Fredoka", FontCategory.ROUNDED),
    NUNITO("nunito", "Nunito", FontCategory.ROUNDED),
    QUICKSAND("quicksand", "Quicksand", FontCategory.ROUNDED),
    VARELA_ROUND("varela_round", "Varela Round", FontCategory.ROUNDED),
    COMFORTAA("comfortaa", "Comfortaa", FontCategory.ROUNDED),
    POPPINS("poppins", "Poppins", FontCategory.SANS),
    INTER("inter", "Inter", FontCategory.SANS),
    OUTFIT("outfit", "Outfit", FontCategory.SANS),
    PLUS_JAKARTA_SANS("plus_jakarta_sans", "Plus Jakarta", FontCategory.SANS),
    MONTSERRAT("montserrat", "Montserrat", FontCategory.SANS),
    SPACE_GROTESK("space_grotesk", "Space Grotesk", FontCategory.SANS),
    RALEWAY("raleway", "Raleway", FontCategory.SANS),
    SYNE("syne", "Syne", FontCategory.DISPLAY),
    BEBAS_NEUE("bebas_neue", "Bebas Neue", FontCategory.DISPLAY),
    RIGHTEOUS("righteous", "Righteous", FontCategory.DISPLAY),
    BUNGEE("bungee", "Bungee", FontCategory.DISPLAY),
    ORBITRON("orbitron", "Orbitron", FontCategory.DISPLAY),
    PLAYFAIR_DISPLAY("playfair_display", "Playfair", FontCategory.SERIF),
    MERRIWEATHER("merriweather", "Merriweather", FontCategory.SERIF),
    LORA("lora", "Lora", FontCategory.SERIF),
    PACIFICO("pacifico", "Pacifico", FontCategory.FUN),
    CAVEAT("caveat", "Caveat", FontCategory.FUN),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono", FontCategory.MONO),
    SPACE_MONO("space_mono", "Space Mono", FontCategory.MONO),
    PRESS_START_2P("press_start_2p", "Press Start", FontCategory.MONO);

    companion object {
        val validIds: Set<String> = entries.map { it.id }.toSet()

        fun fromId(id: String?): AppFont = entries.firstOrNull { it.id == id } ?: FREDOKA
    }
}

sealed interface UrlValidationResult {
    data object Empty : UrlValidationResult
    data class Valid(val normalizedUrl: String) : UrlValidationResult
    data class Invalid(val reason: String) : UrlValidationResult
}

object CustomizationValidator {
    const val DEFAULT_PRIMARY_HEX = "#FFC107"
    const val DEFAULT_SECONDARY_HEX = "#FFFFFF"
    const val DEFAULT_TYPING_ACCENT_HEX = "#43A047"
    const val MAX_URL_LENGTH = 1000
    const val MAX_DIM = 85
    const val MAX_BLUR = 100
    const val MIN_CARD_OPACITY = 55
    const val MAX_CARD_OPACITY = 100

    private val hex6Regex = Regex("^#[0-9A-F]{6}$")
    private val hex3Regex = Regex("^#[0-9A-F]{3}$")
    private val ipv4Regex = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")
    private val validDomainRegex = Regex("^[a-z0-9.-]+\\.[a-z]{2,}$")

    fun normalizeHex(raw: String): String? {
        val cleaned = raw.trim().uppercase(Locale.US).let {
            if (it.startsWith("#")) it else "#$it"
        }
        return when {
            hex6Regex.matches(cleaned) -> cleaned
            hex3Regex.matches(cleaned) -> {
                val r = cleaned[1]
                val g = cleaned[2]
                val b = cleaned[3]
                "#$r$r$g$g$b$b"
            }
            else -> null
        }
    }

    fun isValidHex(raw: String?): Boolean = raw != null && hex6Regex.matches(raw.trim().uppercase(Locale.US))

    fun parseArgbInt(hex: String, fallback: Int): Int {
        val norm = normalizeHex(hex) ?: return fallback
        val rgb = norm.substring(1).toLongOrNull(16) ?: return fallback
        return (0xFF000000L or rgb).toInt()
    }

    fun validateBackgroundImageUrl(raw: String): UrlValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return UrlValidationResult.Empty
        if (trimmed.length > MAX_URL_LENGTH) {
            return UrlValidationResult.Invalid("Image URL is too long (max $MAX_URL_LENGTH characters).")
        }
        if (trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }) {
            return UrlValidationResult.Invalid("Image URL cannot contain spaces or line breaks.")
        }
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return UrlValidationResult.Invalid("Enter a valid https:// image link.")
        }
        val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
        if (scheme == "http") {
            return UrlValidationResult.Invalid("Use a secure https:// image link.")
        }
        if (scheme != "https") {
            return UrlValidationResult.Invalid("Only https:// image links are supported.")
        }
        if (uri.rawUserInfo != null) {
            return UrlValidationResult.Invalid("Image URL cannot contain embedded credentials.")
        }
        val host = uri.host?.lowercase(Locale.US)?.trimEnd('.').orEmpty()
        if (host.isEmpty() || host.startsWith("[") || host.contains(":")) {
            return UrlValidationResult.Invalid("Enter a public website image URL.")
        }
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal") || host.endsWith(".localhost")) {
            return UrlValidationResult.Invalid("Local network URLs are not allowed.")
        }
        if (isPrivateOrReservedIpv4(host) || !validDomainRegex.matches(host) || host.contains("..")) {
            return UrlValidationResult.Invalid("Enter a valid public https:// image link.")
        }
        if (uri.port != -1 && uri.port !in 1..65535) {
            return UrlValidationResult.Invalid("Invalid port in image URL.")
        }
        return UrlValidationResult.Valid(trimmed)
    }

    private fun isPrivateOrReservedIpv4(host: String): Boolean {
        val match = ipv4Regex.matchEntire(host) ?: return false
        val octets = (1..4).map { match.groupValues[it].toIntOrNull() ?: return true }
        if (octets.any { it !in 0..255 }) return true
        val (a, b, _, _) = octets
        return a == 0 ||
            a == 10 ||
            a == 127 ||
            (a == 169 && b == 254) ||
            (a == 172 && b in 16..31) ||
            (a == 192 && b == 168) ||
            (a == 100 && b in 64..127) ||
            a >= 224
    }
}

data class AppCustomization(
    val backgroundImageUrl: String = "",
    val backgroundPresetId: String = BackgroundPreset.ANIMATED.id,
    val backgroundDim: Int = 24,
    val backgroundBlur: Int = 0,
    val primaryButtonHex: String = CustomizationValidator.DEFAULT_PRIMARY_HEX,
    val secondaryButtonHex: String = CustomizationValidator.DEFAULT_SECONDARY_HEX,
    val buttonColorOverrides: Map<String, String> = emptyMap(),
    val globalFontId: String = AppFont.FREDOKA.id,
    val pageFontOverrides: Map<String, String> = emptyMap(),
    val buttonCornerId: String = ButtonCornerStyle.ROUNDED.id,
    val cardOpacity: Int = 100,
    val typingAccentHex: String = CustomizationValidator.DEFAULT_TYPING_ACCENT_HEX,
    val clientUpdatedAtMs: Long = 0L
) {
    fun withoutTimestamp(): AppCustomization = copy(clientUpdatedAtMs = 0L)

    fun sameVisualsAs(other: AppCustomization): Boolean = withoutTimestamp() == other.withoutTimestamp()

    fun isDefault(): Boolean = sameVisualsAs(DEFAULT)

    fun fontIdForPage(page: AppPage): String {
        if (page == AppPage.ALL) return globalFontId
        val override = pageFontOverrides[page.id]
        return if (override != null && override in AppFont.validIds) override else globalFontId
    }

    fun buttonHexFor(target: ButtonTarget, fallbackRole: ButtonRole = target.defaultRole): String {
        return when (target) {
            ButtonTarget.PRIMARY_ALL -> primaryButtonHex
            ButtonTarget.SECONDARY_ALL -> secondaryButtonHex
            else -> buttonColorOverrides[target.id] ?: when (fallbackRole) {
                ButtonRole.PRIMARY -> primaryButtonHex
                ButtonRole.SECONDARY -> secondaryButtonHex
            }
        }
    }

    fun sanitized(): AppCustomization {
        val safeUrl = when (val res = CustomizationValidator.validateBackgroundImageUrl(backgroundImageUrl)) {
            is UrlValidationResult.Valid -> res.normalizedUrl
            else -> ""
        }
        val safePrimary = CustomizationValidator.normalizeHex(primaryButtonHex)
            ?: CustomizationValidator.DEFAULT_PRIMARY_HEX
        val safeSecondary = CustomizationValidator.normalizeHex(secondaryButtonHex)
            ?: CustomizationValidator.DEFAULT_SECONDARY_HEX
        val safeTyping = CustomizationValidator.normalizeHex(typingAccentHex)
            ?: CustomizationValidator.DEFAULT_TYPING_ACCENT_HEX
        val safeButtonOverrides = buildMap {
            for ((k, v) in buttonColorOverrides) {
                if (k in ButtonTarget.individualIds) {
                    val norm = CustomizationValidator.normalizeHex(v)
                    if (norm != null) put(k, norm)
                }
            }
        }
        val safePageFonts = buildMap {
            for ((k, v) in pageFontOverrides) {
                if (k in AppPage.specificIds && v in AppFont.validIds) {
                    put(k, v)
                }
            }
        }
        return copy(
            backgroundImageUrl = safeUrl,
            backgroundPresetId = BackgroundPreset.fromId(backgroundPresetId).id,
            backgroundDim = backgroundDim.coerceIn(0, CustomizationValidator.MAX_DIM),
            backgroundBlur = backgroundBlur.coerceIn(0, CustomizationValidator.MAX_BLUR),
            primaryButtonHex = safePrimary,
            secondaryButtonHex = safeSecondary,
            buttonColorOverrides = safeButtonOverrides,
            globalFontId = AppFont.fromId(globalFontId).id,
            pageFontOverrides = safePageFonts,
            buttonCornerId = ButtonCornerStyle.fromId(buttonCornerId).id,
            cardOpacity = cardOpacity.coerceIn(
                CustomizationValidator.MIN_CARD_OPACITY,
                CustomizationValidator.MAX_CARD_OPACITY
            ),
            typingAccentHex = safeTyping,
            clientUpdatedAtMs = clientUpdatedAtMs.coerceAtLeast(0L)
        )
    }

    fun toJsonString(): String {
        val clean = sanitized()
        return JSONObject().apply {
            put("backgroundImageUrl", clean.backgroundImageUrl)
            put("backgroundPresetId", clean.backgroundPresetId)
            put("backgroundDim", clean.backgroundDim)
            put("backgroundBlur", clean.backgroundBlur)
            put("primaryButtonHex", clean.primaryButtonHex)
            put("secondaryButtonHex", clean.secondaryButtonHex)
            put("buttonColorOverrides", JSONObject().apply {
                clean.buttonColorOverrides.forEach { (k, v) -> put(k, v) }
            })
            put("globalFontId", clean.globalFontId)
            put("pageFontOverrides", JSONObject().apply {
                clean.pageFontOverrides.forEach { (k, v) -> put(k, v) }
            })
            put("buttonCornerId", clean.buttonCornerId)
            put("cardOpacity", clean.cardOpacity)
            put("typingAccentHex", clean.typingAccentHex)
            put("clientUpdatedAtMs", clean.clientUpdatedAtMs)
        }.toString()
    }

    companion object {
        val DEFAULT = AppCustomization()

        fun fromJsonString(raw: String?): AppCustomization {
            if (raw.isNullOrBlank()) return DEFAULT
            return try {
                val root = JSONObject(raw)
                val btnMap = mutableMapOf<String, String>()
                val btnObj = root.optJSONObject("buttonColorOverrides")
                if (btnObj != null) {
                    val keys = btnObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = btnObj.optString(k, "")
                        if (v.isNotEmpty()) btnMap[k] = v
                    }
                }
                val fontMap = mutableMapOf<String, String>()
                val fontObj = root.optJSONObject("pageFontOverrides")
                if (fontObj != null) {
                    val keys = fontObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = fontObj.optString(k, "")
                        if (v.isNotEmpty()) fontMap[k] = v
                    }
                }
                AppCustomization(
                    backgroundImageUrl = root.optString("backgroundImageUrl", ""),
                    backgroundPresetId = root.optString("backgroundPresetId", BackgroundPreset.ANIMATED.id),
                    backgroundDim = root.optInt("backgroundDim", 24),
                    backgroundBlur = root.optInt("backgroundBlur", 0),
                    primaryButtonHex = root.optString("primaryButtonHex", CustomizationValidator.DEFAULT_PRIMARY_HEX),
                    secondaryButtonHex = root.optString("secondaryButtonHex", CustomizationValidator.DEFAULT_SECONDARY_HEX),
                    buttonColorOverrides = btnMap,
                    globalFontId = root.optString("globalFontId", AppFont.FREDOKA.id),
                    pageFontOverrides = fontMap,
                    buttonCornerId = root.optString("buttonCornerId", ButtonCornerStyle.ROUNDED.id),
                    cardOpacity = root.optInt("cardOpacity", 100),
                    typingAccentHex = root.optString("typingAccentHex", CustomizationValidator.DEFAULT_TYPING_ACCENT_HEX),
                    clientUpdatedAtMs = root.optLong("clientUpdatedAtMs", 0L)
                ).sanitized()
            } catch (_: Throwable) {
                DEFAULT
            }
        }
    }
}

data class StudioStarterVibe(
    val id: String,
    val name: String,
    val previewColors: List<String>,
    val primaryHex: String,
    val secondaryHex: String,
    val preset: BackgroundPreset,
    val font: AppFont,
    val corner: ButtonCornerStyle,
    val cardOpacity: Int,
    val dim: Int,
    val typingAccentHex: String
)

object CustomizationCatalog {
    val buttonSwatches: List<String> = listOf(
        "#FFC107", "#FF9800", "#FF5722", "#EF4444", "#E91E63", "#EC4899",
        "#A855F7", "#7C3AED", "#4F46E5", "#2563EB", "#0EA5E9", "#06B6D4",
        "#14B8A6", "#10B981", "#22C55E", "#84CC16", "#D97706", "#B45309",
        "#FFFFFF", "#F1F5F9", "#CBD5E1", "#334155", "#1E293B", "#0F172A"
    )

    val typingAccents: List<Pair<String, String>> = listOf(
        "Green" to "#43A047",
        "Ocean" to "#1565C0",
        "Violet" to "#7B1FA2",
        "Coral" to "#E64A19",
        "Teal" to "#00897B",
        "Amber" to "#D97706",
        "Pink" to "#C2185B",
        "Indigo" to "#303F9F"
    )

    val starterVibes: List<StudioStarterVibe> = listOf(
        StudioStarterVibe(
            id = "classic",
            name = "Classic",
            previewColors = listOf("#F64F59", "#C471ED", "#12C2E9"),
            primaryHex = "#FFC107",
            secondaryHex = "#FFFFFF",
            preset = BackgroundPreset.ANIMATED,
            font = AppFont.FREDOKA,
            corner = ButtonCornerStyle.ROUNDED,
            cardOpacity = 100,
            dim = 24,
            typingAccentHex = "#43A047"
        ),
        StudioStarterVibe(
            id = "midnight_neon",
            name = "Midnight Neon",
            previewColors = listOf("#0F0C29", "#302B63", "#06B6D4"),
            primaryHex = "#06B6D4",
            secondaryHex = "#1E293B",
            preset = BackgroundPreset.MIDNIGHT,
            font = AppFont.SPACE_GROTESK,
            corner = ButtonCornerStyle.SOFT,
            cardOpacity = 90,
            dim = 22,
            typingAccentHex = "#1565C0"
        ),
        StudioStarterVibe(
            id = "matcha_cozy",
            name = "Matcha Cozy",
            previewColors = listOf("#134E5E", "#3B8D73", "#84CC16"),
            primaryHex = "#84CC16",
            secondaryHex = "#F1F5F9",
            preset = BackgroundPreset.EMERALD,
            font = AppFont.NUNITO,
            corner = ButtonCornerStyle.PILL,
            cardOpacity = 94,
            dim = 18,
            typingAccentHex = "#00897B"
        ),
        StudioStarterVibe(
            id = "sunset_pop",
            name = "Sunset Pop",
            previewColors = listOf("#FF512F", "#DD2476", "#FFC107"),
            primaryHex = "#FFC107",
            secondaryHex = "#FFFFFF",
            preset = BackgroundPreset.SUNSET,
            font = AppFont.OUTFIT,
            corner = ButtonCornerStyle.ROUNDED,
            cardOpacity = 92,
            dim = 20,
            typingAccentHex = "#E64A19"
        ),
        StudioStarterVibe(
            id = "sakura_soft",
            name = "Sakura Soft",
            previewColors = listOf("#5C258D", "#C84E89", "#FF7EB3"),
            primaryHex = "#EC4899",
            secondaryHex = "#FFFFFF",
            preset = BackgroundPreset.ROSE,
            font = AppFont.QUICKSAND,
            corner = ButtonCornerStyle.PILL,
            cardOpacity = 90,
            dim = 18,
            typingAccentHex = "#C2185B"
        ),
        StudioStarterVibe(
            id = "retro_arcade",
            name = "Cyber Arcade",
            previewColors = listOf("#4A00E0", "#8E2DE2", "#E10098"),
            primaryHex = "#A855F7",
            secondaryHex = "#0F172A",
            preset = BackgroundPreset.BERRY,
            font = AppFont.RIGHTEOUS,
            corner = ButtonCornerStyle.SHARP,
            cardOpacity = 88,
            dim = 24,
            typingAccentHex = "#7B1FA2"
        )
    )
}
