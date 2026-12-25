/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import java.io.File
import ru.kittee.plus.ui.i18n.AppLocale
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

/**
 * Глобальный обработчик необработанных исключений.
 *
 * При сбое сохраняет подробный отчёт (версия приложения, устройство, Android, поток и
 * стектрейс) в `filesDir/crashes/`, хранит последние [MAX_REPORTS] отчётов и открывает
 * экран [CrashActivity] с кнопками «Перезапустить», «Отправить отчёт» и «Скопировать».
 * Защищён от бесконечного цикла перезапуска через файл-маркер.
 */
object CrashLogger {
    private const val CRASH_DIR = "crashes"
    private const val REPORT_PREFIX = "crash_"
    private const val HANDLING_MARKER = ".handling_crash"
    private const val MAX_REPORTS = 10

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val handled = runCatching { handleCrash(appContext, thread, throwable) }.getOrDefault(false)
            if (!handled) {
                previous?.uncaughtException(thread, throwable)
            }
        }
    }

    /** Вызывается с экрана сбоя после успешного показа UI, чтобы разрешить будущие перехваты. */
    fun clearMarker(context: Context) {
        runCatching { markerFile(context).delete() }
    }

    /** Последний сохранённый отчёт (нужен, если CrashActivity открыли без extra). */
    fun latestCrash(context: Context): File? =
        crashDir(context).listFiles { f -> f.name.startsWith(REPORT_PREFIX) && f.isFile }
            ?.maxByOrNull { it.lastModified() }

    private fun crashDir(context: Context) = File(context.filesDir, CRASH_DIR).apply { mkdirs() }

    private fun markerFile(context: Context) = File(crashDir(context), HANDLING_MARKER)

    private fun handleCrash(context: Context, thread: Thread, throwable: Throwable): Boolean {
        val dir = crashDir(context)
        val marker = File(dir, HANDLING_MARKER)
        // Если CrashActivity уже открыт и снова падает — не зацикливаемся, отдаём системе.
        if (marker.exists()) {
            marker.delete()
            return false
        }

        val now = System.currentTimeMillis()
        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date(now))
        val reportFile = File(dir, "$REPORT_PREFIX$stamp.txt")
        val report = buildReport(context, thread, throwable, now)
        runCatching { reportFile.writeText(report) }
        runCatching {
            dir.listFiles { f -> f.name.startsWith(REPORT_PREFIX) && f.isFile }
                ?.sortedByDescending { it.lastModified() }
                ?.drop(MAX_REPORTS)
                ?.forEach { it.delete() }
        }
        runCatching { marker.writeText(reportFile.absolutePath) }

        val intent = Intent(context, CrashActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            putExtra(CrashActivity.EXTRA_REPORT_PATH, reportFile.absolutePath)
            putExtra(
                CrashActivity.EXTRA_SUMMARY,
                "${throwable.javaClass.simpleName}: ${throwable.message.orEmpty()}".take(400)
            )
        }
        val launched = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            marker.delete()
            return false
        }

        // Даём системе время принять запуск CrashActivity, затем завершаем упавший процесс.
        runCatching { Thread.sleep(400) }
        Process.killProcess(Process.myPid())
        exitProcess(10)
    }

    private fun buildReport(
        context: Context,
        thread: Thread,
        throwable: Throwable,
        timestamp: Long
    ): String {
        val stack = StringWriter().also { writer ->
            throwable.printStackTrace(PrintWriter(writer))
        }.toString()
        val time = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
        return buildString {
            appendLine(AppLocale.get(R.string.crash_report_title))
            appendLine(AppLocale.get(R.string.crash_report_time, time))
            appendLine(AppLocale.get(R.string.crash_report_app, appVersion(context)))
            appendLine(AppLocale.get(R.string.crash_report_package, context.packageName))
            appendLine(AppLocale.get(R.string.crash_report_device, "${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})"))
            appendLine(AppLocale.get(R.string.crash_report_android, "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"))
            appendLine(AppLocale.get(R.string.crash_report_thread, thread.name))
            appendLine()
            appendLine(stack)
        }
    }

    private fun appVersion(context: Context): String = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        "${info.versionName ?: "?"} (${info.longVersionCode})"
    }.getOrDefault(AppLocale.get(R.string.crash_version_unknown))
}
