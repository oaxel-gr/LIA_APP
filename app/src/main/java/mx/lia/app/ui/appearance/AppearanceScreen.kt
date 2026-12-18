package mx.lia.app.ui.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.lia.app.data.Accent
import mx.lia.app.data.Backdrop
import mx.lia.app.data.Galaxy
import mx.lia.app.data.GlassLevel
import mx.lia.app.data.ThemeMode
import mx.lia.app.ui.components.CircleGlass
import mx.lia.app.ui.components.GlassButton
import mx.lia.app.ui.components.GlassCard
import mx.lia.app.ui.components.Halo
import mx.lia.app.ui.components.LiaBackground
import mx.lia.app.ui.components.PearlButton
import mx.lia.app.ui.theme.Lia
import mx.lia.app.ui.theme.liaColors

@Composable
fun AppearanceScreen(onBack: () -> Unit, vm: AppearanceViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val c = Lia.colors
    LiaBackground {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CircleGlass(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver", tint = c.ink) }
                Text("Apariencia", color = c.ink, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            }

            // Vista previa en vivo (usa los mismos tokens que toda la app)
            GlassCard(Modifier.fillMaxWidth().height(170.dp), shape = RoundedCornerShape(30.dp)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Halo(size = 84.dp, stroke = 7.dp)
                        Icon(Icons.Outlined.AutoAwesome, null, tint = c.accentSoft, modifier = Modifier.size(28.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Así se ve Lía", color = c.ink, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                        PearlButton("Comenzar", Modifier.fillMaxWidth(0.9f)) {}
                    }
                }
            }

            Section("Modo") {
                Segmented(ThemeMode.entries.toList(), s.mode, { when (it) { ThemeMode.DARK -> "Oscuro"; ThemeMode.LIGHT -> "Claro"; ThemeMode.SYSTEM -> "Auto" } }) { v -> vm.update { copy(mode = v) } }
            }
            Section("Color de acento") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Accent.entries.forEach { a ->
                        val preview = liaColors(s.copy(accent = a, mode = ThemeMode.DARK), true)
                        Box(
                            Modifier.size(44.dp).background(Brush.verticalGradient(listOf(preview.accentSoft, preview.accentDeep)), CircleShape)
                                .border(if (a == s.accent) 3.dp else 0.dp, c.ink.copy(alpha = 0.5f), CircleShape)
                                .clickable { vm.update { copy(accent = a) } },
                            contentAlignment = Alignment.Center,
                        ) { if (a == s.accent) Icon(Icons.Outlined.Check, a.label, tint = Color(0xFF0F0A22)) }
                    }
                }
            }
            Section("Toque de galaxia") { Segmented(Galaxy.entries.toList(), s.galaxy, { it.label }) { v -> vm.update { copy(galaxy = v) } } }
            Section("Cristal") { Segmented(GlassLevel.entries.toList(), s.glass, { it.label }) { v -> vm.update { copy(glass = v) } } }
            Section("Fondo") { Segmented(Backdrop.entries.toList(), s.backdrop, { it.label }) { v -> vm.update { copy(backdrop = v) } } }

            GlassButton("Restablecer") { vm.reset() }
            Box(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = Lia.colors.mute, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
        content()
    }
}

@Composable
private fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val c = Lia.colors
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { o ->
                val on = o == selected
                Box(
                    Modifier.weight(1f).height(40.dp)
                        .background(if (on) c.accent.copy(alpha = 0.22f) else Color.Transparent, RoundedCornerShape(20.dp))
                        .clickable { onSelect(o) },
                    contentAlignment = Alignment.Center,
                ) { Text(label(o), color = if (on) c.accentSoft else c.mute, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
