/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.kittee.plus.ui.screens

import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.kittee.plus.R
import ru.kittee.plus.data.AppInstance
import ru.kittee.plus.data.OFFICIAL_INSTANCE_ID
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.AppUiState
import ru.kittee.plus.ui.AppViewModel
import ru.kittee.plus.ui.components.InfoBanner
import ru.kittee.plus.ui.components.LanguageDialog
import ru.kittee.plus.ui.i18n.AppLocale
import ru.kittee.plus.ui.i18n.tr
import ru.kittee.plus.ui.theme.kitteeWordmarkFont

@Composable
fun AuthScreen(
    app: AppViewModel,
    state: AppUiState,
    onOpenLegal: (String) -> Unit
) {
    var welcome by rememberSaveable { mutableStateOf(state.authError == null && state.authInfo == null) }
    var registering by rememberSaveable(state.activeInstanceId) { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var showInstances by rememberSaveable { mutableStateOf(false) }
    var showLanguage by rememberSaveable { mutableStateOf(false) }
    val registrationEnabled = state.config?.registrationEnabled ?: true
    val instanceName = state.config?.instanceName?.ifBlank { null }
        ?: state.instances.firstOrNull { it.id == state.activeInstanceId }?.name
        ?: "Kittee Plus"

    LaunchedEffect(registrationEnabled) {
        if (!registrationEnabled) registering = false
    }
    LaunchedEffect(state.authError, state.authInfo) {
        if (state.authError != null || state.authInfo != null) welcome = false
    }
    val motion = remember { SeekableTransitionState(welcome) }
    val transition = rememberTransition(motion, label = "Auth screen")
    val scope = rememberCoroutineScope()
    LaunchedEffect(welcome) { motion.animateTo(welcome) }

    PredictiveBackHandler(enabled = !welcome) { events ->
        try {
            events.collect { event ->
                if (!state.authLoading && !registering) {
                    motion.seekTo(event.progress.coerceIn(0f, 1f), targetState = true)
                }
            }
            if (!state.authLoading) {
                app.clearAuthFeedback()
                if (registering) registering = false else welcome = true
            }
        } catch (cancelled: CancellationException) {
            // A cancelled gesture leaves the current form and its draft in place.
            scope.launch { motion.animateTo(welcome) }
            throw cancelled
        }
    }

    Box(Modifier.fillMaxSize()) {
        val progress by transition.animateFloat(
            transitionSpec = { tween(520, easing = FastOutSlowInEasing) },
            label = "Corner shapes"
        ) { if (it) 0f else 1f }
        AuthArtwork { progress }
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            val height = maxHeight
            val width = maxWidth.coerceAtMost(540.dp)
            transition.AnimatedContent(
                transitionSpec = {
                    val direction = if (targetState) -1 else 1
                    val enter = fadeIn(tween(280, delayMillis = 130)) +
                        slideInVertically(tween(360, delayMillis = 90)) { direction * it / 16 }
                    val exit = fadeOut(tween(150)) +
                        slideOutVertically(tween(200)) { -direction * it / 20 }
                    enter togetherWith exit
                },
                contentAlignment = Alignment.Center
            ) { showWelcome ->
                Column(
                    modifier = Modifier
                        .width(width)
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = height)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (showWelcome) {
                        val context = LocalContext.current
                        Spacer(Modifier.weight(34f))
                        Text(
                            "Kittee Plus",
                            fontFamily = remember(context) { kitteeWordmarkFont(context) },
                            color = Color.White,
                            fontSize = (width.value * 0.15f).sp,
                            fontWeight = FontWeight.Light,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(32.dp))
                        Spacer(Modifier.weight(21f))
                        Button(
                            onClick = { welcome = false },
                            colors = authButtonColors(),
                            modifier = Modifier.widthIn(min = width * 0.5f).heightIn(min = 84.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text(tr(R.string.auth_sign_in), style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.weight(37f))
                    } else {
                        Spacer(Modifier.weight(3f))
                        AuthForm(
                            app = app,
                            state = state,
                            registering = registering,
                            instanceName = instanceName,
                            onInstances = { showInstances = true },
                            onOpenLegal = onOpenLegal,
                            gap = (height * 0.065f).coerceIn(12.dp, 56.dp),
                            modifier = Modifier.widthIn(max = width * 0.72f).fillMaxWidth()
                        ) {
                            AuthMenu(
                                expanded = menuOpen,
                                enabled = !state.authLoading,
                                onExpandedChange = { menuOpen = it },
                                registering = registering,
                                registrationEnabled = registrationEnabled,
                                instanceName = instanceName,
                                onSwitchMode = {
                                    app.clearAuthFeedback()
                                    registering = !registering
                                },
                                onInstances = { showInstances = true },
                                onLanguage = { showLanguage = true },
                                onOpenLegal = onOpenLegal
                            )
                        }
                        Spacer(Modifier.weight(4f))
                    }
                }
            }
        }
    }
    if (showInstances) {
        InstanceManagerDialog(app = app, state = state, onDismiss = { showInstances = false })
    }
    if (showLanguage) LanguageDialog(onDismiss = { showLanguage = false })
}

@Composable
internal fun authButtonColors() = ButtonDefaults.buttonColors(
    containerColor = Color.White,
    contentColor = Color(0xFF171717),
    disabledContainerColor = Color(0xFFE5E9F3),
    disabledContentColor = Color.DarkGray
)

@Composable
private fun AuthForm(
    app: AppViewModel,
    state: AppUiState,
    registering: Boolean,
    instanceName: String,
    onInstances: () -> Unit,
    onOpenLegal: (String) -> Unit,
    gap: Dp,
    modifier: Modifier,
    menu: @Composable () -> Unit
) {
    var identifier by rememberSaveable(state.activeInstanceId) { mutableStateOf("") }
    var email by rememberSaveable(state.activeInstanceId) { mutableStateOf("") }
    var login by rememberSaveable(state.activeInstanceId) { mutableStateOf("") }
    var password by remember(state.activeInstanceId, registering) { mutableStateOf("") }
    var visible by remember(state.activeInstanceId, registering) { mutableStateOf(false) }
    var localError by remember(state.activeInstanceId, registering) { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current

    fun edited() {
        localError = null
        if (state.authError != null || state.authInfo != null) app.clearAuthFeedback()
    }

    fun submit() {
        if (state.authLoading) return
        focus.clearFocus()
        localError = when {
            registering && !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
                AppLocale.get(R.string.auth_email_invalid)
            registering && !Regex("[A-Za-z0-9_]{3,32}").matches(login.trim()) ->
                AppLocale.get(R.string.auth_login_invalid)
            registering && password.length < 8 -> AppLocale.get(R.string.auth_password_too_short)
            !registering && identifier.isBlank() -> AppLocale.get(R.string.auth_enter_login_or_email)
            password.isBlank() -> AppLocale.get(R.string.auth_enter_password)
            else -> null
        }
        if (localError != null) return
        if (registering) app.register(email.trim(), login.trim(), password)
        else app.login(identifier.trim(), password)
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            tr(if (registering) R.string.auth_register_tab else R.string.auth_login_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        if (state.activeInstanceId != OFFICIAL_INSTANCE_ID) {
            TextButton(onClick = onInstances, enabled = !state.authLoading) { Text(instanceName, color = Color.White) }
        }
        Spacer(Modifier.height(gap))
        if (registering) {
            AuthField(email, { email = it; edited() }, "Email", KeyboardType.Email)
            Spacer(Modifier.height(6.dp))
            AuthField(login, { login = it; edited() }, tr(R.string.auth_login_hint), KeyboardType.Ascii)
        } else {
            AuthField(identifier, { identifier = it; edited() }, tr(R.string.auth_login_label), KeyboardType.Email)
        }
        Spacer(Modifier.height(6.dp))
        AuthField(
            value = password,
            onChange = { password = it; edited() },
            hint = tr(if (registering) R.string.auth_password_hint else R.string.auth_password),
            type = KeyboardType.Password,
            onSubmit = ::submit,
            transformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailing = if (password.isEmpty()) null else {
                {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(
                            if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = tr(if (visible) R.string.auth_hide_password else R.string.auth_show_password)
                        )
                    }
                }
            }
        )
        if (registering) {
            Spacer(Modifier.height(8.dp))
            InfoBanner(tr(R.string.auth_terms_notice), onClick = { onOpenLegal("terms") })
        }
        val error = localError ?: state.authError
        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            InfoBanner(error, isError = true)
        }
        if (!state.authInfo.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            InfoBanner(state.authInfo)
        }
        if (state.config == null && !state.configError.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            InfoBanner(tr(R.string.auth_config_load_error, state.configError), isError = true, onClick = app::refreshConfig)
        }
        Spacer(Modifier.height(gap))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = ::submit,
                enabled = !state.authLoading,
                shape = RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                colors = authButtonColors(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier.heightIn(min = 56.dp).weight(1f, fill = false)
            ) {
                if (state.authLoading) {
                    LoadingIndicator(modifier = Modifier.size(22.dp), color = Color.DarkGray)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
                Spacer(Modifier.width(10.dp))
                Text(tr(if (registering) R.string.auth_create_account else R.string.auth_sign_in))
            }
            Spacer(Modifier.width(2.dp))
            menu()
        }
    }
}

@Composable
private fun AuthField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    type: KeyboardType,
    onSubmit: (() -> Unit)? = null,
    transformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null
) {
    val fill = Color(0xFFE8E8E8)
    val ink = Color(0xFF242424)
    TextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(hint, color = Color(0xFF484848), style = MaterialTheme.typography.bodyMedium) },
        singleLine = true,
        shape = CircleShape,
        visualTransformation = transformation,
        trailingIcon = trailing,
        keyboardOptions = KeyboardOptions(
            keyboardType = type,
            imeAction = if (onSubmit == null) ImeAction.Next else ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onSubmit?.invoke() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = fill,
            unfocusedContainerColor = fill,
            focusedTextColor = ink,
            unfocusedTextColor = ink,
            focusedTrailingIconColor = ink,
            unfocusedTrailingIconColor = ink,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = Color(0xFF2558B5)
        )
    )
}

