package com.example.dynamicisland

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val IslandText = Color(0xFFFFFFFF)
private val IslandAccent = Color(0xFF3B82F6)

class MainActivity : ComponentActivity() {
    private val appScope = CoroutineScope(Dispatchers.Main.immediate)

    private val requestRecordAudio =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Toast.makeText(this, "Microphone ${if (granted) "granted" else "denied"}", Toast.LENGTH_SHORT).show()
        }
    private val requestPhoneState =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Toast.makeText(this, "Phone state ${if (granted) "granted" else "denied"}", Toast.LENGTH_SHORT).show()
        }
    private val requestPostNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Toast.makeText(this, "Notifications ${if (granted) "granted" else "denied"}", Toast.LENGTH_SHORT).show()
        }
    private val requestMediaProjection =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            Toast.makeText(this, "Screen capture ${if (result.resultCode == Activity.RESULT_OK) "granted" else "denied"}",
                Toast.LENGTH_SHORT).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsRepo.init(this)
        IslandFeatureController.startPassive(this, appScope)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    MainApp(
                        onRequestOverlay = { openOverlay() },
                        onRequestNotificationAccess = { openNotificationAccess() },
                        onRequestRecordAudio = { requestRecordAudio.launch(Manifest.permission.RECORD_AUDIO) },
                        onRequestPhoneState = { requestPhoneState.launch(Manifest.permission.READ_PHONE_STATE) },
                        onRequestPostNotifications = { requestPostNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        onRequestScreenCapture = {
                            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                            requestMediaProjection.launch(mpm.createScreenCaptureIntent())
                        },
                        onStartIsland = { startIsland() },
                        onStopIsland = { stopIsland() },
                    )
                }
            }
        }
    }

    private fun openOverlay() {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${packageName}"))
        startActivity(intent)
    }

    private fun openNotificationAccess() {
        val detailIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    ComponentName(this, NotificationListener::class.java))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        var opened = false
        try { startActivity(detailIntent); opened = true } catch (_: Exception) {}
        if (!opened) {
            try { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); opened = true } catch (_: Exception) {}
        }
        if (!opened) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${packageName}")))
        }
    }

    private fun startIsland() {
        startService(Intent(this, IslandService::class.java))
    }

    private fun stopIsland() {
        stopService(Intent(this, IslandService::class.java))
    }
}

