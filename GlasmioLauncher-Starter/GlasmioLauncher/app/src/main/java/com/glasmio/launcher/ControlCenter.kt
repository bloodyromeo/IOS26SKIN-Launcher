package com.glasmio.launcher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val GlassPanel = Color(0xD92A2D38)
private val Accent = Color(0xFFB9C6E8)

@Composable
fun ControlCenter(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
    var volume by remember {
        mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat())
    }
    var brightness by remember {
        mutableFloatStateOf(
            runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
            }.getOrDefault(0.5f)
        )
    }
    var torchOn by remember { mutableStateOf(false) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) torchOn = toggleTorch(context, torchOn)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD9101118))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Control Center", color = Color.White, style = MaterialTheme.typography.headlineSmall)
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile("Wi-Fi", Icons.Rounded.Wifi, Modifier.weight(1f)) {
                openPanel(context, Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            }
            QuickTile("Bluetooth", Icons.Rounded.Bluetooth, Modifier.weight(1f)) {
                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile("Airplane", Icons.Rounded.Flight, Modifier.weight(1f)) {
                context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            QuickTile("Flashlight", Icons.Rounded.FlashlightOn, Modifier.weight(1f), active = torchOn) {
                if (context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    torchOn = toggleTorch(context, torchOn)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        ControlCard(title = "Display brightness", icon = Icons.Rounded.Brightness6) {
            Slider(
                value = brightness.coerceIn(0f, 1f),
                onValueChange = { brightness = it },
                onValueChangeFinished = {
                    if (Settings.System.canWrite(context)) {
                        runCatching {
                            Settings.System.putInt(
                                context.contentResolver,
                                Settings.System.SCREEN_BRIGHTNESS,
                                (brightness * 255).toInt().coerceIn(1, 255)
                            )
                        }
                    } else {
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                                .setData(Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Accent)
            )
        }

        Spacer(Modifier.height(12.dp))
        ControlCard(title = "Media volume", icon = Icons.Rounded.VolumeUp) {
            Slider(
                value = volume.coerceIn(0f, maxVolume.toFloat()),
                onValueChange = { volume = it },
                onValueChangeFinished = {
                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume.toInt(), 0)
                },
                valueRange = 0f..maxVolume.toFloat(),
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Accent)
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile("Sound", Icons.Rounded.VolumeUp, Modifier.weight(1f)) {
                context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            QuickTile("Settings", Icons.Rounded.Settings, Modifier.weight(1f)) {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }

        Spacer(Modifier.weight(1f))
        Text(
            "Some controls open Android settings because Android restricts direct access to protected system toggles.",
            color = Color.White.copy(alpha = 0.55f),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun QuickTile(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(88.dp),
        shape = RoundedCornerShape(24.dp),
        color = if (active) Accent.copy(alpha = 0.28f) else GlassPanel,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = null, tint = if (active) Accent else Color.White)
            Text(title, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun ControlCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GlassPanel,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = Accent)
                Spacer(Modifier.width(10.dp))
                Text(title, color = Color.White, style = MaterialTheme.typography.titleSmall)
            }
            content()
        }
    }
}

private fun openPanel(context: Context, action: String) {
    runCatching {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private fun toggleTorch(context: Context, current: Boolean): Boolean {
    return runCatching {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id)
                .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return current
        manager.setTorchMode(cameraId, !current)
        !current
    }.getOrDefault(current)
}
