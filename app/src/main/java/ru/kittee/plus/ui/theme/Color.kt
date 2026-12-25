/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.theme

import androidx.compose.ui.graphics.Color

// Фирменный синий Kittee Plus (#0090FF) и светло-голубой акцент (#5DB3F9).
val KitteeBrandBlue = Color(0xFF0090FF)
val KitteeBrandLightBlue = Color(0xFF5DB3F9)

// Светлая синяя схема Material 3 Expressive по умолчанию.
val KitteeLightColorScheme = androidx.compose.material3.lightColorScheme(
    primary = Color(0xFF0061A4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1E4FF),
    onPrimaryContainer = Color(0xFF001D36),
    secondary = Color(0xFF535F70),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7E3F7),
    onSecondaryContainer = Color(0xFF101C2B),
    tertiary = Color(0xFF00658E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC7E7FF),
    onTertiaryContainer = Color(0xFF001E2E),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF5F9FD),
    onBackground = Color(0xFF171C20),
    surface = Color(0xFFF5F9FD),
    onSurface = Color(0xFF171C20),
    surfaceVariant = Color(0xFFD9E2EB),
    onSurfaceVariant = Color(0xFF3F4750),
    outline = Color(0xFF6E7881),
    outlineVariant = Color(0xFFBEC7D0),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF2C3135),
    inverseOnSurface = Color(0xFFEEF1F5),
    inversePrimary = Color(0xFF9ECAFF),
    surfaceDim = Color(0xFFD6DBE0),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEDF2F7),
    surfaceContainerHigh = Color(0xFFE6EBF1),
    surfaceContainerHighest = Color(0xFFDFE5EC)
)

// Тёмная синяя схема: светлый синий на глубоком сине-сером фоне.
val KitteeDarkColorScheme = androidx.compose.material3.darkColorScheme(
    primary = Color(0xFF9ECAFF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = Color(0xFFBBC7DB),
    onSecondary = Color(0xFF253140),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = Color(0xFFD7E3F7),
    tertiary = Color(0xFF8BCEFF),
    onTertiary = Color(0xFF00344C),
    tertiaryContainer = Color(0xFF004C6C),
    onTertiaryContainer = Color(0xFFC7E7FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E1318),
    onBackground = Color(0xFFE1E6EB),
    surface = Color(0xFF0E1318),
    onSurface = Color(0xFFE1E6EB),
    surfaceVariant = Color(0xFF3F4750),
    onSurfaceVariant = Color(0xFFBFC8D0),
    outline = Color(0xFF89929B),
    outlineVariant = Color(0xFF3F4750),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE1E6EB),
    inverseOnSurface = Color(0xFF2B3138),
    inversePrimary = Color(0xFF0061A4),
    surfaceDim = Color(0xFF0E1318),
    surfaceBright = Color(0xFF343E47),
    surfaceContainerLowest = Color(0xFF090D11),
    surfaceContainerLow = Color(0xFF171D23),
    surfaceContainer = Color(0xFF1C232A),
    surfaceContainerHigh = Color(0xFF242C34),
    surfaceContainerHighest = Color(0xFF2E3740)
)

// AMOLED-тема: тёмная схема с чистым чёрным фоном и почти чёрными поверхностями.
val KitteeAmoledColorScheme = KitteeDarkColorScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceDim = Color(0xFF000000),
    surfaceBright = Color(0xFF232323),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF070707),
    surfaceContainer = Color(0xFF0D0D0D),
    surfaceContainerHigh = Color(0xFF141414),
    surfaceContainerHighest = Color(0xFF1C1C1C),
    surfaceVariant = Color(0xFF1F1F1F),
    outlineVariant = Color(0xFF2C2C2C)
)
