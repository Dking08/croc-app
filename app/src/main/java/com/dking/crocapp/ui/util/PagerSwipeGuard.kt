package com.dking.crocapp.ui.util

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity

/**
 * Callback provided by the root pager host to temporarily lock parent [HorizontalPager] swipes
 * while a touch interaction is active inside a horizontally scrollable child strip.
 */
val LocalPagerSwipeLock = compositionLocalOf<(Any, Boolean) -> Unit> { { _, _ -> } }

private val ConsumeHorizontalOverscrollConnection = object : NestedScrollConnection {
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset = Offset(x = available.x, y = 0f)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        Velocity(x = available.x, y = 0f)
}

/**
 * Prevents horizontal drags, overscroll, and flings inside horizontal strips from leaking
 * into a parent [HorizontalPager] and switching tabs accidentally.
 */
fun Modifier.preventParentPagerSwipe(): Modifier = composed {
    val onLockChange by rememberUpdatedState(LocalPagerSwipeLock.current)
    val lockKey = remember { Any() }

    DisposableEffect(lockKey) {
        onDispose { onLockChange(lockKey, false) }
    }

    this
        .nestedScroll(ConsumeHorizontalOverscrollConnection)
        .pointerInput(lockKey) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                onLockChange(lockKey, true)
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.none { it.pressed }) break
                    }
                } finally {
                    onLockChange(lockKey, false)
                }
            }
        }
}
