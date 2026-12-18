package mx.lia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import mx.lia.app.ui.appearance.AppearanceViewModel
import mx.lia.app.ui.nav.LiaNavHost
import mx.lia.app.ui.theme.LiaTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AppearanceViewModel = hiltViewModel()
            val appearance by vm.state.collectAsStateWithLifecycle()
            LiaTheme(appearance) { LiaNavHost() }
        }
    }
}
