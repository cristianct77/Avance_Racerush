package com.racerush.app.ui.track

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.racerush.app.R
import com.racerush.app.databinding.FragmentTrackSelectBinding
import com.racerush.app.domain.model.RaceMode
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.bounceClick
import com.racerush.app.ui.common.collectWhileStarted
import com.racerush.app.ui.common.navigateSafe

class TrackSelectFragment : Fragment() {

    private var _binding: FragmentTrackSelectBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { TrackSelectViewModel(it.users, it.results, it.catalog) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentTrackSelectBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.header.tvTitle.setText(R.string.track_title)
        binding.header.btnBack.setOnClickListener { findNavController().navigateUp() }

        val adapter = TrackAdapter { viewModel.select(it) }
        binding.rvTracks.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTracks.adapter = adapter

        collectWhileStarted(viewModel.state) { s ->
            adapter.selectedId = s.selectedId
            adapter.submitList(s.items)
        }

        binding.btnStart.bounceClick {
            navigateSafe(R.id.action_track_to_race,
                bundleOf("trackId" to viewModel.state.value.selectedId, "mode" to RaceMode.QUICK.name))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
