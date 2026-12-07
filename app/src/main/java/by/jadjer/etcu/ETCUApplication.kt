package by.jadjer.etcu

import android.app.Application
import by.jadjer.etcu.di.AppContainer

class ETCUApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        container.startMonitoring()
    }
}
