/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.kittee.plus.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.util.lerp
import androidx.graphics.shapes.Morph

@Composable
internal fun AuthArtwork(progress: () -> Float) {
    val top = remember { Morph(MaterialShapes.Cookie12Sided, MaterialShapes.Puffy) }
    val bottom = remember { Morph(MaterialShapes.SoftBurst, MaterialShapes.Triangle) }
    Box(Modifier.fillMaxSize().drawWithCache {
        val t = progress()
        val w = size.width.coerceAtMost(size.height * 0.75f)
        val h = size.height.coerceAtMost(w * 2.3f)
        val background = Brush.linearGradient(
            colors = listOf(Color(0xFF5EB4FA), Color(0xFF2558B5)),
            end = Offset(size.width * 0.65f, size.height)
        )
        val sky = Color(0xFF85D1E9)
        val topBrush = Brush.linearGradient(
            colors = listOf(sky, Color(0xFF62B4F6)),
            start = Offset(size.width - w * 0.72f, h * 0.33f),
            end = Offset(size.width, 0f)
        )
        val bottomBrush = Brush.radialGradient(
            colors = listOf(Color(0xFF2859B8), sky),
            center = Offset(0f, size.height),
            radius = w * 0.85f
        )
        val upper = top.toPath(t).placeAt(
            center = Offset(size.width - w * 0.2f, h * lerp(0.12f, 0.06f, t)),
            width = w * lerp(1.3f, 0.87f, t),
            angle = lerp(0f, -8f, t)
        )
        val lower = bottom.toPath(t).placeAt(
            center = Offset(w * lerp(0.17f, 0.145f, t), size.height - h * lerp(0.04f, 0.008f, t)),
            width = w * lerp(1.4f, 1.05f, t),
            angle = lerp(12f, 15f, t)
        )
        onDrawBehind {
            drawRect(background)
            drawPath(upper, topBrush)
            drawPath(lower, bottomBrush)
        }
    })
}

// Fit the visible bounds of each Material shape while keeping its proportions.
private fun Path.placeAt(center: Offset, width: Float, angle: Float = 0f): Path {
    val bounds = getBounds()
    val factor = width / bounds.width
    return Path().apply {
        addPath(this@placeAt, -bounds.center)
        transform(Matrix().apply {
            rotateZ(angle)
            scale(factor, factor)
        })
        translate(center)
    }
}
