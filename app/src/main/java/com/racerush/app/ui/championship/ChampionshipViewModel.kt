package com.racerush.app.ui.championship

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.racerush.app.domain.model.Championship
import com.racerush.app.domain.model.Difficulty
import com.racerush.app.domain.model.Standing
import com.racerush.app.domain.repository.ChampionshipRepository
import com.racerush.app.domain.repository.GameCatalogRepository
import com.racerush.app.domain.repository.UserRepository
import com.racerush.app.domain.usecase.GameRules
import com.racerush.app.domain.usecase.JoinChampionshipUseCase
import com.racerush.app.domain.usecase.JoinErrors
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChampionshipUiState(
    val loading: Boolean = true,
    val championship: Championship? = null,
    val standings: List<Standing> = emptyList()
)

/** Clasificación del campeonato (se recalcula en vivo desde Room). */
@OptIn(ExperimentalCoroutinesApi::class)
class ChampionshipViewModel(
    private val users: UserRepository,
    private val championships: ChampionshipRepository,
    private val catalog: GameCatalogRepository
) : ViewModel() {

    val state: StateFlow<ChampionshipUiState> = users.observeCurrentUser().flatMapLatest { user ->
        if (user == null) flowOf(ChampionshipUiState(loading = false))
        else championships.observe(user.id).map { champ ->
            ChampionshipUiState(
                loading = false,
                championship = champ,
                standings = champ?.let { GameRules.standings(it.alias, catalog.rivalNames(), it.roundOrders) }.orEmpty()
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChampionshipUiState())

    fun newSeason() {
        viewModelScope.launch {
            val user = users.observeCurrentUser().filterNotNull().first()
            championships.startNewSeason(user.id)
        }
    }
}

data class JoinUiState(val errors: JoinErrors = JoinErrors(), val done: Boolean = false, val suggestedAlias: String = "")

/** Formulario 2: inscripción a una carrera o campeonato. */
class JoinChampionshipViewModel(
    users: UserRepository,
    private val join: JoinChampionshipUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(JoinUiState())
    val state: StateFlow<JoinUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            users.currentUser()?.let { u -> _state.value = _state.value.copy(suggestedAlias = u.name) }
        }
    }

    fun submit(alias: String, difficulty: Difficulty, acceptedRules: Boolean) {
        viewModelScope.launch {
            val errors = join(alias, difficulty, acceptedRules)
            _state.value = _state.value.copy(errors = errors, done = errors.isValid)
        }
    }
}
