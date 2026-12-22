package id.jejakgempa

import android.app.Application
import id.jejakgempa.core.di.coreModule
import id.jejakgempa.core.domain.CollectionType
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

class JejakApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@JejakApp)
            modules(coreModule, presentationModule)
        }
    }
}

private val presentationModule = module {
    viewModel { (type: CollectionType) -> FeedViewModel(type, get(), get(), get()) }
    viewModel { StorageViewModel(get()) }
    viewModel { DetailViewModel(get(), get(), get()) }
}
