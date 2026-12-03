package com.trd.phonepro

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.DateFormat
import java.util.Date

private val Navy = Color(0xFF0A1234)
private val Blue = Color(0xFF3568FF)
private val Violet = Color(0xFF8054F6)
private val Ink = Color(0xFF151A2D)

data class Person(val name: String, val number: String, val starred: Boolean = false)
data class Recent(val name: String, val number: String, val type: Int, val date: Long, val duration: Long)

class MainActivity : ComponentActivity() {
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val incoming = intent?.data?.schemeSpecificPart.orEmpty()
        setContent {
            PhoneProTheme {
                PhoneHome(initialNumber = incoming,
                    onCall = { number, account -> placeCall(number, account) },
                    onPermissions = { requestPhonePermissions() },
                    onDefaultPhone = { requestDefaultDialer() })
            }
        }
        if (intent?.action == Intent.ACTION_DIAL && !incoming.isNullOrBlank()) { /* populated in Compose */ }
    }
    private fun requestPhonePermissions() {
        val p = mutableListOf(Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALL_LOG,
            Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE)
        if (Build.VERSION.SDK_INT >= 33) p += Manifest.permission.POST_NOTIFICATIONS
        permissionLauncher.launch(p.toTypedArray())
    }
    private fun requestDefaultDialer() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = getSystemService(RoleManager::class.java)
            if (rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER))
                startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER), 400)
        } else {
            @Suppress("DEPRECATION")
            startActivity(Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName))
        }
    }
    private fun placeCall(number: String, account: android.telecom.PhoneAccountHandle?) {
        if (number.isBlank()) return
        val i = Intent(Intent.ACTION_CALL, Uri.parse("tel:${Uri.encode(number)}"))
        if (account != null) i.putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, account)
        try { startActivity(i) } catch (_: SecurityException) { requestPhonePermissions() }
    }
}

@Composable
private fun PhoneProTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = lightColorScheme(primary = Blue, secondary = Violet, background = Color(0xFFF4F5FC)), content = content)
}

@Composable
private fun PhoneHome(initialNumber: String, onCall: (String, android.telecom.PhoneAccountHandle?) -> Unit,
                      onPermissions: () -> Unit, onDefaultPhone: () -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("Keypad") }
    var number by remember { mutableStateOf(initialNumber) }
    var people by remember { mutableStateOf(emptyList<Person>()) }
    var recents by remember { mutableStateOf(emptyList<Recent>()) }
    var accounts by remember { mutableStateOf(emptyList<android.telecom.PhoneAccountHandle>()) }
    var selectedAccount by remember { mutableStateOf<android.telecom.PhoneAccountHandle?>(null) }
    var accountMenu by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var favorites by remember { mutableStateOf(setOf<String>()) }
    val prefs = remember { context.getSharedPreferences("phonepro", Context.MODE_PRIVATE) }
    fun refresh() {
        people = loadContacts(context)
        recents = loadRecents(context)
        favorites = prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()
        val tm = context.getSystemService(TelecomManager::class.java)
        accounts = try { tm.callCapablePhoneAccounts } catch (_: Exception) { emptyList() }
        if (selectedAccount == null) selectedAccount = accounts.firstOrNull()
    }
    LaunchedEffect(Unit) { refresh() }
    Scaffold(containerColor = Color(0xFFF4F5FC), bottomBar = {
        NavigationBar(containerColor = Color.White) {
            listOf("Keypad", "Recents", "Contacts", "Favorites").forEach { item ->
                NavigationBarItem(selected = tab == item, onClick = { tab = item; refresh() },
                    icon = { Icon(when(item) { "Keypad" -> Icons.Default.Dialpad; "Recents" -> Icons.Default.History; "Contacts" -> Icons.Default.Contacts; else -> Icons.Default.Star }, null) },
                    label = { Text(item, fontSize = 11.sp) })
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(Color(0xFFF4F5FC))) {
            Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Navy, Color(0xFF182C72), Violet))).padding(horizontal = 22.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Phone Pro", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("Smart • Fast • Offline", color = Color(0xFFDCE4FF), fontSize = 12.sp)
                }
                IconButton(onClick = onDefaultPhone) { Icon(Icons.Default.PhoneAndroid, null, tint = Color.White) }
                IconButton(onClick = onPermissions) { Icon(Icons.Default.Security, null, tint = Color.White) }
            }
            AnimatedContent(targetState = tab, label = "main-tab") { page ->
                when (page) {
                    "Keypad" -> Keypad(number, { number = it }, { accountMenu = true }, { onCall(number, selectedAccount) }, accounts.isNotEmpty())
                    "Recents" -> {
                        Column(Modifier.fillMaxSize().padding(16.dp)) {
                            Text("Recent calls", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Spacer(Modifier.height(10.dp))
                            if (recents.isEmpty()) EmptyHint("No call history yet", "Your recent calls will appear here")
                            LazyColumn { items(recents) { r -> RecentRow(r) { number = r.number; tab = "Keypad" } } }
                        }
                    }
                    else -> {
                        Column(Modifier.fillMaxSize().padding(16.dp)) {
                            Text(page, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), placeholder = { Text("Search contacts") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(18.dp))
                            val filtered = people.filter { (it.name.contains(search, true) || it.number.contains(search)) && (page != "Favorites" || favorites.contains(it.number)) }
                            LazyColumn { items(filtered) { p -> ContactRow(p, favorites.contains(p.number), { onCall(p.number, selectedAccount) }, {
                                val next = favorites.toMutableSet().apply { if (contains(p.number)) remove(p.number) else add(p.number) }
                                favorites = next; prefs.edit().putStringSet("favorites", next).apply()
                            }) } }
                            if (filtered.isEmpty()) EmptyHint(if (page == "Favorites") "No favorites yet" else "No contacts found", "Contacts are read from your phone")
                        }
                    }
                }
            }
        }
    }
    if (accountMenu) AlertDialog(onDismissRequest = { accountMenu = false }, title = { Text("Choose SIM") },
        text = { Column { if (accounts.isEmpty()) Text("No selectable SIM accounts found. Android will use its system default.") else accounts.forEachIndexed { i, a ->
            TextButton(onClick = { selectedAccount = a; accountMenu = false }) { Text("SIM ${i + 1} • ${a.id}") }
        } } }, confirmButton = { TextButton(onClick = { accountMenu = false }) { Text("Done") } })
}

