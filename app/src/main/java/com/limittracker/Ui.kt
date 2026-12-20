package com.limittracker

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.UUID

val Bg = Color(0xFF0B0D17)
val CardC = Color(0xFF151A2C)
val Violet = Color(0xFF8B5CF6)
val Cyan = Color(0xFF22D3EE)
val Green = Color(0xFF34D399)
val Rose = Color(0xFFFB7185)
val Amber = Color(0xFFFBBF24)
val Muted = Color(0xFF8A93B2)

@Composable
fun App() {
    val ctx = LocalContext.current
    var accounts by remember { mutableStateOf(Store.load(ctx)) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showAdd by remember { mutableStateOf(false) }
    var pickFor by remember { mutableStateOf<Account?>(null) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }

    fun update(l: List<Account>) { accounts = l; Store.save(ctx, l) }
    fun start(a: Account, end: Long) {
        val n = a.copy(endAt = end)
        update(accounts.map { if (it.id == a.id) n else it })
        Notifier.schedule(ctx, n)
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Violet, surface = CardC, background = Bg, onSurface = Color.White)) {
        Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Bg, Color(0xFF110E26))))
                .drawBehind {
                    drawRect(Brush.radialGradient(listOf(Violet.copy(alpha = .28f), Color.Transparent), Offset(size.width * .85f, 0f), size.width * .9f))
                    drawRect(Brush.radialGradient(listOf(Cyan.copy(alpha = .14f), Color.Transparent), Offset(0f, size.height), size.width))
                }
        ) {
            val active = accounts.count { it.endAt > now }
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
                Row(Modifier.padding(top = 16.dp, bottom = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(46.dp)) {
                        val w = 5.dp.toPx(); val s = Stroke(w, cap = StrokeCap.Round)
                        val tl = Offset(w / 2, w / 2); val sz = Size(size.width - w, size.height - w)
                        drawArc(Color.White.copy(alpha = .12f), 0f, 360f, false, tl, sz, style = s)
                        rotate(-90f) { drawArc(Brush.sweepGradient(listOf(Violet, Cyan, Violet)), 0f, 270f, false, tl, sz, style = s) }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Limit Tracker", style = TextStyle(brush = Brush.horizontalGradient(listOf(Color.White, Cyan)), fontSize = 28.sp, fontWeight = FontWeight.Bold))
                        Text("$active limited  \u2022  ${accounts.size - active} ready", color = Muted, fontSize = 13.sp)
                    }
                }
                if (accounts.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No accounts yet\nTap + to add your first one", color = Muted, textAlign = TextAlign.Center, fontSize = 16.sp)
                    }
                } else LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(bottom = 120.dp)) {
                    items(accounts, key = { it.id }) { a ->
                        AccountCard(a, now,
                            onLimit = { if (a.endAt > now) pickFor = a else start(a, now + LIMIT_MS) },
                            onDelete = { Notifier.cancel(ctx, a); update(accounts.filter { it.id != a.id }) })
                    }
                }
            }
            Box(
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(24.dp).size(64.dp)
                    .clip(CircleShape).background(Brush.linearGradient(listOf(Violet, Cyan))).clickable { showAdd = true },
                contentAlignment = Alignment.Center
            ) { Text("+", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light) }
        }
        if (showAdd) AddDialog({ showAdd = false }) { name ->
            update(accounts + Account(UUID.randomUUID().toString(), name, 0L)); showAdd = false
        }
        pickFor?.let { a -> PickDialog(a, { pickFor = null }) { end -> start(a, end); pickFor = null } }
    }
}

