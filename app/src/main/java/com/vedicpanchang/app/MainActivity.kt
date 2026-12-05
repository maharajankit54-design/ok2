package com.vedicpanchang.app

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.vedicpanchang.core.astrology.CityLocation
import com.vedicpanchang.core.astrology.PanchangCalculator
import com.vedicpanchang.core.data.backup.JsonBackupManager
import com.vedicpanchang.core.data.city.CityDatabase
import com.vedicpanchang.core.data.db.AppDatabase
import com.vedicpanchang.core.data.prefs.UserPreferencesRepository
import com.vedicpanchang.core.data.prefs.UserPrefs
import com.vedicpanchang.core.data.tts.HindiTtsHelper
import com.vedicpanchang.core.designsystem.VedicPanchangTheme
import com.vedicpanchang.feature.home.HomeScreen
import com.vedicpanchang.feature.home.OfflineCityPickerDialog
import com.vedicpanchang.feature.home.PanchangScreen
import com.vedicpanchang.feature.jap.JapScreen
import com.vedicpanchang.feature.jap.JapViewModel
import com.vedicpanchang.feature.kundali.KundaliScreen
import com.vedicpanchang.feature.more.MalaSharePayload
import com.vedicpanchang.feature.more.MoreDestination
import com.vedicpanchang.feature.more.MoreScreen
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