/** Root of the companion app with bottom navigation. */
@Composable
fun MainApp(
    onRequestOverlay: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onRequestRecordAudio: () -> Unit,
    onRequestPhoneState: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onRequestScreenCapture: () -> Unit,
    onStartIsland: () -> Unit,
    onStopIsland: () -> Unit,
) {
    var selected by remember { mutableStateOf<AppScreen>(AppScreen.HOME) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                screens.forEach { screen ->
                    NavigationBarItem(
                        selected = selected == screen,
                        onClick = { selected = screen },
                        icon = { Text(screen.emoji, style = MaterialTheme.typography.titleLarge) },
                        label = { Text(screen.title, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (selected) {
                AppScreen.HOME -> HomeScreen(onStartIsland = onStartIsland, onStopIsland = onStopIsland)
                AppScreen.CUSTOMIZE -> CustomizeScreen()
                AppScreen.FEATURES -> FeatureScreen(
                    onRequestOverlay = onRequestOverlay,
                    onRequestRecordAudio = onRequestRecordAudio,
                    onRequestPhoneState = onRequestPhoneState,
                    onRequestPostNotifications = onRequestPostNotifications,
                    onRequestScreenCapture = onRequestScreenCapture,
                )
                AppScreen.NOTIFICATIONS -> NotificationSettingsScreen(onRequestNotificationAccess)
                AppScreen.PERMISSIONS -> PermissionScreen(
                    onRequestOverlay = onRequestOverlay,
                    onRequestRecordAudio = onRequestRecordAudio,
                    onRequestPhoneState = onRequestPhoneState,
                    onRequestPostNotifications = onRequestPostNotifications,
                )
                AppScreen.DIAGNOSTICS -> DiagnosticsScreen()
                AppScreen.ABOUT -> AboutScreen()
            }
        }
    }
}

private sealed class AppScreen(val title: String, val emoji: String) {
    object HOME : AppScreen("Home", "🏠")
    object CUSTOMIZE : AppScreen("Customize", "🎛")
    object FEATURES : AppScreen("Features", "🎛")
    object NOTIFICATIONS : AppScreen("Notifications", "📬")
    object PERMISSIONS : AppScreen("Permissions", "🔐")
    object DIAGNOSTICS : AppScreen("Diagnostics", "📋")
    object ABOUT : AppScreen("About", "ℹ")
}

private val screens = listOf(
    AppScreen.HOME, AppScreen.CUSTOMIZE, AppScreen.FEATURES, AppScreen.NOTIFICATIONS,
    AppScreen.PERMISSIONS, AppScreen.DIAGNOSTICS, AppScreen.ABOUT,
)

/* ============================ Home Screen — Island Showcase ============================ */

@Composable
private fun HomeScreen(
    onStartIsland: () -> Unit,
    onStopIsland: () -> Unit,
) {
    val event = EventManager.get().currentEvent()
    val ctx = LocalContext.current
    val overlayGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
        Settings.canDrawOverlays(ctx) else true
    val serviceRunning = IslandFeatureController.isStarted

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Dynamic Island", style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Your island, at a glance.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(24.dp))

        Card(modifier = Modifier.fillMaxWidth().height(300.dp)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.align(Alignment.TopCenter).padding(top = 24.dp)) {
                    IslandOverlay()
                }
                if (!overlayGranted || !serviceRunning) {
                    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)) {
                        Text(text = "Enable overlay & start service to show the island",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFFFF453A),
                            modifier = Modifier.background(Color(0xFFFF453A).copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .clip(CircleShape))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onStartIsland() },
                enabled = overlayGranted && !serviceRunning) {
                Text("Start island")
            }
            Button(onClick = { onStopIsland() },
                enabled = serviceRunning) {
                Text("Stop island")
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Text("Current event", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Card(modifier = Modifier.fillMaxWidth()) {
            Surface(modifier = Modifier.padding(16.dp)) {
                Row {
                    Text(text = event?.iconEmoji() ?: "📱", style = MaterialTheme.typography.displayLarge)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = if (event == null) "Idle" else event.title,
                            style = MaterialTheme.typography.bodyMedium, color = IslandText)
                        Text(text = if (event == null) "No active island event"
                                else event.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text("Try it", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Tap to send a test event to the island.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(quickTests) { t ->
                ListItem(
                    headlineContent = { Text(t.title) },
                    supportingContent = { Text(t.subtitle, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    onClick = { EventManager.get().publish(t.event) }
                )
            }
        }
    }
}

private data class QuickTest(val title: String, val subtitle: String, val event: IslandEvent)
private val quickTests = listOf(
    QuickTest("Music", "Now playing", IslandEvent.music("Blinding Lights", "The Weeknd",
        0, mapOf("playing" to true, "position" to 0L), autoDismiss = false)),
    QuickTest("Charging", "75% battery", IslandEvent.charging("Charging", "75% battery",
        0, mapOf("percent" to 75))),
    QuickTest("Incoming call", "Unknown caller", IslandEvent.call("Incoming call", "Unknown caller",
        0, mapOf())),
    QuickTest("Volume", "65%", IslandEvent.volume("Volume", "65%", 0,
        mapOf("level" to 65))),
    QuickTest("Voice recording", "Recording audio", IslandEvent.voiceRecord("Voice recording",
        "Recording audio", 0, mapOf("recording" to true, "duration" to 15000L),
        autoDismiss = false)),
    QuickTest("Notification", "New message", IslandEvent.notification("New message",
        "Hello from WhatsApp", 0, mapOf("package" to "com.whatsapp"))),
    QuickTest("Timer", "4:20 remaining", IslandEvent.timer("Timer", "4:20 remaining",
        0, mapOf("remaining" to 260000L))),
)

/* ============================ Customize Screen ============================ */

@Composable
private fun CustomizeScreen() {
    val animations by SettingsRepo.animationsEnabled.collectAsState(initial = true)
    val size by SettingsRepo.islandSize.collectAsState(initial = "normal")
    val position by SettingsRepo.islandPosition.collectAsState(initial = "top_center")

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item { Text("Appearance", style = MaterialTheme.typography.titleMedium) }
        Spacer(modifier = Modifier.height(8.dp))
        SwitchRow(
            checked = animations,
            onCheckedChange = { SettingsRepo.setAnimationsEnabled(it) },
            title = "Smooth animations",
            subtitle = "Spring-based expand/collapse transitions",
        )
        Divider()
        Spacer(modifier = Modifier.height(16.dp))

        item { Text("Island size", style = MaterialTheme.typography.titleMedium) }
        Spacer(modifier = Modifier.height(8.dp))
        Text("Choose the collapsed pill size.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(8.dp))
        SizeRow("Compact", "normal", size, { SettingsRepo.setIslandSize(it) })
        SizeRow("Large", "large", size, { SettingsRepo.setIslandSize(it) })
        Divider()
        Spacer(modifier = Modifier.height(16.dp))

        item { Text("Position", style = MaterialTheme.typography.titleMedium) }
        Spacer(modifier = Modifier.height(8.dp))
        Text("Where the island sits at the top.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(8.dp))
        PosRow("Top center", "top_center", position, { SettingsRepo.setIslandPosition(it) })
        PosRow("Top left", "top_left", position, { SettingsRepo.setIslandPosition(it) })
        PosRow("Top right", "top_right", position, { SettingsRepo.setIslandPosition(it) })
    }
}

@Composable
private fun SizeRow(title: String, value: String, current: String, onSelect: (String) -> Unit) {
    val selected = value == current
    Row(modifier = Modifier.fillMaxWidth().clickable { onSelect(value) },
        verticalAlignment = Alignment.CenterVertically) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, color = IslandText)
        Spacer(modifier = Modifier.weight(1f))
        if (selected) Text(text = "✓", style = MaterialTheme.typography.titleMedium, color = IslandAccent)
    }
}

@Composable
private fun PosRow(title: String, value: String, current: String, onSelect: (String) -> Unit) {
    val selected = value == current
    Row(modifier = Modifier.fillMaxWidth().clickable { onSelect(value) },
        verticalAlignment = Alignment.CenterVertically) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, color = IslandText)
        Spacer(modifier = Modifier.weight(1f))
        if (selected) Text(text = "✓", style = MaterialTheme.typography.titleMedium, color = IslandAccent)
    }
}

@Composable
private fun SwitchRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit,
                      title: String, subtitle: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/* ============================ Feature Screen ============================ */

@Composable
private fun FeatureScreen(
    onRequestOverlay: () -> Unit,
    onRequestRecordAudio: () -> Unit,
    onRequestPhoneState: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onRequestScreenCapture: () -> Unit,
) {
    val music by SettingsRepo.musicEnabled.collectAsState(initial = true)
    val calls by SettingsRepo.callsEnabled.collectAsState(initial = true)
    val charging by SettingsRepo.chargingEnabled.collectAsState(initial = true)
    val volume by SettingsRepo.volumeEnabled.collectAsState(initial = true)
    val screenRecord by SettingsRepo.screenRecordEnabled.collectAsState(initial = true)
    val voiceRecord by SettingsRepo.voiceRecordEnabled.collectAsState(initial = true)
    val notifications by SettingsRepo.notificationsEnabled.collectAsState(initial = true)
    val timers by SettingsRepo.timersEnabled.collectAsState(initial = true)

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item { Text("Feature management", style = MaterialTheme.typography.titleMedium) }
        item { Spacer(modifier = Modifier.height(12.dp)) }
        FeatureToggle("Music playback", "Media sessions & playback controls", music,
            { SettingsRepo.setMusicEnabled(it) }, onTest = {
                EventManager.get().publish(IslandEvent.music("Blinding Lights", "The Weeknd",
                    0, mapOf("playing" to true, "position" to 0L), autoDismiss = false))
            })
        FeatureToggle("Calls", "Incoming & ongoing call state", calls,
            { SettingsRepo.setCallsEnabled(it) }, onTest = {
                EventManager.get().publish(IslandEvent.call("Incoming call", "Unknown caller",
                    0, mapOf())))
            })
        FeatureToggle("Charging", "Battery & charger events", charging,
            { SettingsRepo.setChargingEnabled(it) }, onTest = {
                EventManager.get().publish(IslandEvent.charging("Charging", "82% battery",
                    0, mapOf("percent" to 75)))
            })
        FeatureToggle("Volume", "System volume level", volume,
            { SettingsRepo.setVolumeEnabled(it) }, onTest = {
                EventManager.get().publish(IslandEvent.volume("Volume", "65%", 0,
                    mapOf("level" to 65)))
            })
        FeatureToggle("Screen recording", "App-owned capture indicator", screenRecord,
            { SettingsRepo.setScreenRecordEnabled(it) },
            onRequest = onRequestScreenCapture,
            onTest = {
                EventManager.get().publish(IslandEvent.screenRecord("Screen recording",
                    "Recording your screen", 0,
                    mapOf("recording" to true, "duration" to 30000L), autoDismiss = false))
            })
        FeatureToggle("Voice recording", "Microphone indicator", voiceRecord,
            { SettingsRepo.setVoiceRecordEnabled(it) }, onRequest = onRequestRecordAudio,
            onTest = {
                EventManager.get().publish(IslandEvent.voiceRecord("Voice recording",
                    "Recording audio", 0,
                    mapOf("recording" to true, "duration" to 15000L, "amplitude" to 1200),
                    autoDismiss = false))
            })
        FeatureToggle("Notifications", "Notification listener", notifications,
            { SettingsRepo.setNotificationsEnabled(it) }, onRequest = onRequestPostNotifications,
            onTest = {
                EventManager.get().publish(IslandEvent.notification("New message",
                    "Hello from WhatsApp", 0, mapOf("package" to "com.whatsapp")))
            })
        FeatureToggle("Timers", "Countdown & stopwatch", timers,
            { SettingsRepo.setTimersEnabled(it) }, onTest = {
                EventManager.get().publish(IslandEvent.timer("Timer", "4:20 remaining",
                    0, mapOf("remaining" to 260000L)))
            })
    }
}

@Composable
private fun FeatureToggle(
    title: String, subtitle: String, checked: Boolean,
    onChange: (Boolean) -> Unit,
    onRequest: (() -> Unit)? = null,
    onTest: () -> Unit = {},
) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!checked && onRequest != null) {
            Button(onClick = onRequest) { Text("Enable") }
        } else {
            Switch(checked = checked, onCheckedChange = onChange)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(onClick = onTest) { Text("Test") }
    }
}

