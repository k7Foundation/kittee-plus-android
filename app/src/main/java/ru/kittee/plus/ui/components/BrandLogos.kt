/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.kittee.plus.R

/**
 * Фирменный текстовый логотип Kittee Plus (https://kitteeplus.nikiya.xyz/assets/TextLogo.png).
 * Логотип белый, поэтому всегда размещается на синей фирменной подложке.
 */
@Composable
fun KitteeTextLogo(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 16.dp,
    containerColor: androidx.compose.ui.graphics.Color =
        if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.primary
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        modifier = modifier
    ) {
        Image(
            painter = painterResource(R.drawable.kittee_text_logo),
            contentDescription = "Kittee Plus",
            contentScale = ContentScale.Fit,
            modifier = Modifier.padding(contentPadding)
        )
    }
}

/** Знак Kittee Plus без текста (https://kitteeplus.nikiya.xyz/assets/Logo.png). */
@Composable
fun KitteeMarkLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = "Kittee Plus"
) {
    Image(
        painter = painterResource(R.drawable.kittee_logo),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}
