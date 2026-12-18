package mx.lia.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.lia.app.ui.components.GlassButton
import mx.lia.app.ui.components.LiaBackground
import mx.lia.app.ui.theme.Lia

/** Pantalla completa de alerta de obstáculo (alto contraste, texto grande). Muestra detección real si existe. */
@Composable
fun AlertScreen(
    onSilence: () -> Unit,
    visionVm: VisionViewModel = hiltViewModel(),
    settingsVm: SettingsViewModel = hiltViewModel(),
) {
    val c = Lia.colors
    val v = visionVm.state.collectAsStateWithLifecycle().value
    val real = v.urgentAlert
    val what = real?.title ?: "Hay una persona al frente"
    val detail = real?.detail ?: "Se mueve hacia tu derecha."
    val meters = real?.metersLabel ?: "2 m"

    LiaBackground {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(if (real != null) "Alerta de obstáculo en vivo" else "Alerta de obstáculo (vista previa)", color = c.danger, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawArc(c.line, 0f, 360f, false, style = Stroke(16f))
                    drawArc(Brush.sweepGradient(listOf(c.warn, c.danger, c.warn)), -90f, 250f, false, style = Stroke(16f, cap = StrokeCap.Round))
                }
                Text(meters, color = c.ink, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text(what, color = c.ink, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Text(detail, color = c.mute, fontSize = 17.sp, textAlign = TextAlign.Center)
            Box(Modifier.weight(1f))
            GlassButton("Silenciar 30 segundos", Modifier.fillMaxWidth()) {
                settingsVm.silenceSpeakerFor30s()
                onSilence()
            }
        }
    }
}
