package com.racerush.app.ui.results

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.racerush.app.R
import com.racerush.app.databinding.FragmentResultBinding
import com.racerush.app.domain.model.RaceMode
import com.racerush.app.domain.repository.ChampionshipRepository
import com.racerush.app.domain.repository.GameCatalogRepository
import com.racerush.app.domain.repository.UserRepository
import com.racerush.app.domain.usecase.GameRules
import com.racerush.app.domain.usecase.RaceSummary
import com.racerush.app.core.notifications.AchievementTexts
import com.racerush.app.ui.common.RankAdapter
import com.racerush.app.ui.common.RankRow
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.collectWhileStarted
import com.racerush.app.ui.common.countUp
import com.racerush.app.ui.common.navigateSafe
import com.racerush.app.ui.common.popIn
import com.racerush.app.ui.common.slideUpIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Carga la siguiente ronda del campeonato (si aplica) para el botón "Siguiente ronda". */
class ResultViewModel(
    val summary: RaceSummary?,
    users: UserRepository,
    championships: ChampionshipRepository,
    val catalog: GameCatalogRepository
) : ViewModel() {
    private val _nextRoundTrackId = MutableStateFlow<Int?>(null)
    val nextRoundTrackId: StateFlow<Int?> = _nextRoundTrackId

    init {
        if (summary?.mode == RaceMode.CHAMPIONSHIP) viewModelScope.launch {
            val user = users.currentUser() ?: return@launch
            _nextRoundTrackId.value = championships.get(user.id)?.nextRound?.id
        }
    }
}

/** Resultados: posición, estrellas, recompensas, récord, logros y orden de llegada. */
class ResultFragment : Fragment() {

    private var _binding: FragmentResultBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { ResultViewModel(it.lastRaceSummary, it.users, it.championships, it.catalog) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val summary = viewModel.summary
        if (summary == null) {
            findNavController().popBackStack(R.id.homeFragment, false)
            return
        }
        val o = summary.outcome
        val track = viewModel.catalog.track(summary.trackId)

        binding.tvTitle.setText(
            when {
                o.position == 1 -> R.string.result_victory
                o.position <= 3 -> R.string.result_podium
                else -> R.string.result_finished
            }
        )
        binding.tvTitle.setTextColor(if (o.position == 1) 0xFFFFC20E.toInt() else 0xFFFFFFFF.toInt())
        binding.tvSummary.text = getString(R.string.result_summary, o.position, track.name)
        binding.tvTitle.popIn()

        listOf(binding.star1, binding.star2, binding.star3).forEachIndexed { i, star ->
            val earned = i < summary.rewards.stars
            star.setColorFilter(if (earned) 0xFFFFC20E.toInt() else 0x33FFFFFF)
            star.popIn(250L + i * 180L)
        }

        binding.tvPosition.text = getString(R.string.progress_value, o.position, o.totalRacers)
        binding.tvTime.text = GameRules.formatTime(o.timeMs)
        binding.tvBestLap.text = GameRules.formatTime(o.bestLapMs)
        binding.tvCoinsCollected.text = o.coinsCollected.toString()
        binding.tvCoinsEarned.countUp(summary.rewards.coins, { getString(R.string.result_coins_earned, it) })
        binding.tvXpEarned.countUp(summary.rewards.xp, { getString(R.string.result_xp_earned, it) })
        binding.statsCard.slideUpIn(300)
        binding.rewardsCard.slideUpIn(420)

        binding.tvRecord.isVisible = summary.newRecord
        if (summary.newRecord) binding.tvRecord.popIn(700)
        binding.tvPreviousRecord.isVisible = summary.newRecord && summary.previousBestMs != null
        summary.previousBestMs?.let { binding.tvPreviousRecord.text = getString(R.string.result_previous_record, GameRules.formatTime(it)) }

        binding.tvLevelUp.isVisible = summary.levelAfter > summary.levelBefore
        binding.tvLevelUp.text = getString(R.string.result_level_up, summary.levelAfter)

        binding.tvAchievements.isVisible = summary.newAchievements.isNotEmpty()
        binding.tvAchievements.text = getString(R.string.result_achievements,
            summary.newAchievements.joinToString { getString(AchievementTexts.title(it)) })

        val isChampionship = summary.mode == RaceMode.CHAMPIONSHIP
        val me = summary.standings.firstOrNull { it.isPlayer }
        binding.tvChampionship.isVisible = isChampionship && me != null
        if (me != null) {
            binding.tvChampionship.text = if (summary.championshipFinished)
                getString(R.string.result_championship_done, me.position)
            else getString(R.string.result_championship, me.position, me.points)
        }

        // Orden de llegada
        val adapter = RankAdapter()
        binding.rvOrder.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOrder.adapter = adapter
        val playerName = o.finishingOrder.getOrNull(o.position - 1)
        adapter.submitList(o.finishingOrder.mapIndexed { i, name ->
            val pts = if (isChampionship) getString(R.string.points_value, GameRules.pointsFor(i + 1)) else ""
            RankRow(i + 1, name, "", pts, name == playerName)
        })

        // Botones
        binding.btnViewChampionship.isVisible = isChampionship
        binding.btnPrimary.setText(R.string.race_again)
        binding.btnPrimary.setOnClickListener {
            navigateSafe(R.id.action_result_to_race, bundleOf("trackId" to summary.trackId, "mode" to RaceMode.QUICK.name))
        }
        collectWhileStarted(viewModel.nextRoundTrackId) { next ->
            if (isChampionship && next != null) {
                binding.btnPrimary.setText(R.string.next_round)
                binding.btnPrimary.setOnClickListener {
                    navigateSafe(R.id.action_result_to_race, bundleOf("trackId" to next, "mode" to RaceMode.CHAMPIONSHIP.name))
                }
            }
        }
        binding.btnViewChampionship.setOnClickListener { navigateSafe(R.id.action_result_to_championship) }
        binding.btnMenu.setOnClickListener { findNavController().popBackStack(R.id.homeFragment, false) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