@Composable
fun AccountCard(a: Account, now: Long, onLimit: () -> Unit, onDelete: () -> Unit) {
    val remaining = (a.endAt - now).coerceAtLeast(0)
    val active = remaining > 0
    val prog by animateFloatAsState(if (active) remaining / LIMIT_MS.toFloat() else 0f, tween(900), label = "p")
    val accent = if (active) Rose else Green
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF1C2240), Color(0xFF121626))))
            .border(1.dp, Brush.linearGradient(listOf(accent.copy(alpha = .55f), Color.Transparent)), shape)
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(88.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 10.dp.toPx(); val s = Stroke(w, cap = StrokeCap.Round)
                    val tl = Offset(w / 2, w / 2); val sz = Size(size.width - w, size.height - w)
                    drawArc(Color.White.copy(alpha = .07f), 0f, 360f, false, tl, sz, style = s)
                    if (prog > 0.001f) rotate(-90f) {
                        drawArc(Brush.sweepGradient(listOf(Violet, Cyan, Violet)), 0f, 360f * prog, false, tl, sz, style = s)
                    }
                }
                Text(if (active) "${(remaining / 3600000) + 1}h" else "\u2713", color = accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(a.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                if (active) {
                    val t = remaining / 1000
                    Text("%02d:%02d:%02d".format(t / 3600, t / 60 % 60, t % 60), color = Color.White, fontSize = 28.sp,
                        fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text("until reset", color = Muted, fontSize = 12.sp)
                } else Text("Available now", color = Green, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            Text("\u2715", color = Muted, fontSize = 18.sp, modifier = Modifier.clip(CircleShape).clickable { onDelete() }.padding(8.dp))
        }
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(18.dp))
                .background(Brush.horizontalGradient(if (active) listOf(Rose, Amber) else listOf(Violet, Cyan)))
                .clickable { onLimit() },
            contentAlignment = Alignment.Center
        ) { Text("Limit reached", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun AddDialog(onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = CardC,
        title = { Text("Add account") },
        text = { OutlinedTextField(text, { text = it }, singleLine = true, label = { Text("Email or name") }) },
        confirmButton = { TextButton({ if (text.isNotBlank()) onAdd(text.trim()) }) { Text("Add") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = Muted) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickDialog(a: Account, onDismiss: () -> Unit, onPick: (Long) -> Unit) {
    val st = rememberTimePickerState(is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = CardC,
        title = { Text("When did ${a.name} hit the limit?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Pick the time. The 5-hour timer counts from it.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                TimePicker(state = st)
            }
        },
        confirmButton = {
            TextButton({
                val c = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, st.hour); set(Calendar.MINUTE, st.minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                var t = c.timeInMillis
                if (t > System.currentTimeMillis()) t -= 86_400_000L
                onPick(t + LIMIT_MS)
            }) { Text("Set") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = Muted) } }
    )
}
fun fmtDur(ms: Long): String {
    val m = ms / 60000; val h = m / 60; val r = m % 60
    return if (h == 0L) "${r}m" else if (r == 0L) "${h}h" else "${h}h ${r}m"
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text, color = if (selected) Color.White else Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(if (selected) Brush.horizontalGradient(listOf(Violet, Cyan)) else Brush.horizontalGradient(listOf(Color.White.copy(alpha = .08f), Color.White.copy(alpha = .08f))))
            .clickable { onClick() }.padding(horizontal = 14.dp, vertical = 7.dp)
    )
}

@Composable
fun Ib(t: String, enabled: Boolean = true, onClick: () -> Unit) {
    Text(t, color = if (enabled) Muted else Muted.copy(alpha = .25f), fontSize = 17.sp,
        modifier = Modifier.clip(CircleShape).clickable(enabled = enabled) { onClick() }.padding(horizontal = 9.dp, vertical = 6.dp))
}

@Composable
fun App() {
    val ctx = LocalContext.current
    var accounts by remember { mutableStateOf(Store.load(ctx)) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var timer by remember { mutableLongStateOf(Store.timer(ctx)) }
    var filter by remember { mutableStateOf<String?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var editFor by remember { mutableStateOf<Account?>(null) }
    var pickFor by remember { mutableStateOf<Account?>(null) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }

    fun update(l: List<Account>) { accounts = l; Store.save(ctx, l) }
    fun start(a: Account, end: Long) {
        val n = a.copy(endAt = end, dur = timer)
        update(accounts.map { if (it.id == a.id) n else it })
        Notifier.schedule(ctx, n)
    }
    val cats = accounts.map { it.cat }.filter { it.isNotBlank() }.distinct()
    if (filter != null && filter !in cats) filter = null
    val visible = accounts.filter { filter == null || it.cat == filter }
    fun move(a: Account, d: Int) {
        val nb = visible.getOrNull(visible.indexOf(a) + d) ?: return
        val l = accounts.toMutableList(); val i = l.indexOf(a); val j = l.indexOf(nb)
        l[i] = nb; l[j] = a; update(l)
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Violet, surface = CardC, background = Bg, onSurface = Color.White)) {
        Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Bg, Color(0xFF110E26))))
                .drawBehind {
                    drawRect(Brush.radialGradient(listOf(Violet.copy(alpha = .28f), Color.Transparent), Offset(size.width * .85f, 0f), size.width * .9f))
                    drawRect(Brush.radialGradient(listOf(Cyan.copy(alpha = .14f), Color.Transparent), Offset(0f, size.height), size.width))
                }
        ) {
            val active = accounts.count { it.endAt > now }
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
                Row(Modifier.padding(top = 16.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(46.dp)) {
                        val w = 5.dp.toPx(); val s = Stroke(w, cap = StrokeCap.Round)
                        val tl = Offset(w / 2, w / 2); val sz = Size(size.width - w, size.height - w)
                        drawArc(Color.White.copy(alpha = .12f), 0f, 360f, false, tl, sz, style = s)
                        rotate(-90f) { drawArc(Brush.sweepGradient(listOf(Violet, Cyan, Violet)), 0f, 270f, false, tl, sz, style = s) }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Limit Tracker", style = TextStyle(brush = Brush.horizontalGradient(listOf(Color.White, Cyan)), fontSize = 28.sp, fontWeight = FontWeight.Bold))
                        Text("$active limited  \u2022  ${accounts.size - active} ready  \u2022  timer ${fmtDur(timer)}", color = Muted, fontSize = 13.sp)
                    }
                    Text("\u2699", color = Color.White, fontSize = 26.sp,
                        modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = .08f)).clickable { showSettings = true }.padding(10.dp))
                }
                if (cats.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                        item { Chip("All", filter == null) { filter = null } }
                        items(cats) { c -> Chip(c, filter == c) { filter = c } }
                    }
                }
                if (visible.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No accounts yet\nTap + to add your first one", color = Muted, textAlign = TextAlign.Center, fontSize = 16.sp)
                    }
                } else LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(bottom = 120.dp)) {
                    itemsIndexed(visible, key = { _, a -> a.id }) { i, a ->
                        AccountCard(a, now, i > 0, i < visible.size - 1,
                            onLimit = { if (a.endAt > now) pickFor = a else start(a, now + timer) },
                            onDelete = { Notifier.cancel(ctx, a); update(accounts.filter { it.id != a.id }) },
                            onEdit = { editFor = a }, onMove = { move(a, it) })
                    }
                }
            }
            Box(
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(24.dp).size(64.dp)
                    .clip(CircleShape).background(Brush.linearGradient(listOf(Violet, Cyan))).clickable { showAdd = true },
                contentAlignment = Alignment.Center
            ) { Text("+", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light) }
        }
        if (showAdd) AccountDialog(null, cats, { showAdd = false }) { n, d, c ->
            update(accounts + Account(UUID.randomUUID().toString(), n, d, c)); showAdd = false
        }
        editFor?.let { a -> AccountDialog(a, cats, { editFor = null }) { n, d, c ->
            update(accounts.map { if (it.id == a.id) it.copy(name = n, desc = d, cat = c) else it }); editFor = null
        } }
        pickFor?.let { a -> PickDialog(a, timer, { pickFor = null }) { end -> start(a, end); pickFor = null } }
        if (showSettings) SettingsDialog(timer, { showSettings = false }) { v -> timer = v; Store.setTimer(ctx, v); showSettings = false }
    }
}

