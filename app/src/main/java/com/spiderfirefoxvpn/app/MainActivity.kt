package com.spiderfirefoxvpn.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF171918)
private val Panel = Color(0xFF242726)
private val Panel2 = Color(0xFF303433)
private val Mint = Color(0xFFA9DCD5)
private val Teal = Color(0xFF527D77)
private val TealDark = Color(0xFF203B38)
private val Coral = Color(0xFFAE7968)
private val TextMain = Color(0xFFF1F3F1)
private val TextMuted = Color(0xFFA5AAA7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(23, 25, 24)
        window.navigationBarColor = android.graphics.Color.rgb(23, 25, 24)
        setContent { IridiumApp() }
    }
}

private enum class Tab { Connect, Servers, Stats, Settings }
private data class Server(val country: String, val city: String, val flag: String, val ping: Int)

@Composable
private fun IridiumApp() {
    var tab by remember { mutableStateOf(Tab.Connect) }
    var connected by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf("Germany") }
    var search by remember { mutableStateOf("") }
    var favoriteOnly by remember { mutableStateOf(false) }
    var protocol by remember { mutableStateOf("Auto") }
    val favorites = remember { mutableStateListOf("Germany", "Japan") }
    val servers = remember {
        listOf(
            Server("Germany", "Frankfurt", "🇩🇪", 42),
            Server("Netherlands", "Amsterdam", "🇳🇱", 51),
            Server("Finland", "Helsinki", "🇫🇮", 64),
            Server("France", "Paris", "🇫🇷", 78),
            Server("Japan", "Tokyo", "🇯🇵", 210),
            Server("United States", "New York", "🇺🇸", 118),
            Server("United Kingdom", "London", "🇬🇧", 83)
        )
    }
    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Panel, primary = Mint, onPrimary = TealDark, onBackground = TextMain, onSurface = TextMain, secondary = Teal)) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Color(0xFF202322), tonalElevation = 0.dp, modifier = Modifier.height(76.dp)) {
                val items = listOf(
                    Triple(Tab.Connect, "Connect", Icons.Default.Shield),
                    Triple(Tab.Servers, "Servers", Icons.Default.Public),
                    Triple(Tab.Stats, "Stats", Icons.Default.Leaderboard),
                    Triple(Tab.Settings, "Settings", Icons.Default.WbSunny)
                )
                items.forEach { (destination, label, icon) ->
                    NavigationBarItem(
                        selected = tab == destination, onClick = { tab = destination },
                        icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(21.dp)) },
                        label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = TealDark, selectedTextColor = TextMain, indicatorColor = Mint, unselectedIconColor = TextMuted, unselectedTextColor = TextMuted)
                    )
                }
            }
        }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    Tab.Connect -> ConnectScreen(connected, servers.firstOrNull { it.country == selected } ?: servers[0], protocol, { protocol = it }, { connected = !connected }, { tab = Tab.Servers })
                    Tab.Servers -> ServersScreen(servers, selected, search, favoriteOnly, favorites,
                        { search = it }, { favoriteOnly = it },
                        { name -> if (name in favorites) favorites.remove(name) else favorites.add(name) },
                        { selected = it; tab = Tab.Connect })
                    Tab.Stats -> StatsScreen(connected)
                    Tab.Settings -> SettingsScreen()
                }
            }
        }
    }
}