/* ============================ Notification Settings ============================ */

@Composable
private fun NotificationSettingsScreen(onRequestAccess: () -> Unit) {
    val ctx = LocalContext.current
    val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val granted = nm.isNotificationListenerGranted(ctx.packageName)

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item { Text("Notifications", style = MaterialTheme.typography.titleMedium) }
        item { Spacer(modifier = Modifier.height(12.dp)) }
        Text("Notifications appear in the island when another app posts one. Grant notification "
            + "access so the island can read app name, title and content. No message text is "
            + "stored or sent anywhere.", style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(text = "Notification access", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.weight(1f))
            Text(if (granted) "Granted" else "Not granted",
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) Color(0xFF15803D) else Color(0xFFB00020))
        }
        if (!granted) {
            Button(onClick = onRequestAccess) { Text("Grant notification access") }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = {
            EventManager.get().publish(IslandEvent.notification("Test notification",
                "This is a test", 0, mapOf("package" to ctx.packageName)))
        }) { Text("Send test notification") }
    }
}

/* ============================ Permissions Screen ============================ */

@Composable
private fun PermissionScreen(
    onRequestOverlay: () -> Unit,
    onRequestRecordAudio: () -> Unit,
    onRequestPhoneState: () -> Unit,
    onRequestPostNotifications: () -> Unit,
) {
    val ctx = LocalContext.current
    val overlayGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
        Settings.canDrawOverlays(ctx) else true
    val audioGranted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO)
        == PackageManager.PERMISSION_GRANTED
    val phoneGranted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_PHONE_STATE)
        == PackageManager.PERMISSION_GRANTED
    val notifGranted = (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        .isNotificationListenerGranted(ctx.packageName)

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item { Text("Permissions", style = MaterialTheme.typography.titleMedium) }
        item { Spacer(modifier = Modifier.height(12.dp)) }
        PermRow("Display over other apps", "Required for the floating island", overlayGranted,
            { onRequestOverlay() })
        PermRow("Notification access", "Read notifications for the island", notifGranted,
            { onRequestAccess() })
        PermRow("Microphone", "Voice recording indicator", audioGranted, { onRequestRecordAudio() })
        PermRow("Phone state", "Call detection", phoneGranted, { onRequestPhoneState() })
        PermRow("Post notifications", "Show notification events",
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED,
            { onRequestPostNotifications() })
    }
}

