package com.saku.app.data.preference

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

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
        private const val KEY_IS_LOGGED_IN = "key_is_logged_in"
        private const val KEY_PROFILE_IMAGE_PATH = "key_profile_image_path"
        private const val LEGACY_DUMMY_KEY = "AIzaSyD-a89XkL9102mNqZw53x9Q"
        private val LEGACY_DUMMY_NAMES = setOf("Damar Pratama", "Damar Prasetyo", "Damar")
        private val LEGACY_DUMMY_EMAILS = setOf("damar.pratama@email.com", "damar.prasetyo@email.com")

        private fun sanitizeStoredApiKey(stored: String): String {
            return if (stored == LEGACY_DUMMY_KEY) "" else stored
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
