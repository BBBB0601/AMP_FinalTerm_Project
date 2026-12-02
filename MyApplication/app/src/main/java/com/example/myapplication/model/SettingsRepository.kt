package com.example.myapplication.model

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList

data class AppSettings(
    val language: AppLanguage = AppLanguage.KO,
    val unit: MeasurementUnit = MeasurementUnit.CM,
    val vibrationEnabled: Boolean = true,
    val highQualityArEnabled: Boolean = false
)

class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val langName = prefs.getString(KEY_LANGUAGE, AppLanguage.KO.displayName)
        val unitLabel = prefs.getString(KEY_UNIT, MeasurementUnit.CM.label)
        val vibration = prefs.getBoolean(KEY_VIBRATION, true)
        val highQualityAr = prefs.getBoolean(KEY_HIGH_QUALITY_AR, false)
        return AppSettings(
            language = AppLanguage.fromDisplayName(langName),
            unit = MeasurementUnit.fromLabel(unitLabel),
            vibrationEnabled = vibration,
            highQualityArEnabled = highQualityAr
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_LANGUAGE, settings.language.displayName)
            .putString(KEY_UNIT, settings.unit.label)
            .putBoolean(KEY_VIBRATION, settings.vibrationEnabled)
            .putBoolean(KEY_HIGH_QUALITY_AR, settings.highQualityArEnabled)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "roomfit_settings"
        private const val KEY_LANGUAGE = "key_language"
        private const val KEY_UNIT = "key_unit"
        private const val KEY_VIBRATION = "key_vibration"
        private const val KEY_HIGH_QUALITY_AR = "key_high_quality_ar"

        fun createLocalizedContext(base: Context, language: AppLanguage): Context {
            val locale = language.toLocale()
            val config = Configuration(base.resources.configuration)
            config.setLocales(LocaleList(locale))
            return base.createConfigurationContext(config)
        }
    }
}
