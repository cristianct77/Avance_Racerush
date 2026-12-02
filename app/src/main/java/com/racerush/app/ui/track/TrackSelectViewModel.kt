package com.racerush.app.ui.track

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.racerush.app.domain.model.Track
import com.racerush.app.domain.repository.GameCatalogRepository
import com.racerush.app.domain.repository.RaceResultRepository
import com.racerush.app.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrackItem(val track: Track, val bestTimeMs: Long?)

data class TrackSelectUiState(val items: List<TrackItem> = emptyList(), val selectedId: Int = 1)

class TrackSelectViewModel(
    users: UserRepository,
    results: RaceResultRepository,
    catalog: GameCatalogRepository
) : ViewModel() {

    private val _state = MutableStateFlow(TrackSelectUiState(catalog.tracks().map { TrackItem(it, null) }))
    val state: StateFlow<TrackSelectUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val user = users.currentUser() ?: return@launch
            val items = catalog.tracks().map { TrackItem(it, results.bestTime(user.id, it.id)) }
            _state.update { it.copy(items = items) }
        }
    }

    fun select(trackId: Int) = _state.update { it.copy(selectedId = trackId) }
}
