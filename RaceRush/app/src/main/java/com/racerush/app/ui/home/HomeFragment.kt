package com.racerush.app.ui.home

import android.Manifest
import android.animation.ObjectAnimator
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.racerush.app.MainActivity
import com.racerush.app.R
import com.racerush.app.databinding.FragmentHomeBinding
import com.racerush.app.databinding.ViewHomeTileBinding
import com.racerush.app.domain.model.PlayerLevel
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.bounceClick
import com.racerush.app.ui.common.collectWhileStarted
import com.racerush.app.ui.common.navigateSafe
import com.racerush.app.ui.common.slideUpIn
import com.racerush.app.ui.common.startPulse

/** Menú principal del juego. */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { HomeViewModel(it.users, it.notifications, it.championships, it.catalog) }
    private var pulse: ObjectAnimator? = null

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(requireContext(), R.string.notif_permission_denied, Toast.LENGTH_LONG).show()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setupTile(binding.tileChampionship, R.drawable.bg_tile_gold, R.drawable.ic_trophy, R.string.tile_championship)
        setupTile(binding.tileGarage, R.drawable.bg_tile_red, R.drawable.ic_car, R.string.tile_garage)
        setupTile(binding.tileLeaderboard, R.drawable.bg_tile_cyan, R.drawable.ic_leaderboard, R.string.tile_leaderboard)
        setupTile(binding.tileProfile, R.drawable.bg_tile_purple, R.drawable.ic_person, R.string.tile_profile)
        binding.tileLeaderboard.tvSubtitle.setText(R.string.tile_leaderboard_sub)
        binding.tileProfile.tvSubtitle.setText(R.string.tile_profile_sub)

        listOf(binding.heroCard, binding.rowTop, binding.rowBottom, binding.rowExtra)
            .forEachIndexed { i, v -> v.slideUpIn(80L * i) }

        binding.btnPlay.bounceClick { navigateSafe(R.id.action_home_to_track) }
        binding.tileChampionship.root.bounceClick { navigateSafe(R.id.action_home_to_championship) }
        binding.tileGarage.root.bounceClick { navigateSafe(R.id.action_home_to_garage) }
        binding.tileLeaderboard.root.bounceClick { navigateSafe(R.id.action_home_to_leaderboard) }
        binding.tileProfile.root.bounceClick { navigateSafe(R.id.action_home_to_profile) }
        binding.btnSettings.setOnClickListener { navigateSafe(R.id.action_home_to_settings) }
        binding.btnHowTo.setOnClickListener { navigateSafe(R.id.action_home_to_onboarding, bundleOf("fromMenu" to true)) }
        binding.btnNotifications.setOnClickListener { navigateSafe(R.id.action_home_to_notifications) }

        collectWhileStarted(viewModel.state) { s ->
            if (!s.loggedIn) {
                navigateSafe(R.id.action_home_to_login)
                return@collectWhileStarted
            }
            binding.tvGreeting.text = getString(R.string.home_greeting, s.name)
            binding.tvAvatar.text = s.name.take(1).uppercase()
            binding.tvLevel.text = getString(R.string.level_value, s.level)
            binding.xpBar.max = PlayerLevel.XP_PER_LEVEL
            binding.xpBar.setProgressCompat(s.xpInLevel, true)
            binding.tvCoins.text = s.coins.toString()
            binding.tvBadge.isVisible = s.unread > 0
            binding.tvBadge.text = if (s.unread > 9) "9+" else s.unread.toString()
            s.car?.let { car ->
                binding.carPreview.setCar(car.colorArgb)
                binding.tvCarName.text = car.name
                binding.tvQuick.text = getString(R.string.quick_race, car.name)
            }
            binding.tileGarage.tvSubtitle.text = getString(R.string.tile_garage_sub, s.ownedCars, s.totalCars)
            val champ = s.championship
            binding.tileChampionship.tvSubtitle.text = when {
                champ == null -> getString(R.string.tile_championship_join)
                champ.isFinished -> getString(R.string.tile_championship_done)
                else -> getString(R.string.tile_championship_round, champ.completedRounds + 1, champ.rounds.size)
            }
        }

        askNotificationPermission()
        if ((activity as? MainActivity)?.consumeOpenNotifications() == true) {
            navigateSafe(R.id.action_home_to_notifications)
        }
    }

    private fun setupTile(tile: ViewHomeTileBinding, background: Int, icon: Int, title: Int) {
        tile.root.setBackgroundResource(background)
        tile.ivIcon.setImageResource(icon)
        tile.tvTitle.setText(title)
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || permissionAsked) return
        val granted = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            permissionAsked = true
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onStart() {
        super.onStart()
        pulse = binding.btnPlay.startPulse()
    }

    override fun onStop() {
        super.onStop()
        pulse?.cancel()
        pulse = null
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        /** Se pide el permiso una sola vez por ejecución de la app. */
        var permissionAsked = false
    }
}
