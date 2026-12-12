package com.observer

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.WindowManager
import com.observer.core.database.ObserverDatabase
import com.observer.core.database.RoomExportService
import com.observer.core.database.RoomSessionRepository
import com.observer.core.datastore.AppLanguage
import com.observer.core.datastore.ObserverPreferences
import com.observer.core.model.DeviceProfile
import com.observer.core.model.ExportService
import com.observer.core.model.MonoClock
import com.observer.core.model.SessionRepository
import com.observer.core.timing.AndroidMonoClock
import com.observer.core.timing.FrameTimer
import com.observer.core.timing.TimingQuality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppGraph(context: Context) {
    private val appContext = context.applicationContext
    private val database = ObserverDatabase.build(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val preferences = ObserverPreferences(appContext)
    val repository: SessionRepository = RoomSessionRepository(database)
    val exportService: ExportService = RoomExportService(appContext, database)
    val clock: MonoClock = AndroidMonoClock()
    val frameTimer = FrameTimer()
    val applicationVersion: String = BuildConfig.VERSION_NAME

    @Volatile
    var participantId: String = "unknown"

    // Recomputed on each access so a language change is recorded with the next session.
    val deviceProfile: DeviceProfile
        get() = buildDeviceProfile(appContext)

    init {
        scope.launch {
            participantId = preferences.ensureParticipantId()
            // At process start no session is active, so every RUNNING record is stale.
            repository.markInterruptedOlderThan(System.currentTimeMillis())
        }
    }

    private companion object {
        fun buildDeviceProfile(context: Context): DeviceProfile {
            val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            @Suppress("DEPRECATION")
            val display = windowManager.defaultDisplay
            @Suppress("DEPRECATION")
            val refreshRate = display.refreshRate
            val metrics = context.resources.displayMetrics
            return DeviceProfile(
                manufacturer = Build.MANUFACTURER ?: "unknown",
                model = Build.MODEL ?: "unknown",
                androidApi = Build.VERSION.SDK_INT,
                refreshRateHz = refreshRate,
                // Record the app language, not the system language: the interface can differ.
                locale = com.observer.core.datastore.LanguageStore.read(context).tag,
                fontScale = context.resources.configuration.fontScale,
                screenWidthPx = metrics.widthPixels,
                screenHeightPx = metrics.heightPixels,
            )
        }
    }
}

class ObserverApplication : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
    }
}

/** Applies the selected interface language, including text direction (RTL for Persian). */
fun localizedContext(base: Context, language: AppLanguage): Context {
    val locale = java.util.Locale.forLanguageTag(language.tag)
    val configuration = Configuration(base.resources.configuration)
    configuration.setLocale(locale)
    configuration.setLayoutDirection(locale)
    return base.createConfigurationContext(configuration)
}
