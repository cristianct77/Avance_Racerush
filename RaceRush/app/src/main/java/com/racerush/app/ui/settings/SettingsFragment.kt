package com.racerush.app.ui.settings

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import com.racerush.app.BuildConfig
import com.racerush.app.R
import com.racerush.app.databinding.FragmentSettingsBinding
import com.racerush.app.domain.model.AppSettings
import com.racerush.app.domain.model.ControlMode
import com.racerush.app.domain.model.PlayerProfile
import com.racerush.app.domain.repository.SettingsRepository
import com.racerush.app.domain.repository.UserRepository
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.collectWhileStarted
import com.racerush.app.ui.common.navigateSafe
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(val settings: AppSettings = AppSettings(), val user: PlayerProfile? = null)

/** Ajustes persistidos con DataStore y cierre de sesión. */
class SettingsViewModel(
    private val users: UserRepository,
    private val settings: SettingsRepository
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = combine(settings.settings, users.observeCurrentUser()) { s, u ->
        SettingsUiState(s, u)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    private val logoutChannel = Channel<Unit>(Channel.BUFFERED)
    val loggedOut = logoutChannel.receiveAsFlow()

    fun update(transform: (AppSettings) -> AppSettings) = viewModelScope.launch { settings.update(transform) }

    fun logout() = viewModelScope.launch {
        users.logout()
        logoutChannel.send(Unit)
    }
}

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { SettingsViewModel(it.users, it.settings) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.header.tvTitle.setText(R.string.settings_title)
        binding.header.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.tvVersion.text = getString(R.string.settings_version, BuildConfig.VERSION_NAME)

        // Solo se guarda si el valor cambió respecto a lo persistido (evita bucles al restaurar el estado).
        binding.swSound.setOnCheckedChangeListener { _, checked ->
            if (checked != viewModel.state.value.settings.soundEnabled) viewModel.update { it.copy(soundEnabled = checked) }
        }
        binding.swVibration.setOnCheckedChangeListener { _, checked ->
            if (checked != viewModel.state.value.settings.vibrationEnabled) viewModel.update { it.copy(vibrationEnabled = checked) }
        }
        binding.toggleControls.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            val mode = if (id == R.id.btnTilt) ControlMode.TILT else ControlMode.BUTTONS
            if (mode != viewModel.state.value.settings.controlMode) viewModel.update { it.copy(controlMode = mode) }
        }
        binding.rowNotifications.setOnClickListener {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().packageName)
            runCatching { startActivity(intent) }
        }
        binding.rowHowTo.setOnClickListener { navigateSafe(R.id.action_settings_to_onboarding, bundleOf("fromMenu" to true)) }
        binding.btnLogout.setOnClickListener { viewModel.logout() }

        collectWhileStarted(viewModel.state) { s ->
            binding.swSound.isChecked = s.settings.soundEnabled
            binding.swVibration.isChecked = s.settings.vibrationEnabled
            val target = if (s.settings.controlMode == ControlMode.TILT) R.id.btnTilt else R.id.btnButtons
            if (binding.toggleControls.checkedButtonId != target) binding.toggleControls.check(target)
            binding.tvAccount.text = s.user?.let { "${it.name} · ${it.email}" }.orEmpty()
        }
        collectWhileStarted(viewModel.loggedOut) { navigateSafe(R.id.action_settings_to_login) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
