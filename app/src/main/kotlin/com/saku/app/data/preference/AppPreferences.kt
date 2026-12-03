package com.saku.app.data.preference

import android.content.Context
import android.content.SharedPreferences
import com.saku.app.data.BrandAssetLogo
import com.saku.app.data.BudgetCategoryItem
import com.saku.app.data.CustomAssetIcon
import com.saku.app.data.PocketCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class ThemeMode(val code: String, val displayNameId: String, val displayNameEn: String) {
    SYSTEM("system", "Sistem", "System"),
    LIGHT("light", "Terang", "Light"),
    DARK("dark", "Gelap", "Dark");

    fun getDisplayName(language: AppLanguage): String {
        return if (language == AppLanguage.INDONESIAN) displayNameId else displayNameEn
    }

    companion object {
        fun fromCode(code: String?): ThemeMode =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
    }
}

enum class AppLanguage(val code: String, val displayName: String) {
    INDONESIAN("id", "Indonesia"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: INDONESIAN
    }
}

enum class HomeBalanceMode(val code: String) {
    MONTHLY("bulanan"),
    TOTAL("total");

    companion object {
        fun fromCode(code: String?): HomeBalanceMode =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: MONTHLY
    }
}

class AppPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        ThemeMode.fromCode(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.code))
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _appLanguage = MutableStateFlow(
        resolveInitialLanguage(prefs.getString(KEY_APP_LANGUAGE, null))
    )
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    private val _isBiometricEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
    )
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    // In-memory per-process session flag: starts false on cold start so biometric prompts once on launch,
    // and stays true while the process remains alive across background/foreground transitions.
    private val _isBiometricSessionUnlocked = MutableStateFlow(false)
    val isBiometricSessionUnlocked: StateFlow<Boolean> = _isBiometricSessionUnlocked.asStateFlow()

    private val _isNotificationEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_NOTIFICATION_ENABLED, true)
    )
    val isNotificationEnabled: StateFlow<Boolean> = _isNotificationEnabled.asStateFlow()

    private val _userName = MutableStateFlow(
        initialSanitizedValue(
            stored = prefs.getString(KEY_USER_NAME, null),
            legacyValues = LEGACY_DUMMY_NAMES,
            key = KEY_USER_NAME
        )
    )
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _userEmail = MutableStateFlow(
        initialSanitizedValue(
            stored = prefs.getString(KEY_USER_EMAIL, null),
            legacyValues = LEGACY_DUMMY_EMAILS,
            key = KEY_USER_EMAIL
        )
    )
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _userBirthDate = MutableStateFlow(
        prefs.getString(KEY_USER_BIRTH_DATE, "") ?: ""
    )
    val userBirthDate: StateFlow<String> = _userBirthDate.asStateFlow()

    private val _geminiApiKey = MutableStateFlow(
        sanitizeStoredApiKey(prefs.getString(KEY_GEMINI_API_KEY, "") ?: "")
    )
    val geminiApiKey: StateFlow<String> = _geminiApiKey.asStateFlow()

    private val _isGeminiApiVerified = MutableStateFlow(
        _geminiApiKey.value.isNotBlank() && prefs.getBoolean(KEY_GEMINI_API_VERIFIED, false)
    )
    val isGeminiApiVerified: StateFlow<Boolean> = _isGeminiApiVerified.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(
        prefs.getBoolean(KEY_IS_LOGGED_IN, true)
    )
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _profileImagePath = MutableStateFlow<String?>(
        prefs.getString(KEY_PROFILE_IMAGE_PATH, null)
    )
    val profileImagePath: StateFlow<String?> = _profileImagePath.asStateFlow()

    private val customIconSequence = AtomicLong(0L)
    private val categorySequence = AtomicLong(0L)
    private val _customAssetIcons = MutableStateFlow(
        decodeCustomAssetIcons(prefs.getString(KEY_CUSTOM_ASSET_ICONS, "[]") ?: "[]")
    )
    val customAssetIcons: StateFlow<List<CustomAssetIcon>> = _customAssetIcons.asStateFlow()

    private val _brandAssetLogos = MutableStateFlow(
        if (prefs.contains(KEY_BRAND_ASSET_LOGOS)) {
            decodeBrandAssetLogos(prefs.getString(KEY_BRAND_ASSET_LOGOS, "[]") ?: "[]")
        } else {
            DEFAULT_BRAND_ASSET_LOGOS
        }
    )
    val brandAssetLogos: StateFlow<List<BrandAssetLogo>> = _brandAssetLogos.asStateFlow()

    private val _budgetCategories = MutableStateFlow(
        if (prefs.contains(KEY_BUDGET_CATEGORIES)) {
            decodeBudgetCategories(prefs.getString(KEY_BUDGET_CATEGORIES, "[]") ?: "[]")
        } else {
            defaultBudgetCategories(_appLanguage.value)
        }
    )
    val budgetCategories: StateFlow<List<BudgetCategoryItem>> = _budgetCategories.asStateFlow()

    private val _homeBalanceVisible = MutableStateFlow(
        prefs.getBoolean(KEY_HOME_BALANCE_VISIBLE, true)
    )
    val homeBalanceVisible: StateFlow<Boolean> = _homeBalanceVisible.asStateFlow()

    private val _homeBalanceMode = MutableStateFlow(
        HomeBalanceMode.fromCode(prefs.getString(KEY_HOME_BALANCE_MODE, HomeBalanceMode.MONTHLY.code))
    )
    val homeBalanceMode: StateFlow<HomeBalanceMode> = _homeBalanceMode.asStateFlow()

    private val _hideHomeTotalAmount = MutableStateFlow(
        prefs.getBoolean(KEY_HIDE_HOME_TOTAL_AMOUNT, false)
    )
    val hideHomeTotalAmount: StateFlow<Boolean> = _hideHomeTotalAmount.asStateFlow()

    private val _monthlyTotalBudgetOverride = MutableStateFlow<Long?>(
        prefs.getLong(KEY_MONTHLY_BUDGET_OVERRIDE, -1L).takeIf { it >= 0L }
    )
    val monthlyTotalBudgetOverride: StateFlow<Long?> = _monthlyTotalBudgetOverride.asStateFlow()

    private inline fun commitEdit(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(block).commit()
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        commitEdit { putString(KEY_THEME_MODE, mode.code) }
    }

    fun setAppLanguage(language: AppLanguage) {
        _appLanguage.value = language
        commitEdit { putString(KEY_APP_LANGUAGE, language.code) }
        if (!prefs.contains(KEY_BUDGET_CATEGORIES)) {
            _budgetCategories.value = defaultBudgetCategories(language)
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        _isBiometricEnabled.value = enabled
        commitEdit { putBoolean(KEY_BIOMETRIC_ENABLED, enabled) }
    }

    fun setBiometricSessionUnlocked(unlocked: Boolean) {
        _isBiometricSessionUnlocked.value = unlocked
    }

    fun setNotificationEnabled(enabled: Boolean) {
        _isNotificationEnabled.value = enabled
        commitEdit { putBoolean(KEY_NOTIFICATION_ENABLED, enabled) }
    }

    fun setUserIdentity(name: String, email: String, birthDate: String = _userBirthDate.value) {
        val trimmedBirthDate = birthDate.trim()
        _userName.value = name
        _userEmail.value = email
        _userBirthDate.value = trimmedBirthDate
        commitEdit {
            putString(KEY_USER_NAME, name)
            putString(KEY_USER_EMAIL, email)
            putString(KEY_USER_BIRTH_DATE, trimmedBirthDate)
        }
    }

    fun setUserBirthDate(birthDate: String) {
        val trimmedBirthDate = birthDate.trim()
        _userBirthDate.value = trimmedBirthDate
        commitEdit { putString(KEY_USER_BIRTH_DATE, trimmedBirthDate) }
    }

    fun setUserProfile(name: String, email: String, apiKey: String, isVerified: Boolean = _isGeminiApiVerified.value) {
        val trimmedKey = apiKey.trim()
        val verifiedFlag = trimmedKey.isNotBlank() && isVerified
        _userName.value = name
        _userEmail.value = email
        _geminiApiKey.value = trimmedKey
        _isGeminiApiVerified.value = verifiedFlag
        commitEdit {
            putString(KEY_USER_NAME, name)
            putString(KEY_USER_EMAIL, email)
            putString(KEY_GEMINI_API_KEY, trimmedKey)
            putBoolean(KEY_GEMINI_API_VERIFIED, verifiedFlag)
        }
    }

    fun setGeminiApiKey(apiKey: String, isVerified: Boolean = false) {
        val trimmedKey = apiKey.trim()
        val verifiedFlag = trimmedKey.isNotBlank() && isVerified
        _geminiApiKey.value = trimmedKey
        _isGeminiApiVerified.value = verifiedFlag
        commitEdit {
            putString(KEY_GEMINI_API_KEY, trimmedKey)
            putBoolean(KEY_GEMINI_API_VERIFIED, verifiedFlag)
        }
    }

    fun setGeminiApiVerified(verified: Boolean) {
        val effective = verified && _geminiApiKey.value.isNotBlank()
        _isGeminiApiVerified.value = effective
        commitEdit { putBoolean(KEY_GEMINI_API_VERIFIED, effective) }
    }

    fun isDatabaseSeeded(): Boolean = prefs.getBoolean(KEY_DB_SEEDED, false)

    fun markDatabaseSeeded() {
        commitEdit { putBoolean(KEY_DB_SEEDED, true) }
    }

    fun isLegacyDummyPurged(): Boolean = prefs.getBoolean(KEY_LEGACY_DUMMY_PURGED, false)

    fun markLegacyDummyPurged() {
        commitEdit { putBoolean(KEY_LEGACY_DUMMY_PURGED, true) }
    }

    fun isDummySeededOnce(): Boolean = prefs.getBoolean(KEY_DUMMY_SEEDED_ONCE, false)

    fun markDummySeededOnce() {
        commitEdit { putBoolean(KEY_DUMMY_SEEDED_ONCE, true) }
    }

    fun isDummyAssetSyncDone(): Boolean = prefs.getBoolean(KEY_DUMMY_ASSET_SYNC_V1, false)

    fun markDummyAssetSyncDone() {
        commitEdit { putBoolean(KEY_DUMMY_ASSET_SYNC_V1, true) }
    }

    private fun initialSanitizedValue(
        stored: String?,
        legacyValues: Set<String>,
        key: String
    ): String {
        if (stored == null) return ""
        if (!isLegacyDummyPurged() && stored.trim() in legacyValues) {
            commitEdit { putString(key, "") }
            return ""
        }
        return stored
    }

    fun setLoggedIn(loggedIn: Boolean) {
        _isLoggedIn.value = loggedIn
        _isBiometricSessionUnlocked.value = loggedIn
        commitEdit { putBoolean(KEY_IS_LOGGED_IN, loggedIn) }
    }

    fun setProfileImagePath(path: String?) {
        _profileImagePath.value = path
        commitEdit {
            if (path.isNullOrBlank()) {
                remove(KEY_PROFILE_IMAGE_PATH)
            } else {
                putString(KEY_PROFILE_IMAGE_PATH, path)
            }
        }
    }

    fun addCustomAssetIcon(imagePath: String, label: String = ""): CustomAssetIcon {
        val cleanedPath = imagePath.trim()
        val existing = _customAssetIcons.value.firstOrNull { it.imagePath == cleanedPath }
        if (existing != null) return existing

        val nextNumber = _customAssetIcons.value.size + 1
        val item = CustomAssetIcon(
            id = "ai_${System.currentTimeMillis()}_${customIconSequence.incrementAndGet()}",
            label = label.trim().ifBlank { "Logo $nextNumber" },
            imagePath = cleanedPath,
            createdAt = System.currentTimeMillis()
        )
        val updated = listOf(item) + _customAssetIcons.value
        _customAssetIcons.value = updated
        persistCustomAssetIcons(updated)
        return item
    }

    fun updateCustomAssetIconLabel(id: String, newLabel: String) {
        val trimmed = newLabel.trim()
        if (trimmed.isEmpty()) return
        val updated = _customAssetIcons.value.map { icon ->
            if (icon.id == id) icon.copy(label = trimmed) else icon
        }
        _customAssetIcons.value = updated
        persistCustomAssetIcons(updated)
    }

    fun removeCustomAssetIcon(id: String): CustomAssetIcon? {
        val target = _customAssetIcons.value.firstOrNull { it.id == id } ?: return null
        val updated = _customAssetIcons.value.filterNot { it.id == id }
        _customAssetIcons.value = updated
        persistCustomAssetIcons(updated)
        return target
    }

    private fun persistCustomAssetIcons(icons: List<CustomAssetIcon>) {
        commitEdit {
            putString(KEY_CUSTOM_ASSET_ICONS, encodeCustomAssetIcons(icons))
        }
    }

    fun updateBrandAssetLogoLabel(key: String, newLabel: String) {
        val trimmed = newLabel.trim()
        if (trimmed.isEmpty()) return
        val updated = _brandAssetLogos.value.map { logo ->
            if (logo.key == key) logo.copy(label = trimmed) else logo
        }
        _brandAssetLogos.value = updated
        persistBrandAssetLogos(updated)
    }

    fun removeBrandAssetLogo(key: String): BrandAssetLogo? {
        val target = _brandAssetLogos.value.firstOrNull { it.key == key } ?: return null
        val updated = _brandAssetLogos.value.filterNot { it.key == key }
        _brandAssetLogos.value = updated
        persistBrandAssetLogos(updated)
        return target
    }

    fun restoreDefaultBrandAssetLogos() {
        _brandAssetLogos.value = DEFAULT_BRAND_ASSET_LOGOS
        persistBrandAssetLogos(DEFAULT_BRAND_ASSET_LOGOS)
    }

    private fun persistBrandAssetLogos(logos: List<BrandAssetLogo>) {
        commitEdit {
            putString(KEY_BRAND_ASSET_LOGOS, encodeBrandAssetLogos(logos))
        }
    }

    fun addBudgetCategory(name: String): BudgetCategoryItem? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val duplicate = _budgetCategories.value.any { it.name.equals(trimmed, ignoreCase = true) }
        if (duplicate) return null
        val item = BudgetCategoryItem(
            id = "cat_${System.currentTimeMillis()}_${categorySequence.incrementAndGet()}",
            name = trimmed,
            baseCategory = PocketCategory.KEINGINAN
        )
        val updated = _budgetCategories.value + item
        _budgetCategories.value = updated
        persistBudgetCategories(updated)
        return item
    }

    fun updateBudgetCategory(id: String, newName: String): Boolean {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return false
        val duplicate = _budgetCategories.value.any {
            it.id != id && it.name.equals(trimmed, ignoreCase = true)
        }
        if (duplicate) return false
        var changed = false
        val updated = _budgetCategories.value.map { item ->
            if (item.id == id) {
                changed = true
                item.copy(name = trimmed)
            } else {
                item
            }
        }
        if (changed) {
            _budgetCategories.value = updated
            persistBudgetCategories(updated)
        }
        return changed
    }

    fun removeBudgetCategory(id: String): BudgetCategoryItem? {
        val target = _budgetCategories.value.firstOrNull { it.id == id } ?: return null
        val updated = _budgetCategories.value.filterNot { it.id == id }
        _budgetCategories.value = updated
        persistBudgetCategories(updated)
        return target
    }

    fun restoreDefaultBudgetCategories() {
        val defaults = defaultBudgetCategories(_appLanguage.value)
        _budgetCategories.value = defaults
        persistBudgetCategories(defaults)
    }

    fun setHomeBalanceVisible(visible: Boolean) {
        _homeBalanceVisible.value = visible
        commitEdit { putBoolean(KEY_HOME_BALANCE_VISIBLE, visible) }
    }

    fun setHomeBalanceMode(mode: HomeBalanceMode) {
        _homeBalanceMode.value = mode
        commitEdit { putString(KEY_HOME_BALANCE_MODE, mode.code) }
    }

    fun setHideHomeTotalAmount(hide: Boolean) {
        _hideHomeTotalAmount.value = hide
        commitEdit { putBoolean(KEY_HIDE_HOME_TOTAL_AMOUNT, hide) }
    }

    fun setMonthlyTotalBudgetOverride(limit: Long?) {
        val sanitized = limit?.coerceAtLeast(0L)
        _monthlyTotalBudgetOverride.value = sanitized
        commitEdit {
            if (sanitized == null) {
                remove(KEY_MONTHLY_BUDGET_OVERRIDE)
            } else {
                putLong(KEY_MONTHLY_BUDGET_OVERRIDE, sanitized)
            }
        }
    }

    private fun persistBudgetCategories(categories: List<BudgetCategoryItem>) {
        commitEdit {
            putString(KEY_BUDGET_CATEGORIES, encodeBudgetCategories(categories))
        }
    }

    companion object {
        private const val PREFS_NAME = "saku_user_preferences"
        private const val KEY_THEME_MODE = "key_theme_mode"
        private const val KEY_APP_LANGUAGE = "key_app_language"
        private const val KEY_BIOMETRIC_ENABLED = "key_biometric_enabled"
        private const val KEY_NOTIFICATION_ENABLED = "key_notification_enabled"
        private const val KEY_USER_NAME = "key_user_name"
        private const val KEY_USER_EMAIL = "key_user_email"
        private const val KEY_USER_BIRTH_DATE = "key_user_birth_date"
        private const val KEY_GEMINI_API_KEY = "key_gemini_api_key"
        private const val KEY_GEMINI_API_VERIFIED = "key_gemini_api_verified"
        private const val KEY_DB_SEEDED = "key_db_seeded"
        private const val KEY_LEGACY_DUMMY_PURGED = "key_legacy_dummy_purged"
        private const val KEY_DUMMY_SEEDED_ONCE = "key_dummy_seeded_once"
        private const val KEY_DUMMY_ASSET_SYNC_V1 = "key_dummy_asset_sync_v1"
        private const val KEY_IS_LOGGED_IN = "key_is_logged_in"
        private const val KEY_PROFILE_IMAGE_PATH = "key_profile_image_path"
        private const val KEY_CUSTOM_ASSET_ICONS = "key_custom_asset_icons"
        private const val KEY_BRAND_ASSET_LOGOS = "key_brand_asset_logos"
        private const val KEY_BUDGET_CATEGORIES = "key_budget_categories"
        private const val KEY_HOME_BALANCE_VISIBLE = "key_home_balance_visible"
        private const val KEY_HOME_BALANCE_MODE = "key_home_balance_mode"
        private const val KEY_HIDE_HOME_TOTAL_AMOUNT = "key_hide_home_total_amount"
        private const val KEY_MONTHLY_BUDGET_OVERRIDE = "key_monthly_budget_override"
        private const val LEGACY_DUMMY_KEY = "AIzaSyD-a89XkL9102mNqZw53x9Q"

        val DEFAULT_BRAND_ASSET_LOGOS = listOf(
            BrandAssetLogo(key = "bri", label = "BRI"),
            BrandAssetLogo(key = "dana", label = "DANA"),
            BrandAssetLogo(key = "gopay", label = "GoPay")
        )

        fun defaultBudgetCategories(language: AppLanguage = AppLanguage.INDONESIAN): List<BudgetCategoryItem> {
            val isEn = language == AppLanguage.ENGLISH
            return listOf(
                BudgetCategoryItem(
                    id = PocketCategory.POKOK.name,
                    name = if (isEn) "Essential" else "Pokok",
                    baseCategory = PocketCategory.POKOK
                ),
                BudgetCategoryItem(
                    id = PocketCategory.DARURAT.name,
                    name = if (isEn) "Emergency" else "Darurat",
                    baseCategory = PocketCategory.DARURAT
                ),
                BudgetCategoryItem(
                    id = PocketCategory.TABUNGAN.name,
                    name = if (isEn) "Savings" else "Tabungan",
                    baseCategory = PocketCategory.TABUNGAN
                ),
                BudgetCategoryItem(
                    id = PocketCategory.KEINGINAN.name,
                    name = if (isEn) "Wishlist" else "Keinginan",
                    baseCategory = PocketCategory.KEINGINAN
                )
            )
        }
        private val LEGACY_DUMMY_NAMES = setOf("Damar Pratama", "Damar Prasetyo", "Damar")
        private val LEGACY_DUMMY_EMAILS = setOf("damar.pratama@email.com", "damar.prasetyo@email.com")

        private fun sanitizeStoredApiKey(stored: String): String {
            return if (stored == LEGACY_DUMMY_KEY) "" else stored
        }

        internal fun encodeCustomAssetIcons(icons: List<CustomAssetIcon>): String {
            val array = JSONArray()
            icons.forEach { icon ->
                if (icon.imagePath.isNotBlank()) {
                    array.put(
                        JSONObject().apply {
                            put("id", icon.id)
                            put("label", icon.label)
                            put("imagePath", icon.imagePath)
                            put("createdAt", icon.createdAt)
                        }
                    )
                }
            }
            return array.toString()
        }

        internal fun decodeCustomAssetIcons(raw: String): List<CustomAssetIcon> {
            if (raw.isBlank() || raw == "[]") return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList(array.length()) {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val id = obj.optString("id", "")
                        val imagePath = obj.optString("imagePath", "")
                        val label = obj.optString("label", "")
                        val createdAt = obj.optLong("createdAt", 0L)
                        if (id.isNotBlank() && imagePath.isNotBlank()) {
                            add(
                                CustomAssetIcon(
                                    id = id,
                                    label = label,
                                    imagePath = imagePath,
                                    createdAt = createdAt
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

        internal fun encodeBrandAssetLogos(logos: List<BrandAssetLogo>): String {
            val array = JSONArray()
            logos.forEach { logo ->
                if (logo.key.isNotBlank()) {
                    array.put(
                        JSONObject().apply {
                            put("key", logo.key)
                            put("label", logo.label)
                        }
                    )
                }
            }
            return array.toString()
        }

        internal fun decodeBrandAssetLogos(raw: String): List<BrandAssetLogo> {
            if (raw.isBlank() || raw == "[]") return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList(array.length()) {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val key = obj.optString("key", "")
                        val label = obj.optString("label", "")
                        if (key.isNotBlank()) {
                            add(BrandAssetLogo(key = key, label = label.ifBlank { key.uppercase() }))
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

        internal fun encodeBudgetCategories(categories: List<BudgetCategoryItem>): String {
            val array = JSONArray()
            categories.forEach { cat ->
                if (cat.id.isNotBlank() && cat.name.isNotBlank()) {
                    array.put(
                        JSONObject().apply {
                            put("id", cat.id)
                            put("name", cat.name)
                            put("baseCategory", cat.baseCategory.name)
                        }
                    )
                }
            }
            return array.toString()
        }

        internal fun decodeBudgetCategories(raw: String): List<BudgetCategoryItem> {
            if (raw.isBlank() || raw == "[]") return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList(array.length()) {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val id = obj.optString("id", "")
                        val name = obj.optString("name", "")
                        val baseName = obj.optString("baseCategory", PocketCategory.POKOK.name)
                        val base = runCatching { PocketCategory.valueOf(baseName) }
                            .getOrDefault(PocketCategory.POKOK)
                        if (id.isNotBlank() && name.isNotBlank()) {
                            add(BudgetCategoryItem(id = id, name = name, baseCategory = base))
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

        @Volatile
        private var INSTANCE: AppPreferences? = null

        /**
         * Resolves initial app language from saved preference or falls back to the device locale.
         */
        fun resolveInitialLanguage(
            savedCode: String?,
            deviceLanguageCode: String = Locale.getDefault().language
        ): AppLanguage {
            if (!savedCode.isNullOrBlank()) {
                return AppLanguage.fromCode(savedCode)
            }
            return if (deviceLanguageCode.equals("id", ignoreCase = true) ||
                deviceLanguageCode.equals("in", ignoreCase = true)
            ) {
                AppLanguage.INDONESIAN
            } else {
                AppLanguage.ENGLISH
            }
        }

        fun getInstance(context: Context): AppPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppPreferences(context).also { INSTANCE = it }
            }
        }
    }
}
