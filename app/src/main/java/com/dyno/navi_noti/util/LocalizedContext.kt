package com.dyno.navi_noti.util

import android.content.Context
import android.content.res.Configuration
import com.dyno.navi_noti.data.model.AppLanguage
import java.util.Locale

/// Context theo ngôn ngữ đã chọn; không đổi Locale mặc định của cả tiến trình
fun Context.withAppLanguage(language: AppLanguage): Context {
    if (language == AppLanguage.SYSTEM) return this

    val locale = Locale.forLanguageTag(language.code)
    val configuration = Configuration(resources.configuration)
    configuration.setLocale(locale)
    return createConfigurationContext(configuration)
}