@Composable
fun AccountCard(a: Account, now: Long, canUp: Boolean, canDown: Boolean, onLimit: () -> Unit, onDelete: () -> Unit, onEdit: () -> Unit, onMove: (Int) -> Unit) {
    val remaining = (a.endAt - now).coerceAtLeast(0)
    val active = remaining > 0
    val prog by animateFloatAsState(if (active) (remaining / a.dur.toFloat()).coerceIn(0f, 1f) else 0f, tween(900), label = "p")
    val accent = if (active) Rose else Green
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF1C2240), Color(0xFF121626))))
            .border(1.dp, Brush.linearGradient(listOf(accent.copy(alpha = .55f), Color.Transparent)), shape)
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 20.dp)
    ) {
        Row(Modifier.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (a.cat.isNotBlank()) Text(a.cat, color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Cyan.copy(alpha = .12f)).padding(horizontal = 10.dp, vertical = 4.dp))
            Spacer(Modifier.weight(1f))
            Ib("\u25B2", canUp) { onMove(-1) }
            Ib("\u25BC", canDown) { onMove(1) }
            Ib("\u270E") { onEdit() }
            Ib("\u2715") { onDelete() }
        }
        Row(Modifier.padding(end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(88.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 10.dp.toPx(); val s = Stroke(w, cap = StrokeCap.Round)
                    val tl = Offset(w / 2, w / 2); val sz = Size(size.width - w, size.height - w)
                    drawArc(Color.White.copy(alpha = .07f), 0f, 360f, false, tl, sz, style = s)
                    if (prog > 0.001f) rotate(-90f) {
                        drawArc(Brush.sweepGradient(listOf(Violet, Cyan, Violet)), 0f, 360f * prog, false, tl, sz, style = s)
                    }
                }
                Text(if (active) fmtDur((remaining / 60000 + 1) * 60000) else "\u2713", color = accent, fontSize = if (active) 15.sp else 22.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(a.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (a.desc.isNotBlank()) Text(a.desc, color = Muted, fontSize = 13.sp, maxLines = 2)
                Spacer(Modifier.height(4.dp))
                if (active) {
                    val t = remaining / 1000
                    Text("%02d:%02d:%02d".format(t / 3600, t / 60 % 60, t % 60), color = Color.White, fontSize = 26.sp,
                        fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text("until reset", color = Muted, fontSize = 12.sp)
                } else Text("Available now", color = Green, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier.fillMaxWidth().padding(end = 8.dp).height(52.dp).clip(RoundedCornerShape(18.dp))
                .background(Brush.horizontalGradient(if (active) listOf(Rose, Amber) else listOf(Violet, Cyan)))
                .clickable { onLimit() },
            contentAlignment = Alignment.Center
        ) { Text("Limit reached", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun AccountDialog(a: Account?, cats: List<String>, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf(a?.name ?: "") }
    var desc by remember { mutableStateOf(a?.desc ?: "") }
    var cat by remember { mutableStateOf(a?.cat ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = CardC,
        title = { Text(if (a == null) "Add account" else "Edit account") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Email or name") })
                OutlinedTextField(desc, { desc = it }, label = { Text("Description (optional)") }, maxLines = 3)
                OutlinedTextField(cat, { cat = it }, singleLine = true, label = { Text("Category (optional)") })
                if (cats.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cats.forEach { c -> Chip(c, cat == c) { cat = c } }
                }
            }
        },
        confirmButton = { TextButton({ if (name.isNotBlank()) onSave(name.trim(), desc.trim(), cat.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = Muted) } }
    )
}

@Composable
fun SettingsDialog(timer: Long, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var mins by remember { mutableFloatStateOf((timer / 60000).toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = CardC,
        title = { Text("Settings") },
        text = {
            Column {
                Text("Default timer", color = Muted, fontSize = 13.sp)
                Text(fmtDur(mins.toLong() * 60000), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                Slider(mins, { mins = it }, valueRange = 15f..720f, steps = 46)
                Text("Used when you press \"Limit reached\". Running timers keep their own length.", color = Muted, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton({ onSave(mins.toLong() * 60000) }) { Text("Save") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = Muted) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickDialog(a: Account, timer: Long, onDismiss: () -> Unit, onPick: (Long) -> Unit) {
    val st = rememberTimePickerState(is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = CardC,
        title = { Text("When did ${a.name} hit the limit?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Pick the time. The ${fmtDur(timer)} timer counts from it.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                TimePicker(state = st)
            }
        },
        confirmButton = {
            TextButton({
                val c = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, st.hour); set(Calendar.MINUTE, st.minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                var t = c.timeInMillis
                if (t > System.currentTimeMillis()) t -= 86_400_000L
                onPick(t + timer)
            }) { Text("Set") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = Muted) } }
    )
}
