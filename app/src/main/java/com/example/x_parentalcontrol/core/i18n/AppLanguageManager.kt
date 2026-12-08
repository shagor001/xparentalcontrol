package com.example.x_parentalcontrol.core.i18n

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.x_parentalcontrol.core.language.LocaleHelper

object AppLanguageManager {

    private const val TAG = "AppLanguageManager"

    fun applyLanguage(context: Context, languageCode: String) {
        try {
            val localeList = if (languageCode.isBlank()) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(languageCode)
            }

            AppCompatDelegate.setApplicationLocales(localeList)
            LocaleHelper.wrap(context, languageCode)

            (context as? Activity)?.recreate()
        } catch (e: Exception) {
            Log.e(TAG, "Error applying app language: ${e.message}")
        }
    }
}
