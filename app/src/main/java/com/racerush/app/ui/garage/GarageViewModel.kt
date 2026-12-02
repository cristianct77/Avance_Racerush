package com.racerush.app.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.racerush.app.domain.model.Car
import com.racerush.app.domain.repository.GameCatalogRepository
import com.racerush.app.domain.repository.UserRepository
import com.racerush.app.domain.usecase.BuyCarUseCase
import com.racerush.app.domain.usecase.PurchaseResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GarageUiState(
    val car: Car? = null,
    val index: Int = 0,
    val total: Int = 0,
    val owned: Boolean = false,
    val selected: Boolean = false,
    val coins: Int = 0
)

sealed interface GarageEvent {
    data class Bought(val carName: String) : GarageEvent
    data class MissingCoins(val amount: Int) : GarageEvent
}

/** Garaje: recorrer autos, seleccionar los comprados y comprar nuevos con monedas. */
class GarageViewModel(
    private val users: UserRepository,
    catalog: GameCatalogRepository,
    private val buyCar: BuyCarUseCase
) : ViewModel() {

    private val cars = catalog.cars()
    private val index = MutableStateFlow(-1)
    private val events = Channel<GarageEvent>(Channel.BUFFERED)
    val eventFlow = events.receiveAsFlow()

    val state: StateFlow<GarageUiState> = combine(users.observeCurrentUser().filterNotNull(), index) { user, i ->
        val idx = if (i < 0) cars.indexOfFirst { it.id == user.selectedCarId }.coerceAtLeast(0) else i
        val car = cars[idx]
        GarageUiState(car, idx, cars.size, car.id in user.ownedCarIds, car.id == user.selectedCarId, user.coins)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GarageUiState())

    fun next() = move(1)
    fun previous() = move(-1)

    private fun move(step: Int) {
        val current = state.value.index
        index.value = (current + step + cars.size) % cars.size
    }

    /** Selecciona el auto si ya es del jugador o intenta comprarlo. */
    fun primaryAction() {
        val s = state.value
        val car = s.car ?: return
        viewModelScope.launch {
            if (s.owned) {
                val user = users.observeCurrentUser().filterNotNull().first()
                users.update(user.copy(selectedCarId = car.id))
            } else {
                when (buyCar(car.id)) {
                    PurchaseResult.Success -> events.send(GarageEvent.Bought(car.name))
                    PurchaseResult.NotEnoughCoins -> events.send(GarageEvent.MissingCoins(car.price - s.coins))
                    PurchaseResult.AlreadyOwned -> Unit
                }
            }
        }
    }
}
