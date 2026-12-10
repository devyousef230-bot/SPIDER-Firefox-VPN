package com.spiderfirefoxvpn.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF0A0F1D)
private val Panel = Color(0xFF141D30)
private val Muted = Color(0xFF91A0B8)
private val Cyan = Color(0xFF51D6E8)
private val Lime = Color(0xFF9BE7A5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SpiderApp() }
    }
}

private enum class Tab(val label: String) { Home("Home"), Servers("Servers"), Stats("Stats"), Settings("Settings") }
private data class Server(val name: String, val city: String, val flag: String, val ping: Int, val load: Int)

@Composable
private fun SpiderApp() {
    var tab by remember { mutableStateOf(Tab.Home) }
    var connected by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf("Singapore") }
    var search by remember { mutableStateOf("") }
    var favoriteOnly by remember { mutableStateOf(false) }
    var showDisconnect by remember { mutableStateOf(false) }
    val servers = remember { listOf(
        Server("Singapore", "Singapore", "🇸🇬", 24, 18),
        Server("Germany", "Frankfurt", "🇩🇪", 86, 42),
        Server("United States", "New York", "🇺🇸", 142, 63),
        Server("Japan", "Tokyo", "🇯🇵", 51, 27),
        Server("United Kingdom", "London", "🇬🇧", 98, 35),
        Server("Netherlands", "Amsterdam", "🇳🇱", 91, 22)
    ) }
    var favorites by remember { mutableStateOf(setOf("Singapore", "Japan")) }
    MaterialTheme(colorScheme = darkColorScheme(background = Ink, surface = Panel, primary = Cyan, onBackground = Color.White, onSurface = Color.White, secondary = Lime)) {
        Scaffold(containerColor = Ink, bottomBar = {
            NavigationBar(containerColor = Panel, contentColor = Muted) {
                Tab.values().forEach { item ->
                    NavigationBarItem(selected = tab == item, onClick = { tab = item }, icon = {
                        Icon(when (item) {
                            Tab.Home -> Icons.Default.Home
                            Tab.Servers -> Icons.Default.Public
                            Tab.Stats -> Icons.Default.BarChart
                            Tab.Settings -> Icons.Default.Settings
                        }, contentDescription = item.label)
                    }, label = { Text(item.label) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Cyan, selectedTextColor = Cyan, indicatorColor = Cyan.copy(alpha = .12f), unselectedIconColor = Muted, unselectedTextColor = Muted))
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    Tab.Home -> HomeScreen(connected, selected, onPower = { if (connected) showDisconnect = true else connected = true }, onChoose = { tab = Tab.Servers })
                    Tab.Servers -> ServersScreen(servers, selected, search, favoriteOnly, favorites, { search = it }, { favoriteOnly = it }, { name -> favorites = if (name in favorites) favorites - name else favorites + name }, { selected = it; tab = Tab.Home })
                    Tab.Stats -> StatsScreen(connected)
                    Tab.Settings -> SettingsScreen()
                }
            }
        }
        if (showDisconnect) AlertDialog(onDismissRequest = { showDisconnect = false }, title = { Text("Disconnect demo?") }, text = { Text("This only changes the demo interface. No VPN tunnel is running.") }, confirmButton = { TextButton(onClick = { connected = false; showDisconnect = false }) { Text("Disconnect") } }, dismissButton = { TextButton(onClick = { showDisconnect = false }) { Text("Cancel") } }, containerColor = Panel, titleContentColor = Color.White, textContentColor = Muted)
    }
}

@Composable
private fun Header(subtitle: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).background(Brush.linearGradient(listOf(Cyan, Color(0xFF5476F5))), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.Language, null, tint = Ink) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("SPIDER", fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
        Surface(color = Color(0xFF342B20), shape = RoundedCornerShape(30.dp)) { Text("DEMO", color = Color(0xFFFFC46B), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) }
    }
}