@Composable
private fun Keypad(number: String, onNumber: (String) -> Unit, onSim: () -> Unit, onCall: () -> Unit, hasSims: Boolean) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(22.dp))
        Text("Enter number", color = Color(0xFF747B91), fontSize = 13.sp)
        BasicTextField(value = number, onValueChange = onNumber, modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp), textStyle = androidx.compose.ui.text.TextStyle(fontSize = 32.sp, color = Ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, decorationBox = { inner -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { if (number.isEmpty()) Text("Enter number", color = Color.LightGray, fontSize = 28.sp); inner() } })
        val keys = listOf("1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO", "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "", "0" to "+", "#" to "")
        keys.chunked(3).forEach { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { row.forEach { (digit, letters) ->
            Column(Modifier.weight(1f).height(67.dp).clip(RoundedCornerShape(18.dp)).clickable { onNumber(number + digit) }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(digit, fontSize = 27.sp, color = Ink, fontWeight = FontWeight.Medium); if (letters.isNotEmpty()) Text(letters, fontSize = 9.sp, color = Color.Gray)
            }
        } } }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onSim) { Icon(Icons.Default.SimCard, "Select SIM", tint = Blue) }
            Box(Modifier.size(66.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF14C978), Color(0xFF08A85F)))).clickable { onCall() }, contentAlignment = Alignment.Center) { Icon(Icons.Default.Call, "Call", tint = Color.White, modifier = Modifier.size(30.dp)) }
            IconButton(onClick = { if (number.isNotEmpty()) onNumber(number.dropLast(1)) }) { Icon(Icons.Default.Backspace, "Delete", tint = Blue) }
        }
        Text(if (hasSims) "SIM selection available" else "SIM is managed by Android", color = Color.Gray, fontSize = 11.sp)
    }
}

@Composable private fun ContactRow(p: Person, favorite: Boolean, call: () -> Unit, toggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(Color.White).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Blue, Violet))), contentAlignment = Alignment.Center) { Text(p.name.firstOrNull()?.uppercase() ?: "?", color = Color.White, fontWeight = FontWeight.Bold) }
        Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(p.name, fontWeight = FontWeight.SemiBold, color = Ink); Text(p.number, color = Color.Gray, fontSize = 12.sp) }
        IconButton(onClick = toggle) { Icon(if (favorite) Icons.Default.Star else Icons.Default.StarBorder, null, tint = if (favorite) Color(0xFFFFB300) else Color.Gray) }
        IconButton(onClick = call) { Icon(Icons.Default.Call, null, tint = Color(0xFF13B76B)) }
    }
}
@Composable private fun RecentRow(r: Recent, call: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).clickable { call() }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(when(r.type) { CallLog.Calls.INCOMING_TYPE -> Icons.Default.CallReceived; CallLog.Calls.MISSED_TYPE -> Icons.Default.CallMissed; else -> Icons.Default.CallMade }, null, tint = if (r.type == CallLog.Calls.MISSED_TYPE) Color.Red else Blue)
        Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(r.name, color = Ink, fontWeight = FontWeight.SemiBold); Text("${r.number} • ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(r.date))}", color = Color.Gray, fontSize = 11.sp) }
        Text(formatDuration(r.duration), color = Color.Gray, fontSize = 12.sp)
    }
}
@Composable private fun EmptyHint(title: String, subtitle: String) { Column(Modifier.fillMaxWidth().padding(top = 45.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.PhoneInTalk, null, tint = Blue, modifier = Modifier.size(42.dp)); Text(title, color = Ink, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Color.Gray, fontSize = 12.sp) } }

private fun loadContacts(context: Context): List<Person> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return emptyList()
    val result = mutableListOf<Person>()
    val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
    context.contentResolver.query(uri, arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER, ContactsContract.CommonDataKinds.Phone.STARRED), null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC")?.use { c ->
        val ni = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME); val pi = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER); val si = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)
        while (c.moveToNext()) result += Person(c.getString(ni) ?: "Unknown", c.getString(pi) ?: "", c.getInt(si) == 1)
    }
    return result.distinctBy { it.number }
}
private fun loadRecents(context: Context): List<Recent> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) return emptyList()
    val result = mutableListOf<Recent>()
    context.contentResolver.query(CallLog.Calls.CONTENT_URI, arrayOf(CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION), null, null, CallLog.Calls.DATE + " DESC")?.use { c ->
        while (c.moveToNext()) result += Recent(c.getString(0) ?: c.getString(1) ?: "Unknown", c.getString(1) ?: "", c.getInt(2), c.getLong(3), c.getLong(4))
    }
    return result
}
private fun formatDuration(s: Long) = "%02d:%02d".format(s / 60, s % 60)
