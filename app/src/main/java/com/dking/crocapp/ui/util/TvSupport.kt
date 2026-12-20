package com.dking.crocapp.ui.util

import android.app.UiModeManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dking.crocapp.R
import kotlinx.coroutines.launch

val LocalIsTvDevice = staticCompositionLocalOf<Boolean?> { null }
val LocalHasCamera = staticCompositionLocalOf<Boolean?> { null }

/**
 * Returns true when running on an Android TV / Leanback device without a primary touchscreen.
 */
fun isTvDevice(context: Context): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    if (uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) {
        return true
    }
    val packageManager = context.packageManager
    return packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) &&
        !packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
}

/**
 * Returns true when the device reports at least one camera hardware feature.
 */
fun hasCameraHardware(context: Context): Boolean {
    return context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
}

@Composable
fun rememberIsTvDevice(): Boolean {
    LocalIsTvDevice.current?.let { return it }
    val context = LocalContext.current
    return remember(context) { isTvDevice(context) }
}

@Composable
fun rememberHasCamera(): Boolean {
    LocalHasCamera.current?.let { return it }
    val context = LocalContext.current
    return remember(context) { hasCameraHardware(context) }
}

/**
 * Returns true when the device has a non-stub system document picker (DocumentsUI) for
 * [Intent.ACTION_OPEN_DOCUMENT] or [Intent.ACTION_OPEN_DOCUMENT_TREE].
 * Android TV ROMs often ship `com.android.tv.frameworkpackagestubs` which resolves the intent
 * only to display a "No application to handle this action" toast.
 */
fun hasRealDocumentPicker(context: Context, isTree: Boolean): Boolean {
    val intent = if (isTree) {
        Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
    } else {
        Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
    }
    val matches = context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
    if (matches.isEmpty()) {
        // On phones/tablets, prefer trying the system picker rather than showing the TV file manager fallback.
        return !isTvDevice(context)
    }
    return matches.any { info ->
        val activityInfo = info.activityInfo ?: return@any false
        val pkg = activityInfo.packageName.orEmpty()
        activityInfo.exported &&
            pkg.isNotBlank() &&
            pkg != "android" &&
            pkg != "com.android.tv.frameworkpackagestubs" &&
            !pkg.contains("stub", ignoreCase = true)
    }
}

/**
 * Launches a system file/folder picker safely, showing a toast instead of crashing if the device
 * (such as some Android TV ROMs) does not ship a DocumentsUI handler.
 */
inline fun safeLaunchPicker(
    context: Context,
    @StringRes fallbackMessageRes: Int = R.string.picker_unavailable_toast,
    launchBlock: () -> Unit
) {
    try {
        launchBlock()
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, fallbackMessageRes, Toast.LENGTH_LONG).show()
    } catch (_: SecurityException) {
        Toast.makeText(context, fallbackMessageRes, Toast.LENGTH_LONG).show()
    }
}

/**
 * Draws a high-contrast focus ring and subtle scale when an element has D-pad or keyboard focus.
 * In pure touch mode on phones, the ring stays hidden so touch interactions remain unchanged.
 */
fun Modifier.tvFocusOutline(
    shape: Shape? = null,
    borderWidth: Dp = 3.dp,
    focusedScale: Float = 1.03f,
    focusColor: Color? = null
): Modifier = composed {
    val isTv = rememberIsTvDevice()
    val inputModeManager = LocalInputModeManager.current
    if (!isTv && inputModeManager.inputMode != InputMode.Keyboard) {
        return@composed this
    }

    var isFocused by remember { mutableStateOf(false) }

    val showFocus = isFocused && (isTv || inputModeManager.inputMode == InputMode.Keyboard)
    val resolvedShape = shape ?: MaterialTheme.shapes.large
    val resolvedColor = focusColor ?: MaterialTheme.colorScheme.primary

    val scale by animateFloatAsState(
        targetValue = if (showFocus) focusedScale else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "tvFocusScale"
    )

    this
        .onFocusChanged { isFocused = it.isFocused }
        .graphicsLayer {
            if (scale != 1f) {
                scaleX = scale
                scaleY = scale
            }
        }
        .then(
            if (showFocus) {
                Modifier.border(
                    width = borderWidth,
                    color = resolvedColor,
                    shape = resolvedShape
                )
            } else {
                Modifier
            }
        )
}

/**
 * Makes read-only info cards/rows reachable and highlighted via D-pad on TV only.
 * On phones and tablets this is a complete no-op.
 */
fun Modifier.tvFocusableInfo(
    shape: Shape? = null,
    focusedScale: Float = 1.01f
): Modifier = composed {
    if (!rememberIsTvDevice()) return@composed this
    this
        .tvFocusOutline(shape = shape, focusedScale = focusedScale)
        .focusable()
}

/**
 * Makes a scrollable stage reachable via D-pad on Android TV so Up/Down scrolls smoothly
 * through tall non-interactive cards before releasing focus at the top/bottom edges.
 * No-op on phones and tablets.
 */
fun Modifier.tvDpadScrollable(
    scrollState: ScrollState,
    shape: Shape? = null,
    stepPx: Float = 240f
): Modifier = composed {
    if (!rememberIsTvDevice()) return@composed this
    val scope = rememberCoroutineScope()
    this
        .tvFocusOutline(shape = shape, focusedScale = 1.0f)
        .onKeyEvent { keyEvent ->
            if (keyEvent.type != KeyEventType.KeyDown) return@onKeyEvent false
            when (keyEvent.key) {
                Key.DirectionDown -> {
                    if (scrollState.value < scrollState.maxValue) {
                        scope.launch { scrollState.animateScrollBy(stepPx) }
                        true
                    } else {
                        false
                    }
                }
                Key.DirectionUp -> {
                    if (scrollState.value > 0) {
                        scope.launch { scrollState.animateScrollBy(-stepPx) }
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
        .focusable()
}
