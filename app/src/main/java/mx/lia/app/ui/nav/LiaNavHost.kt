package mx.lia.app.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import mx.lia.app.data.AppRole
import mx.lia.app.ui.AlertScreen
import mx.lia.app.ui.ContactsScreen
import mx.lia.app.ui.PrivacyScreen
import mx.lia.app.ui.ProfileScreen
import mx.lia.app.ui.SettingsViewModel
import mx.lia.app.ui.appearance.AppearanceScreen
import mx.lia.app.ui.assistant.AssistantScreen
import mx.lia.app.ui.components.GlassNavBar
import mx.lia.app.ui.components.LiaBackground
import mx.lia.app.ui.components.NavItem
import mx.lia.app.ui.family.FamAlertsScreen
import mx.lia.app.ui.family.FamCameraScreen
import mx.lia.app.ui.family.FamHomeScreen
import mx.lia.app.ui.family.FamLinkScreen
import mx.lia.app.ui.family.FamMapScreen
import mx.lia.app.ui.home.HomeScreen
import mx.lia.app.ui.map.MapScreen
import mx.lia.app.ui.monitor.MonitorScreen
import mx.lia.app.ui.onboarding.ChooseCameraScreen
import mx.lia.app.ui.onboarding.ConnectionScreen
import mx.lia.app.ui.onboarding.PermissionsScreen
import mx.lia.app.ui.onboarding.WelcomeScreen
import mx.lia.app.ui.settings.ApiSettingsScreen
import mx.lia.app.ui.vision.VisionScreen

object Routes {
    const val WELCOME = "welcome"; const val PERMISSIONS = "permissions"; const val CHOOSE_CAMERA = "choose_camera"; const val CONNECTION = "connection"
    const val HOME = "home"; const val MAP = "map"; const val LIA = "lia"; const val VISION = "vision"; const val MONITOR = "monitor"
    const val PROFILE = "profile"; const val APPEARANCE = "appearance"; const val DEVICES = "devices"; const val CONTACTS = "contacts"; const val PRIVACY = "privacy"
    const val API_SETTINGS = "api_settings"
    const val ALERT = "alert"
    const val FAM_HOME = "fam_home"; const val FAM_MAP = "fam_map"; const val FAM_CAMERA = "fam_camera"; const val FAM_ALERTS = "fam_alerts"; const val FAM_LINK = "fam_link"
}

private val userItems = listOf(
    NavItem(Routes.HOME, "Inicio", Icons.Outlined.Home), NavItem(Routes.MAP, "Mapa", Icons.Outlined.Map),
    NavItem(Routes.LIA, "Lía", Icons.Outlined.AutoAwesome), NavItem(Routes.VISION, "Visión", Icons.Outlined.CameraAlt),
    NavItem(Routes.MONITOR, "Monitoreo", Icons.Outlined.Groups),
)
private val famItems = listOf(
    NavItem(Routes.FAM_HOME, "Inicio", Icons.Outlined.Home), NavItem(Routes.FAM_MAP, "Mapa", Icons.Outlined.Map),
    NavItem(Routes.FAM_CAMERA, "Cámara", Icons.Outlined.CameraAlt), NavItem(Routes.FAM_ALERTS, "Alertas", Icons.Outlined.Notifications),
)

