package com.EcoBit.PlanetGo.ui.map

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.EcoBit.PlanetGo.data.environment.EnvironmentalRepository
import com.EcoBit.PlanetGo.data.environment.LiveClimateRepository
import com.EcoBit.PlanetGo.data.environment.MexicoStates
import com.EcoBit.PlanetGo.data.environment.MockEnvironmentalRepository
import com.EcoBit.PlanetGo.data.environment.OpenMeteoWarmingSource
import com.EcoBit.PlanetGo.data.environment.StateEnvironmentalData
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MapUiState(
    val loading: Boolean = true,
    val states: List<StateEnvironmentalData> = emptyList(),
    val metric: MapMetric = MapMetric.WARMING,
    val selectedId: String? = null,
    val query: String = "",
    val updatedAt: Long = 0L,
    val error: String? = null,
) {
    val selected: StateEnvironmentalData? get() = states.firstOrNull { it.id == selectedId }

    /** Promedio nacional de CO₂ por persona (para comparar cada estado). */
    val nationalCo2: Double get() = if (states.isEmpty()) 0.0 else states.sumOf { it.co2PerCapitaT } / states.size

    /** Estados que coinciden con lo escrito en el buscador (por estado o capital). */
    val suggestions: List<StateEnvironmentalData>
        get() {
            val q = MexicoStates.normalize(query)
            if (q.isEmpty()) return emptyList()
            return states.filter {
                MexicoStates.normalize(it.name).contains(q) || MexicoStates.normalize(it.capital).contains(q)
            }.take(5)
        }
}

/**
 * Estado de la pantalla del mapa 3D. No sabe nada de la escena 3D: solo datos, filtro y selección.
 * El calentamiento viene de Open-Meteo (ERA5); el resto sigue siendo de ejemplo hasta conectar
 * otras fuentes en [LiveClimateRepository].
 */
class MapViewModel(app: Application) : AndroidViewModel(app) {

    private val repository: EnvironmentalRepository =
        LiveClimateRepository(MockEnvironmentalRepository(), OpenMeteoWarmingSource(app))

    private val _ui = MutableStateFlow(MapUiState())
    val ui: StateFlow<MapUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            while (isActive) {
                refresh()
                delay(REFRESH_MS)
            }
        }
    }

    suspend fun refresh() {
        runCatching { repository.fetchAll() }
            .onSuccess { list ->
                _ui.update { it.copy(loading = false, states = list, updatedAt = System.currentTimeMillis(), error = null) }
            }
            .onFailure {
                _ui.update { it.copy(loading = false, error = "No pude actualizar los datos. Reintento en un minuto.") }
            }
    }

    fun setMetric(metric: MapMetric) = _ui.update { it.copy(metric = metric) }

    /** Selecciona un estado (o quita la selección con null). Tocar el mismo estado lo deselecciona. */
    fun select(id: String?) = _ui.update { it.copy(selectedId = if (id == it.selectedId) null else id) }

    fun onQueryChange(text: String) = _ui.update { it.copy(query = text) }

    fun pickFromSearch(id: String) = _ui.update { it.copy(selectedId = id, query = "") }

    companion object {
        const val REFRESH_MS = 60_000L
    }
}
