package app.copymanga.core.network.core

import app.copymanga.core.network.prefs.Pref
import app.copymanga.core.network.prefs.PrefStore

class CopyMangaPreferences(
    private val preferenceStore: PrefStore,
) {
    // Cached Preference instances so Compose callers (`collectAsState` / `asState`)
    // observe stable references instead of re-subscribing SharedPreferences flows on recomposition.
    private val tokenPref = preferenceStore.getString("copymanga_token", "")
    private val userIdPref = preferenceStore.getString("copymanga_user_id", "")
    private val usernamePref = preferenceStore.getString("copymanga_username", "")
    private val nicknamePref = preferenceStore.getString("copymanga_nickname", "")
    private val avatarPref = preferenceStore.getString("copymanga_avatar", "")
    private val isVipPref = preferenceStore.getBoolean("copymanga_is_vip", false)
    private val vipInfoPref = preferenceStore.getString("copymanga_vip_info", "")
    private val ticketCountPref = preferenceStore.getString("copymanga_ticket_count", "0")

    private val apiHostPref = preferenceStore.getString(
        "copymanga_api_host",
        CopyMangaConstants.DEFAULT_API_HOSTS.first(),
    )
    private val customApiHostPref = preferenceStore.getString("copymanga_custom_api_host", "")
    private val cachedApiHostsPref = preferenceStore.getStringSet(
        "copymanga_cached_api_hosts",
        CopyMangaConstants.DEFAULT_API_HOSTS.toSet(),
    )
    private val imageHostPref = preferenceStore.getString("copymanga_image_host", "")
    private val regionPref = preferenceStore.getString("copymanga_region", "0")
    private val useWebpPref = preferenceStore.getBoolean("copymanga_use_webp", true)
    private val imageQualityPref = preferenceStore.getString("copymanga_image_quality", "1500")
    private val useTraditionalChinesePref = preferenceStore.getBoolean("copymanga_traditional_zh", false)
    private val autoSyncCloudBookshelfPref = preferenceStore.getBoolean("copymanga_auto_sync_cloud", true)
    private val autoCheckUpdatePref = preferenceStore.getBoolean("app_auto_check_update", true)
    private val ignoredUpdateTagPref = preferenceStore.getString("app_ignored_update_tag", "")
    private val glassEffectsPref = preferenceStore.getBoolean("copymanga_glass_effects", true)
    private val themeModePref = preferenceStore.getString("copymanga_theme_mode", "system")
    private val accentPalettePref = preferenceStore.getString("copymanga_accent_palette", "koma_lime")
    private val dynamicColorPref = preferenceStore.getBoolean("copymanga_dynamic_color", false)
    private val reduceMotionPref = preferenceStore.getBoolean("copymanga_reduce_motion", false)
    private val autoHideBottomBarPref = preferenceStore.getBoolean("copymanga_auto_hide_bottom_bar", true)
    private val hideMediaHubPref = preferenceStore.getBoolean("copymanga_hide_media_hub", false)
    private val hideNovelPref = preferenceStore.getBoolean("copymanga_hide_novel", false)
    private val hideCartoonPref = preferenceStore.getBoolean("copymanga_hide_cartoon", false)
    private val hidePortraitPref = preferenceStore.getBoolean("copymanga_hide_portrait", false)
    private val appLockEnabledPref = preferenceStore.getBoolean("copymanga_app_lock_enabled", false)
    private val secureScreenEnabledPref = preferenceStore.getBoolean("copymanga_secure_screen", false)
    private val incognitoModePref = preferenceStore.getBoolean("copymanga_incognito_mode", false)
    private val bookshelfTagsJsonPref = preferenceStore.getString("copymanga_bookshelf_tags_json", "{}")
    private val enableExternalExtensionsPref = preferenceStore.getBoolean(
        "copymanga_enable_external_extensions",
        false,
    )
    private val deviceInfoPref = preferenceStore.getString("copymanga_device_info", "")
    private val deviceIdPref = preferenceStore.getString("copymanga_device_id", "")
    private val pseudoIdPref = preferenceStore.getString("copymanga_pseudo_id", "")
    private val searchHistoryPref = preferenceStore.getStringSet("copymanga_search_history", emptySet())
    private val searchHistoryOrderedPref = preferenceStore.getString("copymanga_search_history_ordered", "")
    private val novelFontSizePref = preferenceStore.getInt("copymanga_novel_font_size", 18)
    private val novelLineHeightPref = preferenceStore.getFloat("copymanga_novel_line_height", 1.7f)
    private val novelParagraphSpacingPref = preferenceStore.getInt("copymanga_novel_para_spacing", 10)
    private val novelFirstLineIndentPref = preferenceStore.getBoolean("copymanga_novel_first_indent", true)
    private val novelHorizontalPaddingPref = preferenceStore.getInt("copymanga_novel_padding", 20)
    private val novelThemePref = preferenceStore.getInt("copymanga_novel_theme", 0)
    private val novelFontFamilyPref = preferenceStore.getString("copymanga_novel_font_family", "sans")
    private val novelKeepScreenOnPref = preferenceStore.getBoolean("copymanga_novel_keep_screen_on", true)
    private val novelPageModePref = preferenceStore.getString("copymanga_novel_page_mode", "slide")
    private val novelLetterSpacingPref = preferenceStore.getFloat("copymanga_novel_letter_spacing", 0.0f)
    private val novelTextAlignPref = preferenceStore.getString("copymanga_novel_text_align", "justify")
    private val novelFontWeightPref = preferenceStore.getString("copymanga_novel_font_weight", "normal")
    private val novelVolumeKeyPagingPref = preferenceStore.getBoolean("copymanga_novel_volume_key_paging", true)
    private val novelBrightnessPref = preferenceStore.getFloat("copymanga_novel_brightness", -1f)

    // Account / Session
    fun token(): Pref<String> = tokenPref
    fun userId(): Pref<String> = userIdPref
    fun username(): Pref<String> = usernamePref
    fun nickname(): Pref<String> = nicknamePref
    fun avatar(): Pref<String> = avatarPref
    fun isVip(): Pref<Boolean> = isVipPref
    fun vipInfo(): Pref<String> = vipInfoPref
    fun ticketCount(): Pref<String> = ticketCountPref

    fun isLoggedIn(): Boolean = tokenPref.get().isNotBlank()

    fun clearSession() {
        tokenPref.delete()
        userIdPref.delete()
        usernamePref.delete()
        nicknamePref.delete()
        avatarPref.delete()
        isVipPref.delete()
        vipInfoPref.delete()
        ticketCountPref.delete()
    }

    // Network / Line / Quality
    fun apiHost(): Pref<String> = apiHostPref
    fun customApiHost(): Pref<String> = customApiHostPref
    fun cachedApiHosts(): Pref<Set<String>> = cachedApiHostsPref
    fun imageHost(): Pref<String> = imageHostPref

    /** "0" = Overseas CDN (default, generally faster & fewer blocks), "1" = Mainland CDN */
    fun region(): Pref<String> = regionPref
    fun useWebp(): Pref<Boolean> = useWebpPref

    /** "800" | "1200" | "1500" | "raw" */
    fun imageQuality(): Pref<String> = imageQualityPref
    fun useTraditionalChinese(): Pref<Boolean> = useTraditionalChinesePref

    // Cloud Sync
    fun autoSyncCloudBookshelf(): Pref<Boolean> = autoSyncCloudBookshelfPref
    fun autoCheckUpdate(): Pref<Boolean> = autoCheckUpdatePref
    fun ignoredUpdateTag(): Pref<String> = ignoredUpdateTagPref

    // UI Appearance
    fun glassEffects(): Pref<Boolean> = glassEffectsPref
    fun themeMode(): Pref<String> = themeModePref
    fun accentPalette(): Pref<String> = accentPalettePref
    fun dynamicColor(): Pref<Boolean> = dynamicColorPref
    fun reduceMotion(): Pref<Boolean> = reduceMotionPref
    fun autoHideBottomBar(): Pref<Boolean> = autoHideBottomBarPref
    fun hideMediaHub(): Pref<Boolean> = hideMediaHubPref
    fun hideNovel(): Pref<Boolean> = hideNovelPref
    fun hideCartoon(): Pref<Boolean> = hideCartoonPref
    fun hidePortrait(): Pref<Boolean> = hidePortraitPref
    fun appLockEnabled(): Pref<Boolean> = appLockEnabledPref
    fun secureScreenEnabled(): Pref<Boolean> = secureScreenEnabledPref
    fun incognitoMode(): Pref<Boolean> = incognitoModePref
    fun bookshelfTagsJson(): Pref<String> = bookshelfTagsJsonPref

    fun setMediaChannelVisibility(hideNovel: Boolean, hideCartoon: Boolean, hidePortrait: Boolean) {
        hideNovelPref.set(hideNovel)
        hideCartoonPref.set(hideCartoon)
        hidePortraitPref.set(hidePortrait)
        hideMediaHubPref.set(hideNovel && hideCartoon && hidePortrait)
    }

    fun setHideAllMedia(hideAll: Boolean) {
        setMediaChannelVisibility(
            hideNovel = hideAll,
            hideCartoon = hideAll,
            hidePortrait = hideAll,
        )
    }

    // Komikku Multi-Source Compatibility Mode (hidden by default for focused CopyManga experience)
    fun enableExternalExtensions(): Pref<Boolean> = enableExternalExtensionsPref

    // Device Fingerprint (persisted per installation)
    fun deviceInfo(): Pref<String> = deviceInfoPref
    fun deviceId(): Pref<String> = deviceIdPref
    fun pseudoId(): Pref<String> = pseudoIdPref

    data class DeviceFingerprint(
        val deviceInfo: String,
        val deviceId: String,
        val pseudoId: String,
    )

    private val fingerprintLock = Any()

    @Volatile
    private var cachedFingerprint: DeviceFingerprint? = null

    fun getDeviceFingerprint(): DeviceFingerprint {
        cachedFingerprint?.let { return it }
        return synchronized(fingerprintLock) {
            cachedFingerprint?.let { return@synchronized it }
            val info = deviceInfoPref.get().ifBlank {
                CopyMangaCrypto.generateDeviceInfo().also { deviceInfoPref.set(it) }
            }
            val id = deviceIdPref.get().ifBlank {
                CopyMangaCrypto.generateDevice().also { deviceIdPref.set(it) }
            }
            val pseudo = pseudoIdPref.get().ifBlank {
                CopyMangaCrypto.generatePseudoId().also { pseudoIdPref.set(it) }
            }
            DeviceFingerprint(info, id, pseudo).also { cachedFingerprint = it }
        }
    }

    fun getOrCreateDeviceInfo(): String = getDeviceFingerprint().deviceInfo

    fun getOrCreateDeviceId(): String = getDeviceFingerprint().deviceId

    fun getOrCreatePseudoId(): String = getDeviceFingerprint().pseudoId

    fun rotateDeviceFingerprint() {
        synchronized(fingerprintLock) {
            val info = CopyMangaCrypto.generateDeviceInfo()
            val id = CopyMangaCrypto.generateDevice()
            val pseudo = CopyMangaCrypto.generatePseudoId()
            deviceInfoPref.set(info)
            deviceIdPref.set(id)
            pseudoIdPref.set(pseudo)
            cachedFingerprint = DeviceFingerprint(info, id, pseudo)
        }
    }

    // Search History
    fun searchHistory(): Pref<Set<String>> = searchHistoryPref
    fun searchHistoryOrdered(): Pref<String> = searchHistoryOrderedPref

    // Novel Reader Settings
    fun novelFontSize(): Pref<Int> = novelFontSizePref
    fun novelLineHeight(): Pref<Float> = novelLineHeightPref
    fun novelParagraphSpacing(): Pref<Int> = novelParagraphSpacingPref
    fun novelFirstLineIndent(): Pref<Boolean> = novelFirstLineIndentPref
    fun novelHorizontalPadding(): Pref<Int> = novelHorizontalPaddingPref

    /** 0 = Paper White, 1 = Warm Sepia, 2 = Eye-care Green, 3 = Soft Dark, 4 = AMOLED Black */
    fun novelTheme(): Pref<Int> = novelThemePref
    fun novelFontFamily(): Pref<String> = novelFontFamilyPref
    fun novelKeepScreenOn(): Pref<Boolean> = novelKeepScreenOnPref

    /** "slide" | "cover" | "none" | "scroll" */
    fun novelPageMode(): Pref<String> = novelPageModePref
    fun novelLetterSpacing(): Pref<Float> = novelLetterSpacingPref

    /** "justify" | "left" */
    fun novelTextAlign(): Pref<String> = novelTextAlignPref

    /** "normal" | "medium" */
    fun novelFontWeight(): Pref<String> = novelFontWeightPref
    fun novelVolumeKeyPaging(): Pref<Boolean> = novelVolumeKeyPagingPref

    /** -1f = follow system, otherwise 0.05f..1.0f */
    fun novelBrightness(): Pref<Float> = novelBrightnessPref
}
