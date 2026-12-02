package com.racerush.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.racerush.app.domain.model.Car
import com.racerush.app.domain.model.Championship
import com.racerush.app.domain.model.PlayerLevel
import com.racerush.app.domain.repository.ChampionshipRepository
import com.racerush.app.domain.repository.GameCatalogRepository
import com.racerush.app.domain.repository.NotificationRepository
import com.racerush.app.domain.repository.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val loggedIn: Boolean = true,
    val name: String = "",
    val level: Int = 1,
    val xpInLevel: Int = 0,
    val coins: Int = 0,
    val car: Car? = null,
    val ownedCars: Int = 1,
    val totalCars: Int = 1,
    val unread: Int = 0,
    val championship: Championship? = null
)

/** Estado del menú principal: perfil, auto elegido, notificaciones sin leer y campeonato. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    users: UserRepository,
    notifications: NotificationRepository,
    championships: ChampionshipRepository,
    catalog: GameCatalogRepository
) : ViewModel() {

    val state: StateFlow<HomeUiState> = users.observeCurrentUser().flatMapLatest { user ->
        if (user == null) flowOf(HomeUiState(loggedIn = false))
        else combine(notifications.observeUnreadCount(user.id), championships.observe(user.id)) { unread, champ ->
            HomeUiState(
                name = user.name,
                level = user.level,
                xpInLevel = PlayerLevel.progressInLevel(user.xp),
                coins = user.coins,
                car = catalog.car(user.selectedCarId),
                ownedCars = user.ownedCarIds.size,
                totalCars = catalog.cars().size,
                unread = unread,
                championship = champ
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
