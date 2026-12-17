package com.ken.meeqat.ui

import android.Manifest
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome as OutlinedAutoAwesome
import androidx.compose.material.icons.outlined.Explore as OutlinedExplore
import androidx.compose.material.icons.outlined.Schedule as OutlinedSchedule
import androidx.compose.material.icons.outlined.WbTwilight as OutlinedWbTwilight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ken.meeqat.AppContainer
import com.ken.meeqat.MainViewModel
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.domain.model.IftarSahurMode
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.domain.model.VibrationStrength
import com.ken.meeqat.ui.calendar.PrayerCalendarScreen
import com.ken.meeqat.ui.components.AnimatedLiquidBackground
import com.ken.meeqat.ui.components.FrostedTab
import com.ken.meeqat.ui.components.FrostedTabBar
import com.ken.meeqat.ui.components.TabBarClearance
import com.ken.meeqat.ui.components.InAppGlassBannerOverlay
import com.ken.meeqat.ui.components.KeptTabPager
import com.ken.meeqat.ui.customize.CustomizeRoute
import com.ken.meeqat.ui.customize.CustomizeViewModel
import com.ken.meeqat.ui.dates.IslamicDatesRoute
import com.ken.meeqat.ui.dates.IslamicDatesViewModel
import com.ken.meeqat.ui.home.HomeRoute
import com.ken.meeqat.ui.home.HomeViewModel
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.location.LocationPickerScreen
import com.ken.meeqat.ui.masjid.MasjidNearbyRoute
import com.ken.meeqat.ui.masjid.MasjidNearbyViewModel
import com.ken.meeqat.ui.sadqa.SadqaFitrScreen
import com.ken.meeqat.ui.sadqa.ZakatScreen
import com.ken.meeqat.ui.menu.FullScreenGlassMenu
import com.ken.meeqat.ui.onboarding.OnboardingScreen
import com.ken.meeqat.ui.privacy.PrivacyPolicyScreen
import com.ken.meeqat.ui.qibla.QiblaRoute
import com.ken.meeqat.ui.qibla.QiblaViewModel
import com.ken.meeqat.ui.saum.SaumRoute
import com.ken.meeqat.ui.settings.SettingsRoute
import com.ken.meeqat.ui.settings.SettingsViewModel
import com.ken.meeqat.ui.tasbih.DuasScreen
import com.ken.meeqat.ui.tasbih.TasbihRoute
import com.ken.meeqat.ui.tasbih.TasbihViewModel
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class MeeqatScreen {
    HOME,
    SAUM,
    QIBLA,
    DHIKR,
    ISLAMIC_DATES,
    DUAS,
    MASJID_NEARBY,
    SADQA_FITR,
    ZAKAT,
    PRAYER_CALENDAR,
    PRIVACY_POLICY,
    CUSTOMIZE,
    SETTINGS
}

/** The bottom tabs: an outline icon at rest, the filled one when the tab is open. */
private enum class BottomTabItem(
    val screen: MeeqatScreen,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    TIMINGS(MeeqatScreen.HOME, Icons.Outlined.OutlinedSchedule, Icons.Rounded.Schedule),
    SAUM(MeeqatScreen.SAUM, Icons.Outlined.OutlinedWbTwilight, Icons.Rounded.WbTwilight),
    QIBLA(MeeqatScreen.QIBLA, Icons.Outlined.OutlinedExplore, Icons.Rounded.Explore),
    DHIKR(MeeqatScreen.DHIKR, Icons.Outlined.OutlinedAutoAwesome, Icons.Rounded.AutoAwesome)
}

/**
 * Home and Saum share one activity-scoped [HomeViewModel]: same factory, same default key,
 * so switching between the two tabs never reloads the schedule.
 */
