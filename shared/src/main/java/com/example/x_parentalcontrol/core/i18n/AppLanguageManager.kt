package com.example.x_parentalcontrol.core.i18n

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

data class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val badgeText: String,
    val isRtl: Boolean
)

object AppLanguageManager {

    private const val PREFS_NAME = "xpc_locale_prefs"
    private const val KEY_LANGUAGE_CODE = "selected_language_code"

    const val DEFAULT_LANGUAGE_CODE = "en"

    val SUPPORTED_LANGUAGES: List<AppLanguage> = listOf(
        AppLanguage(
            code = "en",
            nativeName = "English",
            englishName = "English",
            badgeText = "EN",
            isRtl = false
        ),
        AppLanguage(
            code = "bn",
            nativeName = "বাংলা",
            englishName = "Bangla",
            badgeText = "বাং",
            isRtl = false
        ),
        AppLanguage(
            code = "hi",
            nativeName = "हिन्दी",
            englishName = "Hindi",
            badgeText = "हि",
            isRtl = false
        ),
        AppLanguage(
            code = "ur",
            nativeName = "اردو",
            englishName = "Urdu",
            badgeText = "ار",
            isRtl = true
        ),
        AppLanguage(
            code = "ar",
            nativeName = "العربية",
            englishName = "Arabic",
            badgeText = "ع",
            isRtl = true
        ),
        AppLanguage(
            code = "es",
            nativeName = "Español",
            englishName = "Spanish",
            badgeText = "ES",
            isRtl = false
        )
    )

    private val SUPPORTED_BY_CODE: Map<String, AppLanguage> =
        SUPPORTED_LANGUAGES.associateBy { it.code }

    fun normalizeCode(rawCode: String?): String {
        val cleaned = rawCode
            ?.trim()
            ?.lowercase(Locale.US)
            ?.substringBefore('-')
            ?.substringBefore('_')
            .orEmpty()
        return if (cleaned in SUPPORTED_BY_CODE) cleaned else DEFAULT_LANGUAGE_CODE
    }

    fun isSupported(rawCode: String?): Boolean {
        val cleaned = rawCode
            ?.trim()
            ?.lowercase(Locale.US)
            ?.substringBefore('-')
            ?.substringBefore('_')
            .orEmpty()
        return cleaned in SUPPORTED_BY_CODE
    }

    fun findLanguage(code: String?): AppLanguage {
        return SUPPORTED_BY_CODE[normalizeCode(code)] ?: SUPPORTED_LANGUAGES.first()
    }

    fun isRtl(code: String?): Boolean {
        return findLanguage(code).isRtl
    }

    fun resolveLocale(code: String?): Locale {
        return Locale.forLanguageTag(normalizeCode(code))
    }

    /**
     * Returns the saved language code (`en`, `bn`, `hi`, `ur`, `ar`, `es`) or `""`
     * if the user has not completed initial language selection yet.
     */
    fun getSavedLanguageCode(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LANGUAGE_CODE, "").orEmpty()
        return if (raw.isBlank()) "" else normalizeCode(raw)
    }

    /**
     * Returns the effective active language code, falling back to English (`en`) when unset.
     */
    fun getActiveLanguageCode(context: Context): String {
        val saved = getSavedLanguageCode(context)
        return if (saved.isBlank()) DEFAULT_LANGUAGE_CODE else saved
    }

    /**
     * Synchronously commits the chosen language so an immediate Activity.recreate()
     * reads the new locale in attachBaseContext().
     */
    fun setLanguage(context: Context, code: String): String {
        val normalized = normalizeCode(code)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE_CODE, normalized)
            .commit()
        val locale = resolveLocale(normalized)
        Locale.setDefault(locale)
        return normalized
    }

    fun createLocalizedContext(base: Context, code: String): Context {
        val locale = resolveLocale(code)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun createLocalizedResources(context: Context, code: String): Resources {
        return createLocalizedContext(context, code).resources
    }

    fun wrapContext(base: Context, overrideCode: String? = null): Context {
        val effectiveCode = if (!overrideCode.isNullOrBlank()) {
            normalizeCode(overrideCode)
        } else {
            getActiveLanguageCode(base)
        }
        return createLocalizedContext(base, effectiveCode)
    }

    fun applyLanguage(context: Context, code: String): Context {
        val normalized = setLanguage(context, code)
        val wrappedContext = wrapContext(context, normalized)
        if (context is android.app.Activity) {
            context.recreate()
        }
        return wrappedContext
    }
}
