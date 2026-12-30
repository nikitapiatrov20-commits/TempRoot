package dev.temproot

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.BufferedReader
import java.io.InputStreamReader

private val Bg = Color(0xFF0D0E11)
private val Panel = Color(0xFF181A1F)
private val Stroke = Color(0xFF292C33)
private val Muted = Color(0xFF9A9DA7)
private val Accent = Color(0xFF45D88A)

data class DeviceReport(
    val manufacturer: String, val model: String, val device: String,
    val android: String, val sdk: String, val patch: String,
    val kernel: String, val abi: String, val root: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Bg, surface = Panel, primary = Accent,
                    onPrimary = Color(0xFF07130C), onBackground = Color.White,
                    onSurface = Color.White, onSurfaceVariant = Muted,
                    outline = Stroke
                )
            ) {
                var report by remember { mutableStateOf(scanDevice()) }
                TempRootApp(report = report, onRefresh = { report = scanDevice() })
            }
        }
    }
}

private fun readRootStatus(): String {
    // Read-only heuristic. Never invokes su or attempts privilege escalation.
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
        Build.MANUFACTURER.orEmpty(), Build.MODEL.orEmpty(), Build.DEVICE.orEmpty(),
        Build.VERSION.RELEASE.orEmpty(), Build.VERSION.SDK_INT.toString(),
        Build.VERSION.SECURITY_PATCH ?: "Unavailable", kernel.ifBlank { "Unavailable" },
        Build.SUPPORTED_ABIS.joinToString(), readRootStatus()
    )
}

@Composable
private fun TempRootApp(report: DeviceReport, onRefresh: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    Scaffold(
        containerColor = Bg,
        topBar = {
            Row(
                Modifier.fillMaxWidth().background(Bg).padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("TempRoot", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Surface(color = Panel, shape = RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
                    Text("0.2", Modifier.padding(horizontal = 13.dp, vertical = 6.dp), color = Muted)
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Bg, contentColor = Muted) {
                val labels = listOf("Главная", "Журнал", "Настройки")
                val symbols = listOf("⌂", "▤", "⚙")
                labels.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Text(symbols[index], style = MaterialTheme.typography.titleLarge) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White, selectedTextColor = Color.White,
                            indicatorColor = Panel, unselectedIconColor = Muted, unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
    ) { padding ->
        when (tab) {
            0 -> HomeScreen(report, onRefresh, Modifier.padding(padding))
            1 -> JournalScreen(report, Modifier.padding(padding))
            else -> SettingsScreen(Modifier.padding(padding))
        }
    }
}

@Composable
private fun HomeScreen(report: DeviceReport, onRefresh: () -> Unit, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboardManager.current
    val summary = "Device: ${report.manufacturer} ${report.model}\nAndroid: ${report.android} (API ${report.sdk})\nPatch: ${report.patch}\nKernel: ${report.kernel}\nABI: ${report.abi}\nRoot check: ${report.root}"
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${report.manufacturer} ${report.model}".trim().ifBlank { "Android device" },
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(7.dp))
                Pill("Android ${report.android}  ·  ${report.manufacturer}")
            }
            TextButton(onClick = { clipboard.setText(AnnotatedString(summary)) }) {
                Text("⇄", color = Muted, style = MaterialTheme.typography.headlineSmall)
            }
        }
        Surface(
            color = Panel, shape = RoundedCornerShape(26.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)
        ) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).background(Accent, RoundedCornerShape(50)))
                    Spacer(Modifier.width(10.dp))
                    Text("Диагностика готова", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Text("Сведения об устройстве собраны. Проверка работает в режиме только чтения.",
                    color = Muted, style = MaterialTheme.typography.bodyMedium)
                Text("Статус root: не подтверждён", color = Accent, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).height(6.dp).background(Accent, RoundedCornerShape(50)))
                    Box(Modifier.weight(1f).height(6.dp).background(Stroke, RoundedCornerShape(50)))
                }
                TextButton(onClick = { clipboard.setText(AnnotatedString(summary)) }) {
                    Text("Скопировать отчёт →", color = Accent)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Система", style = MaterialTheme.typography.titleMedium, color = Muted)
            Spacer(Modifier.weight(1f))
            Pill("API ${report.sdk}")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Ядро", report.kernel, Modifier.weight(1f))
            MetricCard("Архитектура", report.abi, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Android", "Android ${report.android}", Modifier.weight(1f))
            MetricCard("Патч", report.patch, Modifier.weight(1f))
        }
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Совместимость", fontWeight = FontWeight.SemiBold)
                Text("Каталог CVE будет показывать только проверенные сведения о затронутых компонентах и патчах производителя.",
                    color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
        Button(
            onClick = onRefresh, modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFF2F2F4), contentColor = Color(0xFF111216)
            )
        ) { Text("↻   Проверить устройство", fontWeight = FontWeight.Bold) }
        Text("TempRoot пока выполняет диагностику. Получение root не реализовано.",
            color = Muted, style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Pill(text: String) {
    Surface(color = Color(0xFF20232B), shape = RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = Muted, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Panel, shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("◈  $label", color = Muted, style = MaterialTheme.typography.bodyMedium)
            Text(value.ifBlank { "Недоступно" }, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun JournalScreen(report: DeviceReport, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Журнал", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Последняя диагностика", fontWeight = FontWeight.SemiBold)
                Text("${report.manufacturer} ${report.model} · Android ${report.android}", color = Muted)
                Text("Kernel: ${report.kernel}", color = Muted)
                Text("Проверка завершена. Эксплуатация уязвимостей не выполнялась.", color = Muted)
            }
        }
    }
}

@Composable
private fun SettingsScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Настройки", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Stroke)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TempRoot 0.2", fontWeight = FontWeight.SemiBold)
                Text("Режим диагностики · Android 10–16", color = Muted)
                Text("Все проверки в этой версии не изменяют системные разделы и не запрашивают привилегии.", color = Muted)
            }
        }
    }
}



