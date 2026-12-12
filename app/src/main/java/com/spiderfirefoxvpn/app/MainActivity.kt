package com.spiderfirefoxvpn.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import java.util.UUID

private val Mint = Color(0xFFA9DCD5)
private val DarkBg = Color(0xFF171918)
private val DarkPanel = Color(0xFF242726)
private val DarkText = Color(0xFFF1F3F1)
private val Muted = Color(0xFFA5AAA7)
private val TealDark = Color(0xFF203B38)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SpiderApp() }
    }
}

private enum class Tab { Connect, Servers, Stats, Settings }
private enum class ConnectionState { Disconnected, Connecting, Connected, Error }
private data class Server(val country: String, val city: String, val flag: String, val ping: Int)

@Composable
private fun SpiderApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("spider_settings", 0) }
    var tab by remember { mutableStateOf(Tab.Connect) }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark_theme", true)) }
    var connection by remember { mutableStateOf(ConnectionState.Disconnected) }
    var selectedServer by remember { mutableStateOf("Germany") }
    var selectedType by remember { mutableStateOf(prefs.getString("connection_type", "Auto") ?: "Auto") }
    val installationId = remember {
        prefs.getString("installation_id", null) ?: UUID.randomUUID().toString().replace("-", "").take(16).uppercase().also {
            prefs.edit().putString("installation_id", it).apply()
        }
    }
    var typeDialog by remember { mutableStateOf(false) }
    var bypassIr by remember { mutableStateOf(prefs.getBoolean("bypass_ir", false)) }
    var scanner by remember { mutableStateOf(prefs.getBoolean("scanner", false)) }
    var connectOnLaunch by remember { mutableStateOf(prefs.getBoolean("connect_on_launch", false)) }
    var aetherTransport by remember { mutableStateOf(false) }
    var sni by remember { mutableStateOf("") }
    var ip by remember { mutableStateOf("") }
    val sniEntries = remember { mutableStateListOf<String>() }
    val ipEntries = remember { mutableStateListOf<String>() }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var accountMessage by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }
    val favorites = remember { mutableStateListOf("Germany", "Japan") }
    val importedConfigs = remember { mutableStateListOf<String>() }
    var notice by remember { mutableStateOf("VPN engine is not configured in this build.") }
    val servers = remember { listOf(
        Server("Germany", "Frankfurt", "🇩🇪", 42), Server("Netherlands", "Amsterdam", "🇳🇱", 51),
        Server("Finland", "Helsinki", "🇫🇮", 64), Server("France", "Paris", "🇫🇷", 78),
        Server("Japan", "Tokyo", "🇯🇵", 210), Server("United States", "New York", "🇺🇸", 118),
        Server("United Kingdom", "London", "🇬🇧", 83)
    ) }

    LaunchedEffect(selectedType) {
        if (selectedType != "Custom" && tab == Tab.Servers) tab = Tab.Settings
    }

    LaunchedEffect(connection) {
        if (connection == ConnectionState.Connecting) {
            delay(700)
            connection = ConnectionState.Error
            notice = "VPN engine unavailable. No VPN tunnel was started."
        }
    }

    val scheme = if (dark) darkColorScheme(
        primary = Mint, onPrimary = TealDark, background = DarkBg, surface = DarkPanel,
        onBackground = DarkText, onSurface = DarkText, secondary = Mint
    ) else lightColorScheme(
        primary = Color(0xFF397B72), onPrimary = Color.White, background = Color(0xFFF3F6F5),
        surface = Color.White, onBackground = Color(0xFF18201E), onSurface = Color(0xFF18201E)
    )

    MaterialTheme(colorScheme = scheme) {
        Scaffold(
            containerColor = scheme.background,
            bottomBar = {
                AnimatedBottomBar(tab = tab, showServers = selectedType == "Custom", onSelect = { tab = it })
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    Tab.Connect -> ConnectPage(
                        connection, servers.first { it.country == selectedServer },
                        onConnect = { connection = ConnectionState.Connecting; notice = "Connecting…" },
                        onBolt = {
                            selectedType = "Auto"
                            prefs.edit().putString("connection_type", "Auto").apply()
                            selectedServer = servers.minBy { it.ping }.country
                            connection = ConnectionState.Connecting
                            notice = "Auto selected the lowest sample ping location."
                        },
                        onTheme = { dark = !dark; prefs.edit().putBoolean("dark_theme", dark).apply() },
                        dark, { if (selectedType == "Custom") tab = Tab.Servers else notice = "Select Custom type to open the server list." }, notice
                    )
                    Tab.Servers -> ServersPage(
                        servers, selectedServer, search, favoritesOnly, favorites, importedConfigs,
                        { search = it }, { favoritesOnly = it },
                        { if (it in favorites) favorites.remove(it) else favorites.add(it) },
                        { selectedServer = it; tab = Tab.Connect },
                        {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clipText = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                            if (clipText.isNotBlank()) importedConfigs.add(clipText) else notice = "Clipboard is empty."
                        },
                        {
                            GmsBarcodeScanning.getClient(context).startScan()
                                .addOnSuccessListener { barcode -> barcode.rawValue?.trim()?.takeIf { it.isNotBlank() }?.let(importedConfigs::add) }
                                .addOnFailureListener { notice = "QR scan cancelled or unavailable." }
                        }
                    )
                    Tab.Stats -> StatsPage()
                    Tab.Settings -> SettingsPage(
                        selectedType, { typeDialog = true },
                        aetherTransport, { aetherTransport = it },
                        bypassIr, { bypassIr = it; prefs.edit().putBoolean("bypass_ir", it).apply() },
                        scanner, { scanner = it; prefs.edit().putBoolean("scanner", it).apply() },
                        connectOnLaunch, { connectOnLaunch = it; prefs.edit().putBoolean("connect_on_launch", it).apply() },
                        sni, { sni = it }, sniEntries, ip, { ip = it }, ipEntries,
                        email, { email = it }, password, { password = it },
                        accountMessage, { accountMessage = it },
                        installationId
                    )
                }
            }
        }

        if (typeDialog) {
            AlertDialog(
                onDismissRequest = { typeDialog = false },
                title = { Text("Connection Type") },
                text = {
                    Column {
                        listOf("Tor", "Opera", "VeePN", "Aether", "Psiphon", "Firefox", "Auto", "Custom", "MITM").forEach { type ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedType = type
                                        prefs.edit().putString("connection_type", type).apply()
                                        typeDialog = false
                                    }.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(type, Modifier.weight(1f))
                                if (selectedType == type) Icon(Icons.Default.Check, null, tint = scheme.primary)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { typeDialog = false }) { Text("Close") } }
            )
        }
    }
}

