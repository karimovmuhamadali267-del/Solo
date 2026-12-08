package com.shadow.system

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateContentSize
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shadow.system.data.History
import com.shadow.system.data.Player
import com.shadow.system.data.Quest

val Bg = Color(0xFF050914)
val Panel = Color(0xFF0A1634)
val Neon = Color(0xFF2F6BFF)
val Cyan = Color(0xFF6FD3FF)
val Ink = Color(0xFFDCE8FF)
val Dim = Color(0xFF7F95C4)
val Gold = Color(0xFFFFD166)
val Green = Color(0xFF47E0A8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Neon, background = Bg, surface = Panel, onSurface = Ink)) {
                App()
            }
        }
    }
}

@Composable
fun App(vm: GameViewModel = viewModel()) {
    val player by vm.player.collectAsStateWithLifecycle()
    val quests by vm.quests.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.events.collect { snack.showSnackbar(it) } }
    val names = listOf("Панель", "Задания", "Статус")
    val icons = listOf("◈", "⚔", "★")
    Scaffold(
        containerColor = Bg,
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                names.forEachIndexed { i, n ->
                    NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Text(icons[i], color = Ink) }, label = { Text(n) })
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            val p = player
            if (p == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = Neon)
            } else when (tab) {
                0 -> Dashboard(p, quests)
                1 -> Quests(quests, vm::complete)
                else -> Status(p, history, vm::spend)
            }
        }
    }
}

@Composable
fun Glow(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier.fillMaxWidth()
            .shadow(10.dp, shape, ambientColor = Neon, spotColor = Neon)
            .background(Panel, shape)
            .border(1.dp, Neon, shape)
            .padding(14.dp),
        content = content
    )
}

@Composable
fun XpBar(fraction: Float) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(700), label = "bar")
    Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0x337F95C4))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(f).background(Brush.horizontalGradient(listOf(Neon, Cyan))))
    }
}

@Composable
fun Dashboard(p: Player, qs: List<Quest>) {
    Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Glow {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(80.dp).border(2.dp, Neon, CircleShape), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("УР.", fontSize = 11.sp, color = Dim)
                        Text("${p.level}", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(p.name, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Text("Ранг ${Xp.rank(p.level)}", color = Gold)
                }
            }
            Spacer(Modifier.height(12.dp))
            XpBar(p.xp / Xp.need(p.level).toFloat())
            Text("${p.xp} / ${Xp.need(p.level)} XP", color = Dim, fontSize = 13.sp)
        }
        val done = qs.count { it.isDone }
        Glow {
            Text("Задания сегодня", color = Dim)
            Text("$done / ${qs.size}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(8.dp))
            XpBar(if (qs.isEmpty()) 0f else done / qs.size.toFloat())
        }
    }
}

@Composable
fun Quests(qs: List<Quest>, onDone: (Quest) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(qs, key = { it.id }) { q ->
            Glow(Modifier.animateContentSize()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${q.title}: ${q.target} ${q.unit}",
                            color = if (q.isDone) Dim else Ink,
                            textDecoration = if (q.isDone) TextDecoration.LineThrough else null
                        )
                        Text("+${q.xp} XP", color = Dim, fontSize = 13.sp)
                    }
                    if (q.isDone) Text("✓", color = Green, fontSize = 24.sp)
                    else Button(onClick = { onDone(q) }, colors = ButtonDefaults.buttonColors(containerColor = Neon)) { Text("Готово") }
                }
            }
        }
    }
}

@Composable
fun Status(p: Player, h: List<History>, spend: (String) -> Unit) {
    val attrs = listOf("str" to ("Сила" to p.str), "agi" to ("Ловкость" to p.agi), "intel" to ("Интеллект" to p.intel), "vit" to ("Выносливость" to p.vit))
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Glow {
                Text("Характеристики" + if (p.points > 0) " · свободных очков: ${p.points}" else "", color = Dim)
                attrs.forEach { (key, v) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(v.first, color = Ink, modifier = Modifier.weight(1f))
                        Text("${v.second}", color = Cyan, fontSize = 20.sp)
                        if (p.points > 0) TextButton(onClick = { spend(key) }) { Text("+", fontSize = 20.sp) }
                    }
                }
            }
        }
        item { Text("История", color = Dim) }
        items(h, key = { it.id }) { Glow { Text("${it.title}   +${it.xp} XP", color = Ink) } }
    }
}
