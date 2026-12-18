package mx.lia.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.ds by preferencesDataStore(name = "appearance")

enum class ThemeMode { DARK, LIGHT, SYSTEM }
enum class Accent(val label: String) { VIOLET("Violeta"), EMERALD("Esmeralda"), AQUA("Aqua"), BLUE("Azul"), AMBER("Ámbar"), CORAL("Coral") }
enum class Galaxy(val label: String) { LILAC("Lila"), BLUE("Azul"), ROSE("Rosa"), NONE("Ninguno") }
enum class GlassLevel(val label: String, val alpha: Float, val blur: Int) {
    SUBTLE("Sutil", 0.045f, 18), MEDIUM("Medio", 0.07f, 26), INTENSE("Intenso", 0.11f, 36)
}
enum class Backdrop(val label: String) { CLEAN("Limpio"), GALAXY("Galaxia") }

data class AppearanceState(
    val mode: ThemeMode = ThemeMode.DARK,
    val accent: Accent = Accent.VIOLET,
    val galaxy: Galaxy = Galaxy.LILAC,
    val glass: GlassLevel = GlassLevel.MEDIUM,
    val backdrop: Backdrop = Backdrop.CLEAN,
)

@Singleton
class AppearanceStore @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val kMode = stringPreferencesKey("mode")
    private val kAccent = stringPreferencesKey("accent")
    private val kGalaxy = stringPreferencesKey("galaxy")
    private val kGlass = stringPreferencesKey("glass")
    private val kBackdrop = stringPreferencesKey("backdrop")

    val state: Flow<AppearanceState> = ctx.ds.data.map { p ->
        AppearanceState(
            mode = p.enumOr(kMode, ThemeMode.DARK),
            accent = p.enumOr(kAccent, Accent.VIOLET),
            galaxy = p.enumOr(kGalaxy, Galaxy.LILAC),
            glass = p.enumOr(kGlass, GlassLevel.MEDIUM),
            backdrop = p.enumOr(kBackdrop, Backdrop.CLEAN),
        )
    }

    suspend fun save(s: AppearanceState) {
        ctx.ds.edit {
            it[kMode] = s.mode.name; it[kAccent] = s.accent.name; it[kGalaxy] = s.galaxy.name
            it[kGlass] = s.glass.name; it[kBackdrop] = s.backdrop.name
        }
    }

    suspend fun reset() = save(AppearanceState())

    private inline fun <reified E : Enum<E>> Preferences.enumOr(key: Preferences.Key<String>, default: E): E =
        this[key]?.let { runCatching { enumValueOf<E>(it) }.getOrNull() } ?: default
}