@Composable
private fun Header(title: String = "SPIDER X VPN", actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("SPIDER X", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text(title, fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
        }
        actions()
    }
}

@Composable
private fun ConnectPage(
    state: ConnectionState, server: Server, onConnect: () -> Unit, onBolt: () -> Unit,
    onTheme: () -> Unit, dark: Boolean, onServers: () -> Unit, notice: String
) {
    Column(Modifier.fillMaxSize()) {
        Header(actions = {
            IconButton(onClick = onBolt) { Icon(Icons.Default.Bolt, "Smart connect", tint = MaterialTheme.colorScheme.primary) }
            IconButton(onClick = onTheme) { Icon(if (dark) Icons.Default.LightMode else Icons.Default.DarkMode, "Toggle theme") }
        })
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(Modifier.fillMaxWidth().weight(1f), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(28.dp)) {
                Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                    Text(when (state) {
                        ConnectionState.Disconnected -> "Disconnected"
                        ConnectionState.Connecting -> "Connecting…"
                        ConnectionState.Connected -> "Connected"
                        ConnectionState.Error -> "Connection unavailable"
                    }, fontWeight = FontWeight.SemiBold)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val waveTransition = rememberInfiniteTransition(label = "connect-wave")
                        val movingWave by waveTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = (Math.PI * 2.0).toFloat(),
                            animationSpec = infiniteRepeatable(animation = tween(2200, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Restart),
                            label = "wave-phase"
                        )
                        val wavePhase = if (state == ConnectionState.Connecting || state == ConnectionState.Connected) movingWave else 0f
                        Box(
                            Modifier.size(205.dp)
                                .clip(WavyBlobShape(wavePhase))
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable(onClick = onConnect),
                            contentAlignment = Alignment.Center
                        ) {
                                if (state == ConnectionState.Connecting) {
                                    CircularProgressIndicator(Modifier.size(54.dp), color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(
                                        Icons.Default.PowerSettingsNew, "Connect",
                                        modifier = Modifier.size(62.dp),
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(when (state) {
                            ConnectionState.Connecting -> "Please wait"
                            ConnectionState.Connected -> "Tunnel active"
                            ConnectionState.Error -> "Engine unavailable"
                            else -> "Tap to connect"
                        }, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                        Text("A real VPN service is required for protection.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .65f), fontSize = 12.sp)
                    }
                    Text(notice, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .7f), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoCard("Download", "Unavailable", Icons.Default.ArrowDownward, Modifier.weight(1f))
                InfoCard("Upload", "Unavailable", Icons.Default.ArrowUpward, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Surface(Modifier.fillMaxWidth().clickable { onServers() }, color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(server.flag, fontSize = 27.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(server.country, fontWeight = FontWeight.SemiBold)
                        Text(server.city + " · sample ping " + server.ping + " ms", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .65f))
                    }
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Public, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(25.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

@Composable
private fun InfoCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Surface(modifier.height(112.dp), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .78f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("— B/s", fontWeight = FontWeight.Bold, fontSize = 21.sp)
                Text("Traffic unavailable", color = MaterialTheme.colorScheme.onSurface.copy(alpha = .58f), fontSize = 10.sp, maxLines = 1)
            }
            Box(Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(25.dp))
            }
        }
    }
}

@Composable
private fun ServersPage(
    servers: List<Server>, selected: String, search: String, favoriteOnly: Boolean, favorites: List<String>, importedConfigs: List<String>,
    onSearch: (String) -> Unit, onFavoriteOnly: (Boolean) -> Unit, onFavorite: (String) -> Unit, onSelect: (String) -> Unit,
    onPasteConfig: () -> Unit, onScanQr: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Header("Servers")
        OutlinedTextField(search, onSearch, Modifier.fillMaxWidth().padding(horizontal = 16.dp), placeholder = { Text("Search country or city") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Sample locations · not verified endpoints", Modifier.weight(1f), color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
            FilterChip(favoriteOnly, { onFavoriteOnly(!favoriteOnly) }, label = { Text("Favorites") })
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onPasteConfig, modifier = Modifier.weight(1f)) { Icon(Icons.Default.ContentPaste, null); Spacer(Modifier.width(6.dp)); Text("Paste config", maxLines = 1) }
            OutlinedButton(onClick = onScanQr, modifier = Modifier.weight(1f)) { Icon(Icons.Default.QrCodeScanner, null); Spacer(Modifier.width(6.dp)); Text("Scan QR", maxLines = 1) }
        }
        if (importedConfigs.isNotEmpty()) {
            Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Imported configurations (" + importedConfigs.size + ")", fontWeight = FontWeight.SemiBold)
                    importedConfigs.forEachIndexed { index, config -> Text("Config " + (index + 1) + ": " + config.take(48), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .7f), maxLines = 1) }
                    Text("Saved for display only; no VPN profile parser or tunnel is connected yet.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .6f))
                }
            }
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            val filtered = servers.filter { it.country.contains(search, true) || it.city.contains(search, true) }.filter { !favoriteOnly || it.country in favorites }
            items(filtered, key = { it.country }) { server ->
                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.clickable { onSelect(server.country) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(server.flag, fontSize = 24.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(server.country, fontWeight = FontWeight.SemiBold)
                            Text(server.city + " · sample " + server.ping + " ms", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .65f))
                        }
                        IconButton(onClick = { onFavorite(server.country) }) {
                            Icon(Icons.Default.Star, null, tint = if (server.country in favorites) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = .5f))
                        }
                        if (selected == server.country) Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsPage() {
    Column(Modifier.fillMaxSize()) {
        Header("Statistics")
        Surface(Modifier.fillMaxWidth().padding(16.dp), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(20.dp)) {
                Icon(Icons.Default.QueryStats, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                Spacer(Modifier.height(12.dp))
                Text("Statistics unavailable", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Traffic and session data will appear only after a real VPN service supplies verified counters.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .7f))
            }
        }
    }
}

@Composable
private fun SettingsPage(
    type: String, openType: () -> Unit, aether: Boolean, setAether: (Boolean) -> Unit,
    bypass: Boolean, setBypass: (Boolean) -> Unit, scanner: Boolean, setScanner: (Boolean) -> Unit,
    launch: Boolean, setLaunch: (Boolean) -> Unit, sni: String, setSni: (String) -> Unit,
    sniEntries: MutableList<String>, ip: String, setIp: (String) -> Unit, ipEntries: MutableList<String>,
    email: String, setEmail: (String) -> Unit, password: String, setPassword: (String) -> Unit,
    accountMessage: String, setAccountMessage: (String) -> Unit,
    installationId: String
) {
    val context = LocalContext.current
    val panel = MaterialTheme.colorScheme.surface
    val muted = MaterialTheme.colorScheme.onSurface.copy(alpha = .65f)
    Column(Modifier.fillMaxSize()) {
        Header("Settings")
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                SectionTitle("CONNECTION")
                Surface(Modifier.fillMaxWidth().clickable { openType() }, color = panel, shape = RoundedCornerShape(15.dp)) {
                    Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text("Type", fontWeight = FontWeight.SemiBold); Text(type, color = muted, fontSize = 12.sp) }
                        Icon(Icons.Default.ExpandMore, null)
                    }
                }
                }
            }
            if (type == "Aether") item {
                ToggleRow("Aether transport", "Preference only; transport is not integrated.", aether, setAether)
            }
            if (type == "Psiphon") item {
                Surface(color = panel, shape = RoundedCornerShape(15.dp)) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Psiphon options", fontWeight = FontWeight.SemiBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(sni, setSni, Modifier.weight(1f), label = { Text("SNI") }, placeholder = { Text("e.g. cdn.example.com") }, singleLine = true)
                            TextButton(onClick = { if (sni.contains('.') && sni.isNotBlank()) { sniEntries.add(sni.trim()); setSni("") } }) { Text("Add") }
                        }
                        sniEntries.forEach { Text("SNI: " + it, color = muted, fontSize = 11.sp) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(ip, setIp, Modifier.weight(1f), label = { Text("IP") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii))
                            TextButton(onClick = { if (ip.isNotBlank() && ip.matches(Regex("[0-9a-fA-F:.]+"))) { ipEntries.add(ip.trim()); setIp("") } }) { Text("Add") }
                        }
                        ipEntries.forEach { Text("IP: " + it, color = muted, fontSize = 11.sp) }
                        Text("Saved in this screen only; no Psiphon engine is connected.", color = muted, fontSize = 10.sp)
                    }
                }
            }
            if (type == "Firefox") item {
                Surface(color = panel, shape = RoundedCornerShape(15.dp)) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Firefox account", fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(email, setEmail, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                        OutlinedTextField(password, setPassword, Modifier.fillMaxWidth(), label = { Text("Password") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                        Button(onClick = {
                            setAccountMessage(if (email.contains("@") && password.isNotBlank()) "Authentication backend is not configured. No request was sent." else "Enter a valid email and password.")
                            setPassword("")
                        }, modifier = Modifier.fillMaxWidth()) { Text("Sign up") }
                        if (accountMessage.isNotBlank()) Text(accountMessage, color = muted, fontSize = 11.sp)
                        Text("Password is temporary and cleared after submit; no plaintext storage.", color = muted, fontSize = 10.sp)
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    SectionTitle("GENERAL")
                    ToggleRow("Bypass .ir site", "Preference only; routing rules are not implemented.", bypass, setBypass)
                    ToggleRow("Turn on scanner", "Scanner engine is not integrated.", scanner, setScanner)
                    ToggleRow("Connect on launch", "Saved preference; auto-connect is not active.", launch, setLaunch)
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("LINKS")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(Modifier.weight(1f).height(68.dp).clickable { openLink(context, "https://t.me/SPiDER_VPN1") }, color = panel, shape = RoundedCornerShape(18.dp)) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Default.Send, contentDescription = "Telegram", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(29.dp)) }
                        }
                        Surface(Modifier.weight(1f).height(68.dp).clickable { openLink(context, "https://github.com/amirh00sain/x-vpn") }, color = panel, shape = RoundedCornerShape(18.dp)) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Default.Code, contentDescription = "GitHub", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(29.dp)) }
                        }
                    }
                    Surface(color = panel, shape = RoundedCornerShape(15.dp)) {
                        Column(Modifier.padding(15.dp)) {
                            Text("SPIDER X VPN", fontWeight = FontWeight.Bold)
                            Text("Version 1.0.0 · VPN engine not yet integrated", color = muted, fontSize = 10.sp)
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("INSTALLATION ID")
                    OutlinedTextField(
                        value = installationId, onValueChange = {}, modifier = Modifier.fillMaxWidth(),
                        label = { Text("ID") }, readOnly = true, singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("SPIDER X ID", installationId))
                                android.widget.Toast.makeText(context, "ID copied", android.widget.Toast.LENGTH_SHORT).show()
                            }) { Icon(Icons.Default.ContentCopy, contentDescription = "Copy ID") }
                        }
                    )
                }
            }
            if (type == "MITM") item {
                Surface(color = panel, shape = RoundedCornerShape(15.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("MITM · Auto profile", fontWeight = FontWeight.SemiBold)
                        Text("Profile selected. Traffic interception or certificate manipulation is not enabled or implemented.", color = muted, fontSize = 11.sp)
                        Text("This build has no VPN backend; this option is a UI profile only.", color = muted, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(value: String) {
    Text(value, color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(15.dp)) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .65f))
            }
            Switch(checked, onChange)
        }
    }
}

