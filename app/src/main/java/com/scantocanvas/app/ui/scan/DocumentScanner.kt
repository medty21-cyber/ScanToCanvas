package com.scantocanvas.app.ui.scan

import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.scantocanvas.app.domain.ScanLimits
import com.scantocanvas.app.ui.findActivity
import android.Manifest
import android.net.Uri

data class ScanFailure(val message: String, val openAppSettings: Boolean = false)

@Composable
fun rememberDocumentScanner(
    onPages: (List<Uri>) -> Unit,
    onFailure: (ScanFailure) -> Unit,
    onPreparing: (Boolean) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val scanLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        onPreparing(false)
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val pages = GmsDocumentScanningResult.fromActivityResultIntent(result.data)?.pages.orEmpty()
        val uris = pages.mapNotNull { it.imageUri }
        if (uris.isEmpty()) {
            onFailure(ScanFailure("The scanner did not return any pages."))
        } else {
            onPages(uris)
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val activity = context.findActivity()
        if (granted) {
            startScanner(activity, scanLauncher, onFailure, onPreparing)
        } else {
            val permanent = !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.CAMERA,
            )
            onFailure(
                ScanFailure(
                    message = if (permanent) {
                        "Camera access is blocked. Allow the camera for ScanToCanvas in system settings, then try again."
                    } else {
                        "The camera is needed to scan a document."
                    },
                    openAppSettings = permanent,
                ),
            )
        }
    }
    return remember(scanLauncher, permissionLauncher) {
        {
            val activity = context.findActivity()
            val granted = ContextCompat.checkSelfPermission(
                activity,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                startScanner(activity, scanLauncher, onFailure, onPreparing)
            } else {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
}

private fun startScanner(
    activity: Activity,
    launcher: ActivityResultLauncher<IntentSenderRequest>,
    onFailure: (ScanFailure) -> Unit,
    onPreparing: (Boolean) -> Unit,
) {
    val availability = GoogleApiAvailability.getInstance()
    val code = availability.isGooglePlayServicesAvailable(activity)
    if (code != ConnectionResult.SUCCESS) {
        if (availability.isUserResolvableError(code)) {
            availability.getErrorDialog(activity, code, 2404)?.show()
        }
        onFailure(
            ScanFailure(
                "This APK does not need to be on the Play Store, but the phone needs Google Play services for the document scanner.",
            ),
        )
        return
    }
    val options = GmsDocumentScannerOptions.Builder()
        .setGalleryImportAllowed(true)
        .setPageLimit(ScanLimits.MAX_PAGES)
        .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
        .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
        .build()
    onPreparing(true)
    GmsDocumentScanning.getClient(options)
        .getStartScanIntent(activity)
        .addOnSuccessListener { sender ->
            onPreparing(false)
            launcher.launch(IntentSenderRequest.Builder(sender).build())
        }
        .addOnFailureListener { error ->
            onPreparing(false)
            onFailure(ScanFailure(error.message ?: "Could not open the document scanner."))
        }
}