@Composable
private fun AuthMenu(
    expanded: Boolean,
    enabled: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    registering: Boolean,
    registrationEnabled: Boolean,
    instanceName: String,
    onSwitchMode: () -> Unit,
    onInstances: () -> Unit,
    onLanguage: () -> Unit,
    onOpenLegal: (String) -> Unit
) {
    fun select(action: () -> Unit) {
        onExpandedChange(false)
        action()
    }

    Box {
        Button(
            onClick = { onExpandedChange(!expanded) },
            enabled = enabled,
            shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 32.dp, bottomEnd = 32.dp),
            colors = authButtonColors(),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(56.dp)
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = tr(R.string.auth_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            if (registrationEnabled || registering) {
                DropdownMenuItem(
                    text = { Text(tr(if (registering) R.string.auth_login_tab else R.string.auth_register_tab)) },
                    onClick = { select(onSwitchMode) }
                )
            }
            DropdownMenuItem(
                text = { Text(tr(R.string.auth_instance_label, instanceName)) },
                leadingIcon = { Icon(Icons.Rounded.Dns, contentDescription = null) },
                onClick = { select(onInstances) }
            )
            DropdownMenuItem(
                text = { Text(tr(R.string.language_chip)) },
                leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                onClick = { select(onLanguage) }
            )
            DropdownMenuItem(text = { Text(tr(R.string.auth_privacy)) }, onClick = { select { onOpenLegal("privacy") } })
            DropdownMenuItem(text = { Text(tr(R.string.auth_terms)) }, onClick = { select { onOpenLegal("terms") } })
        }
    }
}

