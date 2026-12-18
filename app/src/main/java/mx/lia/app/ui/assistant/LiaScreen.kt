package mx.lia.app.ui.assistant

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.lia.app.ui.AssistantViewModel
import mx.lia.app.ui.components.Chip
import mx.lia.app.ui.components.CircleGlass
import mx.lia.app.ui.components.GlassCard
import mx.lia.app.ui.components.Halo
import mx.lia.app.ui.components.LiaBackground
import mx.lia.app.ui.components.rememberPermissionRequest
import mx.lia.app.ui.theme.Lia

private val suggestions = listOf("¿Qué hay frente a mí?", "Guarda este lugar como casa", "Llévame a la Alameda", "¿Dónde estoy?", "Comparte mi ubicación")

@Composable
fun AssistantScreen(vm: AssistantViewModel = hiltViewModel()) {
    val c = Lia.colors
    val msgs by vm.messages.collectAsStateWithLifecycle()
    val places by vm.places.collectAsStateWithLifecycle()
    val listening by vm.listening.collectAsStateWithLifecycle()
    val partial by vm.partial.collectAsStateWithLifecycle()
    var text by remember { mutableStateOf("") }
    val state = rememberLazyListState()
    val ask = rememberPermissionRequest(arrayOf(Manifest.permission.RECORD_AUDIO)) { if (it.values.all { v -> v }) vm.listen() }
    LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) state.animateScrollToItem(msgs.size - 1) }

    LiaBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Halo(size = 56.dp, stroke = 4.dp)
                Column(Modifier.weight(1f)) {
                    Text("Lía", color = c.ink, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (listening) "Escuchando…" else "Lista para ayudarte", color = c.mute, fontSize = 14.sp)
                }
            }
            LazyColumn(Modifier.weight(1f), state = state, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (msgs.isEmpty()) item { Text("Pídeme cosas por voz o escribiendo. Por ejemplo:", color = c.mute, fontSize = 15.sp) }
                items(msgs) { m ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = if (m.fromUser) Alignment.CenterEnd else Alignment.CenterStart) {
                        if (m.fromUser) Text(m.text, color = c.onAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.background(Brush.verticalGradient(listOf(c.accentSoft, c.accentDeep)), RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 11.dp))
                        else GlassCard(shape = RoundedCornerShape(22.dp)) { Text(m.text, color = c.ink, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) }
                    }
                }
                if (partial.isNotBlank()) item { Text(partial, color = c.mute, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().padding(end = 0.dp)) }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(suggestions) { s -> Chip(s, onClick = { vm.send(s) }) } }
            if (places.isNotEmpty()) {
                Text("Lugares guardados", color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(places) { p -> Chip(p.name, icon = Icons.Outlined.Place, onClick = { vm.send("llévame a ${p.name}") }) } }
            }
            GlassCard(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp)) {
                Row(Modifier.padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        text, { text = it }, Modifier.weight(1f), singleLine = true, cursorBrush = SolidColor(c.accent),
                        textStyle = TextStyle(color = c.ink, fontSize = 16.sp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { if (text.isNotBlank()) { vm.send(text); text = "" } }),
                        decorationBox = { inner -> if (text.isEmpty()) Text("Pídeme algo…", color = c.mute, fontSize = 16.sp); inner() },
                    )
                    CircleGlass(48.dp, onClick = { ask() }) { Icon(Icons.Outlined.Mic, "Hablar con Lía", tint = if (listening) c.danger else c.accentSoft) }
                }
            }
        }
    }
}
