/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.kittee.plus.ui.AppViewModel
import ru.kittee.plus.ui.AppViewModelFactory
import ru.kittee.plus.ui.screens.AuthScreen
import ru.kittee.plus.ui.screens.EmailPromptScreen
import ru.kittee.plus.ui.screens.LegalDocumentScreen
import ru.kittee.plus.ui.screens.MainScreen
import ru.kittee.plus.ui.screens.ScopedViewModelStore
import ru.kittee.plus.ui.screens.VerifyScreen
import ru.kittee.plus.ui.theme.KitteePlusTheme

class MainActivity : ComponentActivity() {
    private val appViewModel: AppViewModel by viewModels {
        AppViewModelFactory((application as KitteeApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLink(intent)
        val container = (application as KitteeApp).container
        setContent {
            KitteePlusTheme {
                AppRoot(container = container, app = appViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val uri = intent?.data ?: return
        val isCustom = uri.scheme == "kitteeplus" && uri.host == "verify"
        val isWeb = (uri.scheme == "https" || uri.scheme == "http") && uri.path?.startsWith("/verify") == true
        if (!isCustom && !isWeb) return
        val token = uri.getQueryParameter("token") ?: return
        appViewModel.handleVerifyToken(token)
    }
}

@Composable
private fun AppRoot(container: AppContainer, app: AppViewModel) {
    val state by app.state.collectAsStateWithLifecycle()
    var authLegalDoc by rememberSaveable { mutableStateOf<String?>(null) }

    when {
        state.initializing -> SplashScreen()
        authLegalDoc != null -> {
            LegalDocumentScreen(
                api = container.api,
                documentId = authLegalDoc ?: "privacy",
                onBack = { authLegalDoc = null }
            )
        }
        state.token == null -> {
            val verifyEmail = state.verifyEmail
            if (verifyEmail != null) {
                VerifyScreen(app = app, state = state)
            } else {
                AuthScreen(
                    app = app,
                    state = state,
                    onOpenLegal = { authLegalDoc = it }
                )
            }
        }
        state.me == null -> SplashScreen("Проверяем сессию…")
        state.me?.emailMissing == true -> EmailPromptScreen(app = app, state = state)
        else -> ScopedViewModelStore {
            MainScreen(container = container, app = app, state = state)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SplashScreen(message: String = "Загружаем Kittee Plus…") {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.surface
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(96.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Pets, contentDescription = null, modifier = Modifier.size(52.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Kittee Plus",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(24.dp))
            LoadingIndicator(modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(12.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    }
}
