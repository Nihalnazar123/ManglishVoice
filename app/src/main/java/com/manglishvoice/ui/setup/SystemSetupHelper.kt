package com.manglishvoice.ui.setup

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import com.manglishvoice.domain.model.SetupStatus

/**
 * Helpers for checking real Android IME/permission state and launching system setup screens.
 * Matching logic is isolated in pure Kotlin functions for JVM unit testing.
 */
object SystemSetupHelper {

    fun isImeEnabledInList(enabledImeIds: List<String>, packageName: String): Boolean {
        val prefix = "$packageName/"
        return enabledImeIds.any { it.startsWith(prefix) }
    }

    fun isImeSelected(defaultInputMethod: String?, packageName: String): Boolean {
        if (defaultInputMethod.isNullOrBlank()) return false
        return defaultInputMethod.startsWith("$packageName/")
    }

    fun readSetupStatus(context: Context): SetupStatus {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val enabledIds = try {
            imm?.enabledInputMethodList?.map { it.id }.orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        }
        val defaultIme = try {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            )
        } catch (_: SecurityException) {
            null
        }
        val micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        return SetupStatus(
            isKeyboardEnabled = isImeEnabledInList(enabledIds, context.packageName),
            isKeyboardSelected = isImeSelected(defaultIme, context.packageName),
            isMicPermissionGranted = micGranted
        )
    }

    fun openInputMethodSettings(context: Context): Boolean {
        return startIntentSafely(context, Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
    }

    fun showInputMethodPicker(context: Context): Boolean {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            ?: return false
        return try {
            imm.showInputMethodPicker()
            true
        } catch (_: RuntimeException) {
            false
        }
    }

    fun openAppSettings(context: Context): Boolean {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        return startIntentSafely(context, intent)
    }

    private fun startIntentSafely(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
