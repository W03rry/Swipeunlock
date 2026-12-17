package com.example.swipelock

import android.app.KeyguardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class LockSwipeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView)
            .hide(WindowInsetsCompat.Type.systemBars())
        setContent {
            BackHandler { }
            LockScreen(onDismiss = ::dismiss)
        }
    }

    private fun dismiss(onCancel: () -> Unit) {
        val km = getSystemService(KeyguardManager::class.java)
        km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() { finish() }
            override fun onDismissCancelled() { onCancel() }
            override fun onDismissError() { finish() }
        })
    }
}

@Composable
fun LockScreen(onDismiss: (onCancel: () -> Unit) -> Unit) {
    val ctx: Context = LocalContext.current
    val duration = Prefs.duration(ctx).toInt()
    val threshold = Prefs.threshold(ctx)
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val bounce = spring<Float>(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val h = with(LocalDensity.current) { maxHeight.toPx() }
        val progress = (-offset.value / h).coerceIn(0f, 1f)

        Box(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(0, offset.value.roundToInt()) }
                .graphicsLayer { alpha = 1f - progress * 0.5f }
                .background(Brush.verticalGradient(listOf(Color(0xFF1C1C1E), Color.Black)))
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { d ->
                        scope.launch { offset.snapTo((offset.value + d).coerceIn(-h, 0f)) }
                    },
                    onDragStopped = { v ->
                        val p = -offset.value / h
                        if (p > threshold || v < -2500f) {
                            offset.animateTo(-h, tween(duration, easing = FastOutSlowInEasing))
                            onDismiss { scope.launch { offset.animateTo(0f, bounce) } }
                        } else {
                            offset.animateTo(0f, bounce)
                        }
                    }
                )
        ) {
            LockContent(ctx)
        }
    }
}

@Composable
private fun LockContent(ctx: Context) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000) } }

    val pulse by rememberInfiniteTransition(label = "p").animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (Prefs.clock(ctx)) {
            Spacer(Modifier.height(72.dp))
            Text(
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(now),
                color = Color.White, fontSize = 88.sp, fontWeight = FontWeight.Light
            )
            Text(
                SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now),
                color = Color(0xFF9A9A9A), fontSize = 18.sp
            )
        }
        Spacer(Modifier.weight(1f))
        if (Prefs.hint(ctx)) {
            Canvas(
                Modifier.size(28.dp, 16.dp).graphicsLayer {
                    translationY = -pulse * 14.dp.toPx()
                    alpha = 0.4f + 0.6f * (1f - pulse)
                }
            ) {
                val w = 4.dp.toPx()
                drawLine(Color.White, Offset(0f, size.height), Offset(size.width / 2, 0f), w, StrokeCap.Round)
                drawLine(Color.White, Offset(size.width / 2, 0f), Offset(size.width, size.height), w, StrokeCap.Round)
            }
            Spacer(Modifier.height(8.dp))
            Text("Проведите вверх", color = Color(0xFFBBBBBB), fontSize = 14.sp)
            Spacer(Modifier.height(20.dp))
        }
        Box(Modifier.size(120.dp, 5.dp).clip(RoundedCornerShape(50)).background(Color.White))
    }
}
