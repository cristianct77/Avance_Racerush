package com.racerush.app.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import com.racerush.app.R
import com.racerush.app.databinding.FragmentLoginBinding
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.collectWhileStarted
import com.racerush.app.ui.common.errorText
import com.racerush.app.ui.common.navigateSafe
import com.racerush.app.ui.common.slideUpIn

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { AuthViewModel(it.login, it.register) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.formCard.slideUpIn(150)
        binding.btnLogin.setOnClickListener {
            viewModel.login(binding.etEmail.text?.toString().orEmpty(), binding.etPassword.text?.toString().orEmpty())
        }
        binding.btnGoRegister.setOnClickListener { navigateSafe(R.id.action_login_to_register) }

        collectWhileStarted(viewModel.state) { s ->
            binding.progress.isVisible = s.loading
            binding.btnLogin.isEnabled = !s.loading
            binding.tilEmail.error = errorText(s.errors.email)
            binding.tilPassword.error = errorText(s.errors.password)
                ?: if (s.wrongCredentials) getString(R.string.error_wrong_credentials) else null
            if (s.success) {
                viewModel.onNavigated()
                navigateSafe(R.id.action_login_to_home)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
