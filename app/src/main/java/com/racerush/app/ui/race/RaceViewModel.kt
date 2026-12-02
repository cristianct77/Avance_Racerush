package com.racerush.app.ui.race

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.racerush.app.domain.game.RaceConfig
import com.racerush.app.domain.game.RaceEngine
import com.racerush.app.domain.game.RaceInput
import com.racerush.app.domain.game.RaceSnapshot
import com.racerush.app.domain.game.TrackGeometry
import com.racerush.app.domain.model.AppSettings
import com.racerush.app.domain.model.Car
import com.racerush.app.domain.model.Difficulty
import com.racerush.app.domain.model.RaceMode
import com.racerush.app.domain.model.Track
import com.racerush.app.domain.repository.ChampionshipRepository
import com.racerush.app.domain.repository.GameCatalogRepository
import com.racerush.app.domain.repository.SettingsRepository
import com.racerush.app.domain.repository.UserRepository
import com.racerush.app.domain.usecase.FinishRaceUseCase
import com.racerush.app.domain.usecase.RaceSummary
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Datos fijos de la carrera que la vista necesita para dibujar y configurar controles. */
data class RaceSetup(
    val track: Track,
    val car: Car,
    val geometry: TrackGeometry,
    val settings: AppSettings
)

sealed interface RaceNavigation {
    data object ShowResult : RaceNavigation
    data object Exit : RaceNavigation
}

/**
 * ViewModel de la carrera. Mantiene el [RaceEngine] (que sobrevive a rotaciones) y lo avanza
 * en cada cuadro que le pide la vista. Al terminar, ejecuta [FinishRaceUseCase].
 */
class RaceViewModel(
    private val trackId: Int,
    private val mode: RaceMode,
    private val users: UserRepository,
    private val settings: SettingsRepository,
    private val championships: ChampionshipRepository,
    private val catalog: GameCatalogRepository,
    private val finishRace: FinishRaceUseCase,
    private val onSummary: (RaceSummary) -> Unit
) : ViewModel() {

    private val _setup = MutableStateFlow<RaceSetup?>(null)
    val setup: StateFlow<RaceSetup?> = _setup.asStateFlow()

    private val _paused = MutableStateFlow(false)
    val paused: StateFlow<Boolean> = _paused.asStateFlow()

    private val navigation = Channel<RaceNavigation>(Channel.BUFFERED)
    val navigationEvents = navigation.receiveAsFlow()

    private var config: RaceConfig? = null
    private var engine: RaceEngine? = null
    private var finishing = false

    val currentSnapshot: RaceSnapshot? get() = engine?.snapshot()

    init {
        viewModelScope.launch {
            val user = users.currentUser() ?: run { navigation.send(RaceNavigation.Exit); return@launch }
            val track = catalog.track(trackId)
            val car = catalog.car(user.selectedCarId)
            val champ = if (mode == RaceMode.CHAMPIONSHIP) championships.get(user.id) else null
            val cfg = RaceConfig(
                track = track,
                car = car,
                playerName = champ?.alias ?: user.name,
                rivalNames = catalog.rivalNames(),
                difficulty = champ?.difficulty ?: Difficulty.PRO
            )
            config = cfg
            val newEngine = RaceEngine(cfg)
            engine = newEngine
            _setup.value = RaceSetup(track, car, newEngine.geometry, settings.settings.first())
        }
    }

    /** Avanza la simulación un cuadro. Devuelve el estado a dibujar (o null si aún no está listo). */
    fun onFrame(dtSeconds: Float, input: RaceInput): RaceSnapshot? {
        val e = engine ?: return null
        if (_paused.value) return e.snapshot()
        val snapshot = e.update(dtSeconds, input)
        val outcome = snapshot.outcome
        if (outcome != null && !finishing) {
            finishing = true
            viewModelScope.launch {
                runCatching { finishRace(outcome, trackId, config!!.car.id, mode) }
                    .onSuccess { onSummary(it); navigation.send(RaceNavigation.ShowResult) }
                    .onFailure { navigation.send(RaceNavigation.Exit) }
            }
        }
        return snapshot
    }

    fun pause() { if (!finishing) _paused.value = true }
    fun resume() { _paused.value = false }

    fun restart() {
        val cfg = config ?: return
        val newEngine = RaceEngine(cfg)
        engine = newEngine
        finishing = false
        _paused.value = false
        _setup.value = _setup.value?.copy(geometry = newEngine.geometry)
    }
}
