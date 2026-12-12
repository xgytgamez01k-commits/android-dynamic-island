package com.example.dynamicisland

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.drawArc
import androidx.compose.ui.graphics.drawscope.drawCircle
import androidx.compose.ui.graphics.drawscope.drawLine
import androidx.compose.ui.graphics.drawscope.drawRect
import androidx.compose.ui.graphics.drawscope.drawRoundRect
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import kotlinx.coroutines.flow.collectAsState
import kotlinx.coroutines.launch

private val IslandBg = Color(0xFF1A1A1A)
private val IslandCard = Color(0xFF232323)
private val IslandText = Color(0xFFFFFFFF)
private val IslandMuted = Color(0xFFB0B0B0)
private val IslandAccent = Color(0xFF3B82F6)

/** Root overlay content: renders the current island event, or nothing when idle. */
@Composable
fun IslandOverlay() {
    val event = EventManager.get().currentEvent()
    if (event == null) return
    var expanded by remember(event.id) { mutableStateOf(event.isMajor()) }
    val anim by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    )
    val width = lerp(150f, 340f, anim)
    val height = lerp(44f, 180f, anim)
    val radius = lerp(22f, 28f, anim)

    Column(
        modifier = Modifier
            .size(width.dp, height.dp)
            .clipToBounds()
            .clickable { expanded = !expanded },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (anim > 0.15f) {
            ExpandedCard(event, anim, { expanded = false })
        } else {
            CollapsedPill(event, anim)
        }
    }
}

/** Whether an event should auto-expand. */
private fun IslandEvent.isMajor(): Boolean =
    category in listOf(
        IslandEvent.Category.CALL, IslandEvent.Category.SCREEN_RECORD,
        IslandEvent.Category.VOICE_RECORD, IslandEvent.Category.MUSIC
    )