private data class BottomTab(val index: Int, val labelHi: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {

    private lateinit var appDb: AppDatabase
    private lateinit var cityDb: CityDatabase
    private lateinit var prefsRepo: UserPreferencesRepository
    private lateinit var ttsHelper: HindiTtsHelper
    private lateinit var backupManager: JsonBackupManager
    private lateinit var japViewModel: JapViewModel

    @Volatile private var currentTabIndex: Int = 0
    @Volatile private var volumeKeyCountingEnabled: Boolean = true
    @Volatile private var volumeDownUndoEnabled: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appDb = AppDatabase.getInstance(this)
        cityDb = CityDatabase.getInstance(this)
        prefsRepo = UserPreferencesRepository(this)
        ttsHelper = HindiTtsHelper(this)
        backupManager = JsonBackupManager(this, appDb, prefsRepo)
        japViewModel = JapViewModel(appDb.japDao())

        setContent {
            val prefs by prefsRepo.prefsFlow.collectAsState(initial = UserPrefs())
            val scope = rememberCoroutineScope()

            volumeKeyCountingEnabled = prefs.volumeKeyCounting
            volumeDownUndoEnabled = prefs.volumeDownUndo

            // Auto Brahmamuhurta (3:30 - 6:00 AM) AMOLED Night Mode when on Jap tab
            val nowTime = LocalTime.now()
            val isBrahmamuhurta = !nowTime.isBefore(LocalTime.of(3, 30)) && nowTime.isBefore(LocalTime.of(6, 0))
            val activeTabState = remember { mutableIntStateOf(0) }
            currentTabIndex = activeTabState.intValue

            val useAmoled = (activeTabState.intValue == 1) && (prefs.amoledNightJap || (prefs.autoBrahmamuhurtaAmoled && isBrahmamuhurta))
            LaunchedEffect(useAmoled) {
                if (useAmoled) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    )
                }
            }

            VedicPanchangTheme(
                amoledNightMode = useAmoled,
                fontScaleMultiplier = prefs.fontScale
            ) {
                var selectedDate by remember { mutableStateOf(LocalDate.now(prefs.selectedCity.zoneId)) }
                var cityPickerCallback by remember { mutableStateOf<((CityLocation) -> Unit)?>(null) }
                var moreInitialDest by remember { mutableStateOf(MoreDestination.HUB) }
                var pendingMalaShare by remember { mutableStateOf<MalaSharePayload?>(null) }

                val primaryProfile by appDb.kundaliDao().observePrimaryProfile().collectAsState(initial = null)
                val activeMantra by japViewModel.activeMantra.collectAsState()
                val todayJapCount by japViewModel.todayCount.collectAsState()
                val todayPanchang = remember(selectedDate, prefs.selectedCity) {
                    PanchangCalculator.calculatePanchang(selectedDate, prefs.selectedCity)
                }

                val tabs = listOf(
                    BottomTab(0, "आज", Icons.Rounded.Today),
                    BottomTab(1, "जप", Icons.Rounded.SelfImprovement),
                    BottomTab(2, "पंचांग", Icons.Rounded.CalendarMonth),
                    BottomTab(3, "कुंडली", Icons.Rounded.AutoAwesome),
                    BottomTab(4, "अधिक", Icons.Rounded.Apps)
                )

                Scaffold(
                    bottomBar = {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            tabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = activeTabState.intValue == tab.index,
                                    onClick = {
                                        if (tab.index == 4) moreInitialDest = MoreDestination.HUB
                                        activeTabState.intValue = tab.index
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.labelHi) },
                                    label = { Text(tab.labelHi, style = MaterialTheme.typography.labelMedium) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (activeTabState.intValue) {
                            0 -> HomeScreen(
                                selectedDate = selectedDate,
                                onDateChange = { selectedDate = it },
                                city = prefs.selectedCity,
                                fontScale = prefs.fontScale,
                                lunarSystem = prefs.lunarMonthSystem,
                                ekadashiTradition = prefs.ekadashiTradition,
                                primaryProfile = primaryProfile,
                                primaryMantra = activeMantra,
                                todayJapCount = todayJapCount,
                                onOpenCityPicker = {
                                    cityPickerCallback = { chosen ->
                                        scope.launch { prefsRepo.setCity(chosen) }
                                    }
                                },
                                onCycleFontScale = {
                                    val next = when {
                                        prefs.fontScale < 1.1f -> 1.2f
                                        prefs.fontScale < 1.3f -> 1.4f
                                        else -> 1.0f
                                    }
                                    scope.launch { prefsRepo.setFontScale(next) }
                                },
                                onSpeakSummary = { text -> ttsHelper.speak(text) },
                                onNavigateToJap = { activeTabState.intValue = 1 },
                                onNavigateToPanchang = { activeTabState.intValue = 2 },
                                onNavigateToKundali = { activeTabState.intValue = 3 },
                                onOpenShareStudio = {
                                    pendingMalaShare = null
                                    moreInitialDest = MoreDestination.SHARE_STUDIO
                                    activeTabState.intValue = 4
                                },
                                onScheduleVratReminder = {
                                    moreInitialDest = MoreDestination.REMINDERS
                                    activeTabState.intValue = 4
                                }
                            )

                            1 -> JapScreen(
                                viewModel = japViewModel,
                                todayPanchang = todayPanchang,
                                amoledNightMode = prefs.amoledNightJap,
                                onToggleAmoled = { enabled -> scope.launch { prefsRepo.setAmoledNightJap(enabled) } },
                                onOpenMalaShareCard = { mantraName, malas, hideCount ->
                                    pendingMalaShare = MalaSharePayload(mantraName, malas, hideCount)
                                    moreInitialDest = MoreDestination.SHARE_STUDIO
                                    activeTabState.intValue = 4
                                }
                            )

                            2 -> PanchangScreen(
                                selectedDate = selectedDate,
                                onDateChange = { selectedDate = it },
                                city = prefs.selectedCity,
                                lunarSystem = prefs.lunarMonthSystem,
                                onLunarSystemChange = { sys -> scope.launch { prefsRepo.setLunarMonthSystem(sys) } },
                                onOpenCityPicker = {
                                    cityPickerCallback = { chosen ->
                                        scope.launch { prefsRepo.setCity(chosen) }
                                    }
                                }
                            )

                            3 -> KundaliScreen(
                                kundaliDao = appDb.kundaliDao(),
                                defaultCity = prefs.selectedCity,
                                onOpenCityPicker = { cb -> cityPickerCallback = cb },
                                onOpenConsultation = {
                                    moreInitialDest = MoreDestination.CONSULTATION
                                    activeTabState.intValue = 4
                                }
                            )

                            4 -> MoreScreen(
                                initialDestination = moreInitialDest,
                                malaSharePayload = pendingMalaShare,
                                city = prefs.selectedCity,
                                ekadashiTradition = prefs.ekadashiTradition,
                                onEkadashiTraditionChange = { tr -> scope.launch { prefsRepo.setEkadashiTradition(tr) } },
                                familyTithiDao = appDb.familyTithiDao(),
                                reminderDao = appDb.reminderDao(),
                                backupManager = backupManager
                            )
                        }
                    }
                }

                cityPickerCallback?.let { cb ->
                    OfflineCityPickerDialog(
                        cityDao = cityDb.cityDao(),
                        onSelect = { chosen ->
                            cb(chosen)
                            cityPickerCallback = null
                        },
                        onDismiss = { cityPickerCallback = null }
                    )
                }
            }
        }
    }

    /** Eyes-closed Volume-key Naam Jap counting when Tab 2 ('जप') is active. */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (currentTabIndex == 1 && volumeKeyCountingEnabled) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    japViewModel.incrementTap(this, 1L, "VOLUME")
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    if (volumeDownUndoEnabled) japViewModel.undoLastTap()
                    else japViewModel.incrementTap(this, 1L, "VOLUME")
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        ttsHelper.shutdown()
        super.onDestroy()
    }
}
