package id.jejakgempa.core.di

import id.jejakgempa.core.data.OfflineQuakeRepository
import id.jejakgempa.core.data.local.DatabaseKey
import id.jejakgempa.core.data.local.EncryptedStore
import id.jejakgempa.core.data.local.LegacyMigration
import id.jejakgempa.core.data.local.QuakeStore
import id.jejakgempa.core.data.remote.BmkgApi
import id.jejakgempa.core.data.remote.BmkgTransport
import id.jejakgempa.core.domain.BrowseQuakes
import id.jejakgempa.core.domain.ObserveQuake
import id.jejakgempa.core.domain.QuakeRepository
import id.jejakgempa.core.domain.RefreshQuakes
import id.jejakgempa.core.domain.SetFavorite
import id.jejakgempa.core.domain.StorageRecovery
import java.time.Clock
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

val coreModule = module {
    single { Clock.systemUTC() }
    single { Dispatchers.IO }
    single { BmkgTransport.client() }
    single {
        Retrofit.Builder()
            .baseUrl(BmkgTransport.BASE_URL)
            .client(get())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BmkgApi::class.java)
    }
    single { DatabaseKey(androidContext()) }
    single { LegacyMigration(androidContext()) }
    single { EncryptedStore(androidContext(), get(), get(), get()) }
    single<QuakeStore> { get<EncryptedStore>() }
    single<StorageRecovery> { get<EncryptedStore>() }
    single<QuakeRepository> { OfflineQuakeRepository(get(), get(), get(), get()) }
    factory { BrowseQuakes(get()) }
    factory { ObserveQuake(get()) }
    factory { SetFavorite(get()) }
    factory { RefreshQuakes(get()) }
}
