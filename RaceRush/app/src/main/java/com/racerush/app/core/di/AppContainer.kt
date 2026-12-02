package com.racerush.app.core.di

import android.content.Context
import com.racerush.app.BuildConfig
import com.racerush.app.core.notifications.SystemNotifier
import com.racerush.app.data.catalog.StaticGameCatalog
import com.racerush.app.data.local.db.RaceRushDatabase
import com.racerush.app.data.local.prefs.PreferencesDataSource
import com.racerush.app.data.remote.LeaderboardApi
import com.racerush.app.data.repository.ChampionshipRepositoryImpl
import com.racerush.app.data.repository.LeaderboardRepositoryImpl
import com.racerush.app.data.repository.NotificationRepositoryImpl
import com.racerush.app.data.repository.RaceResultRepositoryImpl
import com.racerush.app.data.repository.SettingsRepositoryImpl
import com.racerush.app.data.repository.UserRepositoryImpl
import com.racerush.app.domain.repository.ChampionshipRepository
import com.racerush.app.domain.repository.GameCatalogRepository
import com.racerush.app.domain.repository.LeaderboardRepository
import com.racerush.app.domain.repository.NotificationRepository
import com.racerush.app.domain.repository.RaceResultRepository
import com.racerush.app.domain.repository.SettingsRepository
import com.racerush.app.domain.repository.UserRepository
import com.racerush.app.domain.usecase.BuyCarUseCase
import com.racerush.app.domain.usecase.FinishRaceUseCase
import com.racerush.app.domain.usecase.JoinChampionshipUseCase
import com.racerush.app.domain.usecase.LoginUseCase
import com.racerush.app.domain.usecase.RaceSummary
import com.racerush.app.domain.usecase.RegisterUseCase

/**
 * Inyección de dependencias manual: crea una sola vez la base de datos, los repositorios
 * y los casos de uso, y los entrega a los ViewModels mediante sus factories.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val database = RaceRushDatabase.create(appContext)
    private val preferences = PreferencesDataSource(appContext)
    private val notifier = SystemNotifier(appContext)

    val catalog: GameCatalogRepository = StaticGameCatalog()
    val users: UserRepository = UserRepositoryImpl(database.userDao(), preferences)
    val results: RaceResultRepository = RaceResultRepositoryImpl(database.raceResultDao())
    val championships: ChampionshipRepository = ChampionshipRepositoryImpl(database.championshipDao(), catalog)
    val notifications: NotificationRepository = NotificationRepositoryImpl(database.notificationDao()) { notifier.show(it) }
    val settings: SettingsRepository = SettingsRepositoryImpl(preferences)
    val leaderboard: LeaderboardRepository = LeaderboardRepositoryImpl(
        LeaderboardApi(BuildConfig.FIRESTORE_PROJECT_ID, BuildConfig.FIRESTORE_API_KEY),
        database.raceResultDao(),
        catalog
    )

    val login get() = LoginUseCase(users)
    val register get() = RegisterUseCase(users)
    val buyCar get() = BuyCarUseCase(users, catalog, notifications)
    val joinChampionship get() = JoinChampionshipUseCase(users, championships, notifications)
    val finishRace get() = FinishRaceUseCase(users, results, championships, notifications, leaderboard, catalog)

    /** Resumen de la última carrera, para la pantalla de resultados. */
    @Volatile
    var lastRaceSummary: RaceSummary? = null
}
