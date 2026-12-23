package com.uwu.animex.ui.onboarding

import android.Manifest
import android.content.Context
import android.os.Build
import android.content.pm.PackageManager

/** Returns whether the user still needs to grant notification permission. */
fun needsNotificationSetup(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