@Composable
private fun CollapsedPill(event: IslandEvent, anim: Float) {
    Surface(
        color = IslandBg,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.size(150.dp, 44.dp).alpha(anim.coerceIn(0f, 1f)),
    ) {
        Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = event.iconEmoji(), style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = 10.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (event.title.isNotEmpty()) event.title else "Dynamic Island",
                style = MaterialTheme.typography.labelLarge,
                color = IslandText,
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExpandedCard(event: IslandEvent, anim: Float, onClose: () -> Unit) {
    Surface(
        color = IslandCard,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .size(320.dp, 160.dp)
            .padding(horizontal = 8.dp)
            .alpha(anim.coerceIn(0f, 1f)),
        border = border(1.dp, Color(0xFF3A3A3A), RoundedCornerShape(28.dp)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(text = event.iconEmoji(), style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = event.title, style = MaterialTheme.typography.titleMedium,
                        color = IslandText, maxLines = 1)
                    Text(text = event.subtitle, style = MaterialTheme.typography.bodySmall,
                        color = IslandMuted, maxLines = 1)
                }
                IconButton(onClick = onClose) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            when (event.category) {
                IslandEvent.Category.MUSIC -> MusicContent(event)
                IslandEvent.Category.CALL -> CallContent(event)
                IslandEvent.Category.CHARGING, IslandEvent.Category.SYSTEM -> BatteryContent(event)
                IslandEvent.Category.VOLUME -> VolumeContent(event)
                IslandEvent.Category.SCREEN_RECORD, IslandEvent.Category.VOICE_RECORD -> RecordContent(event)
                IslandEvent.Category.NOTIFICATION -> NotificationContent(event)
                IslandEvent.Category.TIMER -> TimerContent(event)
            }
        }
    }
}

/* ============ Music ============ */

@Composable
private fun MusicContent(event: IslandEvent) {
    val music = IslandFeatureController.getMusic()
    val playing = event.data["playing"] == true
    val position = (event.data["position"] as? Long) ?: 0L
    val artBitmap = (event.data["artBitmap"] as? Bitmap)?.let { ImageBitmap.androidBitmap(it) }

    // Animated equalizer
    val bars = remember { mutableListOf<Float>(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f) }
    var animFrame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(playing) {
        if (playing) {
            var t = 0L
            while (true) {
                t += 16
                animFrame = t
                for (i in bars.indices) {
                    val v = (Math.sin((t / 60.0) + i * 0.9) * 0.5 + 0.5).coerceIn(0f, 1f)
                    bars[i] = v
                }
                delay(16)
            }
        } else {
            for (i in bars.indices) bars[i] = 0f
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Album art
        artBitmap?.let {
            Image(imageBitmap = it, contentDescription = "Album art",
                Modifier.size(56.dp).clip(CircleShape))
        } ?: Image(
            painter = ColorPainter(IslandAccent),
            contentDescription = "Music",
            Modifier.size(56.dp).clip(CircleShape).background(Color(0xFF3A3A3A), CircleShape)
        )
        Spacer(modifier = Modifier.height(8.dp))
        // Title / artist
        Text(text = event.title, style = MaterialTheme.typography.titleMedium,
            color = IslandText, maxLines = 1)
        Text(text = event.subtitle, style = MaterialTheme.typography.bodySmall,
            color = IslandMuted, maxLines = 1)
        Spacer(modifier = Modifier.height(8.dp))
        // Progress bar
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth(),
            value = if (position > 0) (position % 60000 / 60000f) else 0f,
            color = IslandAccent,
        )
        Spacer(modifier = Modifier.height(10.dp))
        // Visualizer
        Row(
            modifier = Modifier.fillMaxWidth().height(24.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(8) { i ->
                val barHeight = (bars[i] * 20).coerceAtLeast(2f)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Bottom) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(barHeight.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(Modifier.fillMaxSize().background(IslandAccent)
                            .clip(RoundedCornerShape(2.dp)))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        // Controls
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = { music?.previous() }) {
                Icon(imageVector = Icons.Default.SkipPrevious, contentDescription = "Previous")
            }
            IconButton(onClick = { music?.playOrPause() }) {
                Icon(
                    if (playing) painterResource(id = R.drawable.ic_pause)
                    else painterResource(id = R.drawable.ic_play),
                    contentDescription = if (playing) "Pause" else "Play"
                )
            }
            IconButton(onClick = { music?.next() }) {
                Icon(imageVector = Icons.Default.SkipNext, contentDescription = "Next")
            }
        }
    }
}

/* ============ Call ============ */

@Composable
private fun CallContent(event: IslandEvent) {
    val duration = (event.data["duration"] as? Long) ?: 0L
    val seconds = (duration / 1000) % 60
    val minutes = (duration / 60000) % 60
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "📞", style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = event.title, style = MaterialTheme.typography.titleMedium, color = IslandText)
        Text(text = event.subtitle, style = MaterialTheme.typography.bodyMedium, color = IslandMuted)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = "${String.format("%02d", minutes)}:${String.format("%02d", seconds)}",
            style = MaterialTheme.typography.bodyLarge, color = IslandMuted)
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = { EventManager.get().dismiss("call") }) {
                Icon(imageVector = Icons.Default.CallEnd, contentDescription = "Decline")
            }
        }
    }
}

/* ============ Charging / Battery ============ */

@Composable
private fun BatteryContent(event: IslandEvent) {
    val pct = (event.data["percent"] as? Int) ?: 0
    val charging = event.category == IslandEvent.Category.CHARGING
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = if (charging) "🔌" else "🔋", style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = event.title, style = MaterialTheme.typography.titleMedium, color = IslandText)
        Text(text = event.subtitle, style = MaterialTheme.typography.bodyMedium, color = IslandMuted)
        Spacer(modifier = Modifier.height(10.dp))
        // Charging pulse animation
        var pulse by animateFloatAsState(targetValue = if (charging) 1f else 0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(6.dp)
            .background(Color(0xFF3A3A3A), RoundedCornerShape(3.dp))) {
            Box(modifier = Modifier.fillMaxWidth().height(6.dp)
                .background(IslandAccent, RoundedCornerShape(3.dp))
                .clip(RoundedCornerShape(3.dp))
                .graphicsLayer { scaleX = 1f - pulse * 0.3f; alpha = 0.7f + pulse * 0.3f })
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth(),
            value = pct / 100f,
            color = IslandAccent,
        )
    }
}

