package com.avitrisphare.whiteboard.presentation.common

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object TopToast {
    const val LENGTH_SHORT: Int = 0
    const val LENGTH_LONG: Int = 1

    private val _currentToast = MutableStateFlow<String?>(null)
    val currentToast = _currentToast.asStateFlow()

    private val _darkThemeOverride = MutableStateFlow<Boolean?>(null)
    val darkThemeOverride = _darkThemeOverride.asStateFlow()

    fun setDarkThemeOverride(isDark: Boolean?) {
        _darkThemeOverride.value = isDark
    }

    private val mainHandler: Handler? = try {
        Looper.getMainLooper()?.let { Handler(it) }
    } catch (_: Throwable) {
        null
    }
    private var dismissRunnable: Runnable? = null

    private fun runOnMain(block: () -> Unit) {
        val handler = mainHandler
        if (handler != null) handler.post(block) else block()
    }

    @JvmStatic
    fun show(context: Context, message: CharSequence, duration: Int = LENGTH_SHORT) {
        val text = message.toString()
        if (text.isBlank()) return

        runOnMain {
            val handler = mainHandler
            dismissRunnable?.let { handler?.removeCallbacks(it) }
            _currentToast.value = text
            val timeout = if (duration == LENGTH_LONG) 3500L else 2200L
            val runnable = Runnable {
                if (_currentToast.value == text) {
                    _currentToast.value = null
                }
            }
            dismissRunnable = runnable
            handler?.postDelayed(runnable, timeout)
        }
    }

    @JvmStatic
    fun makeText(context: Context, text: CharSequence, duration: Int = LENGTH_SHORT): TopToastAction {
        return TopToastAction(context, text, duration)
    }

    @JvmStatic
    fun dismiss() {
        runOnMain {
            dismissRunnable?.let { mainHandler?.removeCallbacks(it) }
            _currentToast.value = null
        }
    }

    class TopToastAction(
        private val context: Context,
        private val text: CharSequence,
        private val duration: Int
    ) {
        fun show() {
            TopToast.show(context, text, duration)
        }
    }
}

fun Context.showTopToast(message: CharSequence, duration: Int = TopToast.LENGTH_SHORT) {
    TopToast.show(this, message, duration)
}

@Composable
fun TopToastHost(
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = false
) {
    val topToastText by TopToast.currentToast.collectAsState()
    val darkThemeOverride by TopToast.darkThemeOverride.collectAsState()
    val useDark = darkThemeOverride ?: isDarkTheme

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(99999f),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = topToastText != null,
            enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(150)) +
                    slideInVertically(
                        initialOffsetY = { -it },
                        animationSpec = androidx.compose.animation.core.tween(200)
                    ),
            exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(150)) +
                    slideOutVertically(
                        targetOffsetY = { -it },
                        animationSpec = androidx.compose.animation.core.tween(200)
                    ),
            modifier = Modifier.padding(top = 24.dp)
        ) {
            topToastText?.let { text ->
                val bgColor = if (useDark) {
                    Color(0xFF1E293B).copy(alpha = 0.96f)
                } else {
                    Color(0xFFF8F9FA).copy(alpha = 0.97f)
                }
                val borderColor = if (useDark) {
                    Color(0xFF334155)
                } else {
                    Color(0xFFE2E8F0)
                }
                val textColor = if (useDark) {
                    Color(0xFFF1F5F9)
                } else {
                    Color(0xFF1E293B)
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = bgColor,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.clickable { TopToast.dismiss() }
                ) {
                    Text(
                        text = text,
                        color = textColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}
