package com.monthlybudget.app

import android.os.Bundle
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class Tx(val id: String, val title: String, val amount: Double, val income: Boolean, val date: Long)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 9001)
        }
        setContent { MonthlyBudgetApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyBudgetApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("monthly_budget_local", 0) }
    LaunchedEffect(Unit) {
        createBudgetNotificationChannel(context)
        scheduleBudgetReminder(context, "daily", prefs.getBoolean("daily_reminder", true))
        scheduleBudgetReminder(context, "monthly", prefs.getBoolean("monthly_reminder", true))
    }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
    var transactions by remember { mutableStateOf(loadTransactions(prefs)) }
    var showAdd by remember { mutableStateOf(false) }
    var isIncome by remember { mutableStateOf(true) }
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var monthlyLimit by remember { mutableStateOf(prefs.getString("monthly_limit", "") ?: "") }
    var dailyLimit by remember { mutableStateOf(prefs.getString("daily_limit", "") ?: "") }
    var dailyReminder by remember { mutableStateOf(prefs.getBoolean("daily_reminder", true)) }
    var monthlyReminder by remember { mutableStateOf(prefs.getBoolean("monthly_reminder", true)) }
    val now = System.currentTimeMillis()
    val monthTx = transactions.filter {
        val a = java.util.Calendar.getInstance().apply { timeInMillis = it.date }
        val b = java.util.Calendar.getInstance().apply { timeInMillis = now }
        a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR) && a.get(java.util.Calendar.MONTH) == b.get(java.util.Calendar.MONTH)
    }
    val incomeTotal = monthTx.filter { it.income }.sumOf { it.amount }
    val expenseTotal = monthTx.filter { !it.income }.sumOf { it.amount }
    val balance = incomeTotal - expenseTotal
    val bg = if (dark) Color(0xFF10151D) else Color(0xFFF4F6FA)
    val surface = if (dark) Color(0xFF1B2430) else Color.White
    val fg = if (dark) Color(0xFFF2F5F8) else Color(0xFF172033)
    val muted = if (dark) Color(0xFFADB8C7) else Color(0xFF697386)
    val green = Color(0xFF16A36A)
    val red = Color(0xFFE05252)

    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Color(0xFF75D6AD), background = bg, surface = surface) else lightColorScheme(primary = Color(0xFF087F5B), background = bg, surface = surface)) {
        Scaffold(containerColor = bg, floatingActionButton = {
            FloatingActionButton(onClick = { title = ""; amount = ""; isIncome = true; showAdd = true }, containerColor = Color(0xFF087F5B), contentColor = Color.White) { Icon(Icons.Default.Add, contentDescription = "Add transaction") }
        }) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(top = 18.dp, bottom = 90.dp)) {
                item {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("MONTHLY BUDGET", color = muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                            Text("Your money, clearly.", color = fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { dark = !dark; prefs.edit().putBoolean("dark", dark).apply() }) {
                            Icon(if (dark) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = "Toggle theme", tint = fg)
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF087F5B)), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp)) {
                            Text("THIS MONTH'S BALANCE", color = Color.White.copy(alpha = .8f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(formatLkr(balance), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 7.dp, bottom = 18.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column { Text("INCOME", color = Color.White.copy(alpha = .75f), fontSize = 11.sp); Text(formatLkr(incomeTotal), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                                Column(horizontalAlignment = Alignment.End) { Text("EXPENSE", color = Color.White.copy(alpha = .75f), fontSize = 11.sp); Text(formatLkr(expenseTotal), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                            }
                        }
                    }
                }
                item { Text("Overview", color = fg, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SummaryCard("Income", incomeTotal, green, surface, fg, Modifier.weight(1f))
                        SummaryCard("Expenses", expenseTotal, red, surface, fg, Modifier.weight(1f))
                    }
                }
                item {
                    val mLimit = monthlyLimit.toDoubleOrNull() ?: 0.0
                    val dLimit = dailyLimit.toDoubleOrNull() ?: 0.0
                    val todayStart = java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
                    val todayExpense = transactions.filter { !it.income && it.date >= todayStart }.sumOf { it.amount }
                    Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text("🤖 Cartoon Boy – Budget Buddy", color = fg, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text(when {
                                mLimit > 0 && expenseTotal >= mLimit -> "கவனம்! இந்த மாத செலவு limit-ஐ தாண்டிவிட்டது. இனி தேவையில்லாத செலவை குறைக்கலாம்."
                                mLimit > 0 && expenseTotal >= mLimit * .8 -> "இந்த மாத budget-ல் 80% பயன்படுத்திவிட்டாய். கவனமாக செலவு செய்!"
                                dLimit > 0 && todayExpense >= dLimit -> "இன்றைய செலவு limit முடிந்துவிட்டது. இன்று மேலும் செலவு செய்யாமல் இருக்க முயற்சி செய்."
                                else -> "வணக்கம் நண்பா! உன் வரவு செலவை தினமும் பதிவு செய். சிறிய சேமிப்பும் பெரிய முன்னேற்றம்!"
                            }, color = muted, fontSize = 13.sp)
                            Divider()
                            Text("Expense limits (LKR)", color = fg, fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(value = monthlyLimit, onValueChange = { newValue -> val clean = newValue.filter { c -> c.isDigit() || c == '.' }; monthlyLimit = clean; prefs.edit().putString("monthly_limit", clean).apply() }, label = { Text("Monthly limit") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = dailyLimit, onValueChange = { newValue -> val clean = newValue.filter { c -> c.isDigit() || c == '.' }; dailyLimit = clean; prefs.edit().putString("daily_limit", clean).apply() }, label = { Text("Daily limit") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                            if (mLimit > 0) Text("Monthly: ${formatLkr(expenseTotal)} / ${formatLkr(mLimit)}", color = if (expenseTotal >= mLimit) red else green, fontSize = 12.sp)
                            if (dLimit > 0) Text("Today: ${formatLkr(todayExpense)} / ${formatLkr(dLimit)}", color = if (todayExpense >= dLimit) red else green, fontSize = 12.sp)
                            Divider()
                            Text("🔔 Reminders", color = fg, fontWeight = FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { Text("Daily reminder", color = fg); Text("Daily transaction entry reminder", color = muted, fontSize = 11.sp) }
                                Switch(checked = dailyReminder, onCheckedChange = { dailyReminder = it; prefs.edit().putBoolean("daily_reminder", it).apply(); scheduleBudgetReminder(context, "daily", it) })
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { Text("Monthly reminder", color = fg); Text("Monthly budget review reminder", color = muted, fontSize = 11.sp) }
                                Switch(checked = monthlyReminder, onCheckedChange = { monthlyReminder = it; prefs.edit().putBoolean("monthly_reminder", it).apply(); scheduleBudgetReminder(context, "monthly", it) })
                            }
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Recent transactions", color = fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("${transactions.size} total", color = muted, fontSize = 12.sp)
                    }
                }
                if (transactions.isEmpty()) {
                    item { Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(16.dp)) { Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text("No transactions yet", color = fg, fontWeight = FontWeight.SemiBold); Text("Tap + to add your first income or expense", color = muted, fontSize = 13.sp) } } }
                } else {
                    items(transactions.sortedByDescending { it.date }, key = { it.id }) { tx ->
                        Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(16.dp)) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(tx.title, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    Text(SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(tx.date)), color = muted, fontSize = 12.sp)
                                }
                                Text((if (tx.income) "+ " else "− ") + formatLkr(tx.amount), color = if (tx.income) green else red, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                IconButton(onClick = { transactions = transactions.filterNot { it.id == tx.id }; saveTransactions(prefs, transactions) }) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = muted) }
                            }
                        }
                    }
                }
                item { Text("Your data stays on this phone. No account or internet required.", color = muted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)) }
            }
        }

        if (showAdd) {
            AlertDialog(onDismissRequest = { showAdd = false }, containerColor = surface,
                title = { Text("Add transaction", color = fg, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = isIncome, onClick = { isIncome = true }, label = { Text("Income") })
                            FilterChip(selected = !isIncome, onClick = { isIncome = false }, label = { Text("Expense") })
                        }
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Description") }, singleLine = true)
                        OutlinedTextField(value = amount, onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Amount (LKR)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                },
                confirmButton = { TextButton(onClick = {
                    val value = amount.toDoubleOrNull()
                    if (title.isNotBlank() && value != null && value > 0) {
                        transactions = listOf(Tx(UUID.randomUUID().toString(), title.trim(), value, isIncome, System.currentTimeMillis())) + transactions
                        saveTransactions(prefs, transactions); showAdd = false
                    }
                }) { Text("Save") } },
                dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
fun SummaryCard(label: String, value: Double, accent: Color, surface: Color, fg: Color, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(17.dp)) {
        Column(Modifier.padding(15.dp)) {
            Text(label, color = fg.copy(alpha = .7f), fontSize = 12.sp)
            Text(formatLkr(value), color = accent, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
        }
    }
}

fun formatLkr(value: Double): String = "LKR " + NumberFormat.getNumberInstance(Locale("en", "LK")).apply { maximumFractionDigits = 2; minimumFractionDigits = 0 }.format(value)

fun loadTransactions(prefs: android.content.SharedPreferences): List<Tx> {
    return try {
        val arr = JSONArray(prefs.getString("transactions", "[]"))
        (0 until arr.length()).map { i -> val o = arr.getJSONObject(i); Tx(o.getString("id"), o.getString("title"), o.getDouble("amount"), o.getBoolean("income"), o.getLong("date")) }
    } catch (_: Exception) { emptyList() }
}

fun saveTransactions(prefs: android.content.SharedPreferences, items: List<Tx>) {
    val arr = JSONArray()
    items.forEach { tx -> arr.put(JSONObject().put("id", tx.id).put("title", tx.title).put("amount", tx.amount).put("income", tx.income).put("date", tx.date)) }
    prefs.edit().putString("transactions", arr.toString()).apply()
}


fun createBudgetNotificationChannel(context: android.content.Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.createNotificationChannel(android.app.NotificationChannel("budget_reminders", "Budget reminders", android.app.NotificationManager.IMPORTANCE_DEFAULT))
    }
}

fun scheduleBudgetReminder(context: android.content.Context, kind: String, enabled: Boolean) {
    val intent = Intent(context, BudgetReminderReceiver::class.java).putExtra("kind", kind)
    val requestCode = if (kind == "daily") 4101 else 4102
    val pending = PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val alarm = context.getSystemService(android.content.Context.ALARM_SERVICE) as AlarmManager
    alarm.cancel(pending)
    if (enabled) {
        val calendar = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 20); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(java.util.Calendar.DAY_OF_YEAR, 1)
            if (kind == "monthly") { set(java.util.Calendar.DAY_OF_MONTH, 1); add(java.util.Calendar.MONTH, 1) }
        }
        val interval = if (kind == "daily") AlarmManager.INTERVAL_DAY else 30L * 24L * 60L * 60L * 1000L
        alarm.setInexactRepeating(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, interval, pending)
    }
}
