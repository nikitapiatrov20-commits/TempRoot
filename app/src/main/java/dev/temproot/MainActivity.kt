package dev.temproot

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.BufferedReader
import java.io.InputStreamReader

data class DeviceReport(
    val manufacturer: String,
    val model: String,
    val device: String,
    val android: String,
    val sdk: String,
    val patch: String,
    val kernel: String,
    val abi: String,
    val root: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var report by remember { mutableStateOf(scanDevice()) }
                TempRootScreen(report = report, onRefresh = { report = scanDevice() })
            }
        }
    }
}

private fun readRootStatus(): String {
    // Non-invasive check only: does not request or invoke su.
    val paths = listOf("/system/xbin/su", "/system/bin/su", "/sbin/su")
    val present = paths.any { java.io.File(it).exists() }
    val tags = Build.TAGS.orEmpty().contains("test-keys", ignoreCase = true)
    return when {
        present -> "Possible su binary found (not verified)"
        tags -> "test-keys build (not proof of root)"
        else -> "No common su binary detected (root may still exist)"
    }
}

private fun scanDevice(): DeviceReport {
    val kernel = try {
        BufferedReader(InputStreamReader(Runtime.getRuntime().exec("uname -r").inputStream))
            .use { it.readLine().orEmpty() }
    } catch (_: Exception) { "Unavailable" }

    return DeviceReport(
        manufacturer = Build.MANUFACTURER.orEmpty(),
        model = Build.MODEL.orEmpty(),
        device = Build.DEVICE.orEmpty(),
        android = Build.VERSION.RELEASE.orEmpty(),
        sdk = Build.VERSION.SDK_INT.toString(),
        patch = Build.VERSION.SECURITY_PATCH ?: "Unavailable",
        kernel = kernel.ifBlank { "Unavailable" },
        abi = Build.SUPPORTED_ABIS.joinToString(),
        root = readRootStatus()
    )
}

@OptIn(ExperimentalMaterial3Api::class) 
@Composable
private fun TempRootScreen(report: DeviceReport, onRefresh: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TempRoot 0.1") },
                actions = { Text("DEVICE ANALYZER", style = MaterialTheme.typography.labelSmall) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Universal Android diagnostics", style = MaterialTheme.typography.titleLarge)
            Text("Read-only device inventory • Android 10–16", color = MaterialTheme.colorScheme.onSurfaceVariant)
            InfoCard("Device", listOf(
                "Manufacturer" to report.manufacturer,
                "Model" to report.model,
                "Device codename" to report.device,
                "Android" to "Android ${report.android} (API ${report.sdk})",
                "Security patch" to report.patch
            ))
            InfoCard("Kernel & architecture", listOf(
                "Kernel release" to report.kernel,
                "Supported ABIs" to report.abi
            ))
            InfoCard("Root status", listOf("Detection" to report.root))
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("CVE compatibility", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "No exploit is run. CVE applicability requires verified affected-component, kernel and vendor-patch data. This first build only collects device facts.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("Status: awaiting verified CVE catalog", color = MaterialTheme.colorScheme.primary)
                }
            }
            Button(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) {
                Text("Rescan device")
            }
            Text(
                "TempRoot is a diagnostic prototype. Root detection is heuristic and may produce false negatives.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InfoCard(title: String, rows: List<Pair<String, String>>) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            rows.forEach { (label, value) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value.ifBlank { "Unavailable" }, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
