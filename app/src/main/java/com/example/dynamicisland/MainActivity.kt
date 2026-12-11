package com.example.dynamicisland

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private val requestRecordAudio =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Toast.makeText(this, "Microphone ${if (granted) "granted" else "denied"}", Toast.LENGTH_SHORT).show()
        }
    private val requestPhoneState =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Toast.makeText(this, "Phone state ${if (granted) "granted" else "denied"}", Toast.LENGTH_SHORT).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    MainApp(
                        onRequestOverlay = { openOverlay() },
                        onRequestRecordAudio = { requestRecordAudio.launch(Manifest.permission.RECORD_AUDIO) },
                        onRequestPhoneState = { requestPhoneState.launch(Manifest.permission.READ_PHONE_STATE) },
                    )
                }
            }
        }
    }

    private fun openOverlay() {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${packageName}"))
        startActivity(intent)
    }
}

@Composable
fun MainApp(
    onRequestOverlay: () -> Unit,
    onRequestRecordAudio: () -> Unit,
    onRequestPhoneState: () -> Unit,
) {
    var selected by remember { mutableStateOf<MainScreen>(MainScreen.DASHBOARD) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                screens.forEach { screen ->
                    NavigationBarItem(
                        selected = selected == screen,
                        onClick = { selected = screen },
                        icon = { Text(screen.emoji) },
                        label = { Text(screen.title) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (selected) {
                MainScreen.DASHBOARD -> DashboardScreen()
                MainScreen.PREVIEW -> PreviewScreen()
                MainScreen.FEATURES -> FeatureScreen(onRequestOverlay, onRequestRecordAudio, onRequestPhoneState)
                MainScreen.ALERTS -> AlertsScreen()
                MainScreen.PERMISSIONS -> PermissionScreen(onRequestOverlay, onRequestRecordAudio, onRequestPhoneState)
                MainScreen.SETTINGS -> SettingsScreen()
                MainScreen.ABOUT -> AboutScreen()
            }
        }
    }
}

private sealed class MainScreen(val title: String, val emoji: String) {
    object DASHBOARD : MainScreen("Dashboard", "🏠")
    object PREVIEW : MainScreen("Preview", "👁")
    object FEATURES : MainScreen("Features", "🎛")
    object ALERTS : MainScreen("System Alerts", "🚨")
    object PERMISSIONS : MainScreen("Permissions", "🔐")
    object SETTINGS : MainScreen("Settings", "⚙")
    object ABOUT : MainScreen("About", "ℹ")
}

private val screens = listOf(
    MainScreen.DASHBOARD, MainScreen.PREVIEW, MainScreen.FEATURES, MainScreen.ALERTS,
    MainScreen.PERMISSIONS, MainScreen.SETTINGS, MainScreen.ABOUT,
)

/* ============================ Dashboard ============================ */

@Composable
private fun DashboardScreen() {
    val event = EventManager.get().currentEvent()
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("Status", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
        }
        item {
            val summary = if (event == null) "Idle — no active island event"
                else "${event.category.name} • ${event.title}"
            Card(modifier = Modifier.fillMaxWidth()) {
                Surface(modifier = Modifier.padding(16.dp)) {
                    Column {
                        Text(text = "Current event", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = summary, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        item {
            Text("Alert categories", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
        }
        items(alertCategories) { cat ->
            CatRow(category = cat.title,
                active = event != null && event.category == cat.category,
                status = cat.status(LocalContext.current))
        }
    }
}

private data class AlertCat(
    val title: String,
    val category: IslandEvent.Category?,
    val status: (Context) -> String,
)
private val alertCategories = listOf(
    AlertCat("Battery", IslandEvent.Category.CHARGING) { ctx -> "Power: ${batteryStatus(ctx)}" },
    AlertCat("Media", null) { _ -> "No active media session" },
    AlertCat("Calls", IslandEvent.Category.CALL) { _ -> "Idle" },
    AlertCat("Notifications", IslandEvent.Category.NOTIFICATION) { _ -> "Listener available" },
    AlertCat("Recording", null) { _ -> "Not recording" },
    AlertCat("Timers", IslandEvent.Category.TIMER) { _ -> "No active timer" },
    AlertCat("System events", IslandEvent.Category.SYSTEM) { _ -> "Idle" },
)

private fun batteryStatus(ctx: Context): String {
    return try {
        val intent = ctx.applicationContext.registerReceiver(null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 1)
        if (level != null && level >= 0 && scale != null && scale > 0) "${level * 100 / scale}%" else "unknown"
    } catch (_: Exception) { "unknown" }
}

@Composable
private fun CatRow(category: String, active: Boolean, status: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Box(modifier = Modifier.size(4.dp), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.size(4.dp).background(if (active) Color(0xFF3B82F6) else Color(0xFF9CA3AF), CircleShape))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = category, style = MaterialTheme.typography.bodyMedium)
            Text(text = status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/* ============================ Preview ============================ */

@Composable
private fun PreviewScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Dynamic Island preview", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(12.dp))
        Text("Tap a row to simulate an event and watch the island respond.", style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Card(modifier = Modifier.fillMaxWidth().height(300.dp).align(Alignment.CenterHorizontally)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.align(Alignment.TopCenter).padding(top = 24.dp)) {
                    IslandOverlay()
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(simulateEvents) { ev ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { EventManager.get().publish(ev.event) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = ev.emoji, style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = ev.title, style = MaterialTheme.typography.bodyMedium)
                        Text(text = ev.category.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private data class SimEvent(val title: String, val category: IslandEvent.Category, val emoji: String, val event: IslandEvent)
private val simulateEvents = listOf(
    SimEvent("Music playing", IslandEvent.Category.MUSIC, "♪", IslandEvent.music("Blinding Lights", "The Weeknd", 0, mapOf("playing" to true, "position" to 0L), autoDismiss = false)),
    SimEvent("Incoming call", IslandEvent.Category.CALL, "📞", IslandEvent.call("Incoming call", "Unknown caller", 0, mapOf())),
    SimEvent("Charging", IslandEvent.Category.CHARGING, "🔋", IslandEvent.charging("Charging", "82% battery", 0, mapOf("percent" to 82))),
    SimEvent("Volume change", IslandEvent.Category.VOLUME, "🔊", IslandEvent.volume("Volume", "65%", 0, mapOf("level" to 65))),
    SimEvent("Voice recording", IslandEvent.Category.VOICE_RECORD, "🎙", IslandEvent.voiceRecord("Voice recording", "Recording audio", 0, mapOf("recording" to true, "duration" to 15000L, "amplitude" to 1200), autoDismiss = false)),
    SimEvent("Notification", IslandEvent.Category.NOTIFICATION, "📬", IslandEvent.notification("New message", "Hello from WhatsApp", 0, mapOf("package" to "com.whatsapp"))),
    SimEvent("Timer", IslandEvent.Category.TIMER, "⏱", IslandEvent.timer("Timer", "4:20 remaining", 0, mapOf("remaining" to 260000L))),
)

/* ============================ Features ============================ */

@Composable
private fun FeatureScreen(
    onRequestOverlay: () -> Unit,
    onRequestRecordAudio: () -> Unit,
    onRequestPhoneState: () -> Unit,
) {
    val ctx = LocalContext.current
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("Feature management", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
        }
        item {
            FeatureRow(
                title = "Music playback", subtitle = "Detect media sessions & show playback",
                enabled = true,
                onTest = { EventManager.get().publish(simulateEvents[0].event) }
            )
        }
        item {
            FeatureRow(title = "Calls", subtitle = "Incoming & ongoing call state",
                enabled = androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED,
                onRequest = onRequestPhoneState,
                onTest = { EventManager.get().publish(simulateEvents[1].event) }
            )
        }
        item {
            FeatureRow(title = "Charging", subtitle = "Battery & charger events",
                enabled = true,
                onTest = { EventManager.get().publish(simulateEvents[2].event) }
            )
        }
        item {
            FeatureRow(title = "Volume", subtitle = "System volume level indicator",
                enabled = true,
                onTest = { EventManager.get().publish(simulateEvents[3].event) }
            )
        }
        item {
            FeatureRow(title = "Screen recording", subtitle = "App-owned MediaProjection capture",
                enabled = true,
                onTest = { EventManager.get().publish(IslandEvent.screenRecord("Screen recording", "Recording your screen", 0, mapOf("recording" to true, "duration" to 30000L), autoDismiss = false)) }
            )
        }
        item {
            FeatureRow(title = "Voice recording", subtitle = "Microphone recording indicator",
                enabled = androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
                onRequest = onRequestRecordAudio,
                onTest = { EventManager.get().publish(simulateEvents[4].event) }
            )
        }
        item {
            FeatureRow(title = "Notifications", subtitle = "Notification listener (needs access grant)",
                enabled = false,
                onTest = { EventManager.get().publish(simulateEvents[5].event) }
            )
        }
        item {
            FeatureRow(title = "Timers", subtitle = "Countdown & stopwatch",
                enabled = true,
                onTest = { EventManager.get().publish(simulateEvents[6].event) }
            )
        }
    }
}

@Composable
private fun FeatureRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onRequest: (() -> Unit)? = null,
    onTest: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!enabled && onRequest != null) {
            Button(onClick = onRequest) { Text("Grant") }
        } else {
            Switch(
                checked = enabled,
                onCheckedChange = {},
                thumbContent = { Text("●") }
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(onClick = onTest) { Text("Test") }
    }
}

/* ============================ Alerts ============================ */

@Composable
private fun AlertsScreen() {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item { Text("System Alerts", style = MaterialTheme.typography.titleLarge) }
        item { Spacer(modifier = Modifier.height(12.dp)) }
        items(alertCategories) { cat ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = cat.title, style = MaterialTheme.typography.titleMedium)
                        Text(text = cat.status(LocalContext.current), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val active = EventManager.get().currentEvent()?.category == cat.category
                    Text(text = if (active) "✓" else "○", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/* ============================ Permissions ============================ */

@Composable
private fun PermissionScreen(
    onRequestOverlay: () -> Unit,
    onRequestRecordAudio: () -> Unit,
    onRequestPhoneState: () -> Unit,
) {
    val ctx = LocalContext.current
    val overlayGranted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M)
        Settings.canDrawOverlays(ctx) else true
    val audioGranted = androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val phoneGranted = androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item { Text("Permissions", style = MaterialTheme.typography.titleLarge) }
        item { Spacer(modifier = Modifier.height(12.dp)) }
        item { PermRow("Display over other apps (overlay)", "Required for the floating island", overlayGranted, { onRequestOverlay() }) }
        item { PermRow("Notification access", "Read notifications for the island", false, { openNotificationAccess(ctx) }) }
        item { PermRow("Microphone", "Voice recording indicator", audioGranted, { onRequestRecordAudio() }) }
        item { PermRow("Phone state", "Call detection", phoneGranted, { onRequestPhoneState() }) }
    }
}

private fun openNotificationAccess(ctx: Context) {
    try {
        ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    } catch (_: Exception) {
        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
    }
}

@Composable
private fun PermRow(title: String, subtitle: String, granted: Boolean, onGrant: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column {
            Text(text = if (granted) "Granted" else "Not granted", style = MaterialTheme.typography.labelSmall, color = if (granted) Color(0xFF15803D) else Color(0xFFB00020))
            Spacer(modifier = Modifier.height(4.dp))
            if (!granted) Button(onClick = onGrant) { Text("Grant") }
        }
    }
}

/* ============================ Settings ============================ */

@Composable
private fun SettingsScreen() {
    var showIsland by remember { mutableStateOf(true) }
    var animations by remember { mutableStateOf(true) }
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item { Text("Appearance & animation", style = MaterialTheme.typography.titleLarge) }
        item { Spacer(modifier = Modifier.height(12.dp)) }
        item {
            SwitchRow(checked = showIsland, onCheckedChange = { value ->
                showIsland = value
            },
                title = "Show Dynamic Island overlay", subtitle = "Master toggle for the floating island")
        }
        item {
            SwitchRow(checked = animations, onCheckedChange = { value ->
                animations = value
            },
                title = "Smooth animations", subtitle = "Spring-based expand/collapse transitions")
        }
    }
}

@Composable
private fun SwitchRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit, title: String, subtitle: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/* ============================ About ============================ */

@Composable
private fun AboutScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("About Dynamic Island", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(12.dp))
        Text("Version 1.0.0", style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text("A native Android Dynamic Island with music, calls, charging, volume, screen & voice recording, notifications, and timers.", style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text("Known limitations", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text("• Android does not expose third-party call/media/recording state to arbitrary apps; only this app's own sessions are reported.\n" +
            "• Notification access must be granted by the user in Settings.\n" +
            "• Overlay permission must be granted to show the island outside the app.\n" +
            "• Volume-change callbacks require API 28+.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
