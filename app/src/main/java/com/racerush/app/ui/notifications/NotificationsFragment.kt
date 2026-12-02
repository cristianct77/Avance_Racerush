package com.racerush.app.ui.notifications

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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.racerush.app.R
import com.racerush.app.core.notifications.NotificationTexts
import com.racerush.app.databinding.FragmentNotificationsBinding
import com.racerush.app.databinding.ItemNotificationBinding
import com.racerush.app.domain.model.AppNotification
import com.racerush.app.domain.model.NotificationType
import com.racerush.app.domain.repository.NotificationRepository
import com.racerush.app.domain.repository.UserRepository
import com.racerush.app.ui.common.appViewModels
import com.racerush.app.ui.common.collectWhileStarted
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModel(
    private val users: UserRepository,
    private val notifications: NotificationRepository
) : ViewModel() {

    val items: StateFlow<List<AppNotification>?> = users.observeCurrentUser().flatMapLatest { u ->
        if (u == null) flowOf(emptyList()) else notifications.observe(u.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Al abrir la pantalla se marcan como leídas. */
    fun markRead() = viewModelScope.launch { users.currentUser()?.let { notifications.markAllRead(it.id) } }

    fun clear() = viewModelScope.launch { users.currentUser()?.let { notifications.clear(it.id) } }
}

/** Historial de notificaciones dentro de la app (también se envían al sistema). */
class NotificationsFragment : Fragment() {

    private var _binding: FragmentNotificationsBinding? = null
    private val binding get() = _binding!!
    private val viewModel by appViewModels { NotificationsViewModel(it.users, it.notifications) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.header.tvTitle.setText(R.string.notifications_title)
        binding.header.btnBack.setOnClickListener { findNavController().navigateUp() }
        val clear = layoutInflater.inflate(R.layout.view_header_action, binding.header.actionSlot, false) as MaterialButton
        clear.setText(R.string.clear_all)
        clear.setOnClickListener { viewModel.clear() }
        binding.header.actionSlot.addView(clear)

        val adapter = NotificationsAdapter()
        binding.rvNotifications.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNotifications.adapter = adapter

        collectWhileStarted(viewModel.items) { list ->
            if (list == null) return@collectWhileStarted
            adapter.submitList(list)
            binding.emptyState.isVisible = list.isEmpty()
            clear.isVisible = list.isNotEmpty()
            if (list.any { !it.read }) viewModel.markRead()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class NotificationsAdapter : ListAdapter<AppNotification, NotificationsAdapter.VH>(DIFF) {

    class VH(val b: ItemNotificationBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val n = getItem(position)
        val ctx = holder.itemView.context
        with(holder.b) {
            tvTitle.text = NotificationTexts.title(ctx, n)
            tvMessage.text = NotificationTexts.body(ctx, n)
            tvTime.text = DateUtils.getRelativeTimeSpanString(n.timestamp, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
            unreadDot.isVisible = !n.read
            val (icon, color) = when (n.type) {
                NotificationType.RACE_FINISHED -> R.drawable.ic_flag to 0xFFE10600.toInt()
                NotificationType.NEW_RECORD -> R.drawable.ic_star to 0xFFFFC20E.toInt()
                NotificationType.CHAMPIONSHIP_JOINED, NotificationType.CHAMPIONSHIP_UPDATE -> R.drawable.ic_leaderboard to 0xFF00E5FF.toInt()
                NotificationType.CHAMPIONSHIP_WON -> R.drawable.ic_trophy to 0xFFFFC20E.toInt()
                NotificationType.CAR_UNLOCKED -> R.drawable.ic_car to 0xFF2EE59D.toInt()
                NotificationType.LEVEL_UP -> R.drawable.ic_bolt to 0xFF00E5FF.toInt()
                NotificationType.ACHIEVEMENT -> R.drawable.ic_trophy to 0xFF8B5CF6.toInt()
            }
            ivIcon.setImageResource(icon)
            ivIcon.setColorFilter(color)
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<AppNotification>() {
            override fun areItemsTheSame(a: AppNotification, b: AppNotification) = a.id == b.id
            override fun areContentsTheSame(a: AppNotification, b: AppNotification) = a == b
        }
    }
}
