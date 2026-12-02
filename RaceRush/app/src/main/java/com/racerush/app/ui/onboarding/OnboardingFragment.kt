package com.racerush.app.ui.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import com.racerush.app.R
import com.racerush.app.databinding.FragmentOnboardingBinding
import com.racerush.app.databinding.ItemOnboardingPageBinding
import com.racerush.app.ui.common.appContainer
import com.racerush.app.ui.common.navigateSafe
import com.racerush.app.ui.common.popIn
import kotlinx.coroutines.launch

data class OnboardingPage(@DrawableRes val icon: Int, val color: Int, @StringRes val title: Int, @StringRes val desc: Int)

/** Tutorial "Cómo jugar" (también accesible desde el menú y los ajustes). */
class OnboardingFragment : Fragment() {

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!

    private val pages = listOf(
        OnboardingPage(R.drawable.ic_gamepad, 0xFFE10600.toInt(), R.string.onb_title_1, R.string.onb_desc_1),
        OnboardingPage(R.drawable.ic_bolt, 0xFF00E5FF.toInt(), R.string.onb_title_2, R.string.onb_desc_2),
        OnboardingPage(R.drawable.ic_coin, 0xFFFFC20E.toInt(), R.string.onb_title_3, R.string.onb_desc_3),
        OnboardingPage(R.drawable.ic_trophy, 0xFF8B5CF6.toInt(), R.string.onb_title_4, R.string.onb_desc_4)
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.pager.adapter = PagesAdapter(pages)
        TabLayoutMediator(binding.dots, binding.pager) { _, _ -> }.attach()

        binding.pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                val last = position == pages.lastIndex
                binding.btnNext.setText(if (last) R.string.onb_start else R.string.onb_next)
                binding.btnSkip.isVisible = !last
            }
        })

        binding.btnNext.setOnClickListener {
            val current = binding.pager.currentItem
            if (current < pages.lastIndex) binding.pager.currentItem = current + 1 else finish()
        }
        binding.btnSkip.setOnClickListener { finish() }
    }

    private fun finish() {
        val fromMenu = arguments?.getBoolean("fromMenu", false) ?: false
        viewLifecycleOwner.lifecycleScope.launch {
            appContainer.settings.update { it.copy(tutorialSeen = true) }
            if (fromMenu) findNavController().navigateUp() else navigateSafe(R.id.action_onboarding_to_login)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class PagesAdapter(private val pages: List<OnboardingPage>) : RecyclerView.Adapter<PagesAdapter.VH>() {
        class VH(val b: ItemOnboardingPageBinding) : RecyclerView.ViewHolder(b.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(ItemOnboardingPageBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun getItemCount() = pages.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val p = pages[position]
            holder.b.ivIcon.setImageResource(p.icon)
            holder.b.ivIcon.setColorFilter(p.color)
            holder.b.tvTitle.setText(p.title)
            holder.b.tvDesc.setText(p.desc)
            holder.b.iconHolder.popIn()
        }
    }
}
