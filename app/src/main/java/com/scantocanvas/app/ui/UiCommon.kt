package com.scantocanvas.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scantocanvas.app.domain.AuthException
import com.scantocanvas.app.domain.UserFacingException

fun Context.findActivity(): Activity {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    error("ScanToCanvas is not attached to an activity.")
}

fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
    )
    startActivity(intent)
}

@Composable
inline fun <reified VM : ViewModel> activityViewModel(): VM {
    val activity = LocalContext.current.findActivity() as ComponentActivity
    return viewModel(viewModelStoreOwner = activity)
}

data class Banner(
    val text: String,
    val needsSettings: Boolean = false,
    val openAppSettings: Boolean = false,
)

fun Throwable.toBanner(): Banner = when (this) {
    is AuthException -> Banner(message ?: "Canvas rejected the token.", needsSettings = true)
    is UserFacingException -> Banner(message ?: "Something went wrong.")
    else -> Banner("Something went wrong. Please try again.")
}