@Composable
private fun PermRow(title: String, subtitle: String, granted: Boolean, onGrant: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column {
            Text(text = if (granted) "Granted" else "Not granted",
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) Color(0xFF15803D) else Color(0xFFB00020))
            Spacer(modifier = Modifier.height(4.dp))
            if (!granted) Button(onClick = onGrant) { Text("Grant") }
        }
    }
}

/* ============================ Diagnostics Screen ============================ */

@Composable
private fun DiagnosticsScreen() {
    val ctx = LocalContext.current
    val overlayGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
        Settings.canDrawOverlays(ctx) else true
    val audioGranted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO)
        == PackageManager.PERMISSION_GRANTED
    val phoneGranted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_PHONE_STATE)
        == PackageManager.PERMISSION_GRANTED
    val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val notifGranted = nm.isNotificationListenerGranted(ctx.packageName)
    val serviceRunning = IslandFeatureController.isStarted
    val event = EventManager.get().currentEvent()

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item { Text("Diagnostics", style = MaterialTheme.typography.titleMedium) }
        item { Spacer(modifier = Modifier.height(12.dp)) }
        DiagRow("Overlay permission", overlayGranted)
        DiagRow("Notification access", notifGranted)
        DiagRow("Microphone", audioGranted)
        DiagRow("Phone state", phoneGranted)
        DiagRow("Island service running", serviceRunning)
        DiagRow("Island visible", event != null)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = {}) { Text("Refresh diagnostics") }
    }
}

@Composable
private fun DiagRow(title: String, ok: Boolean) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Box(modifier = Modifier.size(10.dp).clip(CircleShape)
            .background(if (ok) Color(0xFF15803D) else Color(0xFFB00020)),
            contentAlignment = Alignment.Center) {
            Text(text = if (ok) "✓" else "✗", style = MaterialTheme.typography.titleSmall,
                color = Color.White)
        }
    }
}

/* ============================ About Screen ============================ */

@Composable
private fun AboutScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("About Dynamic Island", style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(12.dp))
        Text("Version 2.0.0", style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text("A native Android Dynamic Island with music, calls, charging, volume, screen & "
            + "voice recording, notifications, and timers.", style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text("Known limitations", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text("• Android does not expose third-party call/media/recording state to arbitrary apps; " +
            "only this app's own sessions are reported.\n" +
            "• Notification access must be granted by the user in Settings.\n" +
            "• Overlay permission must be granted to show the island outside the app.\n" +
            "• Volume-change callbacks require API 28+.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