@Composable
private fun HomeScreen(connected: Boolean, selected: String, onPower: () -> Unit, onChoose: () -> Unit) {
    Header("Firefox VPN • Interface preview")
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(20.dp))
        Text(if (connected) "Demo session active" else "Your digital space", color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(30.dp))
        Box(Modifier.size(238.dp).background(Brush.radialGradient(listOf(Cyan.copy(alpha = .18f), Color.Transparent)), CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(178.dp).background(Color(0xFF17243A), CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(142.dp).background(Brush.linearGradient(listOf(Color(0xFF1B354B), Color(0xFF132136))), CircleShape), contentAlignment = Alignment.Center) {
                    IconButton(onClick = onPower, modifier = Modifier.size(112.dp).background(if (connected) Lime.copy(alpha = .18f) else Cyan.copy(alpha = .14f), CircleShape)) { Icon(Icons.Default.PowerSettingsNew, null, tint = if (connected) Lime else Cyan, modifier = Modifier.size(52.dp)) }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(if (connected) "CONNECTED (SIMULATED)" else "TAP TO CONNECT", fontWeight = FontWeight.Bold, color = if (connected) Lime else Color.White, letterSpacing = 1.5.sp)
        Text(if (connected) "This is a visual demo only" else "Choose a location to preview", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 7.dp))
        Spacer(Modifier.height(28.dp))
        Surface(Modifier.fillMaxWidth().clickable { onChoose() }, color = Panel, shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Public, null, tint = Cyan); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text("Selected location", color = Muted, fontSize = 11.sp); Text(selected, fontWeight = FontWeight.SemiBold) }
                Icon(Icons.Default.ChevronRight, null, tint = Muted)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("LATENCY", if (connected) "24 ms" else "--", Modifier.weight(1f))
            MetricCard("DOWNLOAD", if (connected) "0.0 MB" else "--", Modifier.weight(1f))
            MetricCard("UPLOAD", if (connected) "0.0 MB" else "--", Modifier.weight(1f))
        }
        Spacer(Modifier.weight(1f))
        Text("Preview only • No traffic is routed or protected", color = Color(0xFFFFC46B), fontSize = 11.sp, modifier = Modifier.padding(bottom = 18.dp))
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Panel, shape = RoundedCornerShape(15.dp)) {
        Column(Modifier.padding(vertical = 14.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp)); Text(value, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun ServersScreen(servers: List<Server>, selected: String, search: String, favoriteOnly: Boolean, favorites: Set<String>, onSearch: (String) -> Unit, onFavoriteOnly: (Boolean) -> Unit, onFavorite: (String) -> Unit, onSelect: (String) -> Unit) {
    Header("Choose your demo location")
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        OutlinedTextField(value = search, onValueChange = onSearch, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Search locations…", color = Muted) }, leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) }, singleLine = true, shape = RoundedCornerShape(15.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Cyan, unfocusedBorderColor = Panel, focusedTextColor = Color.White, unfocusedTextColor = Color.White, cursorColor = Cyan))
        Row(Modifier.fillMaxWidth().padding(vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Locations", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            FilterChip(selected = favoriteOnly, onClick = { onFavoriteOnly(!favoriteOnly) }, label = { Text("Favorites") }, leadingIcon = { Icon(Icons.Default.Star, null, modifier = Modifier.size(16.dp)) })
        }
        val filtered = servers.filter { it.name.contains(search, true) || it.city.contains(search, true) }.filter { !favoriteOnly || it.name in favorites }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            items(filtered) { server ->
                Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { onSelect(server.name) }) {
                    Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(server.flag, fontSize = 25.sp); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Text(server.name, fontWeight = FontWeight.SemiBold); Text("${server.city}  •  ${server.ping} ms", color = Muted, fontSize = 12.sp) }
                        Column(horizontalAlignment = Alignment.End) {
                            IconButton(onClick = { onFavorite(server.name) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Star, null, tint = if (server.name in favorites) Color(0xFFFFC46B) else Muted) }
                            Text("${server.load}% load", color = Muted, fontSize = 10.sp)
                        }
                        if (server.name == selected) Icon(Icons.Default.CheckCircle, null, tint = Cyan, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
            if (filtered.isEmpty()) item { Text("No locations found.", color = Muted, modifier = Modifier.padding(20.dp)) }
        }
    }
}

@Composable
private fun StatsScreen(connected: Boolean) {
    Header("Session overview")
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("YOUR ACTIVITY", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("SESSION TIME", if (connected) "00:01" else "00:00", Modifier.weight(1f))
            MetricCard("DATA USED", "0.0 MB", Modifier.weight(1f))
        }
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("Traffic overview", fontWeight = FontWeight.Bold); Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.ArrowDownward, null, tint = Cyan); Text("  Download", color = Muted, modifier = Modifier.weight(1f)); Text("0.0 MB", fontWeight = FontWeight.Bold) }
                HorizontalDivider(Modifier.padding(vertical = 14.dp), color = Color(0xFF28354A))
                Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.ArrowUpward, null, tint = Lime); Text("  Upload", color = Muted, modifier = Modifier.weight(1f)); Text("0.0 MB", fontWeight = FontWeight.Bold) }
            }
        }
        Text("All values on this page are sample UI values, not measured network traffic.", color = Color(0xFFFFC46B), fontSize = 12.sp)
    }
}

@Composable
private fun SettingsScreen() {
    Header("Customize your experience")
    var notifications by remember { mutableStateOf(true) }
    var autoConnect by remember { mutableStateOf(false) }
    var darkMode by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("PREFERENCES", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
        SettingRow("Notifications", "Demo preference switch", notifications) { notifications = it }
        SettingRow("Auto-connect", "Visual preference only", autoConnect) { autoConnect = it }
        SettingRow("Dark appearance", "Interface theme preview", darkMode) { darkMode = it }
        Spacer(Modifier.height(12.dp))
        Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(17.dp)) {
                Text("About SPIDER", fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp))
                Text("Version 1.0.0 • UI prototype", color = Muted, fontSize = 12.sp); Spacer(Modifier.height(10.dp))
                Text("This app currently contains no VPN engine, VPN service, encryption, or network-routing feature. Do not rely on it for privacy or security.", color = Color(0xFFFFC46B), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Muted, fontSize = 11.sp) }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
