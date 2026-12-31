/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font as PlatformFont
import android.graphics.fonts.FontFamily as PlatformFontFamily
import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.EmojiSupportMatch
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import java.io.File

/** Цветное семейство эмодзи, выбранное с учётом настройки 3D-эмодзи. */
val LocalEmojiFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

/**
 * Два вариативных шрифта Kittee:
 *  - латиница / английский — Google Sans Flex с осью ROND = 100 («Rond 100»);
 *  - кириллица / русский — Roboto Flex (в Google Sans Flex нет кириллических глифов);
 *  - эмодзи — встроенный Noto Color Emoji; Noto 3D Emoji подключается
 *    только когда это разрешено настройками Lab (8 ГБ+ автоматически, больше 4 ГБ —
 *    вручную) и только если шрифт удалось загрузить. Системный эмодзи-шрифт
 *    используется лишь как аварийный fallback, если не загрузились оба ассета.
 *
 * Шрифты собираются в один [Typeface] через [Typeface.CustomFallbackBuilder]:
 * Для всех языков порядок один: Google Sans Flex, затем Roboto Flex для кириллицы,
 * затем выбранные семейства эмодзи.
 * Начертание задаётся осью `wght` вариативного шрифта.
 */
private const val GOOGLE_SANS_FLEX_ASSET = "fonts/GoogleSansFlex.ttf"
private const val ROBOTO_FLEX_ASSET = "fonts/RobotoFlex.ttf"

private const val NOTO_COLOR_EMOJI_ASSET = "fonts/NotoColorEmoji.ttf"
private const val ROND_VALUE = 100

private fun kitteeTypeface(
    context: Context,
    weight: Int,
    emojiFamilies: List<PlatformFontFamily>
): Typeface {
    val googleSansFlex = PlatformFont.Builder(context.assets, GOOGLE_SANS_FLEX_ASSET)
        .setWeight(weight)
        .setFontVariationSettings("'ROND' $ROND_VALUE, 'wght' $weight")
        .build()
    val robotoFlex = PlatformFont.Builder(context.assets, ROBOTO_FLEX_ASSET)
        .setWeight(weight)
        .setFontVariationSettings("'wght' $weight")
        .build()
    val primaryFamily = PlatformFontFamily.Builder(googleSansFlex).build()
    val fallbackFamily = PlatformFontFamily.Builder(robotoFlex).build()
    val builder = Typeface.CustomFallbackBuilder(primaryFamily)
        .addCustomFallback(fallbackFamily)
    emojiFamilies.forEach { builder.addCustomFallback(it) }
    return builder
        .setSystemFallback("sans-serif")
        .build()
}

internal class KitteeFontFamilies(
    context: Context,
    emojiFile: File?
) {
    private val appContext = context.applicationContext
    private val cache = mutableMapOf<Int, FontFamily>()

    private val emojiFamilies: List<PlatformFontFamily> by lazy {
        buildList {
            if (emojiFile != null) {
                runCatching {
                    val emojiFont = PlatformFont.Builder(emojiFile).build()
                    PlatformFontFamily.Builder(emojiFont).build()
                }.getOrNull()?.let { add(it) }
            }
            runCatching {
                val colorFont = PlatformFont.Builder(appContext.assets, NOTO_COLOR_EMOJI_ASSET).build()
                PlatformFontFamily.Builder(colorFont).build()
            }.getOrNull()?.let { add(it) }
        }
    }

    fun forWeight(weight: FontWeight): FontFamily {
        val wght = weight.weight.coerceIn(1, 1000)
        return cache.getOrPut(wght) {
            runCatching { FontFamily(kitteeTypeface(appContext, wght, emojiFamilies)) }
                .getOrDefault(FontFamily.Default)
        }
    }

    /** Шрифт только для эмодзи: цветной глиф выбирается первым, без текстовых фолбэков. */
    val emojiFontFamily: FontFamily by lazy {
        val families = emojiFamilies
        if (families.isEmpty()) {
            FontFamily.Default
        } else {
            runCatching {
                val builder = Typeface.CustomFallbackBuilder(families.first())
                families.drop(1).forEach { builder.addCustomFallback(it) }
                FontFamily(builder.setSystemFallback("sans-serif").build())
            }.getOrDefault(FontFamily.Default)
        }
    }
}

internal fun kitteeWordmarkFont(context: Context): FontFamily =
    KitteeFontFamilies(context, null).forWeight(FontWeight.Light)

internal fun kitteeTypography(families: KitteeFontFamilies): Typography {

    fun style(
        weight: FontWeight,
        size: Int,
        lineHeight: Int,
        letterSpacing: Float = 0f
    ) = TextStyle(
        fontFamily = families.forWeight(weight),
        // Android EmojiCompat would otherwise substitute the same emoji in both Lab modes.
        platformStyle = PlatformTextStyle(emojiSupportMatch = EmojiSupportMatch.None),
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
