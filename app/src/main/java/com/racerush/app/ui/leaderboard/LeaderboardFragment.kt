package com.racerush.app.ui.leaderboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.tabs.TabLayout
import com.racerush.app.R
import com.racerush.app.databinding.FragmentLeaderboardBinding
import com.racerush.app.domain.model.Leaderboard
import com.racerush.app.domain.model.LeaderboardSource
import com.racerush.app.domain.model.Track
import com.racerush.app.domain.repository.GameCatalogRepository
import com.racerush.app.domain.repository.LeaderboardRepository
import com.racerush.app.domain.repository.UserRepository
import com.racerush.app.domain.usecase.GameRules
import com.racerush.app.ui.common.RankAdapter
import com.racerush.app.ui.common.RankRow
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.collectWhileStarted
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class LeaderboardUiState(
    val loading: Boolean = true,
    val trackId: Int = 1,
    val board: Leaderboard? = null,
    val playerName: String = ""
)

/** Tabla de mejores tiempos por pista: global (servicio REST) o local (Room). */
class LeaderboardViewModel(
    private val users: UserRepository,
    private val leaderboard: LeaderboardRepository,
    catalog: GameCatalogRepository
) : ViewModel() {

    val tracks: List<Track> = catalog.tracks()
    private val _state = MutableStateFlow(LeaderboardUiState(trackId = tracks.first().id))
    val state: StateFlow<LeaderboardUiState> = _state
    private var job: Job? = null

    init { load(tracks.first().id) }

    fun load(trackId: Int) {
        job?.cancel()
        _state.value = _state.value.copy(loading = true, trackId = trackId)
        job = viewModelScope.launch {
            val name = users.currentUser()?.name.orEmpty()
            val board = leaderboard.top(trackId)
            _state.value = LeaderboardUiState(loading = false, trackId = trackId, board = board, playerName = name)
        }
    }
}

class LeaderboardFragment : Fragment() {

    private var _binding: FragmentLeaderboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { LeaderboardViewModel(it.users, it.leaderboard, it.catalog) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLeaderboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.header.tvTitle.setText(R.string.leaderboard_title)
        binding.header.btnBack.setOnClickListener { findNavController().navigateUp() }

        viewModel.tracks.forEach { binding.tabs.addTab(binding.tabs.newTab().setText(it.name)) }
        binding.tabs.getTabAt(viewModel.tracks.indexOfFirst { it.id == viewModel.state.value.trackId })?.select()
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = viewModel.load(viewModel.tracks[tab.position].id)
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

        val adapter = RankAdapter()
        binding.rvTimes.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTimes.adapter = adapter

        collectWhileStarted(viewModel.state) { s ->
            binding.progress.isVisible = s.loading
            val board = s.board ?: return@collectWhileStarted
            binding.tvSource.setText(if (board.source == LeaderboardSource.GLOBAL) R.string.leaderboard_global else R.string.leaderboard_local)
            binding.tvSource.setTextColor(if (board.source == LeaderboardSource.GLOBAL) 0xFF00E5FF.toInt() else 0xFFA6A6BD.toInt())
            binding.emptyState.isVisible = !s.loading && board.entries.isEmpty()
            adapter.submitList(board.entries.mapIndexed { i, e ->
                RankRow(i + 1, e.player, e.carName, GameRules.formatTime(e.timeMs), e.player == s.playerName)
            })
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
