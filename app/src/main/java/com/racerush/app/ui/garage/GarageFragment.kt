package com.racerush.app.ui.garage

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.racerush.app.R
import com.racerush.app.databinding.FragmentGarageBinding
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.bounceClick
import com.racerush.app.ui.common.collectWhileStarted
import com.racerush.app.ui.common.popIn

class GarageFragment : Fragment() {

    private var _binding: FragmentGarageBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { GarageViewModel(it.users, it.catalog, it.buyCar) }
    private var lastCarId = -1

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentGarageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.header.tvTitle.setText(R.string.garage_title)
        binding.header.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnPrev.bounceClick { viewModel.previous() }
        binding.btnNext.bounceClick { viewModel.next() }
        binding.btnAction.bounceClick { viewModel.primaryAction() }

        collectWhileStarted(viewModel.state) { s ->
            val car = s.car ?: return@collectWhileStarted
            if (car.id != lastCarId) {
                lastCarId = car.id
                binding.preview.popIn()
                binding.statSpeed.setProgressCompat(car.speed, true)
                binding.statGrip.setProgressCompat(car.grip, true)
                binding.statBoost.setProgressCompat(car.boost, true)
            }
            binding.preview.setCar(car.colorArgb, isLocked = !s.owned)
            binding.tvCarName.text = car.name
            binding.tvCarName.setTextColor(car.colorArgb)
            binding.tvIndex.text = getString(R.string.progress_value, s.index + 1, s.total)
            binding.tvTopSpeed.text = getString(R.string.car_top_speed, car.maxSpeedKmh.toInt())
            binding.tvRating.text = getString(R.string.car_rating, car.rating)
            binding.tvSpeed.text = car.speed.toString()
            binding.tvGrip.text = car.grip.toString()
            binding.tvBoost.text = car.boost.toString()
            binding.tvCoins.text = s.coins.toString()
            binding.lockBadge.isVisible = !s.owned
            val tint = ColorStateList.valueOf(car.colorArgb)
            listOf(binding.statSpeed, binding.statGrip, binding.statBoost).forEach { it.setIndicatorColor(car.colorArgb) }
            binding.btnAction.isEnabled = !s.selected
            binding.btnAction.text = when {
                s.selected -> getString(R.string.selected_car)
                s.owned -> getString(R.string.select_car)
                else -> getString(R.string.buy_car, car.price)
            }
            binding.btnAction.setIconResource(if (s.owned) R.drawable.ic_check else R.drawable.ic_coin)
            binding.carGlow.backgroundTintList = tint
        }

        collectWhileStarted(viewModel.eventFlow) { e ->
            val msg = when (e) {
                is GarageEvent.Bought -> getString(R.string.car_bought, e.carName)
                is GarageEvent.MissingCoins -> getString(R.string.not_enough_coins, e.amount)
            }
            Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
