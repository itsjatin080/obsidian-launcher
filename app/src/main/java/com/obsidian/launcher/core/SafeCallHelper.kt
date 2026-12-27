package com.obsidian.launcher.core

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat

sealed class CallLaunchResult {
    data object PlacedDirectCall : CallLaunchResult()
    data object OpenedDialerFallback : CallLaunchResult()
    data class Failed(val reason: String) : CallLaunchResult()
}

object SafeCallHelper {

    fun placeCallSafely(context: Context, rawNumber: String): CallLaunchResult {
        val clean = rawNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (clean.isBlank()) {
            return CallLaunchResult.Failed("Invalid phone number")
        }

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val uri = Uri.parse("tel:$clean")

        if (hasCallPermission) {
            val directIntent = Intent(Intent.ACTION_CALL, uri).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(directIntent)
                return CallLaunchResult.PlacedDirectCall
            } catch (_: SecurityException) {
                // Fall through safely to dialer
            } catch (_: ActivityNotFoundException) {
                return CallLaunchResult.Failed("No phone app available")
            } catch (_: Exception) {
                // Fall through safely to dialer
            }
        }

        // Safe zero-permission fallback
        val dialIntent = Intent(Intent.ACTION_DIAL, uri).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(dialIntent)
            CallLaunchResult.OpenedDialerFallback
        } catch (_: ActivityNotFoundException) {
            CallLaunchResult.Failed("No dialer app installed")
        } catch (_: Exception) {
            CallLaunchResult.Failed("Unable to open dialer")
        }
    }
}
