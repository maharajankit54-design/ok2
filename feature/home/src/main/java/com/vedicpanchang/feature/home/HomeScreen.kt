package com.vedicpanchang.feature.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vedicpanchang.core.astrology.*
import com.vedicpanchang.core.data.db.JapMantraEntity
import com.vedicpanchang.core.data.db.KundaliProfileEntity
import com.vedicpanchang.core.designsystem.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    selectedDate: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    city: CityLocation,
    fontScale: Float,
    lunarSystem: LunarMonthSystem,
    ekadashiTradition: EkadashiTradition,
    primaryProfile: KundaliProfileEntity?,
    primaryMantra: JapMantraEntity?,
    todayJapCount: Long,
    onOpenCityPicker: () -> Unit,
    onCycleFontScale: () -> Unit,
    onSpeakSummary: (String) -> Unit,
    onNavigateToJap: () -> Unit,
    onNavigateToPanchang: () -> Unit,
    onNavigateToKundali: () -> Unit,
    onOpenShareStudio: () -> Unit,
    onScheduleVratReminder: (String) -> Unit
) {
    val panchang = remember(selectedDate, city) {
        PanchangCalculator.calculatePanchang(selectedDate, city)
    }
    val nowInCity = remember(selectedDate, city) {
        if (selectedDate == LocalDate.now(city.zoneId)) ZonedDateTime.now(city.zoneId)
        else selectedDate.atTime(10, 0).atZone(city.zoneId)
    }
    val liveMuhurat = remember(nowInCity, city) {
        PanchangCalculator.evaluateLiveMuhurat(nowInCity, city)
    }
    val personalGuidance = remember(primaryProfile, panchang, selectedDate) {
        primaryProfile?.let { prof ->
            val bDate = runCatching { LocalDate.parse(prof.birthDateIso) }.getOrDefault(LocalDate.of(1995, 1, 1))
            val bTime = runCatching { LocalTime.parse(prof.birthTimeIso) }.getOrDefault(LocalTime.NOON)
            val profCity = CityLocation(prof.cityId, prof.cityNameHi, prof.cityNameHi, "", prof.latitude, prof.longitude, prof.timezoneId)
            val kundali = PersonalAstrologyCalculator.generateKundali(
                prof.name, ZonedDateTime.of(bDate, bTime, profCity.zoneId), profCity, prof.birthTimeUnknown
            )
            PersonalAstrologyCalculator.calculateDailyGuidance(kundali, panchang, selectedDate)
        }
    }
    val upcomingEkadashis = remember(selectedDate, city, ekadashiTradition) {
        val m1 = PersonalAstrologyCalculator.calculateMonthEkadashis(selectedDate.year, selectedDate.monthValue, city, ekadashiTradition)
        val nextM = selectedDate.plusMonths(1)
        val m2 = PersonalAstrologyCalculator.calculateMonthEkadashis(nextM.year, nextM.monthValue, city, ekadashiTradition)
        (m1 + m2).filter { !it.date.isBefore(selectedDate) }.take(2)
    }

    val masaName = if (lunarSystem == LunarMonthSystem.PURNIMANTA) panchang.masaPurnimantaHi else panchang.masaAmantaHi
    val ttsText = "आज ${panchang.vaarHi}, $masaName ${panchang.pakshaHi} ${panchang.tithi.nameHi} है। " +
        "${liveMuhurat.headlineHi}। आज का राहुकाल ${TimeFormatters.formatRange(panchang.rahukaal.startTime, panchang.rahukaal.endTime)} तक है। " +
        "दिशाशूल ${panchang.dishaShool.directionHi} दिशा में है।"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Column {
                        Text("आज का दिन", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                        TextButton(
                            onClick = onOpenCityPicker,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.heightIn(min = 32.dp)
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("स्थान: ${city.nameHi} • बदलें", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                },
                actions = {
                    TextButton(
                        onClick = onCycleFontScale,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (fontScale <= 1.05f) "अ+" else if (fontScale <= 1.25f) "अ++" else "अ-",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { onSpeakSummary(ttsText) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = "सुनें", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // CARD 1: Date bar + Hindu Tithi, Paksha, Vaar, Vikram Samvat
            RoyalCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onDateChange(selectedDate.minusDays(1)) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "पिछला दिन")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${panchang.vaarHi}, ${TimeFormatters.formatDate(selectedDate)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "$masaName • ${panchang.pakshaHi} • ${panchang.tithi.nameHi}",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "विक्रम संवत ${panchang.vikramSamvat} • ${panchang.nakshatra.nameHi} नक्षत्र",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDateChange(selectedDate.plusDays(1)) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "अगला दिन")
                    }
                }
            }

            // CARD 2: Live Traffic-Light Hero Card ('क्या अभी शुभ समय है?')
            val heroTone = when (liveMuhurat.status) {
                TrafficLightStatus.SHUBH -> SemanticTone.SHUBH
                TrafficLightStatus.MADHYAM -> SemanticTone.MADHYAM
                TrafficLightStatus.SAVDHANI -> SemanticTone.SAVDHANI
            }
            RoyalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("क्या अभी शुभ समय है?", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SemanticStatusBadge(
                        label = when (heroTone) {
                            SemanticTone.SHUBH -> "शुभ"
                            SemanticTone.MADHYAM -> "सामान्य"
                            SemanticTone.SAVDHANI -> "सावधानी"
                        },
                        tone = heroTone
                    )
                }
                Text(liveMuhurat.headlineHi, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(liveMuhurat.sublineHi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "शेष समय: लगभग ${liveMuhurat.remainingMinutes} मिनट (${TimeFormatters.formatRange(liveMuhurat.currentChoghadiya.startTime, liveMuhurat.currentChoghadiya.endTime)})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val nextShubhText = liveMuhurat.nextShubhSlot?.let {
                    "अगला शुभ: ${it.nameHi} (${TimeFormatters.formatTime(it.startTime)})"
                } ?: "अगला शुभ कल सूर्योदय पर"
                Text(
                    text = "राहुकाल: ${TimeFormatters.formatRange(panchang.rahukaal.startTime, panchang.rahukaal.endTime)} • $nextShubhText",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // CARD 3: 'आपका आज' Personal Card
            RoyalCard {
                Text("आपका आज", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                if (personalGuidance != null && primaryProfile != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SemanticStatusBadge(
                            label = "ताराबल: ${personalGuidance.tarabal.taraNameHi}",
                            tone = if (personalGuidance.tarabal.isFavorable) SemanticTone.SHUBH else SemanticTone.MADHYAM
                        )
                        SemanticStatusBadge(
                            label = "चंद्रबल: ${personalGuidance.chandrabal.relativeHouse}वाँ",
                            tone = if (personalGuidance.chandrabal.isFavorable) SemanticTone.SHUBH else SemanticTone.SAVDHANI
                        )
                    }
                    Text(personalGuidance.activeDashaSummaryHi, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(personalGuidance.guidanceLineHi, style = MaterialTheme.typography.bodyMedium)
                    Text("सरल उपाय: ${personalGuidance.simpleRemedyHi}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(
                        "अपनी जन्म तिथि व स्थान जोड़ें और प्रतिदिन सटीक ताराबल, चंद्रबल और दशा मार्गदर्शन पाएँ (केवल 10 सेकंड, 100% ऑफ़लाइन)।",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    RoyalOutlinedButton(text = "मुख्य कुंडली जोड़ें", onClick = onNavigateToKundali)
                }
            }

            // CARD 4: Radha Naam Jap Quick Resume Card
            RoyalCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${primaryMantra?.nameHi ?: "राधा"} नाम जप",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "आज: $todayJapCount जप (${todayJapCount / 108} माला) • कुल: ${primaryMantra?.lifetimeCount ?: 0}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "निरंतरता (Streak): ${primaryMantra?.currentStreakDays ?: 0} दिन",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RoyalPrimaryButton(text = "जप जारी रखें", onClick = onNavigateToJap)
                }
            }

            // CARD 5: Brief Panchang + Smart Bhadra/Panchak + Disha Shool
            RoyalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("संक्षिप्त पंचांग", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = onNavigateToPanchang) { Text("पूरा पंचांग >") }
                }
                Text("तिथि: ${panchang.tithi.nameHi} (${TimeFormatters.formatTime(panchang.tithi.endTime)} तक)", style = MaterialTheme.typography.bodyMedium)
                Text("नक्षत्र: ${panchang.nakshatra.nameHi} (${TimeFormatters.formatTime(panchang.nakshatra.endTime)} तक)", style = MaterialTheme.typography.bodyMedium)
                Text("योग: ${panchang.yoga.nameHi} • करण: ${panchang.karana.nameHi}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "सूर्योदय: ${TimeFormatters.formatTime(panchang.sunrise)} • सूर्यास्त: ${TimeFormatters.formatTime(panchang.sunset)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Smart Bhadra / Panchak Pill ONLY when active
                if (panchang.bhadraIntervals.isNotEmpty()) {
                    val b = panchang.bhadraIntervals.first()
                    SemanticStatusBadge(
                        label = "भद्रा: ${b.loka.labelHi} (${TimeFormatters.formatRange(b.startTime, b.endTime)})",
                        tone = if (b.loka.isInauspicious) SemanticTone.SAVDHANI else SemanticTone.MADHYAM
                    )
                }
                if (panchang.panchak.isActive) {
                    SemanticStatusBadge(
                        label = "पंचक सक्रिय: ${panchang.panchak.typeHi}",
                        tone = if (panchang.panchak.typeHi.startsWith("राज")) SemanticTone.SHUBH else SemanticTone.MADHYAM
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    "दिशाशूल: ${panchang.dishaShool.directionHi} • परिहार: ${panchang.dishaShool.pariharHi}",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // CARD 6: Next 2 upcoming Vrats/Ekadashi + Share Button
            RoyalCard {
                Text("आगामी व्रत व एकादशी", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                upcomingEkadashis.forEach { ek ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ek.nameHi, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                            Text(
                                "${TimeFormatters.formatDate(ek.date)} • पारण: ${TimeFormatters.formatRange(ek.paranaStart, ek.paranaEnd)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onScheduleVratReminder(ek.nameHi) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = "रिमाइंडर", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                RoyalOutlinedButton(
                    text = "आज का पंचांग शेयर करें",
                    onClick = onOpenShareStudio,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
