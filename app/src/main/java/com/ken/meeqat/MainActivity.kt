package com.ken.meeqat

import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.Display
import android.view.KeyEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ken.meeqat.ui.MeeqatApp
import com.ken.meeqat.ui.theme.MeeqatTheme

class MainActivity : ComponentActivity() {

    private var hideStatusBarActive: Boolean = false

    private val appContainer: AppContainer
        get() = (application as MeeqatApplication).container

    private val mainViewModel: MainViewModel by viewModels {
        val c = appContainer
        viewModelFactory {
            initializer {
                MainViewModel(
                    context = applicationContext,
                    preferencesRepository = c.preferencesRepository,
                    locationRepository = c.locationRepository,
                    prayerRepository = c.prayerRepository,
                    hijriCalendarService = c.hijriCalendarService,
                    hijriSyncManager = c.hijriSyncManager,
                    alarmScheduler = c.alarmScheduler,
                    inAppBannerCoordinator = c.inAppBannerCoordinator,
                    timeProvider = c.timeProvider
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        requestHighestRefreshRate()
        val container = appContainer
        // Touch ViewModel early so Eagerly DataStore flow begins loading immediately
        val initialLoaded = mainViewModel.loadedPreferences.value
        val contentRoot: View = findViewById(android.R.id.content)
        if (initialLoaded == null) {
            val gateStart = SystemClock.elapsedRealtime()
            contentRoot.viewTreeObserver.addOnPreDrawListener(
                object : ViewTreeObserver.OnPreDrawListener {
                    override fun onPreDraw(): Boolean {
                        val ready = mainViewModel.loadedPreferences.value != null
                        val timedOut = SystemClock.elapsedRealtime() - gateStart > 600L
                        return if (ready || timedOut) {
                            contentRoot.viewTreeObserver.removeOnPreDrawListener(this)
                            true
                        } else {
                            false
                        }
                    }
                }
            )
        }
        setContent {
            val loadedPrefs by mainViewModel.loadedPreferences.collectAsStateWithLifecycle()
            val prefs = loadedPrefs ?: return@setContent
            LaunchedEffect(prefs.hideStatusBar) {
                hideStatusBarActive = prefs.hideStatusBar
                applyStatusBarVisibility(prefs.hideStatusBar)
            }
            MeeqatTheme(
                themeOption = prefs.themeOption,
                interfaceScale = prefs.interfaceScale,
                boldTextEnabled = prefs.boldTextEnabled,
                fontOption = prefs.fontOption,
                language = prefs.language
            ) {
                MeeqatApp(
                    container = container,
                    mainViewModel = mainViewModel,
                    prefs = prefs
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyStatusBarVisibility(hideStatusBarActive)
            // A fold, resolution change or external display can change the available modes.
            requestHighestRefreshRate()
        }
    }

    /**
     * Asks for the display's fastest refresh rate (90/120/144 Hz) at the current resolution.
     * Many phones run apps at 60 Hz unless the window asks for more. The system can still
     * lower it for battery saver or thermal limits.
     */
    private fun requestHighestRefreshRate() {
        val activeDisplay: Display = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
        }.getOrNull() ?: return
        val current = activeDisplay.mode
        val fastest = activeDisplay.supportedModes
            .filter {
                it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: return
        val attributes = window.attributes
        if (attributes.preferredDisplayModeId != fastest.modeId) {
            window.attributes = attributes.apply { preferredDisplayModeId = fastest.modeId }
        }
    }

    private fun applyStatusBarVisibility(hide: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hide) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    override fun onStart() {
        super.onStart()
        appContainer.inAppBannerCoordinator.setForeground(true)
    }

    override fun onStop() {
        super.onStop()
        appContainer.inAppBannerCoordinator.setForeground(false)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val bus = appContainer.tasbihVolumeBus
        val isVolumeKey = keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if (isVolumeKey && bus.isTasbihTabVisible &&
            (mainViewModel.loadedPreferences.value?.volumeButtonCounting == true)
        ) {
            if (event?.repeatCount == 0) {
                // Both Volume Up and Volume Down count forward +1 with zero backward decrement.
                bus.emitVolumeUp()
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
