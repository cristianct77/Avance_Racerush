package com.racerush.app.ui.championship

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.racerush.app.R
import com.racerush.app.databinding.FragmentChampionshipBinding
import com.racerush.app.domain.model.Championship
import com.racerush.app.domain.model.Difficulty
import com.racerush.app.domain.model.RaceMode
import com.racerush.app.ui.common.RankAdapter
import com.racerush.app.ui.common.RankRow
import com.racerush.app.ui.common.TrackStyle
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.bounceClick
import com.racerush.app.ui.common.collectWhileStarted
import com.racerush.app.ui.common.navigateSafe

class ChampionshipFragment : Fragment() {

    private var _binding: FragmentChampionshipBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { ChampionshipViewModel(it.users, it.championships, it.catalog) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentChampionshipBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.header.tvTitle.setText(R.string.championship_title)
        binding.header.btnBack.setOnClickListener { findNavController().navigateUp() }
        val adapter = RankAdapter()
        binding.rvStandings.layoutManager = LinearLayoutManager(requireContext())
        binding.rvStandings.adapter = adapter
        binding.btnJoin.bounceClick { navigateSafe(R.id.action_championship_to_join) }
        binding.btnEdit.setOnClickListener { navigateSafe(R.id.action_championship_to_join) }

        collectWhileStarted(viewModel.state) { s ->
            if (s.loading) return@collectWhileStarted
            val champ = s.championship
            binding.emptyState.isVisible = champ == null
            binding.content.isVisible = champ != null
            if (champ == null) return@collectWhileStarted
            bindSeason(champ)
            adapter.submitList(s.standings.map {
                RankRow(it.position, it.driver, getString(R.string.wins_value, it.wins),
                    getString(R.string.points_value, it.points), it.isPlayer)
            })
            val me = s.standings.firstOrNull { it.isPlayer }
            binding.tvFinished.isVisible = champ.isFinished
            if (me != null) binding.tvFinished.text = getString(R.string.season_finished, me.position)
        }
    }

    private fun bindSeason(champ: Championship) {
        val difficulty = getString(if (champ.difficulty == Difficulty.PRO) R.string.difficulty_pro else R.string.difficulty_amateur)
        binding.tvSeason.text = getString(R.string.championship_season, champ.season, difficulty)
        binding.tvAlias.text = champ.alias
        val roundNumber = (champ.completedRounds + 1).coerceAtMost(champ.rounds.size)
        binding.tvRound.text = getString(R.string.championship_round, roundNumber, champ.rounds.size)
        binding.roundProgress.max = champ.rounds.size
        binding.roundProgress.setProgressCompat(champ.completedRounds, true)

        // Chips de rondas: completadas, actual y pendientes
        binding.roundsRow.removeAllViews()
        champ.rounds.forEachIndexed { i, track ->
            val chip = layoutInflater.inflate(R.layout.view_round_chip, binding.roundsRow, false) as TextView
            chip.text = (i + 1).toString()
            when {
                i < champ.completedRounds -> chip.setBackgroundResource(R.drawable.bg_rank_1)
                i == champ.completedRounds -> chip.setBackgroundResource(TrackStyle.of(track.theme).cardBackground)
                else -> chip.setBackgroundResource(R.drawable.bg_rank)
            }
            binding.roundsRow.addView(chip)
        }

        val next = champ.nextRound
        binding.tvNext.isVisible = next != null
        if (next != null) {
            binding.tvNext.text = getString(R.string.championship_next, next.name)
            binding.btnRun.text = getString(R.string.run_round, champ.completedRounds + 1)
            binding.btnRun.setOnClickListener {
                navigateSafe(R.id.action_championship_to_race,
                    bundleOf("trackId" to next.id, "mode" to RaceMode.CHAMPIONSHIP.name))
            }
        } else {
            binding.btnRun.setText(R.string.new_season)
            binding.btnRun.setOnClickListener { viewModel.newSeason() }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
