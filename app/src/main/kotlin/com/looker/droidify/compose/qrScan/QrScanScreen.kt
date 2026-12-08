package com.looker.droidify.compose.qrScan

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.looker.droidify.R
import com.looker.droidify.compose.components.BackButton
import com.looker.droidify.compose.theme.AccentBarHeight
import com.looker.droidify.compose.theme.accentTopAppBarColors
import com.looker.droidify.utility.common.extension.openAppInfo
import com.looker.droidify.utility.common.scannedCodeIntent
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

/**
 * Adds a project or a repository from its QR code: one a browser makes for the page being read, the
 * one Omnify's site shows, or an F-Droid repository's. What the code names is handed to [onScanned] as
 * the intent a shared link would have been, so it lands where that would, through the same
 * confirmation. A code naming nothing Omnify can add says so, and the camera keeps reading.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrScanScreen(
    onBackClick: () -> Unit,
    onScanned: (Intent) -> Unit,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var granted by remember { mutableStateOf(context.hasCameraPermission()) }
    // Counted rather than flagged: each refusal has to redraw the screen, Android's answer to whether it
    // still asks having changed with it.
    var refusals by rememberSaveable { mutableIntStateOf(0) }
    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        granted = allowed
        if (!allowed) refusals++
    }
    LaunchedEffect(Unit) {
        if (!granted) askCamera.launch(Manifest.permission.CAMERA)
    }
    // Back from the app's settings, where the camera may just have been allowed.
    LifecycleResumeEffect(Unit) {
        granted = context.hasCameraPermission()
        onPauseOrDispose {}
    }

    val haptics = LocalHapticFeedback.current
    var handed by remember { mutableStateOf(false) }
    // The last code read that names nothing to add: the same one, still in front of the camera, isn't
    // reported again on every frame.
    var rejected by remember { mutableStateOf<String?>(null) }
    var showRejected by remember { mutableStateOf(false) }
    LaunchedEffect(rejected) {
        if (rejected == null) return@LaunchedEffect
        showRejected = true
        delay(REJECTED_SHOWN_MS)
        showRejected = false
    }

    Scaffold(
        containerColor = if (granted) Color.Black else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = accentTopAppBarColors(),
                expandedHeight = AccentBarHeight,
                title = { Text(stringResource(R.string.scan_qr)) },
                navigationIcon = { BackButton(onBackClick) },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (granted) {
                QrViewfinder(
                    onCode = { code ->
                        if (!handed && code != rejected) {
                            val target = scannedCodeIntent(code)
                            if (target != null) {
                                handed = true
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                onScanned(target)
                            } else {
                                rejected = code
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                // The frame above and the texts below, side by side rather than laid over one another: on
                // a large font the texts grow tall, and the frame shrinks to the room left it.
                Column(modifier = Modifier.fillMaxSize()) {
                    // Where to hold the code: the whole picture is read, this only shows where to aim.
                    BoxWithConstraints(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(minOf(maxWidth * VIEWFINDER_WIDTH, maxHeight))
                                .border(3.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(28.dp)),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
                    ) {
                        // Where such a code comes from, for whoever has the project open on a computer.
                        Text(
                            text = stringResource(R.string.scan_qr_tip),
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                        Text(
                            text = stringResource(if (showRejected) R.string.scan_qr_unknown else R.string.scan_qr_hint),
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                        )
                    }
                }
            } else {
                // Once refused for good, Android no longer asks: only the app's settings can allow it.
                val askedForGood = refusals > 0 && activity?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == false
                CameraNeeded(
                    openSettings = askedForGood,
                    onAllow = {
                        if (askedForGood) {
                            context.openAppInfo(context.packageName)
                        } else {
                            askCamera.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}

/** The back camera's picture, with every frame of it read for a QR code handed to [onCode]. */
@Composable
private fun QrViewfinder(onCode: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnCode by rememberUpdatedState(onCode)
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    LaunchedEffect(lifecycleOwner) {
        val provider = ProcessCameraProvider.awaitInstance(context)
        val preview = Preview.Builder().build().apply {
            setSurfaceProvider { request -> surfaceRequest = request }
        }
        val reading = Executors.newSingleThreadExecutor()
        val main = ContextCompat.getMainExecutor(context)
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            // Enough to read a small code from arm's length without making every frame slow to read.
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(1280, 720),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                        ),
                    )
                    .build(),
            )
            .build()
            .apply {
                setAnalyzer(reading, QrCodeAnalyzer { code -> main.execute { currentOnCode(code) } })
            }
        // A tablet may only have a camera on its front.
        val camera = if (runCatching { provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false)) {
            CameraSelector.DEFAULT_BACK_CAMERA
        } else {
            CameraSelector.DEFAULT_FRONT_CAMERA
        }
        try {
            provider.bindToLifecycle(lifecycleOwner, camera, preview, analysis)
            awaitCancellation()
        } finally {
            provider.unbind(preview, analysis)
            analysis.clearAnalyzer()
            reading.shutdown()
        }
    }
    surfaceRequest?.let { request -> CameraXViewfinder(surfaceRequest = request, modifier = modifier) }
}

/** Why the camera is asked for, with the button that asks again or, once refused for good, opens the
 *  app's settings ([openSettings]). */
@Composable
private fun CameraNeeded(openSettings: Boolean, onAllow: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier.padding(32.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_tabler_qrcode),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp),
        )
        Text(
            text = stringResource(R.string.scan_qr_camera_needed),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onAllow) {
            Text(stringResource(if (openSettings) R.string.scan_qr_open_settings else R.string.scan_qr_allow))
        }
    }
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

/** How much of the room's width the aiming frame takes, at most. */
private const val VIEWFINDER_WIDTH = 0.7f

/** How long "this code names nothing to add" stays up. */
private const val REJECTED_SHOWN_MS = 3_000L
