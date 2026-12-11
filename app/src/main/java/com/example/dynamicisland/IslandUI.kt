package com.example.dynamicisland

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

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
    val width = if (expanded) 300f else 150f
    val height = if (expanded) 150f else 44f

    Column(
        modifier = Modifier.size(width.dp, height.dp).clickable { expanded = !expanded },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (expanded) {
            ExpandedCard(event, { expanded = false })
        } else {
            CollapsedPill(event)
        }
    }
}

/** Whether an event should auto-expand. */
private fun IslandEvent.isMajor(): Boolean =
    category in listOf(IslandEvent.Category.CALL, IslandEvent.Category.SCREEN_RECORD,
        IslandEvent.Category.VOICE_RECORD, IslandEvent.Category.MUSIC)

@Composable
private fun CollapsedPill(event: IslandEvent) {
    Surface(
        color = IslandBg,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.size(150.dp, 44.dp),
    ) {
        Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = event.iconEmoji(), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 10.dp))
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
private fun ExpandedCard(event: IslandEvent, onClose: () -> Unit) {
    Surface(
        color = IslandCard,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.size(300.dp, 150.dp).padding(horizontal = 8.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(text = event.iconEmoji(), style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = event.title, style = MaterialTheme.typography.titleMedium, color = IslandText, maxLines = 1)
                    Text(text = event.subtitle, style = MaterialTheme.typography.bodySmall, color = IslandMuted, maxLines = 1)
                }
                IconButton(onClick = onClose) {
                    Text(text = "✕", style = MaterialTheme.typography.titleMedium, color = IslandMuted)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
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

@Composable
private fun MusicContent(event: IslandEvent) {
    val music = IslandFeatureController.getMusic()
    val playing = event.data["playing"] == true
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = "♪", style = MaterialTheme.typography.displaySmall, color = IslandAccent, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth(),
            color = IslandAccent,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = { music?.previous() }) {
                Text(text = "⏮", style = MaterialTheme.typography.titleMedium)
            }
            IconButton(onClick = { music?.playOrPause() }) {
                Text(text = if (playing) "⏸" else "▶", style = MaterialTheme.typography.titleMedium)
            }
            IconButton(onClick = { music?.next() }) {
                Text(text = "⏭", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun CallContent(event: IslandEvent) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "📞", style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = event.title, style = MaterialTheme.typography.titleMedium, color = IslandText)
        Text(text = event.subtitle, style = MaterialTheme.typography.bodyMedium, color = IslandMuted)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = { EventManager.get().dismiss("call") }) {
                Text(text = "✕", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFF5555))
            }
        }
    }
}

@Composable
private fun BatteryContent(event: IslandEvent) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "🔋", style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = event.title, style = MaterialTheme.typography.titleMedium, color = IslandText)
        Text(text = event.subtitle, style = MaterialTheme.typography.bodyMedium, color = IslandMuted)
        val pct = (event.data["percent"] as? Int) ?: 0
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = IslandAccent)
    }
}

@Composable
private fun VolumeContent(event: IslandEvent) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "🔊", style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = event.title, style = MaterialTheme.typography.titleMedium, color = IslandText)
        Text(text = event.subtitle, style = MaterialTheme.typography.bodyMedium, color = IslandMuted)
        val level = (event.data["level"] as? Int) ?: 0
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = IslandAccent)
    }
}

@Composable
private fun RecordContent(event: IslandEvent) {
    val recording = event.data["recording"] == true
    val duration = (event.data["duration"] as? Long) ?: 0L
    val seconds = (duration / 1000) % 60
    val minutes = (duration / 60000) % 60
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "🎙", style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = if (recording) "Recording" else event.title, style = MaterialTheme.typography.titleMedium, color = IslandText)
        Text(text = "${String.format("%02d", minutes)}:${String.format("%02d", seconds)}", style = MaterialTheme.typography.bodyLarge, color = IslandMuted)
    }
}

@Composable
private fun NotificationContent(event: IslandEvent) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = "📬", style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = event.title, style = MaterialTheme.typography.titleMedium, color = IslandText, maxLines = 2)
        Text(text = event.subtitle, style = MaterialTheme.typography.bodySmall, color = IslandMuted, maxLines = 2)
    }
}

@Composable
private fun TimerContent(event: IslandEvent) {
    val remaining = (event.data["remaining"] as? Long) ?: 0L
    val done = event.data["done"] == true
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "⏱", style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = if (done) "Timer complete" else event.title, style = MaterialTheme.typography.titleMedium, color = IslandText)
        Text(text = event.subtitle.ifEmpty { formatTime(remaining) }, style = MaterialTheme.typography.bodyLarge, color = IslandMuted)
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = IslandAccent)
    }
}

private fun formatTime(ms: Long): String {
    val s = (ms / 1000) % 60
    val m = (ms / 60000) % 60
    return "$m:${String.format("%02d", s)}"
}

private fun IslandEvent.iconEmoji(): String = when (category) {
    IslandEvent.Category.MUSIC -> "♪"
    IslandEvent.Category.CALL -> "📞"
    IslandEvent.Category.CHARGING, IslandEvent.Category.SYSTEM -> "🔋"
    IslandEvent.Category.VOLUME -> "🔊"
    IslandEvent.Category.SCREEN_RECORD, IslandEvent.Category.VOICE_RECORD -> "🎙"
    IslandEvent.Category.NOTIFICATION -> "📬"
    IslandEvent.Category.TIMER -> "⏱"
    else -> "📱"
}