@Composable
private fun rememberHomeViewModel(container: AppContainer, appContext: Context): HomeViewModel =
    viewModel(
        factory = remember(container, appContext) {
            viewModelFactory {
                initializer {
                    HomeViewModel(
                        appContext = appContext,
                        preferencesRepository = container.preferencesRepository,
                        locationRepository = container.locationRepository,
                        prayerRepository = container.prayerRepository,
                        hijriCalendarService = container.hijriCalendarService,
                        hijriSyncManager = container.hijriSyncManager,
                        alarmScheduler = container.alarmScheduler,
                        notificationHelper = container.notificationHelper,
                        timeProvider = container.timeProvider
                    )
                }
            }
        }
    )

@Composable
fun MeeqatApp(
    container: AppContainer,
    mainViewModel: MainViewModel,
    prefs: UserPreferences
) {
    val context = LocalContext.current
    val view = LocalView.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()

    val snackbarHostState = remember { SnackbarHostState() }
    var isMenuOpen by rememberSaveable { mutableStateOf(false) }
    var isLocationPickerOpen by rememberSaveable { mutableStateOf(false) }
    // Set by the Dhikr tab while its tasbih fills the screen.
    var isTasbihFullScreen by remember { mutableStateOf(false) }
    var locationPickerFocusesSearch by rememberSaveable { mutableStateOf(false) }
    var currentScreen by rememberSaveable { mutableStateOf(MeeqatScreen.HOME) }
    val activeBanner by mainViewModel.activeBanner.collectAsStateWithLifecycle()
    val isRefreshingHijri by mainViewModel.isRefreshingHijri.collectAsStateWithLifecycle()
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current

    // The Saum tab is named after the countdown that is running: Iftar by day, Sahur by night.
    // This flow wakes only at Fajr and Iftar, so it costs nothing on the other tabs.
    val homeViewModel = rememberHomeViewModel(container, appContext)
    val fastTimerMode by homeViewModel.fastTimerMode.collectAsStateWithLifecycle()

    LaunchedEffect(mainViewModel) {
        mainViewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        mainViewModel.selectAutoGps()
    }

    val navigateFromMenu: (MeeqatScreen) -> Unit = { screen ->
        currentScreen = screen
        isMenuOpen = false
    }

    val openLocationPicker: (Boolean) -> Unit = { focusSearch ->
        locationPickerFocusesSearch = focusSearch
        isLocationPickerOpen = true
    }

    BackHandler(
        // In full screen, Back first leaves full screen (handled by the Dhikr tab).
        enabled = !isMenuOpen && !isLocationPickerOpen && !isTasbihFullScreen &&
            prefs.hasCompletedOnboarding && currentScreen != MeeqatScreen.HOME
    ) {
        currentScreen = MeeqatScreen.HOME
    }

    val showBottomPills = !isMenuOpen && !isLocationPickerOpen && !isTasbihFullScreen &&
        BottomTabItem.entries.any { it.screen == currentScreen }

    val activeZoneId = remember(prefs) {
        container.locationRepository.resolveActiveLocation(prefs).zoneId
    }

    var isTabBarVisible by remember { mutableStateOf(true) }
    // Touches are sent as events, not state: a scroll's many move events must not recompose
    // the whole app. Each touch restarts the five-second auto-hide countdown.
    val touches = remember {
        MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    }

    LaunchedEffect(
        prefs.autoHideTabBar,
        showBottomPills,
        isMenuOpen,
        currentScreen
    ) {
        isTabBarVisible = true
        if (!prefs.autoHideTabBar || !showBottomPills || isMenuOpen) return@LaunchedEffect
        touches.onStart { emit(Unit) }.collectLatest {
            isTabBarVisible = true
            delay(5_000L)
            isTabBarVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(prefs.autoHideTabBar) {
                if (prefs.autoHideTabBar) {
                    awaitEachGesture {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed }) touches.tryEmit(Unit)
                            if (event.changes.all { !it.pressed }) break
                        }
                    }
                }
            }
    ) {
        AnimatedLiquidBackground(palette = palette)

        if (!prefs.hasCompletedOnboarding) {
            OnboardingScreen(
                initialMethod = prefs.calculationMethod,
                initialLocationMode = prefs.locationMode,
                initialDistrict = prefs.selectedDistrict,
                hapticsEnabled = prefs.hapticsEnabled,
                onComplete = mainViewModel::completeOnboarding
            )
        } else {
            val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            // The four tabs are built once and kept: a switch only slides finished pages on the GPU.
            KeptTabPager(
                selectedIndex = tabIndexOf(currentScreen),
                pageCount = BottomTabItem.entries.size,
                reverseDirection = isRtl,
                modifier = Modifier.fillMaxSize()
            ) { index ->
                when (BottomTabItem.entries[index]) {
                    BottomTabItem.TIMINGS -> HomeRoute(
                        viewModel = rememberHomeViewModel(container, appContext),
                        onOpenCalendarTab = {
                            AppHaptics.pulseTab(context, view, prefs.hapticsEnabled, prefs.vibrationStrength)
                            currentScreen = MeeqatScreen.ISLAMIC_DATES
                        },
                        onOpenLocationPicker = { openLocationPicker(false) }
                    )
                    BottomTabItem.SAUM -> SaumRoute(viewModel = rememberHomeViewModel(container, appContext))
                    BottomTabItem.QIBLA -> {
                        val qiblaViewModel: QiblaViewModel = viewModel(
                            factory = remember(container) {
                                viewModelFactory {
                                    initializer {
                                        QiblaViewModel(
                                            preferencesRepository = container.preferencesRepository,
                                            locationRepository = container.locationRepository
                                        )
                                    }
                                }
                            }
                        )
                        QiblaRoute(viewModel = qiblaViewModel)
                    }
                    BottomTabItem.DHIKR -> {
                        val tasbihViewModel: TasbihViewModel = viewModel(
                            factory = remember(container) {
                                viewModelFactory {
                                    initializer {
                                        TasbihViewModel(
                                            tasbihRepository = container.tasbihRepository,
                                            preferencesRepository = container.preferencesRepository,
                                            volumeBus = container.tasbihVolumeBus
                                        )
                                    }
                                }
                            }
                        )
                        TasbihRoute(
                            viewModel = tasbihViewModel,
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            onFullScreenChange = { isTasbihFullScreen = it }
                        )
                    }
                }
            }

            // Screens opened from the menu (or from Home) fade in over the tabs.
            AnimatedContent(
                targetState = currentScreen.takeIf { tabIndexOf(it) < 0 },
                transitionSpec = {
                    (fadeIn(tween(220, delayMillis = 40)) togetherWith fadeOut(tween(160))) using null
                },
                modifier = Modifier.fillMaxSize(),
                label = "menuScreen"
            ) { screen ->
                when (screen) {
                    null, MeeqatScreen.HOME, MeeqatScreen.SAUM, MeeqatScreen.QIBLA, MeeqatScreen.DHIKR -> Unit
                    MeeqatScreen.DUAS -> DuasScreen(
                        language = prefs.language,
                        hapticsEnabled = prefs.hapticsEnabled,
                        vibrationStrength = prefs.vibrationStrength,
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        onBack = { currentScreen = MeeqatScreen.HOME }
                    )
                    MeeqatScreen.ISLAMIC_DATES -> {
                        val datesViewModel: IslamicDatesViewModel = viewModel(
                            factory = remember(container) {
                                viewModelFactory {
                                    initializer {
                                        IslamicDatesViewModel(
                                            preferencesRepository = container.preferencesRepository,
                                            locationRepository = container.locationRepository,
                                            prayerRepository = container.prayerRepository,
                                            hijriCalendarService = container.hijriCalendarService,
                                            alarmScheduler = container.alarmScheduler,
                                            timeProvider = container.timeProvider
                                        )
                                    }
                                }
                            }
                        )
                        IslamicDatesRoute(
                            viewModel = datesViewModel,
                            onBack = { currentScreen = MeeqatScreen.HOME }
                        )
                    }
                    MeeqatScreen.MASJID_NEARBY -> {
                        val masjidViewModel: MasjidNearbyViewModel = viewModel(
                            factory = remember(container) {
                                viewModelFactory {
                                    initializer {
                                        MasjidNearbyViewModel(
                                            preferencesRepository = container.preferencesRepository,
                                            locationRepository = container.locationRepository,
                                            masjidRepository = container.nearbyMasjidRepository
                                        )
                                    }
                                }
                            }
                        )
                        MasjidNearbyRoute(
                            viewModel = masjidViewModel,
                            hapticsEnabled = prefs.hapticsEnabled,
                            vibrationStrength = prefs.vibrationStrength,
                            onBack = { currentScreen = MeeqatScreen.HOME }
                        )
                    }
                    MeeqatScreen.SADQA_FITR -> SadqaFitrScreen(
                        hapticsEnabled = prefs.hapticsEnabled,
                        vibrationStrength = prefs.vibrationStrength,
                        onBack = { currentScreen = MeeqatScreen.HOME }
                    )
                    MeeqatScreen.ZAKAT -> ZakatScreen(
                        hapticsEnabled = prefs.hapticsEnabled,
                        vibrationStrength = prefs.vibrationStrength,
                        onBack = { currentScreen = MeeqatScreen.HOME }
                    )
                    MeeqatScreen.PRAYER_CALENDAR -> PrayerCalendarScreen(
                        preferences = prefs,
                        locationRepository = container.locationRepository,
                        prayerRepository = container.prayerRepository,
                        hijriCalendarService = container.hijriCalendarService,
                        todayDate = container.timeProvider.today(activeZoneId),
                        onBack = { currentScreen = MeeqatScreen.HOME }
                    )
                    MeeqatScreen.PRIVACY_POLICY -> PrivacyPolicyScreen(
                        onBack = { currentScreen = MeeqatScreen.HOME }
                    )
                    MeeqatScreen.CUSTOMIZE -> {
                        val customizeViewModel: CustomizeViewModel = viewModel(
                            factory = remember(container, appContext) {
                                viewModelFactory {
                                    initializer {
                                        CustomizeViewModel(
                                            context = appContext,
                                            preferencesRepository = container.preferencesRepository
                                        )
                                    }
                                }
                            }
                        )
                        CustomizeRoute(
                            onBack = { currentScreen = MeeqatScreen.HOME },
                            viewModel = customizeViewModel
                        )
                    }
                    MeeqatScreen.SETTINGS -> {
                        val settingsViewModel: SettingsViewModel = viewModel(
                            factory = remember(container, appContext) {
                                viewModelFactory {
                                    initializer {
                                        SettingsViewModel(
                                            context = appContext,
                                            preferencesRepository = container.preferencesRepository,
                                            prayerRepository = container.prayerRepository,
                                            alarmScheduler = container.alarmScheduler,
                                            notificationHelper = container.notificationHelper,
                                            inAppBannerCoordinator = container.inAppBannerCoordinator,
                                            timeProvider = container.timeProvider
                                        )
                                    }
                                }
                            }
                        )
                        SettingsRoute(
                            viewModel = settingsViewModel,
                            onBack = { currentScreen = MeeqatScreen.HOME }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isMenuOpen,
                enter = fadeIn(tween(220)) + slideInVertically(initialOffsetY = { it / 18 }),
                exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { it / 18 })
            ) {
                FullScreenGlassMenu(
                    preferences = prefs,
                    isRefreshingHijri = isRefreshingHijri,
                    zoneId = activeZoneId,
                    onClose = { isMenuOpen = false },
                    onNavigateMasjidNearby = { navigateFromMenu(MeeqatScreen.MASJID_NEARBY) },
                    onNavigateSadqaFitr = { navigateFromMenu(MeeqatScreen.SADQA_FITR) },
                    onNavigateZakat = { navigateFromMenu(MeeqatScreen.ZAKAT) },
                    onNavigateIslamicCalendar = { navigateFromMenu(MeeqatScreen.ISLAMIC_DATES) },
                    onNavigateDuas = { navigateFromMenu(MeeqatScreen.DUAS) },
                    onNavigatePrayerCalendar = { navigateFromMenu(MeeqatScreen.PRAYER_CALENDAR) },
                    onNavigateCustomize = { navigateFromMenu(MeeqatScreen.CUSTOMIZE) },
                    onNavigateSettings = { navigateFromMenu(MeeqatScreen.SETTINGS) },
                    onNavigatePrivacy = { navigateFromMenu(MeeqatScreen.PRIVACY_POLICY) },
                    onSelectAutoGps = {
                        gpsPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onSelectDistrict = mainViewModel::selectDistrict,
                    onOpenLocationSearch = { openLocationPicker(true) },
                    onSelectMethod = mainViewModel::selectCalculationMethod,
                    onSelectFont = mainViewModel::setFontOption,
                    onSelectLanguage = mainViewModel::selectLanguage,
                    onToggle24Hour = mainViewModel::setUse24HourFormat,
                    onRefreshHijri = mainViewModel::refreshHijriDateNow
                )
            }

            AnimatedVisibility(
                visible = isLocationPickerOpen,
                enter = fadeIn(tween(220)) + slideInVertically(initialOffsetY = { it / 18 }),
                exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { it / 18 })
            ) {
                LocationPickerScreen(
                    preferences = prefs,
                    placeSearch = container.placeSearch,
                    focusSearchOnOpen = locationPickerFocusesSearch,
                    onClose = { isLocationPickerOpen = false },
                    onSelectGps = {
                        isLocationPickerOpen = false
                        gpsPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onSelectDistrict = { district ->
                        isLocationPickerOpen = false
                        mainViewModel.selectDistrict(district)
                    },
                    onSelectPlace = { place ->
                        isLocationPickerOpen = false
                        mainViewModel.selectSearchedPlace(place)
                    }
                )
            }

            val pillsCurrentlyShown = showBottomPills && (!prefs.autoHideTabBar || isTabBarVisible)

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = if (pillsCurrentlyShown) TabBarClearance else 16.dp)
            )

            val saumLabel = when (fastTimerMode) {
                IftarSahurMode.UNTIL_IFTAR -> strings.tabIftar
                IftarSahurMode.UNTIL_SAHUR_END -> strings.tabSahur
                null -> strings.tabSaum
            }
            val tabs = remember(strings, saumLabel) {
                val labels = listOf(strings.tabPrayerTimings, saumLabel, strings.tabQibla, strings.tabDhikr)
                BottomTabItem.entries.mapIndexed { index, item ->
                    FrostedTab(label = labels[index], icon = item.icon, selectedIcon = item.selectedIcon)
                }
            }
            AnimatedVisibility(
                visible = pillsCurrentlyShown,
                enter = slideInVertically { it } + fadeIn(tween(200)),
                exit = slideOutVertically { it } + fadeOut(tween(240)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
            ) {
                // One floating frosted bar: the four tabs, then the menu.
                FrostedTabBar(
                    tabs = tabs,
                    selectedIndex = tabIndexOf(currentScreen),
                    menuLabel = strings.menuTitle,
                    menuIcon = Icons.Rounded.Menu,
                    hapticsEnabled = prefs.hapticsEnabled,
                    vibrationStrength = prefs.vibrationStrength,
                    onSelect = { index -> currentScreen = BottomTabItem.entries[index].screen },
                    onMenu = { isMenuOpen = true }
                )
            }

            InAppGlassBannerOverlay(
                alert = activeBanner,
                onDismiss = mainViewModel::dismissBanner,
                onTurnOff = mainViewModel::turnOffFromBanner,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

/** The bottom tab showing [screen], or -1 for a screen opened from the menu. */
private fun tabIndexOf(screen: MeeqatScreen): Int =
    BottomTabItem.entries.indexOfFirst { it.screen == screen }
