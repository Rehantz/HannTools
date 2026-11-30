package com.hannzy.mapper.ui

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hannzy.mapper.core.Store
import com.hannzy.mapper.service.MapperAccessibilityService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Store.init(this)
        setContent {
            HannzyTheme {
                Surface(Modifier.fillMaxSize()) {
                    Dashboard {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                }
            }
        }
    }
}

@Composable
private fun Dashboard(openSettings: () -> Unit) {
    var name by remember { mutableStateOf("") }
    Column(
        Modifier
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("HANNZY MAPPER", style = MaterialTheme.typography.headlineMedium, color = Accent)

        Section("Mapper service") {
            val on = MapperAccessibilityService.running
            Text(if (on) "Running. Use the floating H button over any app." else "Off")
            Text(
                "The service reads physical keyboard presses and performs touches for you. " +
                    "It does not read screen content or send data anywhere.",
                style = MaterialTheme.typography.bodySmall,
            )
            Button(openSettings) { Text("Open accessibility settings") }
        }

        Section("Profiles") {
            Store.profiles.forEachIndexed { i, p ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(i == Store.activeIndex, onClick = { Store.select(i) })
                    Text("${p.name} (${p.bindings.size} controls)")
                }
            }
            OutlinedTextField(
                name, { name = it },
                label = { Text("New profile name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row {
                TextButton({ Store.addProfile(name); name = "" }) { Text("Add") }
                TextButton({ Store.deleteActive() }, enabled = Store.profiles.size > 1) {
                    Text("Delete selected")
                }
            }
        }

        Section("Virtual mouse") {
            Text("Sensitivity: %.1f".format(Store.sensitivity))
            Slider(Store.sensitivity, { Store.updateSensitivity(it) }, valueRange = 0.5f..4f)
        }

        Section("How to use") {
            Text(
                "1. Turn on the service.\n" +
                    "2. Open your app or game.\n" +
                    "3. Tap H, then Edit keys. Place controls and Save.\n" +
                    "4. Tap H, then Mapping: ON.\n" +
                    "Turn mapping OFF before typing in chat."
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

