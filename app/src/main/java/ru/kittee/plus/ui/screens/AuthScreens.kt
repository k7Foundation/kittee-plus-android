/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.kittee.plus.data.AppInstance
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.AppUiState
import ru.kittee.plus.ui.AppViewModel
import ru.kittee.plus.ui.components.InfoBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    app: AppViewModel,
    state: AppUiState,
    onOpenLegal: (String) -> Unit
) {
    var registerMode by rememberSaveable { mutableStateOf(false) }
    var identifier by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var login by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    var showInstances by rememberSaveable { mutableStateOf(false) }

    val registrationEnabled = state.config?.registrationEnabled ?: true
    val instanceName = state.config?.instanceName?.ifBlank { null }
        ?: state.instances.firstOrNull { it.id == state.activeInstanceId }?.name
        ?: "Kittee Plus"

    LaunchedEffect(registrationEnabled) {
        if (!registrationEnabled) registerMode = false
    }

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
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { showInstances = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Text(
                        text = "Инстанс: $instanceName",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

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
                text = "Kittee Plus",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Клиент $instanceName",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    if (registrationEnabled) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !registerMode,
                                onClick = {
                                    registerMode = false
                                    localError = null
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                            ) { Text("Вход") }
                            SegmentedButton(
                                selected = registerMode,
                                onClick = {
                                    registerMode = true
                                    localError = null
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                            ) { Text("Регистрация") }
                        }
                    } else {
                        InfoBanner(
                            text = state.config?.registrationDisabledReason?.ifBlank { "Регистрация на этом инстансе отключена" }
                                ?: "Регистрация на этом инстансе отключена"
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    if (registerMode) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it; localError = null },
                            label = { Text("Email") },
                            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = login,
                            onValueChange = { login = it; localError = null },
                            label = { Text("Логин (3–32 символа, a-z, 0-9, _)") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = identifier,
                            onValueChange = { identifier = it; localError = null },
                            label = { Text("Логин или email") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; localError = null },
                        label = { Text(if (registerMode) "Пароль (минимум 8 символов)" else "Пароль") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) "Скрыть пароль" else "Показать пароль"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val info = state.authInfo
                    if (!info.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        InfoBanner(info)
                    }
                    val error = localError ?: state.authError
                    if (!error.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        InfoBanner(error, isError = true)
                    }
                    if (!state.configError.isNullOrBlank() && state.config == null) {
                        Spacer(Modifier.height(12.dp))
                        InfoBanner("Не удалось получить конфиг инстанса: ${state.configError}", isError = true)
                    }

                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = {
                            localError = null
                            if (registerMode) {
                                val trimmedEmail = email.trim()
                                val trimmedLogin = login.trim()
                                when {
                                    !trimmedEmail.contains("@") || !trimmedEmail.contains(".") ->
                                        localError = "Введите корректный email"
                                    trimmedLogin.length !in 3..32 || !trimmedLogin.all { it.isLetterOrDigit() || it == '_' } ->
                                        localError = "Логин: 3–32 символа, только латиница, цифры и _"
                                    password.length < 8 ->
                                        localError = "Пароль должен быть не короче 8 символов"
                                    else -> app.register(trimmedEmail, trimmedLogin, password)
                                }
                            } else {
                                when {
                                    identifier.isBlank() -> localError = "Введите логин или email"
                                    password.isBlank() -> localError = "Введите пароль"
                                    else -> app.login(identifier, password)
                                }
                            }
                        },
                        enabled = !state.authLoading,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        if (state.authLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(if (registerMode) "Создать аккаунт" else "Войти", style = MaterialTheme.typography.labelLarge)
                    }

                    if (state.config?.requireEmailVerification == true) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "На этом инстансе требуется подтверждение почты.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onOpenLegal("privacy") }) { Text("Конфиденциальность") }
                TextButton(onClick = { onOpenLegal("terms") }) { Text("Условия") }
            }
            Text(
                text = "Kittee Plus · AGPL-3.0-or-later",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showInstances) {
        InstanceManagerDialog(app = app, state = state, onDismiss = { showInstances = false })
    }
}

@Composable
fun VerifyScreen(app: AppViewModel, state: AppUiState) {
    var email by rememberSaveable(state.verifyEmail) { mutableStateOf(state.verifyEmail.orEmpty()) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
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
                color = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(44.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Подтвердите почту", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Мы отправили письмо со ссылкой для подтверждения. Откройте ссылку на телефоне — приложение подтвердит почту автоматически (kitteeplus://verify?token=…). Либо откройте ссылку в браузере и вернитесь сюда.",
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
                        label = { Text("Email аккаунта") },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val requestedAt = state.verifyRequestedAt
                    if (!requestedAt.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Последнее письмо запрошено: ${formatUtc(requestedAt)}",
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
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Отправить письмо ещё раз")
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
                        Text("Я подтвердил(а) почту")
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { app.backToLogin() },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Назад ко входу") }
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
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.tertiaryContainer,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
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
                color = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary,
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(44.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Укажите почту", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(8.dp))
            Text(
                "У аккаунта @${state.me?.login ?: ""} не указана почта. Добавьте её, чтобы получать уведомления и восстанавливать доступ.",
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
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Сохранить и отправить письмо")
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { app.logout() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Выйти из аккаунта")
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
            Text("Менеджер инстансов", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Официальный инстанс Kittee Plus подключён по умолчанию. Свои инстансы проверяются через GET /config.",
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
                title = { Text("Инстансы") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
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
                        Toast.makeText(context, "Инстанс: ${instance.name}", Toast.LENGTH_SHORT).show()
                    }
                },
                onRemove = if (instance.official) null else ({ app.removeInstance(instance.id) })
            )
        }
    }

    Spacer(Modifier.height(12.dp))
    val active = state.instances.firstOrNull { it.id == state.activeInstanceId }
    if (active != null) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Активный инстанс", style = MaterialTheme.typography.titleMedium)
                Text(active.url, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val cfg = state.config
                if (cfg != null) {
                    Text(
                        "service=${cfg.service} · api=${cfg.apiVersion} · ${cfg.apiBase}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Регистрация: ${if (cfg.registrationEnabled) "вкл" else "выкл"} · подтверждение почты: ${if (cfg.requireEmailVerification) "да" else "нет"} · KV: ${if (cfg.kvSupported) "да" else "нет"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val err = state.configError
                if (!err.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    InfoBanner("Конфиг не загружен: $err", isError = true)
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { app.refreshConfig() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Проверить конфиг")
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    FilledTonalButton(
        onClick = { showAdd = !showAdd; addError = null },
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (showAdd) "Скрыть форму" else "Добавить свой инстанс")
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
                    label = { Text("Название (необязательно)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newUrl,
                    onValueChange = { newUrl = it; addError = null },
                    label = { Text("URL инстанса (https://…)") },
                    singleLine = true,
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
                                    Toast.makeText(context, "Инстанс добавлен", Toast.LENGTH_SHORT).show()
                                }
                            }.onFailure { addError = it.userMessage() }
                        }
                    },
                    enabled = !adding && newUrl.trim().length > 8,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (adding) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Проверить и добавить")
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
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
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
                                "официальный",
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
                    Icon(Icons.Rounded.Delete, contentDescription = "Удалить инстанс")
                }
            }
        }
    }
}
