/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font as PlatformFont
import android.graphics.fonts.FontFamily as PlatformFontFamily
import android.os.Build
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Два вариативных шрифта Kittee:
 *  - латиница / английский — Google Sans Flex с осью ROND = 100 («Rond 100»);
 *  - кириллица / русский — Roboto Flex (в Google Sans Flex нет кириллических глифов);
 *  - эмодзи — Noto 3D Emoji (только на Android 17 QPR1+ / API 37+, где система
 *    поддерживает 3D bitmap-шрифт; на остальных устройствах, включая Samsung
 *    с One UI и Android 16, используется системный Noto Color Emoji).
 *
 * Шрифты собираются в один [Typeface] через [Typeface.CustomFallbackBuilder]:
 * Android берёт глифы из Google Sans Flex, для кириллицы переключается на Roboto Flex,
 * а для эмодзи — на Noto 3D Emoji. Начертание задаётся осью `wght` вариативного шрифта.
 */
private const val GOOGLE_SANS_FLEX_ASSET = "fonts/GoogleSansFlex.ttf"
private const val ROBOTO_FLEX_ASSET = "fonts/RobotoFlex.ttf"
private const val NOTO_3D_EMOJI_ASSET = "fonts/Noto-3D-watch.ttf"
private const val ROND_VALUE = 100

private fun kitteeTypeface(
    context: Context,
    weight: Int,
    emojiFamily: PlatformFontFamily?
): Typeface {
    val googleSansFlex = PlatformFont.Builder(context.assets, GOOGLE_SANS_FLEX_ASSET)
        .setWeight(weight)
        .setFontVariationSettings("'ROND' $ROND_VALUE 'wght' $weight")
        .build()
    val robotoFlex = PlatformFont.Builder(context.assets, ROBOTO_FLEX_ASSET)
        .setWeight(weight)
        .setFontVariationSettings("'wght' $weight")
        .build()
    val primaryFamily = PlatformFontFamily.Builder(googleSansFlex).build()
    val fallbackFamily = PlatformFontFamily.Builder(robotoFlex).build()
    val builder = Typeface.CustomFallbackBuilder(primaryFamily)
        .addCustomFallback(fallbackFamily)
    if (emojiFamily != null) {
        builder.addCustomFallback(emojiFamily)
    }
    return builder
        .setSystemFallback("sans-serif")
        .build()
}

private class KitteeFontFamilies(context: Context) {
    private val appContext = context.applicationContext
    private val cache = mutableMapOf<Int, FontFamily>()

    // Noto 3D Emoji — bitmap-шрифт, который поддерживается только Android 17 QPR1+ (API 37+).
    // На более старых Android и на low-RAM устройствах его загрузка/рендеринг может ронять
    // приложение (SIGABRT/нехватка памяти), поэтому там остаётся системный Noto Color Emoji.
    private val emojiFamily: PlatformFontFamily? by lazy {
        if (!supportsNoto3D(appContext)) return@lazy null
        runCatching {
            val emojiFont = PlatformFont.Builder(appContext.assets, NOTO_3D_EMOJI_ASSET).build()
            PlatformFontFamily.Builder(emojiFont).build()
        }.getOrNull()
    }

    private fun supportsNoto3D(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 37) return false
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (activityManager?.isLowRamDevice == true) return false
        if (activityManager != null && activityManager.memoryClass < 256) return false
        return true
    }

    fun forWeight(weight: FontWeight): FontFamily {
        val wght = weight.weight.coerceIn(1, 1000)
        return cache.getOrPut(wght) {
            runCatching { FontFamily(kitteeTypeface(appContext, wght, emojiFamily)) }
                .getOrDefault(FontFamily.Default)
        }
    }
}

fun kitteeTypography(context: Context): Typography {
    val families = KitteeFontFamilies(context)

    fun style(
        weight: FontWeight,
        size: Int,
        lineHeight: Int,
        letterSpacing: Float = 0f
    ) = TextStyle(
        fontFamily = families.forWeight(weight),
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = letterSpacing.sp
    )

    return Typography(
        displayLarge = style(FontWeight.Black, 52, 56, -1.5f),
        displayMedium = style(FontWeight.Black, 42, 46, -1f),
        displaySmall = style(FontWeight.ExtraBold, 34, 40, -0.5f),
        headlineLarge = style(FontWeight.ExtraBold, 30, 36),
        headlineMedium = style(FontWeight.Bold, 26, 32),
        headlineSmall = style(FontWeight.Bold, 22, 28),
        titleLarge = style(FontWeight.Bold, 21, 27),
        titleMedium = style(FontWeight.SemiBold, 16, 22, 0.1f),
        titleSmall = style(FontWeight.SemiBold, 14, 20, 0.1f),
        bodyLarge = style(FontWeight.Normal, 16, 24, 0.2f),
        bodyMedium = style(FontWeight.Normal, 14, 20, 0.2f),
        bodySmall = style(FontWeight.Normal, 12, 16, 0.3f),
        labelLarge = style(FontWeight.Bold, 15, 20, 0.1f),
        labelMedium = style(FontWeight.SemiBold, 12, 16, 0.4f),
        labelSmall = style(FontWeight.Medium, 11, 16, 0.5f)
    )
}
