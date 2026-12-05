package com.vedicpanchang.feature.jap

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vedicpanchang.core.data.db.JapDao
import com.vedicpanchang.core.data.db.JapLedgerEntity
import com.vedicpanchang.core.data.db.JapMantraEntity
import com.vedicpanchang.core.data.db.JapSankalpEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalCoroutinesApi::class)
class JapViewModel(private val japDao: JapDao) : ViewModel() {

    private val defaultMantras = listOf("राधा", "राम", "श्री कृष्ण", "सीताराम", "ॐ नमः शिवाय")

    val mantras: StateFlow<List<JapMantraEntity>> = japDao.observeMantras()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedMantraId = MutableStateFlow(1L)
    val selectedMantraId: StateFlow<Long> = _selectedMantraId.asStateFlow()

    val activeMantra: StateFlow<JapMantraEntity?> = combine(mantras, selectedMantraId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val todayCount: StateFlow<Long> = activeMantra.flatMapLatest { m ->
        if (m == null) flowOf(0L)
        else japDao.observeTodayCount(m.id, LocalDate.now().toString())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val activeSankalps: StateFlow<List<JapSankalpEntity>> = japDao.observeActiveSankalps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _lastUndoAvailableUntil = MutableStateFlow(0L)
    val lastUndoAvailableUntil: StateFlow<Long> = _lastUndoAvailableUntil.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            if (japDao.getAllMantras().isEmpty()) {
                defaultMantras.forEach { name ->
                    japDao.upsertMantra(JapMantraEntity(nameHi = name))
                }
            }
        }
    }

    fun selectMantra(id: Long) {
        _selectedMantraId.value = id
    }

    fun addCustomMantra(nameHi: String, startingCount: Long = 0L) {
        if (nameHi.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val id = japDao.upsertMantra(
                JapMantraEntity(
                    nameHi = nameHi.trim(),
                    startingOffset = startingCount,
                    lifetimeCount = startingCount
                )
            )
            if (startingCount > 0L) {
                japDao.insertLedger(
                    JapLedgerEntity(
                        mantraId = id,
                        dateIso = LocalDate.now().toString(),
                        deltaCount = startingCount,
                        sourceTag = "CUSTOM_START",
                        timestampMillis = System.currentTimeMillis()
                    )
                )
            }
            _selectedMantraId.value = id
        }
    }

    /** Atomic write-on-every-tap Room persistence + 1-day Streak Grace + 108-bead haptic/chime. */
    fun incrementTap(context: Context, delta: Long = 1L, sourceTag: String = "TAP", dateIso: String = LocalDate.now().toString()) {
        val current = activeMantra.value ?: return
        val newSession = (current.currentSessionCount + delta).coerceAtLeast(0L)
        val newLifetime = (current.lifetimeCount + delta).coerceAtLeast(0L)

        // Streak calculation with 1-day Grace ('संकल्प विश्राम')
        val today = LocalDate.now()
        val (newStreak, graceUsed) = if (current.lastJapDateIso.isBlank()) {
            1 to false
        } else {
            val last = runCatching { LocalDate.parse(current.lastJapDateIso) }.getOrDefault(today)
            val gap = ChronoUnit.DAYS.between(last, today)
            when {
                gap <= 0L -> current.currentStreakDays.coerceAtLeast(1) to current.graceUsedThisWeek
                gap == 1L -> (current.currentStreakDays + 1) to current.graceUsedThisWeek
                gap == 2L && !current.graceUsedThisWeek -> (current.currentStreakDays + 1) to true
                else -> 1 to false
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            japDao.upsertMantra(
                current.copy(
                    currentSessionCount = newSession,
                    lifetimeCount = newLifetime,
                    currentStreakDays = newStreak,
                    lastJapDateIso = today.toString(),
                    graceUsedThisWeek = graceUsed
                )
            )
            japDao.insertLedger(
                JapLedgerEntity(
                    mantraId = current.id,
                    dateIso = dateIso,
                    deltaCount = delta,
                    sourceTag = sourceTag,
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
        if (delta == 1L) {
            _lastUndoAvailableUntil.value = System.currentTimeMillis() + 10_000L
            triggerBeadFeedback(context, (newSession % 108L).toInt())
        }
    }

    fun undoLastTap() {
        val current = activeMantra.value ?: return
        if (current.currentSessionCount <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            japDao.upsertMantra(
                current.copy(
                    currentSessionCount = (current.currentSessionCount - 1L).coerceAtLeast(0L),
                    lifetimeCount = (current.lifetimeCount - 1L).coerceAtLeast(0L)
                )
            )
            japDao.insertLedger(
                JapLedgerEntity(
                    mantraId = current.id,
                    dateIso = LocalDate.now().toString(),
                    deltaCount = -1L,
                    sourceTag = "UNDO",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun setCustomStartingCount(startCount: Long) {
        val current = activeMantra.value ?: return
        val delta = startCount - current.lifetimeCount
        viewModelScope.launch(Dispatchers.IO) {
            japDao.upsertMantra(
                current.copy(
                    startingOffset = startCount,
                    lifetimeCount = startCount
                )
            )
            japDao.insertLedger(
                JapLedgerEntity(
                    mantraId = current.id,
                    dateIso = LocalDate.now().toString(),
                    deltaCount = delta,
                    sourceTag = "CUSTOM_START",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    /** Resets ONLY current session (never lifetime ledger), protected by 3-second hold UI. */
    fun resetCurrentSessionOnly() {
        val current = activeMantra.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            japDao.upsertMantra(current.copy(currentSessionCount = 0L))
        }
    }

    fun createSankalp(titleHi: String, targetTotalCount: Long, targetDays: Int, chantsPerMin: Int) {
        val mantraId = activeMantra.value?.id ?: 1L
        viewModelScope.launch(Dispatchers.IO) {
            japDao.upsertSankalp(
                JapSankalpEntity(
                    mantraId = mantraId,
                    titleHi = titleHi,
                    targetTotalCount = targetTotalCount,
                    targetDays = targetDays,
                    startDateIso = LocalDate.now().toString(),
                    chantsPerMinute = chantsPerMin.coerceAtLeast(5),
                    isActive = true
                )
            )
        }
    }

    private fun triggerBeadFeedback(context: Context, beadMod108: Int) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (beadMod108) {
                0 -> {
                    // Bead 108: distinct 3-pulse celebration vibration + soft chime
                    vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 60, 70, 60, 70, 120), -1))
                    runCatching {
                        ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55).startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
                    }
                }
                54 -> {
                    // Bead 54: subtle double pulse
                    vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 25, 45, 25), -1))
                }
                else -> {
                    // Bead 1-107: subtle 15ms tick
                    vibrator.vibrate(VibrationEffect.createOneShot(15L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            }
        }
    }
}
