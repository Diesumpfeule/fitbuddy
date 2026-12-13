package com.diesumpfeule.fitbuddy

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = if (androidx.compose.foundation.isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Surface(Modifier.fillMaxSize()) { App() }
            }
        }
    }
}

private fun kindColor(k: Kind) = when (k) {
    Kind.CALISTHENICS -> Color(0xFF3B82F6)
    Kind.RUN -> Color(0xFFF97316)
    Kind.REST -> Color(0xFF10B981)
}

@Composable
fun App() {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Plan", "Fortschritt", "Erinnerung")
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TabRow(selectedTabIndex = tab) {
            tabs.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) }
        }
        when (tab) {
            0 -> PlanScreen()
            1 -> ProgressScreen()
            else -> ReminderScreen()
        }
    }
}

@Composable
fun PlanScreen() {
    val ctx = LocalContext.current
    val store = remember { Store(ctx) }
    val today = LocalDate.now()
    var selected by remember { mutableIntStateOf(today.dayOfWeek.value - 1) }
    var refresh by remember { mutableIntStateOf(0) }
    val day = PLAN[selected]
    val date = today.plusDays((selected - (today.dayOfWeek.value - 1)).toLong())

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Week strip with completion bars
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PLAN.forEachIndexed { i, d ->
                val dDate = today.plusDays((i - (today.dayOfWeek.value - 1)).toLong())
                val done = remember(refresh, selected) { d.exercises.indices.count { store.isDone(dDate, it) } }
                val frac = if (d.kind == Kind.REST) 0f else done.toFloat() / d.exercises.size
                Column(
                    Modifier.weight(1f).background(
                        if (i == selected) kindColor(d.kind) else kindColor(d.kind).copy(alpha = 0.15f),
                        RoundedCornerShape(12.dp),
                    ).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TextButton(onClick = { selected = i }, contentPadding = PaddingValues(0.dp)) {
                        Text(d.short, fontWeight = FontWeight.Bold,
                            color = if (i == selected) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                    Box(Modifier.width(24.dp).height(4.dp).background(Color.Black.copy(0.15f), RoundedCornerShape(2.dp))) {
                        Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(Color.White, RoundedCornerShape(2.dp)))
                    }
                }
            }
        }
        Text(day.title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        if (day.kind == Kind.RUN) RunBar()
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(day.exercises.size) { idx ->
                val ex = day.exercises[idx]
                var checked by remember(selected, refresh) { mutableStateOf(store.isDone(date, idx)) }
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ex.icon, fontSize = 32.sp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(ex.name, fontWeight = FontWeight.SemiBold)
                            Text(ex.detail, fontSize = 13.sp)
                        }
                        if (day.kind != Kind.REST) Checkbox(checked, {
                            checked = it; store.setDone(date, idx, it); refresh++
                        })
                    }
                }
            }
        }
    }
}

/** Visual timeline: 10 gehen, 5 joggen, 10 gehen, 5 joggen. */
@Composable
fun RunBar() {
    val parts = listOf(10 to Color(0xFF10B981), 5 to Color(0xFFF97316), 10 to Color(0xFF10B981), 5 to Color(0xFFF97316))
    Column {
        Row(Modifier.fillMaxWidth().height(20.dp)) {
            parts.forEach { (m, c) -> Box(Modifier.weight(m.toFloat()).fillMaxHeight().padding(1.dp).background(c, RoundedCornerShape(4.dp))) }
        }
        Text("grün = gehen, orange = joggen (30 min)", fontSize = 12.sp)
    }
}

@Composable
fun ProgressScreen() {
    val ctx = LocalContext.current
    val store = remember { Store(ctx) }
    var weights by remember { mutableStateOf(store.weights()) }
    var height by remember { mutableStateOf(store.heightCm.takeIf { it > 0 }?.toString() ?: "") }
    var weightIn by remember { mutableStateOf("") }
    val kb = KeyboardOptions(keyboardType = KeyboardType.Decimal)

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(height, { height = it; it.replace(',', '.').toFloatOrNull()?.let { h -> store.heightCm = h } },
                label = { Text("Grösse (cm)") }, keyboardOptions = kb, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(weightIn, { weightIn = it },
                label = { Text("Gewicht (kg)") }, keyboardOptions = kb, singleLine = true, modifier = Modifier.weight(1f))
        }
        Button(onClick = {
            weightIn.replace(',', '.').toFloatOrNull()?.let { store.addWeight(it); weights = store.weights(); weightIn = "" }
        }) { Text("Heute speichern") }

        val last = weights.lastOrNull()
        val h = height.replace(',', '.').toFloatOrNull()
        if (last != null) {
            val bmi = if (h != null && h > 0) last.kg / ((h / 100) * (h / 100)) else null
            Text("Aktuell: ${last.kg} kg" + (bmi?.let { "  ·  BMI %.1f".format(it) } ?: ""), fontWeight = FontWeight.Bold)
            if (weights.size > 1) Text("Veränderung seit Start: %+.1f kg".format(last.kg - weights.first().kg))
        }
        WeightChart(weights)
        Text("Training diese Woche: ${weekDone(store)} Übungen erledigt", fontSize = 14.sp)
    }
}

private fun weekDone(store: Store): Int {
    val today = LocalDate.now()
    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    return PLAN.withIndex().sumOf { (i, d) ->
        if (d.kind == Kind.REST) 0 else d.exercises.indices.count { store.isDone(monday.plusDays(i.toLong()), it) }
    }
}

@Composable
fun WeightChart(data: List<WeightEntry>) {
    val line = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(180.dp).background(line.copy(0.06f), RoundedCornerShape(12.dp)).padding(12.dp)) {
        if (data.size < 2) return@Canvas
        val min = data.minOf { it.kg } - 1f
        val max = data.maxOf { it.kg } + 1f
        val pts = data.mapIndexed { i, e ->
            Offset(size.width * i / (data.size - 1), size.height * (1 - (e.kg - min) / (max - min)))
        }
        val path = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
        drawPath(path, line, style = Stroke(width = 5f))
        pts.forEach { drawCircle(line, 8f, it) }
    }
}

@Composable
fun ReminderScreen() {
    val ctx = LocalContext.current
    val store = remember { Store(ctx) }
    var on by remember { mutableStateOf(store.reminderEnabled) }
    var h by remember { mutableIntStateOf(store.reminderHour) }
    var m by remember { mutableIntStateOf(store.reminderMinute) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    fun apply() { store.reminderEnabled = on; store.reminderHour = h; store.reminderMinute = m; scheduleReminder(ctx) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tägliche Erinnerung (nur Trainingstage)", Modifier.weight(1f))
            Switch(on, {
                on = it
                if (it && Build.VERSION.SDK_INT >= 33) perm.launch(Manifest.permission.POST_NOTIFICATIONS)
                apply()
            })
        }
        OutlinedButton(onClick = {
            TimePickerDialog(ctx, { _, hh, mm -> h = hh; m = mm; apply() }, h, m, true).show()
        }) { Text("Uhrzeit: %02d:%02d".format(h, m)) }
        Text("Die Erinnerung kann je nach Akku-Optimierung einige Minuten abweichen.", fontSize = 12.sp)
    }
}
