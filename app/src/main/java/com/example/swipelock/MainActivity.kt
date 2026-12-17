package com.example.swipelock

import androidx.compose.ui.draw.clip
import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private var overlayOk by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Color.Black, surface = Color.Black)) {
                SettingsScreen(overlayOk) {
                    startActivity(
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        overlayOk = Settings.canDrawOverlays(this)
        LockService.sync(this)
    }
}

private val Panel = Color(0xFF111111)

@Composable
fun SettingsScreen(overlayOk: Boolean, openOverlay: () -> Unit) {
    val ctx = LocalContext.current
    var enabled by remember { mutableStateOf(Prefs.enabled(ctx)) }
    var threshold by remember { mutableFloatStateOf(Prefs.threshold(ctx)) }
    var duration by remember { mutableFloatStateOf(Prefs.duration(ctx)) }
    var clock by remember { mutableStateOf(Prefs.clock(ctx)) }
    var hint by remember { mutableStateOf(Prefs.hint(ctx)) }

    Column(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Swipe Lock", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        Text("Шторка разблокировки", color = Color(0xFF8A8A8A), fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))

        AnimatedVisibility(!overlayOk, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White)
                    .clickable { openOverlay() }.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Нужно разрешение", color = Color.Black, fontWeight = FontWeight.Bold)
                    Text("«Поверх других приложений». Нажмите, чтобы выдать.", color = Color(0xFF444444), fontSize = 13.sp)
                }
            }
        }

        ToggleCard("Включить шторку", enabled) {
            enabled = it; Prefs.setEnabled(ctx, it); LockService.sync(ctx)
        }

        AnimatedVisibility(
            enabled,
            enter = fadeIn(tween(300)) + expandVertically(tween(300)),
            exit = fadeOut(tween(200)) + shrinkVertically(tween(200))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SliderCard("Чувствительность свайпа", "${(threshold * 100).toInt()}% экрана",
                    threshold, 0.1f..0.6f) { threshold = it; Prefs.setThreshold(ctx, it) }
                SliderCard("Скорость анимации", "${duration.toInt()} мс",
                    duration, 120f..700f) { duration = it; Prefs.setDuration(ctx, it) }
                ToggleCard("Показывать часы", clock) { clock = it; Prefs.setClock(ctx, it) }
                ToggleCard("Показывать подсказку", hint) { hint = it; Prefs.setHint(ctx, it) }
            }
        }

        Text(
            "Если стоит PIN или отпечаток, после свайпа появится обычный запрос. " +
                "В настройках батареи отключите оптимизацию для приложения.",
            color = Color(0xFF6A6A6A), fontSize = 12.sp
        )
    }
}

@Composable
private fun ToggleCard(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val border by animateColorAsState(if (checked) Color.White else Color(0xFF2A2A2A), tween(250), label = "b")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel)
            .border(BorderStroke(1.dp, border), RoundedCornerShape(20.dp))
            .clickable { onChange(!checked) }.padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White, fontSize = 17.sp, modifier = Modifier.weight(1f))
        Switch(
            checked, onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black, checkedTrackColor = Color.White, checkedBorderColor = Color.White,
                uncheckedThumbColor = Color(0xFF8A8A8A), uncheckedTrackColor = Color.Black,
                uncheckedBorderColor = Color(0xFF5A5A5A)
            )
        )
    }
}

@Composable
private fun SliderCard(
    title: String, value: String, v: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel)
            .border(BorderStroke(1.dp, Color(0xFF2A2A2A)), RoundedCornerShape(20.dp)).padding(20.dp)
    ) {
        Row {
            Text(title, color = Color.White, fontSize = 17.sp, modifier = Modifier.weight(1f))
            Text(value, color = Color(0xFF8A8A8A), fontSize = 15.sp)
        }
        Slider(
            v, onChange, valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0xFF333333)
            )
        )
    }
}
