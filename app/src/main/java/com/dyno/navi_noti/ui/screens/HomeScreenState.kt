package com.dyno.navi_noti.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map

/// Trạng thái phụ trợ của màn hình chính (bản lề máy gập, tình trạng listener)

/// Listener cần vài giây để hệ thống bind sau khi app khởi động; chỉ báo "bị tắt" khi kéo dài
@Composable
internal fun rememberListenerStalled(isGranted: Boolean, isConnected: Boolean): Boolean {
    var stalled by remember { mutableStateOf(false) }
    LaunchedEffect(isGranted, isConnected) {
        stalled = false
        if (isGranted && !isConnected) {
            delay(LISTENER_STALL_GRACE_MS)
            stalled = true
        }
    }
    return stalled
}

private const val LISTENER_STALL_GRACE_MS = 4_000L

/// Độ rộng bản lề dọc của máy gập, để hai cột không bị chia cắt bởi nếp gập
@Composable
internal fun rememberVerticalHingeWidth(context: Context): Dp? {
    val density = LocalDensity.current
    val activity = context.findActivity()
    val hingeWidth by produceState<Dp?>(null, activity, density) {
        if (activity == null) return@produceState
        activity.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .map { layoutInfo ->
                    layoutInfo.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull { feature ->
                            feature.orientation == FoldingFeature.Orientation.VERTICAL &&
                                (feature.isSeparating ||
                                    feature.occlusionType == FoldingFeature.OcclusionType.FULL)
                        }
                        ?.bounds
                        ?.width()
                        ?.let { with(density) { it.toDp() } }
                }
                .collect { value = it }
        }
    }
    return hingeWidth
}

private tailrec fun Context.findActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