/* ============ Volume ============ */

@Composable
private fun VolumeContent(event: IslandEvent) {
    val level = (event.data["level"] as? Int) ?: 0
    val muted = (event.data["muted"] as? Boolean) ?: false
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = if (muted) "🔇" else "🔊", style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = event.title, style = MaterialTheme.typography.titleMedium, color = IslandText)
        Text(text = event.subtitle, style = MaterialTheme.typography.bodyMedium, color = IslandMuted)
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth(),
            value = level / 100f,
            color = if (muted) Color(0xFF9CA3AF) else IslandAccent,
        )
    }
}

/* ============ Recording ============ */

@Composable
private fun RecordContent(event: IslandEvent) {
    val recording = event.data["recording"] == true
    val duration = (event.data["duration"] as? Long) ?: 0L
    val amplitude = (event.data["amplitude"] as? Int) ?: 0
    val seconds = (duration / 1000) % 60
    val minutes = (duration / 60000) % 60
    // Animated pulse for recording
    var pulse by animateFloatAsState(targetValue = if (recording) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow))
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(34.dp).clip(CircleShape)
            .background(if (recording) Color.Red else Color(0xFF3A3A3A))
            .graphicsLayer { scaleX = 1f + pulse * 0.15f; scaleY = 1f + pulse * 0.15f },
            contentAlignment = Alignment.Center) {
            Text(text = "●", style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = if (recording) "Recording" else event.title,
            style = MaterialTheme.typography.titleMedium, color = IslandText)
        Text(text = "${String.format("%02d", minutes)}:${String.format("%02d", seconds)}",
            style = MaterialTheme.typography.bodyLarge, color = IslandMuted)
        Spacer(modifier = Modifier.height(6.dp))
        // Waveform visualization from amplitude
        Row(modifier = Modifier.fillMaxWidth().height(20.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(6) { i ->
                val bar = if (recording) {
                    val base = Math.abs(Math.sin((System.currentTimeMillis() / 100.0) + i * 1.0))
                    ((base * amplitude / 3000.0 + 0.2) * 14).coerceAtLeast(2f).coerceAtMost(16f)
                } else 2f
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Bottom) {
                    Box(modifier = Modifier.fillMaxWidth().height(bar.dp),
                        background = if (recording) IslandAccent else Color(0xFF3A3A3A)
                            .clip(RoundedCornerShape(2.dp)))
                }
            }
        }
    }
}

/* ============ Notification ============ */

@Composable
private fun NotificationContent(event: IslandEvent) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = event.iconEmoji(), style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = event.title, style = MaterialTheme.typography.titleMedium, color = IslandText, maxLines = 2)
        Text(text = event.subtitle, style = MaterialTheme.typography.bodySmall, color = IslandMuted, maxLines = 2)
    }
}

/* ============ Timer ============ */

@Composable
private fun TimerContent(event: IslandEvent) {
    val remaining = (event.data["remaining"] as? Long) ?: 0L
    val done = event.data["done"] == true
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "⏱", style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = if (done) "Timer complete" else event.title,
            style = MaterialTheme.typography.titleMedium, color = IslandText)
        Text(text = event.subtitle.ifEmpty { formatTime(remaining) },
            style = MaterialTheme.typography.bodyLarge, color = IslandMuted)
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            color = IslandAccent,
        )
    }
}

private fun formatTime(ms: Long): String {
    val s = (ms / 1000) % 60
    val m = (ms / 60000) % 60
    return "$m:${String.format("%02d", s)}"
}
