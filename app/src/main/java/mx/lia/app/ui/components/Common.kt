package mx.lia.app.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import mx.lia.app.ui.theme.Lia

/** Contenedor estándar de pantalla: fondo + título + inicial arriba a la derecha. Deja espacio para el menú flotante. */
@Composable
fun LiaScreen(
    title: String, modifier: Modifier = Modifier, subtitle: String? = null, onBack: (() -> Unit)? = null,
    avatar: String? = null, onAvatar: (() -> Unit)? = null, bottomSpace: Boolean = true, scroll: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val c = Lia.colors
    LiaBackground(modifier) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().let { if (scroll) it.verticalScroll(rememberScrollState()) else it }
                .padding(horizontal = 24.dp).padding(top = 12.dp, bottom = if (bottomSpace) 110.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (onBack != null) CircleGlass(46.dp, onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver", tint = c.ink) }
                Column(Modifier.weight(1f)) {
                    if (subtitle != null) Text(subtitle, color = c.mute, fontSize = 15.sp)
                    Text(title, color = c.ink, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                }
                if (avatar != null) Avatar(avatar, onAvatar)
            }
            content()
        }
    }
}

@Composable
fun Avatar(letter: String, onClick: (() -> Unit)? = null, size: Int = 44) {
    val c = Lia.colors
    Box(
        Modifier.size(size.dp).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c.accentSoft, c.accentDeep)), RoundedCornerShape((size / 2.75).dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        contentAlignment = Alignment.Center,
    ) { Text(letter.take(1).uppercase(), color = c.onAccent, fontSize = (size * 0.43).sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun Tabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Lia.colors
    Row(modifier.fillMaxWidth().glass(RoundedCornerShape(19.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        options.forEachIndexed { i, t ->
            Box(
                Modifier.weight(1f).height(40.dp).clip15(i == selected, c.glassHigh).clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { Text(t, color = if (i == selected) c.ink else c.mute, fontSize = 13.5.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

private fun Modifier.clip15(on: Boolean, bg: Color) = if (on) this.background(bg, RoundedCornerShape(15.dp)) else this

@Composable
fun Chip(text: String, selected: Boolean = false, onClick: () -> Unit = {}, icon: ImageVector? = null) {
    val c = Lia.colors
    val shape = CircleShape
    Row(
        Modifier.height(38.dp).background(if (selected) c.accent.copy(alpha = 0.2f) else c.glass, shape)
            .border(1.dp, if (selected) c.accent else c.line, shape)
            .clickable(onClick = onClick).padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = if (selected) c.accentSoft else c.mute, modifier = Modifier.size(16.dp))
        Text(text, color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Badge(text: String, color: Color) {
    Box(Modifier.background(color.copy(alpha = 0.18f), CircleShape).padding(horizontal = 11.dp, vertical = 4.dp)) {
        Text(text, color = color, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SettingRow(icon: ImageVector, title: String, value: String? = null, onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    val c = Lia.colors
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, null, tint = c.mute, modifier = Modifier.size(22.dp))
        Text(title, color = c.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (value != null) Text(value, color = c.mute, fontSize = 14.sp)
        trailing?.invoke()
    }
}

@Composable
fun LiaSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = Lia.colors
    Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = c.ok, checkedThumbColor = Color.White, uncheckedTrackColor = c.glassHigh, uncheckedThumbColor = Color.White, uncheckedBorderColor = Color.Transparent, checkedBorderColor = Color.Transparent))
}

@Composable
fun StatTile(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    val c = Lia.colors
    GlassCard(modifier, androidx.compose.foundation.shape.RoundedCornerShape(22.dp)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = color, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = c.mute, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun SectionLabel(text: String) { Text(text, color = Lia.colors.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp)) }

@Composable
fun InfoBanner(text: String, color: Color = Lia.colors.warn) {
    Row(Modifier.fillMaxWidth().background(color.copy(alpha = 0.14f), RoundedCornerShape(18.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = Lia.colors.ink, fontSize = 13.5.sp)
    }
}

/** Pide permisos y avisa cuáles se concedieron. */
@Composable
fun rememberPermissionRequest(perms: Array<String>, onResult: (Map<String, Boolean>) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions(), onResult)
    return { launcher.launch(perms) }
}

fun neededPermissions(): Array<String> = buildList {
    add(Manifest.permission.CAMERA); add(Manifest.permission.RECORD_AUDIO)
    add(Manifest.permission.ACCESS_FINE_LOCATION); add(Manifest.permission.ACCESS_COARSE_LOCATION)
    if (Build.VERSION.SDK_INT >= 31) add(Manifest.permission.BLUETOOTH_CONNECT)
    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

@Composable
fun hasPermission(p: String): Boolean = ContextCompat.checkSelfPermission(LocalContext.current, p) == PackageManager.PERMISSION_GRANTED

@Composable
fun Gap(h: Int) = Spacer(Modifier.height(h.dp))