@Composable
fun VerifyScreen(app: AppViewModel, state: AppUiState) {
    var email by rememberSaveable(state.verifyEmail) { mutableStateOf(state.verifyEmail.orEmpty()) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(44.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(tr(R.string.verify_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(8.dp))
            Text(
                text = tr(R.string.verify_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 520.dp)
            )
            Spacer(Modifier.height(20.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(tr(R.string.verify_account_email)) },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val requestedAt = state.verifyRequestedAt
                    if (!requestedAt.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            tr(R.string.verify_last_requested, formatUtc(requestedAt)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val info = state.verifyInfo
                    if (!info.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        InfoBanner(info)
                    }
                    val error = state.verifyError
                    if (!error.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        InfoBanner(error, isError = true)
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { app.resendVerification(email) },
                        enabled = !state.verifyLoading && email.isNotBlank(),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        if (state.verifyLoading) {
                            LoadingIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(tr(R.string.verify_resend))
                    }
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = { app.checkVerificationStatus(email) },
                        enabled = !state.verifyLoading,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr(R.string.verify_confirmed_button))
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { app.backToLogin() },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(tr(R.string.verify_back_to_login)) }
                }
            }
        }
    }
}

@Composable
fun EmailPromptScreen(app: AppViewModel, state: AppUiState) {
    var email by rememberSaveable { mutableStateOf(state.me?.email.orEmpty()) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(32.dp))
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(44.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(tr(R.string.email_prompt_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(8.dp))
            Text(
                tr(R.string.email_prompt_body, state.me?.login.orEmpty()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 480.dp)
            )
            Spacer(Modifier.height(20.dp))
            Card(
                modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val error = state.emailError
                    if (!error.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        InfoBanner(error, isError = true)
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { app.submitEmail(email) },
                        enabled = !state.emailSaving && email.trim().contains("@"),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        if (state.emailSaving) {
                            LoadingIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(tr(R.string.email_save_and_send))
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { app.logout() }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr(R.string.email_logout))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstanceManagerDialog(
    app: AppViewModel,
    state: AppUiState,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(tr(R.string.instances_manager_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                tr(R.string.instances_manager_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            InstanceManagerContent(app = app, state = state)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstanceManagerScreen(app: AppViewModel, state: AppUiState, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(R.string.instances_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr(R.string.common_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            InstanceManagerContent(app = app, state = state)
        }
    }
}

@Composable
fun InstanceManagerContent(app: AppViewModel, state: AppUiState) {
    val context = LocalContext.current
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var newUrl by rememberSaveable { mutableStateOf("https://") }
    var addError by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.instances.forEach { instance ->
            InstanceRow(
                instance = instance,
                active = instance.id == state.activeInstanceId,
                onSelect = {
                    app.selectInstance(instance.id)
                    if (instance.id != state.activeInstanceId) {
                        Toast.makeText(context, AppLocale.get(R.string.instances_toast_selected, instance.name), Toast.LENGTH_SHORT).show()
                    }
                },
                onRemove = if (instance.official) null else ({ app.removeInstance(instance.id) })
            )
        }
    }

    val configError = state.configError
    if (!configError.isNullOrBlank()) {
        Spacer(Modifier.height(8.dp))
        InfoBanner(tr(R.string.instances_config_load_error, configError.orEmpty()), isError = true)
    }

    Spacer(Modifier.height(12.dp))
    FilledTonalButton(
        onClick = { showAdd = !showAdd; addError = null },
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(tr(if (showAdd) R.string.instances_hide_form else R.string.instances_add_custom))
    }
    if (showAdd) {
        Spacer(Modifier.height(8.dp))
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(tr(R.string.instances_name_label)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newUrl,
                    onValueChange = { newUrl = it; addError = null },
                    label = { Text(tr(R.string.instances_url_label)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                )
                val err = addError
                if (!err.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    InfoBanner(err, isError = true)
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        adding = true
                        addError = null
                        app.addInstance(newName, newUrl) { result ->
                            adding = false
                            result.onSuccess {
                                newName = ""
                                newUrl = "https://"
                                showAdd = false
                                scope.launch {
                                    Toast.makeText(context, AppLocale.get(R.string.instances_added), Toast.LENGTH_SHORT).show()
                                }
                            }.onFailure { addError = it.userMessage() }
                        }
                    },
                    enabled = !adding && newUrl.trim().length > 8,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (adding) {
                        LoadingIndicator(modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(tr(R.string.instances_check_and_add))
                }
            }
        }
    }
}

@Composable
private fun InstanceRow(
    instance: AppInstance,
    active: Boolean,
    onSelect: () -> Unit,
    onRemove: (() -> Unit)?
) {
    Surface(
        onClick = onSelect,
        shape = MaterialTheme.shapes.large,
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = active, onClick = onSelect)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(instance.name, style = MaterialTheme.typography.titleMedium)
                    if (instance.official) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Text(
                                tr(R.string.instances_official),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    instance.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Rounded.Delete, contentDescription = tr(R.string.instances_remove))
                }
            }
        }
    }
}
