package mx.lia.app.ui.appearance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.lia.app.data.AppearanceState
import mx.lia.app.data.AppearanceStore
import javax.inject.Inject

@HiltViewModel
class AppearanceViewModel @Inject constructor(private val store: AppearanceStore) : ViewModel() {
    val state: StateFlow<AppearanceState> =
        store.state.stateIn(viewModelScope, SharingStarted.Eagerly, AppearanceState())

    /** Cambia un campo y guarda al instante (la vista previa y toda la app reaccionan). */
    fun update(change: AppearanceState.() -> AppearanceState) {
        viewModelScope.launch { store.save(state.value.change()) }
    }

    fun reset() { viewModelScope.launch { store.reset() } }
}