@Composable
private fun LinkRow(title: String, subtitle: String, url: String, onClick: (String) -> Unit) {
    Surface(Modifier.fillMaxWidth().clickable { onClick(url) }, color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(15.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.SemiBold); Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .65f)) }
            Icon(Icons.Default.OpenInNew, null)
        }
    }
}

private fun openLink(context: Context, url: String) {
    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    catch (_: Exception) { android.widget.Toast.makeText(context, "No app available to open this link.", android.widget.Toast.LENGTH_SHORT).show() }
}
 
@Composable
private fun AnimatedBottomBar(tab: Tab, showServers: Boolean, onSelect: (Tab) -> Unit) {
    val items = buildList {
        add(Triple(Tab.Connect, "Connect", Icons.Default.Shield))
        if (showServers) add(Triple(Tab.Servers, "Servers", Icons.Default.Public))
        add(Triple(Tab.Stats, "Stats", Icons.Default.Leaderboard))
        add(Triple(Tab.Settings, "Settings", Icons.Default.Settings))
    }
    val selectedIndex = items.indexOfFirst { it.first == tab }.coerceAtLeast(0)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(64.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(40.dp),
        shadowElevation = 2.dp
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(5.dp)) {
            val itemWidth = maxWidth / items.size
            val indicatorOffset by animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                animationSpec = tween(durationMillis = 430, easing = FastOutSlowInEasing),
                label = "nav-indicator-position"
            )
            Box(
                Modifier.offset(x = indicatorOffset).width(itemWidth).fillMaxHeight()
                    .clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.primary)
            )
            Row(Modifier.fillMaxSize()) {
                items.forEach { (destination, label, icon) ->
                    val selected = tab == destination
                    Row(
                        Modifier.weight(1f).fillMaxHeight()
                            .clip(RoundedCornerShape(32.dp))
                            .clickable { onSelect(destination) }
                            .padding(horizontal = 1.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            icon, contentDescription = label,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = .72f),
                            modifier = Modifier.size(21.dp)
                        )
                        if (selected) {
                            Spacer(Modifier.width(6.dp))
                            Text(label, color = MaterialTheme.colorScheme.onPrimary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

private class WavyBlobShape(private val phase: Float) : Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: LayoutDirection, density: androidx.compose.ui.unit.Density): Outline {
        val path = Path()
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val baseRadius = minOf(size.width, size.height) * 0.48f
        val steps = 180
        for (i in 0..steps) {
            val angle = (2.0 * Math.PI * i / steps).toFloat()
            val radius = baseRadius * (1f + 0.055f * sin(12f * angle + phase))
            val x = centerX + radius * cos(angle)
            val y = centerY + radius * sin(angle)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}
