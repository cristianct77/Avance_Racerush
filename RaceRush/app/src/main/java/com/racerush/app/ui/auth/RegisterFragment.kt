package com.racerush.app.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.racerush.app.R
import com.racerush.app.databinding.FragmentRegisterBinding
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.collectWhileStarted
import com.racerush.app.ui.common.errorText
import com.racerush.app.ui.common.navigateSafe
import com.racerush.app.ui.common.slideUpIn

class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { AuthViewModel(it.login, it.register) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.formCard.slideUpIn(100)
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnGoLogin.setOnClickListener { findNavController().navigateUp() }
        binding.btnRegister.setOnClickListener {
            viewModel.register(
                binding.etName.text?.toString().orEmpty(),
                binding.etEmail.text?.toString().orEmpty(),
                binding.etPassword.text?.toString().orEmpty(),
                binding.etConfirm.text?.toString().orEmpty()
            )
        }

        collectWhileStarted(viewModel.state) { s ->
            binding.progress.isVisible = s.loading
            binding.btnRegister.isEnabled = !s.loading
            binding.tilName.error = errorText(s.errors.name)
            binding.tilEmail.error = errorText(s.errors.email)
                ?: if (s.emailTaken) getString(R.string.error_email_taken) else null
            binding.tilPassword.error = errorText(s.errors.password)
            binding.tilConfirm.error = errorText(s.errors.confirm)
            if (s.success) {
                viewModel.onNavigated()
                navigateSafe(R.id.action_register_to_home)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
