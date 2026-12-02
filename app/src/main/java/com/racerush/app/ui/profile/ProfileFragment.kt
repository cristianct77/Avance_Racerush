package com.racerush.app.ui.profile

import android.os.Bundle
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.racerush.app.R
import com.racerush.app.core.notifications.AchievementTexts
import com.racerush.app.databinding.FragmentProfileBinding
import com.racerush.app.databinding.ItemAchievementBinding
import com.racerush.app.domain.model.AchievementProgress
import com.racerush.app.domain.model.PlayerLevel
import com.racerush.app.domain.model.PlayerProfile
import com.racerush.app.domain.model.RaceMode
import com.racerush.app.domain.model.RaceResult
import com.racerush.app.domain.repository.GameCatalogRepository
import com.racerush.app.domain.repository.RaceResultRepository
import com.racerush.app.domain.repository.UserRepository
import com.racerush.app.domain.usecase.GameRules
import com.racerush.app.ui.common.RankAdapter
import com.racerush.app.ui.common.RankRow
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.collectWhileStarted
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ProfileUiState(
    val profile: PlayerProfile? = null,
    val achievements: List<AchievementProgress> = emptyList(),
    val history: List<RaceResult> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    users: UserRepository,
    results: RaceResultRepository,
    val catalog: GameCatalogRepository
) : ViewModel() {
    val state: StateFlow<ProfileUiState> = users.observeCurrentUser().flatMapLatest { user ->
        if (user == null) flowOf(ProfileUiState())
        else results.observeHistory(user.id).map { history ->
            ProfileUiState(user, GameRules.achievements(user), history.take(15))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())
}

/** Perfil: nivel, estadísticas, logros e historial de carreras. */
class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { ProfileViewModel(it.users, it.results, it.catalog) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.header.tvTitle.setText(R.string.profile_title)
        binding.header.btnBack.setOnClickListener { findNavController().navigateUp() }

        val achievementsAdapter = AchievementsAdapter()
        binding.rvAchievements.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvAchievements.adapter = achievementsAdapter
        val historyAdapter = RankAdapter()
        binding.rvHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistory.adapter = historyAdapter

        collectWhileStarted(viewModel.state) { s ->
            val p = s.profile ?: return@collectWhileStarted
            binding.tvAvatar.text = p.name.take(1).uppercase()
            binding.tvName.text = p.name
            binding.tvEmail.text = p.email
            binding.tvLevel.text = getString(R.string.level_value, p.level)
            binding.xpBar.max = PlayerLevel.XP_PER_LEVEL
            binding.xpBar.setProgressCompat(PlayerLevel.progressInLevel(p.xp), true)
            binding.tvXp.text = getString(R.string.xp_progress, PlayerLevel.progressInLevel(p.xp), PlayerLevel.XP_PER_LEVEL)
            binding.statRaces.text = p.racesPlayed.toString()
            binding.statWins.text = p.wins.toString()
            binding.statPodiums.text = p.podiums.toString()
            binding.statTitles.text = p.championshipsWon.toString()
            binding.tvCoinsEarned.text = getString(R.string.history_item, getString(R.string.stat_coins_earned), p.totalCoinsEarned.toString())
            binding.tvAchievementsCount.text = getString(R.string.progress_value, s.achievements.count { it.unlocked }, s.achievements.size)
            achievementsAdapter.submitList(s.achievements)

            binding.tvHistoryEmpty.isVisible = s.history.isEmpty()
            historyAdapter.submitList(s.history.map { r ->
                val track = viewModel.catalog.track(r.trackId).name
                val mode = getString(if (r.mode == RaceMode.CHAMPIONSHIP) R.string.mode_championship else R.string.mode_quick)
                val ago = DateUtils.getRelativeTimeSpanString(r.timestamp, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
                RankRow(r.position, track, getString(R.string.history_item, mode, ago), GameRules.formatTime(r.timeMs), r.position == 1)
            })
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class AchievementsAdapter : ListAdapter<AchievementProgress, AchievementsAdapter.VH>(DIFF) {
    class VH(val b: ItemAchievementBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemAchievementBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val a = getItem(position)
        val ctx = holder.itemView.context
        with(holder.b) {
            tvTitle.setText(AchievementTexts.title(a.achievement))
            tvDesc.setText(AchievementTexts.description(a.achievement))
            progress.max = a.achievement.target
            progress.progress = a.progress
            tvProgress.text = ctx.getString(R.string.progress_value, a.progress, a.achievement.target)
            ivIcon.setImageResource(if (a.unlocked) R.drawable.ic_trophy else R.drawable.ic_lock)
            ivIcon.setColorFilter(if (a.unlocked) 0xFFFFC20E.toInt() else 0xFF6C6C85.toInt())
            root.alpha = if (a.unlocked) 1f else 0.7f
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<AchievementProgress>() {
            override fun areItemsTheSame(a: AchievementProgress, b: AchievementProgress) = a.achievement == b.achievement
            override fun areContentsTheSame(a: AchievementProgress, b: AchievementProgress) = a == b
        }
    }
}
