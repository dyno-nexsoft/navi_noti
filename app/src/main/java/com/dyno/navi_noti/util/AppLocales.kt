package com.dyno.navi_noti.util

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import com.dyno.navi_noti.data.model.AppLanguage

/// Đồng bộ lựa chọn ngôn ngữ trong app với "Ngôn ngữ ứng dụng" của hệ thống (Android 13+).
/// Máy cũ hơn vẫn dùng withAppLanguage() trên lựa chọn đã lưu trong PreferencesManager.
object AppLocales {

    fun apply(context: Context, language: AppLanguage) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val locales = if (language == AppLanguage.SYSTEM) {
            LocaleList.getEmptyLocaleList()
        } else {
            LocaleList.forLanguageTags(language.code)
        }
        context.getSystemService(LocaleManager::class.java)?.applicationLocales = locales
    }

    /// null khi máy không hỗ trợ per-app language
    fun read(context: Context): AppLanguage? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales ?: return null
        if (locales.isEmpty) return AppLanguage.SYSTEM
        return AppLanguage.fromCode(locales[0].language)
    }
}