@Composable
fun LiaNavHost(settingsVm: SettingsViewModel = hiltViewModel()) {
    val settings by settingsVm.state.collectAsStateWithLifecycle()
    val st = settings
    // Mientras se leen los ajustes mostramos solo el fondo (evita parpadeo del onboarding).
    if (st == null) { LiaBackground { }; return }

    val nav = rememberNavController()
    val start = when { !st.onboardingDone -> Routes.WELCOME; st.role == AppRole.COMPANION -> Routes.FAM_HOME; else -> Routes.HOME }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val userBar = route in userItems.map { it.route }
    val famBar = route in famItems.map { it.route }
    val goTab: (String) -> Unit = { r -> nav.navigate(r) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } }
    val exitCompanion = { settingsVm.update { it.copy(role = AppRole.USER) }; nav.navigate(Routes.HOME) { popUpTo(0) }; Unit }

    Box(Modifier.fillMaxSize()) {
        NavHost(nav, startDestination = start) {
            composable(Routes.WELCOME) { WelcomeScreen(onNext = { nav.navigate(Routes.PERMISSIONS) }) }
            composable(Routes.PERMISSIONS) { PermissionsScreen(onBack = { nav.popBackStack() }, onNext = { nav.navigate(Routes.CHOOSE_CAMERA) }) }
            composable(Routes.CHOOSE_CAMERA) { ChooseCameraScreen(onBack = { nav.popBackStack() }, onNext = { nav.navigate(Routes.CONNECTION) }) }
            composable(Routes.CONNECTION) { ConnectionScreen(onDone = { nav.navigate(Routes.HOME) { popUpTo(0) } }) }

            composable(Routes.HOME) {
                HomeScreen(
                    userName = st.userName.ifBlank { "amigo" },
                    onOpenMap = { goTab(Routes.MAP) },
                    onOpenAssistant = { goTab(Routes.LIA) },
                    onOpenVision = { goTab(Routes.VISION) },
                    onOpenMonitor = { goTab(Routes.MONITOR) },
                    onOpenProfile = { nav.navigate(Routes.PROFILE) },
                )
            }
            composable(Routes.MAP) { MapScreen(onOpenApiSettings = { nav.navigate(Routes.API_SETTINGS) }) }
            composable(Routes.LIA) { AssistantScreen() }
            composable(Routes.VISION) {
                VisionScreen(
                    onSimulateAlert = { nav.navigate(Routes.ALERT) },
                    onProfile = { nav.navigate(Routes.PROFILE) },
                    onOpenCalibration = { nav.navigate(Routes.API_SETTINGS) },
                )
            }
            composable(Routes.MONITOR) { MonitorScreen(onProfile = { nav.navigate(Routes.PROFILE) }) }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onBack = { nav.popBackStack() },
                    onAppearance = { nav.navigate(Routes.APPEARANCE) },
                    onDevices = { nav.navigate(Routes.DEVICES) },
                    onContacts = { nav.navigate(Routes.CONTACTS) },
                    onPrivacy = { nav.navigate(Routes.PRIVACY) },
                    onApiSettings = { nav.navigate(Routes.API_SETTINGS) },
                    onCompanion = { nav.navigate(Routes.FAM_HOME) { popUpTo(0) } },
                )
            }
            composable(Routes.API_SETTINGS) { ApiSettingsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.APPEARANCE) { AppearanceScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.DEVICES) { ChooseCameraScreen(onBack = { nav.popBackStack() }, onNext = { nav.popBackStack() }) }
            composable(Routes.CONTACTS) { ContactsScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.PRIVACY) { PrivacyScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.ALERT) { AlertScreen(onSilence = { nav.popBackStack() }) }

            composable(Routes.FAM_HOME) { FamHomeScreen(onLink = { nav.navigate(Routes.FAM_LINK) }, onExit = { exitCompanion() }) }
            composable(Routes.FAM_MAP) { FamMapScreen(onLink = { nav.navigate(Routes.FAM_LINK) }, onOpenApiSettings = { nav.navigate(Routes.API_SETTINGS) }) }
            composable(Routes.FAM_CAMERA) { FamCameraScreen() }
            composable(Routes.FAM_ALERTS) { FamAlertsScreen() }
            composable(Routes.FAM_LINK) { FamLinkScreen(onBack = { nav.popBackStack() }) }
        }
        if (userBar) Box(Modifier.align(Alignment.BottomCenter)) { GlassNavBar(userItems, route, goTab) }
        if (famBar) Box(Modifier.align(Alignment.BottomCenter)) { GlassNavBar(famItems, route, goTab) }
    }
}
