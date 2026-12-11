package com.example.dynamicisland

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Dynamic Island", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("Companion app for the Dynamic Island overlay.")
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this@MainActivity)) {
                                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${this@MainActivity.packageName}")))
                            }
                        }) { Text("Grant overlay permission") }
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { startService(Intent(this@MainActivity, IslandService::class.java)) }) { Text("Start island") }
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { stopService(Intent(this@MainActivity, IslandService::class.java)) }) { Text("Stop island") }
                    }
                }
            }
        }
    }
}