@Composable
private fun BrandHeader(showActions: Boolean = true, title: String = "VPN", onBack: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            RoundIcon(Icons.Default.ArrowBack, onBack, 48, Panel2)
            Spacer(Modifier.width(14.dp))
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        } else {
            Column(Modifier.weight(1f)) {
                Text("IRIDIUM", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                Text("VPN", color = TextMain, fontSize = 34.sp, fontWeight = FontWeight.Medium, lineHeight = 38.sp)
            }
            if (showActions) {
                RoundIcon(Icons.Default.Bolt, {}, 48, Panel2)
                Spacer(Modifier.width(9.dp))
                RoundIcon(Icons.Default.WbSunny, {}, 48, Teal)
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, size: Int = 42, color: Color = Panel2) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(color).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = TextMain, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun ConnectScreen(connected: Boolean, selected: Server, protocol: String, onProtocol: (String) -> Unit, onToggle: () -> Unit, onServers: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        BrandHeader()
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(30.dp)).background(if (connected) Teal else Panel), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 17.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.clip(CircleShape).background(if (connected) TealDark else Coral).padding(horizontal = 15.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).background(if (connected) Mint else Color(0xFFFFD0C1), CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text(if (connected) "Connected" else "Not protected", color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                        BlobShape(Modifier.fillMaxSize(), if (connected) Color(0xFFA9DCD5) else Color(0xFF303433))
                        IconButton(onClick = onToggle, modifier = Modifier.size(100.dp)) {
                            Icon(Icons.Default.PowerSettingsNew, contentDescription = "Connect", tint = if (connected) TealDark else Mint, modifier = Modifier.size(58.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(if (connected) "00:24:18" else "Tap to connect", fontSize = 27.sp, fontWeight = FontWeight.SemiBold, color = TextMain)
                    Text(if (connected) "Session active" else "Your connection is exposed", color = if (connected) Color(0xFFE0F1EE) else TextMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.height(22.dp))
                    if (connected) WaveLine(Modifier.fillMaxWidth().height(28.dp))
                    else Box(Modifier.fillMaxWidth(.82f).height(3.dp).background(Panel2))
                    Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                TrafficCard("Download", "—", Icons.Default.ArrowDownward, Teal, Modifier.weight(1f))
                TrafficCard("Upload", "—", Icons.Default.ArrowUpward, Coral, Modifier.weight(1f))
            }
            Spacer(Modifier.height(9.dp))
            Surface(Modifier.fillMaxWidth().clickable { onServers() }, color = Panel, shape = RoundedCornerShape(22.dp)) {
                Row(Modifier.padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(selected.flag, fontSize = 27.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(selected.country, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(selected.city + " · " + selected.ping + " ms", color = TextMuted, fontSize = 11.sp)
                    }
                    RoundIcon(Icons.Default.ChevronRight, onServers, 38, Mint)
                }
            }
            Spacer(Modifier.height(9.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf("Auto", "WireGuard", "OpenVPN").forEach { item ->
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (protocol == item) Mint else Color.Transparent).clickable { onProtocol(item) }.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text(item, color = if (protocol == item) TealDark else TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun BlobShape(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val points = 40
        for (i in 0..points) {
            val angle = (Math.PI * 2.0 * i / points) - Math.PI / 2.0
            val wave = if (i % 5 == 0) 1.08f else if (i % 5 == 2) .94f else 1f
            val radius = size.minDimension * .46f * wave
            val x = cx + kotlin.math.cos(angle).toFloat() * radius
            val y = cy + kotlin.math.sin(angle).toFloat() * radius
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color)
    }
}

@Composable
private fun WaveLine(modifier: Modifier) {
    Canvas(modifier) {
        val path = Path()
        val mid = size.height / 2f
        path.moveTo(0f, mid)
        val segment = size.width / 8f
        for (i in 0 until 8) {
            val x = i * segment
            val direction = if (i % 2 == 0) -1f else 1f
            path.cubicTo(x + segment * .25f, mid + 13f * direction, x + segment * .75f, mid + 13f * direction, x + segment, mid)
        }
        drawPath(path, Mint, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
    }
}

@Composable
private fun TrafficCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, modifier: Modifier) {
    Surface(modifier, color = Panel, shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(tint, CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = TextMain, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, color = TextMuted, fontSize = 11.sp)
                Text(value, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun ServersScreen(servers: List<Server>, selected: String, search: String, favoriteOnly: Boolean, favorites: List<String>, onSearch: (String) -> Unit, onFavoriteOnly: (Boolean) -> Unit, onFavorite: (String) -> Unit, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        BrandHeader(showActions = false, title = "Servers", onBack = { onSelect(selected) })
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            OutlinedTextField(value = search, onValueChange = onSearch, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search country or city", color = TextMuted, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = TextMuted) }, singleLine = true, shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Panel2, unfocusedContainerColor = Panel2, focusedBorderColor = Panel2, unfocusedBorderColor = Panel2, focusedTextColor = TextMain, unfocusedTextColor = TextMain, cursorColor = Mint))
            Spacer(Modifier.height(10.dp))
            Surface(Modifier.fillMaxWidth(), color = Teal, shape = RoundedCornerShape(25.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("SMART CONNECT", color = Color(0xFFD4E8E4), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Spacer(Modifier.height(7.dp))
                    Text("Fastest server", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text("Picks the best route for you", fontSize = 12.sp, color = Color(0xFFE0EEEB))
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.clip(CircleShape).background(Mint).clickable { onSelect("Germany") }.padding(horizontal = 17.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bolt, null, tint = TealDark, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Connect", color = TealDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(13.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Selected", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                FilterChip(selected = favoriteOnly, onClick = { onFavoriteOnly(!favoriteOnly) }, label = { Text("Favorites", fontSize = 11.sp) })
            }
            val current = servers.firstOrNull { it.country == selected } ?: servers[0]
            ServerRow(current, true, current.country in favorites, { onFavorite(current.country) }, { onSelect(current.country) })
            Spacer(Modifier.height(10.dp))
            Text("All locations", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp), contentPadding = PaddingValues(top = 7.dp, bottom = 12.dp)) {
                val filtered = servers.filter { it.country != selected }.filter { it.country.contains(search, true) || it.city.contains(search, true) }.filter { !favoriteOnly || it.country in favorites }
                items(filtered) { server -> ServerRow(server, false, server.country in favorites, { onFavorite(server.country) }, { onSelect(server.country) }) }
                if (filtered.isEmpty()) item { Text("No locations found", color = TextMuted, modifier = Modifier.padding(16.dp)) }
            }
        }
    }
}

@Composable
private fun ServerRow(server: Server, selected: Boolean, favorite: Boolean, onFavorite: () -> Unit, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().clickable { onClick() }, color = Panel, shape = RoundedCornerShape(if (selected) 25.dp else 12.dp), border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, Mint) else null) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(server.flag, fontSize = 25.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(server.country, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(server.city + " · " + server.ping + " ms", color = TextMuted, fontSize = 11.sp)
            }
            if (selected) {
                Box(Modifier.size(36.dp).background(Mint, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.Check, null, tint = TealDark) }
            } else {
                IconButton(onClick = onFavorite, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.Star, null, tint = if (favorite) Mint else TextMuted, modifier = Modifier.size(19.dp)) }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(start = 4.dp)) {
                    repeat(3) { index -> Box(Modifier.width(4.dp).height((7 + index * 4).dp).background(if (index < 2) Mint else TextMuted, CircleShape)) }
                }
            }
        }
    }
}

@Composable
private fun StatsScreen(connected: Boolean) {
    Column(Modifier.fillMaxSize()) {
        BrandHeader()
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Traffic overview", color = Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Download", "—", Icons.Default.ArrowDownward, Teal, Modifier.weight(1f))
                MetricTile("Upload", "—", Icons.Default.ArrowUpward, Coral, Modifier.weight(1f))
            }
            Surface(Modifier.fillMaxWidth(), color = Panel, shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Session", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(15.dp))
                    Text(if (connected) "00:24:18" else "00:00:00", fontSize = 29.sp, fontWeight = FontWeight.SemiBold)
                    Text("Connection time", color = TextMuted, fontSize = 12.sp)
                    HorizontalDivider(Modifier.padding(vertical = 16.dp), color = Panel2)
                    Text("Data transferred", color = TextMuted, fontSize = 12.sp)
                    Text("—", fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, modifier: Modifier) {
    Surface(modifier, color = Panel, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(15.dp)) {
            Box(Modifier.size(36.dp).background(tint, CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = TextMain) }
            Spacer(Modifier.height(12.dp))
            Text(label, color = TextMuted, fontSize = 11.sp)
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SettingsScreen() {
    var notifications by remember { mutableStateOf(true) }
    var autoConnect by remember { mutableStateOf(false) }
    var killSwitch by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        BrandHeader()
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("PREFERENCES", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            PreferenceRow("Notifications", "Connection status alerts", notifications) { notifications = it }
            PreferenceRow("Auto-connect", "Connect on app launch", autoConnect) { autoConnect = it }
            PreferenceRow("Kill switch", "Network protection setting", killSwitch) { killSwitch = it }
            Spacer(Modifier.height(8.dp))
            Surface(Modifier.fillMaxWidth(), color = Panel, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(17.dp)) {
                    Text("About IRIDIUM", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(7.dp))
                    Text("Version 1.0.0", color = TextMuted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun PreferenceRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = Panel, shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(horizontal = 15.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, color = TextMuted, fontSize = 11.sp)
            }
            Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedThumbColor = TealDark, checkedTrackColor = Mint))
        }
    }
}
