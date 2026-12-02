package com.racerush.app.ui.championship

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.racerush.app.R
import com.racerush.app.databinding.FragmentJoinChampionshipBinding
import com.racerush.app.domain.model.Difficulty
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.collectWhileStarted
import com.racerush.app.ui.common.errorText

/** Formulario 2: inscripción con alias, dificultad y aceptación del reglamento. */
class JoinChampionshipFragment : Fragment() {

    private var _binding: FragmentJoinChampionshipBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { JoinChampionshipViewModel(it.users, it.joinChampionship) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentJoinChampionshipBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.header.tvTitle.setText(R.string.join_title)
        binding.header.btnBack.setOnClickListener { findNavController().navigateUp() }

        binding.btnConfirm.setOnClickListener {
            val difficulty = if (binding.toggleDifficulty.checkedButtonId == R.id.btnPro) Difficulty.PRO else Difficulty.AMATEUR
            viewModel.submit(binding.etAlias.text?.toString().orEmpty(), difficulty, binding.cbRules.isChecked)
        }

        collectWhileStarted(viewModel.state) { s ->
            if (binding.etAlias.text.isNullOrEmpty() && s.suggestedAlias.isNotEmpty()) binding.etAlias.setText(s.suggestedAlias)
            binding.tilAlias.error = errorText(s.errors.alias)
            binding.tvRulesError.isVisible = s.errors.rulesNotAccepted
            if (s.done) {
                Toast.makeText(requireContext(), R.string.join_success, Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
