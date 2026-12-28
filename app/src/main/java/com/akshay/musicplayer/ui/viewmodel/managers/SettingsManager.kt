package com.akshay.musicplayer.ui.viewmodel.managers

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsManager(private val sharedPreferences: SharedPreferences) {

    private val _isDarkMode = MutableStateFlow(sharedPreferences.getBoolean("is_dark_mode", true))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _themeMode = MutableStateFlow(sharedPreferences.getString("theme_mode", "dark") ?: "dark")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _usePureBlack = MutableStateFlow(sharedPreferences.getBoolean("use_pure_black", false))
    val usePureBlack: StateFlow<Boolean> = _usePureBlack.asStateFlow()

    private val _accentColorId = MutableStateFlow(sharedPreferences.getString("accent_color_id", "sunset_orange") ?: "sunset_orange")
    val accentColorId: StateFlow<String> = _accentColorId.asStateFlow()

    private val _paletteStyle = MutableStateFlow(sharedPreferences.getString("palette_style", "expressive") ?: "expressive")
    val paletteStyle: StateFlow<String> = _paletteStyle.asStateFlow()

    private val _colorSourceMode = MutableStateFlow(sharedPreferences.getString("color_source_mode", "album_art") ?: "album_art")
    val colorSourceMode: StateFlow<String> = _colorSourceMode.asStateFlow()

    private val _fontScaleOption = MutableStateFlow(sharedPreferences.getString("font_scale_option", "standard") ?: "standard")
    val fontScaleOption: StateFlow<String> = _fontScaleOption.asStateFlow()

    private val _appFontOption = MutableStateFlow(
        com.akshay.musicplayer.ui.theme.AppFontOption.fromId(
            sharedPreferences.getString("app_font_option", "roboto_flex") ?: "roboto_flex"
        ).id
    )
    val appFontOption: StateFlow<String> = _appFontOption.asStateFlow()

    private val _reduceMotion = MutableStateFlow(sharedPreferences.getBoolean("reduce_motion", false))
    val reduceMotion: StateFlow<Boolean> = _reduceMotion.asStateFlow()

    private fun parseFavoriteArtists(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        val deduped = linkedSetOf<String>()
        val seenLower = mutableSetOf<String>()
        for (part in raw.split(",")) {
            val trimmed = part.trim()
            if (trimmed.isBlank()) continue
            if (seenLower.add(trimmed.lowercase())) {
                deduped.add(trimmed)
            }
        }
        return deduped
    }

    private val _favoriteArtists = MutableStateFlow(
        parseFavoriteArtists(sharedPreferences.getString("favorite_artists", ""))
    )
    val favoriteArtists: StateFlow<Set<String>> = _favoriteArtists.asStateFlow()

    private val _cornerRadiusOption = MutableStateFlow(sharedPreferences.getString("corner_radius_option", "rounded") ?: "rounded")
    val cornerRadiusOption: StateFlow<String> = _cornerRadiusOption.asStateFlow()

    private val _lyricsFontSizeOption = MutableStateFlow(sharedPreferences.getString("lyrics_font_size_option", "standard") ?: "standard")
    val lyricsFontSizeOption: StateFlow<String> = _lyricsFontSizeOption.asStateFlow()

    private val _heroPlaylistId = MutableStateFlow(sharedPreferences.getString("hero_playlist_id", "curated_top_global") ?: "curated_top_global")
    val heroPlaylistId: StateFlow<String> = _heroPlaylistId.asStateFlow()

    private val _showOnLockscreen = MutableStateFlow(sharedPreferences.getBoolean("show_on_lockscreen", true))
    val showOnLockscreen: StateFlow<Boolean> = _showOnLockscreen.asStateFlow()

    private val _highRefreshRate = MutableStateFlow(sharedPreferences.getBoolean("high_refresh_rate", false))
    val highRefreshRate: StateFlow<Boolean> = _highRefreshRate.asStateFlow()

    private val _audioQuality = MutableStateFlow(sharedPreferences.getString("audio_quality", "Medium (160 kbps)") ?: "Medium (160 kbps)")
    val audioQuality: StateFlow<String> = _audioQuality.asStateFlow()

    private val _thumbnailQuality = MutableStateFlow(sharedPreferences.getString("thumbnail_quality", "Medium (480p)") ?: "Medium (480p)")
    val thumbnailQuality: StateFlow<String> = _thumbnailQuality.asStateFlow()

    private val _downloadQuality = MutableStateFlow(
        sharedPreferences.getString("download_quality", "Medium (128 kbps)")
            ?.let { if (it.contains("FLAC", ignoreCase = true)) "Medium (128 kbps)" else it }
            ?: "Medium (128 kbps)"
    )
    val downloadQuality: StateFlow<String> = _downloadQuality.asStateFlow()

    private val _downloadFolder = MutableStateFlow(sharedPreferences.getString("download_folder", "Music/Mueso") ?: "Music/Mueso")
    val downloadFolder: StateFlow<String> = _downloadFolder.asStateFlow()

    private val _enableLyrics = MutableStateFlow(sharedPreferences.getBoolean("enable_lyrics", true))
    val enableLyrics: StateFlow<Boolean> = _enableLyrics.asStateFlow()

    private val _embedLyricsInDownload = MutableStateFlow(sharedPreferences.getBoolean("embed_lyrics_in_download", true))
    val embedLyricsInDownload: StateFlow<Boolean> = _embedLyricsInDownload.asStateFlow()

    private fun parsePreferredLanguages(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        val deduped = linkedSetOf<String>()
        val seenLower = mutableSetOf<String>()
        for (part in raw.split(",")) {
            val trimmed = part.trim()
            if (trimmed.isBlank() ||
                trimmed.equals("Auto", ignoreCase = true) ||
                trimmed.equals("Default", ignoreCase = true)
            ) continue
            if (seenLower.add(trimmed.lowercase())) {
                deduped.add(trimmed)
            }
        }
        return deduped
    }

    private fun normalizePreferredLanguages(languages: Set<String>): Set<String> {
        val deduped = linkedSetOf<String>()
        val seenLower = mutableSetOf<String>()
        for (raw in languages) {
            for (part in raw.split(",")) {
                val trimmed = part.trim()
                if (trimmed.isBlank() ||
                    trimmed.equals("Auto", ignoreCase = true) ||
                    trimmed.equals("Default", ignoreCase = true)
                ) continue
                if (seenLower.add(trimmed.lowercase())) {
                    deduped.add(trimmed)
                }
            }
        }
        return if (deduped.isEmpty()) setOf("Auto") else deduped
    }

    private fun formatPreferredLanguages(languages: Set<String>): String {
        val specific = normalizePreferredLanguages(languages)
        return if (specific.size == 1 && specific.first().equals("Auto", ignoreCase = true)) {
            "Auto"
        } else {
            specific.joinToString(", ")
        }
    }

    private fun loadInitialPreferredLanguages(): Set<String> {
        if (sharedPreferences.contains("preferred_languages")) {
            val raw = sharedPreferences.getString("preferred_languages", "Auto")
            return normalizePreferredLanguages(parsePreferredLanguages(raw))
        }
        // Clean migration from legacy single-language "preferred_language" pref
        val legacyRaw = sharedPreferences.getString("preferred_language", "Auto")
        val migrated = normalizePreferredLanguages(parsePreferredLanguages(legacyRaw))
        val formatted = formatPreferredLanguages(migrated)
        sharedPreferences.edit()
            .putString("preferred_languages", formatted)
            .apply()
        return migrated
    }

    private val initialPreferredLanguages = loadInitialPreferredLanguages()

    private val _preferredLanguages = MutableStateFlow(initialPreferredLanguages)
    val preferredLanguages: StateFlow<Set<String>> = _preferredLanguages.asStateFlow()

    private val _preferredLanguage = MutableStateFlow(formatPreferredLanguages(initialPreferredLanguages))
    val preferredLanguage: StateFlow<String> = _preferredLanguage.asStateFlow()

    fun setPreferredLanguages(languages: Set<String>) {
        val normalized = normalizePreferredLanguages(languages)
        val formatted = formatPreferredLanguages(normalized)
        _preferredLanguages.value = normalized
        _preferredLanguage.value = formatted
        sharedPreferences.edit()
            .putString("preferred_languages", formatted)
            .putString("preferred_language", formatted)
            .apply()
    }

    fun togglePreferredLanguage(language: String) {
        val trimmed = language.trim()
        if (trimmed.isBlank() ||
            trimmed.equals("Auto", ignoreCase = true) ||
            trimmed.equals("Default", ignoreCase = true)
        ) {
            setPreferredLanguages(setOf("Auto"))
            return
        }
        val currentSpecific = parsePreferredLanguages(_preferredLanguages.value.joinToString(",")).toMutableSet()
        val existing = currentSpecific.firstOrNull { it.equals(trimmed, ignoreCase = true) }
        if (existing != null) {
            currentSpecific.remove(existing)
        } else {
            currentSpecific.add(trimmed)
        }
        setPreferredLanguages(if (currentSpecific.isEmpty()) setOf("Auto") else currentSpecific)
    }

    fun setPreferredLanguage(language: String) {
        setPreferredLanguages(parsePreferredLanguages(language))
    }

    // SponsorBlock Settings
    private val _enableSponsorBlock = MutableStateFlow(sharedPreferences.getBoolean("enable_sponsorblock", true))
    val enableSponsorBlock: StateFlow<Boolean> = _enableSponsorBlock.asStateFlow()
    
    private val _skipSponsor = MutableStateFlow(sharedPreferences.getBoolean("skip_sponsor", true))
    val skipSponsor: StateFlow<Boolean> = _skipSponsor.asStateFlow()

    private val _skipSelfPromo = MutableStateFlow(sharedPreferences.getBoolean("skip_self_promo", true))
    val skipSelfPromo: StateFlow<Boolean> = _skipSelfPromo.asStateFlow()

    private val _skipInteraction = MutableStateFlow(sharedPreferences.getBoolean("skip_interaction", true))
    val skipInteraction: StateFlow<Boolean> = _skipInteraction.asStateFlow()

    private val _skipIntroOutro = MutableStateFlow(sharedPreferences.getBoolean("skip_intro_outro", true))
    val skipIntroOutro: StateFlow<Boolean> = _skipIntroOutro.asStateFlow()

    private val _skipNonMusicOffTopic = MutableStateFlow(sharedPreferences.getBoolean("skip_non_music_off_topic", true))
    val skipNonMusicOffTopic: StateFlow<Boolean> = _skipNonMusicOffTopic.asStateFlow()

    // Audiophile & Audio Engine Settings
    private val _isStudioMasterClarityEnabled = MutableStateFlow(sharedPreferences.getBoolean("studio_master_clarity", false))
    val isStudioMasterClarityEnabled: StateFlow<Boolean> = _isStudioMasterClarityEnabled.asStateFlow()

    private val _isBitPerfectEnabled = MutableStateFlow(sharedPreferences.getBoolean("bit_perfect_mode", false))
    val isBitPerfectEnabled: StateFlow<Boolean> = _isBitPerfectEnabled.asStateFlow()

    private val _crossfadeEnabled = MutableStateFlow(sharedPreferences.getBoolean("crossfade_enabled", false))
    val crossfadeEnabled: StateFlow<Boolean> = _crossfadeEnabled.asStateFlow()

    private val _crossfadeSeconds = MutableStateFlow(sharedPreferences.getInt("crossfade_seconds", 5))
    val crossfadeSeconds: StateFlow<Int> = _crossfadeSeconds.asStateFlow()

    // Anonymous Guest Taste Personalization
    private val _isGuestPersonalizationEnabled = MutableStateFlow(sharedPreferences.getBoolean("guest_personalization_enabled", false))
    val isGuestPersonalizationEnabled: StateFlow<Boolean> = _isGuestPersonalizationEnabled.asStateFlow()

    fun setGuestPersonalizationEnabled(enabled: Boolean) {
        _isGuestPersonalizationEnabled.value = enabled
        sharedPreferences.edit().putBoolean("guest_personalization_enabled", enabled).apply()
    }

    fun resetGuestPersonalization() {
        sharedPreferences.edit()
            .remove("visitor_data")
            .remove("guest_personalization_enabled")
            .apply()
        _isGuestPersonalizationEnabled.value = false
    }

    fun getVisitorData(): String? = sharedPreferences.getString("visitor_data", null)

    fun setVisitorData(visitorData: String?) {
        if (visitorData.isNullOrBlank()) {
            sharedPreferences.edit().remove("visitor_data").apply()
        } else {
            sharedPreferences.edit().putString("visitor_data", visitorData).apply()
        }
    }

    // Layout & Theme Preferences
    private val _playerLayoutStyle = MutableStateFlow(sharedPreferences.getString("player_layout_style", "reels") ?: "reels")
    val playerLayoutStyle: StateFlow<String> = _playerLayoutStyle.asStateFlow()

    private val prefChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            "bit_perfect_mode" -> _isBitPerfectEnabled.value = sharedPreferences.getBoolean("bit_perfect_mode", false)
            "studio_master_clarity" -> _isStudioMasterClarityEnabled.value = sharedPreferences.getBoolean("studio_master_clarity", false)
            "guest_personalization_enabled" -> _isGuestPersonalizationEnabled.value = sharedPreferences.getBoolean("guest_personalization_enabled", false)
        }
    }

    init {
        sharedPreferences.registerOnSharedPreferenceChangeListener(prefChangeListener)
    }

    private var isSystemInDark: Boolean = true

    fun updateSystemTheme(systemDark: Boolean) {
        isSystemInDark = systemDark
        if (com.akshay.musicplayer.ui.theme.ThemeMode.fromId(_themeMode.value) == com.akshay.musicplayer.ui.theme.ThemeMode.SYSTEM) {
            _isDarkMode.value = systemDark
        }
    }

    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
        sharedPreferences.edit().putBoolean("is_dark_mode", enabled).apply()
        val mode = if (enabled) "dark" else "light"
        _themeMode.value = mode
        sharedPreferences.edit().putString("theme_mode", mode).apply()
    }

    fun setThemeMode(mode: String) {
        val resolvedMode = com.akshay.musicplayer.ui.theme.ThemeMode.fromId(mode).id
        _themeMode.value = resolvedMode
        sharedPreferences.edit().putString("theme_mode", resolvedMode).apply()
        val isDark = when (com.akshay.musicplayer.ui.theme.ThemeMode.fromId(resolvedMode)) {
            com.akshay.musicplayer.ui.theme.ThemeMode.SYSTEM -> isSystemInDark
            com.akshay.musicplayer.ui.theme.ThemeMode.DARK -> true
            com.akshay.musicplayer.ui.theme.ThemeMode.LIGHT -> false
        }
        _isDarkMode.value = isDark
        sharedPreferences.edit().putBoolean("is_dark_mode", isDark).apply()
    }

    fun setThemeMode(themeMode: com.akshay.musicplayer.ui.theme.ThemeMode) {
        setThemeMode(themeMode.id)
    }

    fun setUsePureBlack(enabled: Boolean) {
        _usePureBlack.value = enabled
        sharedPreferences.edit().putBoolean("use_pure_black", enabled).apply()
    }

    fun setAccentColorId(id: String) {
        _accentColorId.value = id
        sharedPreferences.edit().putString("accent_color_id", id).apply()
    }

    fun setPaletteStyle(style: String) {
        val resolved = com.akshay.musicplayer.ui.theme.ExpressivePaletteStyle.fromId(style).id
        _paletteStyle.value = resolved
        sharedPreferences.edit().putString("palette_style", resolved).apply()
    }

    fun setColorSourceMode(mode: String) {
        val resolved = com.akshay.musicplayer.ui.theme.ColorSourceMode.fromId(mode).id
        _colorSourceMode.value = resolved
        sharedPreferences.edit().putString("color_source_mode", resolved).apply()
    }

    fun setFontScaleOption(option: String) {
        _fontScaleOption.value = option
        sharedPreferences.edit().putString("font_scale_option", option).apply()
    }

    fun setAppFontOption(option: String) {
        val resolved = com.akshay.musicplayer.ui.theme.AppFontOption.fromId(option).id
        _appFontOption.value = resolved
        sharedPreferences.edit().putString("app_font_option", resolved).apply()
    }

    fun setReduceMotion(enabled: Boolean) {
        _reduceMotion.value = enabled
        sharedPreferences.edit().putBoolean("reduce_motion", enabled).apply()
    }

    fun setFavoriteArtists(artists: Set<String>) {
        val deduped = linkedSetOf<String>()
        val seenLower = mutableSetOf<String>()
        for (raw in artists) {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) continue
            if (seenLower.add(trimmed.lowercase())) {
                deduped.add(trimmed)
            }
        }
        _favoriteArtists.value = deduped
        sharedPreferences.edit().putString("favorite_artists", deduped.joinToString(",")).apply()
    }

    fun toggleFavoriteArtist(artist: String) {
        val trimmed = artist.trim()
        if (trimmed.isBlank()) return
        val current = _favoriteArtists.value.toMutableSet()
        val existing = current.firstOrNull { it.equals(trimmed, ignoreCase = true) }
        if (existing != null) {
            current.remove(existing)
        } else {
            current.add(trimmed)
        }
        setFavoriteArtists(current)
    }

    fun setCornerRadiusOption(option: String) {
        _cornerRadiusOption.value = option
        sharedPreferences.edit().putString("corner_radius_option", option).apply()
    }

    fun setLyricsFontSizeOption(option: String) {
        _lyricsFontSizeOption.value = option
        sharedPreferences.edit().putString("lyrics_font_size_option", option).apply()
    }

    fun setHeroPlaylistId(id: String) {
        _heroPlaylistId.value = id
        sharedPreferences.edit().putString("hero_playlist_id", id).apply()
    }

    fun setShowOnLockscreen(enabled: Boolean) {
        _showOnLockscreen.value = enabled
        sharedPreferences.edit().putBoolean("show_on_lockscreen", enabled).apply()
    }

    fun setHighRefreshRate(enabled: Boolean) {
        _highRefreshRate.value = enabled
        sharedPreferences.edit().putBoolean("high_refresh_rate", enabled).apply()
    }

    fun setAudioQuality(quality: String) {
        _audioQuality.value = quality
        sharedPreferences.edit().putString("audio_quality", quality).apply()
    }

    fun setThumbnailQuality(quality: String) {
        _thumbnailQuality.value = quality
        sharedPreferences.edit().putString("thumbnail_quality", quality).apply()
    }

    fun setDownloadQuality(quality: String) {
        _downloadQuality.value = quality
        sharedPreferences.edit().putString("download_quality", quality).apply()
    }

    fun setDownloadFolder(folder: String) {
        _downloadFolder.value = folder
        sharedPreferences.edit().putString("download_folder", folder).apply()
    }

    fun setEnableLyrics(enabled: Boolean) {
        _enableLyrics.value = enabled
        sharedPreferences.edit().putBoolean("enable_lyrics", enabled).apply()
    }

    fun setEmbedLyricsInDownload(enabled: Boolean) {
        _embedLyricsInDownload.value = enabled
        sharedPreferences.edit().putBoolean("embed_lyrics_in_download", enabled).apply()
    }

    fun setEnableSponsorBlock(enabled: Boolean) {
        _enableSponsorBlock.value = enabled
        sharedPreferences.edit().putBoolean("enable_sponsorblock", enabled).apply()
    }
    
    fun setSkipSponsor(enabled: Boolean) {
        _skipSponsor.value = enabled
        sharedPreferences.edit().putBoolean("skip_sponsor", enabled).apply()
    }

    fun setSkipSelfPromo(enabled: Boolean) {
        _skipSelfPromo.value = enabled
        sharedPreferences.edit().putBoolean("skip_self_promo", enabled).apply()
    }

    fun setSkipInteraction(enabled: Boolean) {
        _skipInteraction.value = enabled
        sharedPreferences.edit().putBoolean("skip_interaction", enabled).apply()
    }

    fun setSkipIntroOutro(enabled: Boolean) {
        _skipIntroOutro.value = enabled
        sharedPreferences.edit().putBoolean("skip_intro_outro", enabled).apply()
    }

    private val _playButtonPosition = MutableStateFlow(sharedPreferences.getString("play_button_position", "Left") ?: "Left")
    val playButtonPosition: StateFlow<String> = _playButtonPosition.asStateFlow()

    fun setPlayButtonPosition(position: String) {
        _playButtonPosition.value = position
        sharedPreferences.edit().putString("play_button_position", position).apply()
    }

    fun setSkipNonMusicOffTopic(enabled: Boolean) {
        _skipNonMusicOffTopic.value = enabled
        sharedPreferences.edit().putBoolean("skip_non_music_off_topic", enabled).apply()
    }

    fun setStudioMasterClarityEnabled(enabled: Boolean) {
        _isStudioMasterClarityEnabled.value = enabled
        sharedPreferences.edit().putBoolean("studio_master_clarity", enabled).apply()
    }

    fun setBitPerfectEnabled(enabled: Boolean) {
        _isBitPerfectEnabled.value = enabled
        sharedPreferences.edit().putBoolean("bit_perfect_mode", enabled).apply()
    }

    fun setCrossfadeEnabled(enabled: Boolean) {
        _crossfadeEnabled.value = enabled
        sharedPreferences.edit().putBoolean("crossfade_enabled", enabled).apply()
    }

    fun setCrossfadeSeconds(seconds: Int) {
        _crossfadeSeconds.value = seconds
        sharedPreferences.edit().putInt("crossfade_seconds", seconds).apply()
    }

    fun setPlayerLayoutStyle(style: String) {
        _playerLayoutStyle.value = style
        sharedPreferences.edit().putString("player_layout_style", style).apply()
    }

    fun reloadFromPreferences() {
        val loadedMode = sharedPreferences.getString("theme_mode", "dark") ?: "dark"
        _themeMode.value = loadedMode
        val resolved = com.akshay.musicplayer.ui.theme.ThemeMode.fromId(loadedMode)
        _isDarkMode.value = when (resolved) {
            com.akshay.musicplayer.ui.theme.ThemeMode.SYSTEM -> isSystemInDark
            com.akshay.musicplayer.ui.theme.ThemeMode.DARK -> true
            com.akshay.musicplayer.ui.theme.ThemeMode.LIGHT -> false
        }
        _usePureBlack.value = sharedPreferences.getBoolean("use_pure_black", false)
        _accentColorId.value = sharedPreferences.getString("accent_color_id", "sunset_orange") ?: "sunset_orange"
        _paletteStyle.value = sharedPreferences.getString("palette_style", "expressive") ?: "expressive"
        _colorSourceMode.value = sharedPreferences.getString("color_source_mode", "album_art") ?: "album_art"
        _fontScaleOption.value = sharedPreferences.getString("font_scale_option", "standard") ?: "standard"
        _appFontOption.value = com.akshay.musicplayer.ui.theme.AppFontOption.fromId(
            sharedPreferences.getString("app_font_option", "roboto_flex") ?: "roboto_flex"
        ).id
        _reduceMotion.value = sharedPreferences.getBoolean("reduce_motion", false)
        _favoriteArtists.value = parseFavoriteArtists(sharedPreferences.getString("favorite_artists", ""))
        _cornerRadiusOption.value = sharedPreferences.getString("corner_radius_option", "rounded") ?: "rounded"
        _lyricsFontSizeOption.value = sharedPreferences.getString("lyrics_font_size_option", "standard") ?: "standard"
        _heroPlaylistId.value = sharedPreferences.getString("hero_playlist_id", "curated_top_global") ?: "curated_top_global"
        _showOnLockscreen.value = sharedPreferences.getBoolean("show_on_lockscreen", true)
        _highRefreshRate.value = sharedPreferences.getBoolean("high_refresh_rate", false)
        _audioQuality.value = sharedPreferences.getString("audio_quality", "Medium (160 kbps)") ?: "Medium (160 kbps)"
        _thumbnailQuality.value = sharedPreferences.getString("thumbnail_quality", "Medium (480p)") ?: "Medium (480p)"
        _downloadQuality.value = sharedPreferences.getString("download_quality", "Medium (128 kbps)")
            ?.let { if (it.contains("FLAC", ignoreCase = true)) "Medium (128 kbps)" else it }
            ?: "Medium (128 kbps)"
        _downloadFolder.value = sharedPreferences.getString("download_folder", "Music/Mueso") ?: "Music/Mueso"
        _enableLyrics.value = sharedPreferences.getBoolean("enable_lyrics", true)
        _embedLyricsInDownload.value = sharedPreferences.getBoolean("embed_lyrics_in_download", true)
        _enableSponsorBlock.value = sharedPreferences.getBoolean("enable_sponsorblock", true)
        _skipSponsor.value = sharedPreferences.getBoolean("skip_sponsor", true)
        _skipSelfPromo.value = sharedPreferences.getBoolean("skip_self_promo", true)
        _skipInteraction.value = sharedPreferences.getBoolean("skip_interaction", true)
        _skipIntroOutro.value = sharedPreferences.getBoolean("skip_intro_outro", true)
        _skipNonMusicOffTopic.value = sharedPreferences.getBoolean("skip_non_music_off_topic", true)
        _playButtonPosition.value = sharedPreferences.getString("play_button_position", "Left") ?: "Left"
        _isStudioMasterClarityEnabled.value = sharedPreferences.getBoolean("studio_master_clarity", false)
        _isBitPerfectEnabled.value = sharedPreferences.getBoolean("bit_perfect_mode", false)
        _crossfadeEnabled.value = sharedPreferences.getBoolean("crossfade_enabled", false)
        _crossfadeSeconds.value = sharedPreferences.getInt("crossfade_seconds", 5)
        _playerLayoutStyle.value = sharedPreferences.getString("player_layout_style", "reels") ?: "reels"
        val reloadedLanguages = loadInitialPreferredLanguages()
        _preferredLanguages.value = reloadedLanguages
        _preferredLanguage.value = formatPreferredLanguages(reloadedLanguages)
        _isGuestPersonalizationEnabled.value = sharedPreferences.getBoolean("guest_personalization_enabled", false)
    }
}
