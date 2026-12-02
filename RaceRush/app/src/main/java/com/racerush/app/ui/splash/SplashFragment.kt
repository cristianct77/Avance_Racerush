package com.racerush.app.ui.splash

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.racerush.app.R
import com.racerush.app.databinding.FragmentSplashBinding
import com.racerush.app.domain.repository.SettingsRepository
import com.racerush.app.domain.repository.UserRepository
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.collectWhileStarted
import com.racerush.app.ui.common.navigateSafe
import com.racerush.app.ui.common.popIn
import com.racerush.app.ui.common.slideUpIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class StartDestination { ONBOARDING, LOGIN, HOME }

/** Decide a dónde ir al abrir la app: tutorial (primera vez), login o inicio (sesión guardada). */
class SplashViewModel(users: UserRepository, settings: SettingsRepository) : ViewModel() {
    private val _destination = MutableStateFlow<StartDestination?>(null)
    val destination: StateFlow<StartDestination?> = _destination

    init {
        viewModelScope.launch {
            delay(1400)
            _destination.value = when {
                !settings.settings.first().tutorialSeen -> StartDestination.ONBOARDING
                users.currentUser() != null -> StartDestination.HOME
                else -> StartDestination.LOGIN
            }
        }
    }
}

class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { SplashViewModel(it.users, it.settings) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.preview.popIn()
        binding.tvTitle.slideUpIn(200)
        binding.tvTagline.slideUpIn(400)

        collectWhileStarted(viewModel.destination) { dest ->
            when (dest) {
                StartDestination.ONBOARDING -> navigateSafe(R.id.action_splash_to_onboarding)
                StartDestination.LOGIN -> navigateSafe(R.id.action_splash_to_login)
                StartDestination.HOME -> navigateSafe(R.id.action_splash_to_home)
                null -> Unit
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
