package com.bestestimes.voxnote

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        permLauncher.launch(perms.toTypedArray())

        setContent {
            VoxNoteApp()
        }
    }
}

@Composable
fun VoxNoteApp() {
    val context = LocalContext.current
    var theme by remember { mutableStateOf(DeviceTheme.S26_ULTRA) }
    var bitrate by remember { mutableFloatStateOf(192f) }
    var autoGain by remember { mutableStateOf(true) }
    var noiseCut by remember { mutableStateOf(true) }
    var micSource by remember { mutableStateOf(MicSource.BUILTIN) }
    var profile by remember { mutableStateOf(VoiceProfile.BROADCAST) }
    var vuStyle by remember { mutableStateOf(VuMeterStyle.ANALOG) }
    var isRec by remember { mutableStateOf(RecordingForegroundService.isRecording) }
    var level by remember { mutableFloatStateOf(0.1f) }
    var notes by remember { mutableStateOf(loadNotes(context.filesDir)) }

    val accent = Color(theme.accentHex)

    LaunchedEffect(Unit) {
        while (true) {
            isRec = RecordingForegroundService.isRecording
            val amp = try {
                RecordingForegroundService.activeRecorder?.maxAmplitude ?: 0
            } catch (_: Exception) { 0 }
            val norm = (amp / 32767f).coerceIn(0f, 1f)
            level = level * 0.72f + norm * 0.28f
            delay(50)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0C10))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with #Bestestimes branding
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("VoxNote Pro", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "#Bestestimes",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(accent.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text("Tuned for ${theme.label}", color = Color.Gray, fontSize = 12.sp)
            }
            TextButton(onClick = {
                theme = if (theme == DeviceTheme.S26_ULTRA) DeviceTheme.PIXEL_10_XL else DeviceTheme.S26_ULTRA
            }) {
                Text(if (theme == DeviceTheme.S26_ULTRA) "Switch Pixel" else "Switch S26", color = accent)
            }
        }

        // VU Meter selector & Canvas
        Surface(color = Color(0xFF141821), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VuMeterStyle.entries.forEach { style ->
                        val active = style == vuStyle
                        Text(
                            style.label,
                            color = if (active) accent else Color.LightGray,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .background(if (active) accent.copy(0.18f) else Color.White.copy(0.06f), RoundedCornerShape(10.dp))
                                .clickable { vuStyle = style }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
                VuMeterCanvas(vuStyle, level, accent, isRec)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(Color(0xFFDC2626), CircleShape)
                            .clickable {
                                if (isRec) {
                                    RecordingForegroundService.stop(context)
                                    notes = loadNotes(context.filesDir)
                                } else {
                                    RecordingForegroundService.start(
                                        context,
                                        RecordingConfig(bitrate.toInt(), autoGain, noiseCut, micSource, profile, "Bestestimes Note")
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .size(if (isRec) 22.dp else 26.dp)
                                .background(Color.White, if (isRec) RoundedCornerShape(5.dp) else CircleShape)
                        )
                    }
                }
            }
        }

        // Bitrate slider (46-328 kbps)
        Surface(color = Color(0xFF141821), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Audio Bitrate", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("${bitrate.toInt()} kbps", color = accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Slider(value = bitrate, onValueChange = { bitrate = it }, valueRange = 46f..328f)
            }
        }

        // Toggles: Auto Gain & Noise Cut
        Surface(color = Color(0xFF141821), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto Voice Leveling", color = Color.White, fontSize = 14.sp)
                    Switch(checked = autoGain, onCheckedChange = { autoGain = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Background Noise Cut", color = Color.White, fontSize = 14.sp)
                    Switch(checked = noiseCut, onCheckedChange = { noiseCut = it })
                }
            }
        }

        // Mic source
        Surface(color = Color(0xFF141821), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Microphone Input", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MicSource.entries.forEach { src ->
                        val active = src == micSource
                        Text(
                            src.label,
                            color = if (active) accent else Color.LightGray,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .weight(1f)
                                .background(if (active) accent.copy(0.2f) else Color.White.copy(0.06f), RoundedCornerShape(10.dp))
                                .clickable { micSource = src }
                                .padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Quick Schedule button (+1 min test)
        Surface(color = Color(0xFF141821), shape = RoundedCornerShape(20.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Schedule Recording", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Exact AlarmManager wake-up", color = Color.Gray, fontSize = 11.sp)
                }
                Button(onClick = {
                    ScheduledRecordingReceiver.schedule(
                        context,
                        System.currentTimeMillis() + 60_000L,
                        bitrate.toInt(),
                        "Scheduled #Bestestimes"
                    )
                }) { Text("+1 min") }
            }
        }

        // Saved Notes + Quick Share / Messenger
        Text("Saved Notes (${notes.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        notes.forEach { note ->
            Surface(color = Color(0xFF141821), shape = RoundedCornerShape(16.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(note.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("${"%.2f".format(note.sizeMb)} MB • m4a", color = Color.Gray, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { ShareHelper.shareSystemOrQuickShare(context, note.file) }) {
                            Text("Quick Share", fontSize = 11.sp, color = accent)
                        }
                        TextButton(onClick = { ShareHelper.shareMessenger(context, note.file) }) {
                            Text("Messenger", fontSize = 11.sp, color = Color(0xFF818CF8))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("#Bestestimes • VoxNote Pro Studio Edition", color = Color.Gray, fontSize = 11.sp)
    }
}

@Composable
fun VuMeterCanvas(style: VuMeterStyle, level: Float, accent: Color, isRec: Boolean) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .background(Color(0xFF0B0E14), RoundedCornerShape(16.dp))
    ) {
        val activeColor = if (isRec) Color(0xFFF87171) else accent
        when (style) {
            VuMeterStyle.ANALOG -> {
                val cx = size.width / 2f
                val cy = size.height * 0.88f
                val r = size.height * 0.72f
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = 205f, sweepAngle = 130f, useCenter = false,
                    topLeft = Offset(cx - r, cy - r), size = Size(r * 2, r * 2),
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )
                val angle = Math.toRadians((205f + level * 130f).toDouble())
                drawLine(
                    color = activeColor,
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(angle).toFloat() * (r - 12f), cy + sin(angle).toFloat() * (r - 12f)),
                    strokeWidth = 6f, cap = StrokeCap.Round
                )
            }
            VuMeterStyle.LED_STACK -> {
                val cols = 20
                val barW = (size.width - 40f) / cols - 6f
                val lit = (level * cols).toInt()
                for (i in 0 until cols) {
                    val c = when {
                        i >= lit -> Color.White.copy(alpha = 0.08f)
                        i > 16 -> Color(0xFFEF4444)
                        i > 12 -> Color(0xFFF59E0B)
                        else -> Color(0xFF10B981)
                    }
                    drawRoundRect(
                        color = c,
                        topLeft = Offset(20f + i * (barW + 6f), size.height / 2f - 22f),
                        size = Size(barW, 44f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
            VuMeterStyle.WAVEFORM -> {
                val midY = size.height / 2f
                for (i in 0 until 32) {
                    val x = 16f + i * ((size.width - 32f) / 31f)
                    val h = ((level * 0.8f + 0.08f) * (0.5f + 0.5f * sin(i * 0.7f))) * size.height * 0.7f
                    drawLine(activeColor, Offset(x, midY - h / 2f), Offset(x, midY + h / 2f), strokeWidth = 6f, cap = StrokeCap.Round)
                }
            }
            VuMeterStyle.RADIAL -> {
                val r = size.height * 0.34f
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawCircle(Color.White.copy(alpha = 0.1f), r, Offset(cx, cy), style = Stroke(14f))
                drawArc(
                    color = activeColor,
                    startAngle = -90f, sweepAngle = level * 360f, useCenter = false,
                    topLeft = Offset(cx - r, cy - r), size = Size(r * 2, r * 2),
                    style = Stroke(14f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun loadNotes(filesDir: File): List<SavedNote> {
    val dir = File(filesDir, "recordings")
    if (!dir.exists()) return emptyList()
    return (dir.listFiles() ?: emptyArray())
        .sortedByDescending { it.lastModified() }
        .map { SavedNote(it, it.nameWithoutExtension, 192, it.length() / (1024f * 1024f), it.lastModified()) }
}
