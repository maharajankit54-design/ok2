package com.vedicpanchang.feature.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vedicpanchang.core.astrology.*
import com.vedicpanchang.core.designsystem.*
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanchangScreen(
    selectedDate: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    city: CityLocation,
    lunarSystem: LunarMonthSystem,
    onLunarSystemChange: (LunarMonthSystem) -> Unit,
    onOpenCityPicker: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=संपूर्ण पंचांग, 1=शुभ समय व यात्रा
    var selectedDirection by remember { mutableStateOf<String?>(null) }
    val panchang = remember(selectedDate, city) { PanchangCalculator.calculatePanchang(selectedDate, city) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("पंचांग व समय", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary) },
                actions = {
                    TextButton(onClick = onOpenCityPicker) { Text(city.nameHi) }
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
            RoyalSegmentedSwitch(
                options = listOf("संपूर्ण पंचांग", "शुभ समय व यात्रा"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )

            if (selectedTab == 0) {
                // Purnimanta vs Amanta toggle
                RoyalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("मास पद्धति", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = lunarSystem == LunarMonthSystem.PURNIMANTA,
                                onClick = { onLunarSystemChange(LunarMonthSystem.PURNIMANTA) },
                                label = { Text("पूर्णिमांत") }
                            )
                            FilterChip(
                                selected = lunarSystem == LunarMonthSystem.AMANTA,
                                onClick = { onLunarSystemChange(LunarMonthSystem.AMANTA) },
                                label = { Text("अमांत") }
                            )
                        }
                    }
                    Text(
                        text = if (lunarSystem == LunarMonthSystem.PURNIMANTA)
                            "उत्तर भारत परंपरा (पूर्णिमांत): ${panchang.masaPurnimantaHi} • दक्षिण/पश्चिम (अमांत): ${panchang.masaAmantaHi}"
                        else
                            "दक्षिण/गुजरात/महाराष्ट्र परंपरा (अमांत): ${panchang.masaAmantaHi} • उत्तर भारत: ${panchang.masaPurnimantaHi}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 5 Angas
                RoyalCard {
                    Text("पंचांग के पाँच अंग (${TimeFormatters.formatDate(selectedDate)})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    PanchangRow("वार", panchang.vaarHi)
                    PanchangRow("तिथि", "${panchang.tithi.nameHi} (${TimeFormatters.formatTime(panchang.tithi.endTime)} तक, फिर ${panchang.tithi.nextNameHi})")
                    PanchangRow("नक्षत्र", "${panchang.nakshatra.nameHi} (${TimeFormatters.formatTime(panchang.nakshatra.endTime)} तक)")
                    PanchangRow("योग", "${panchang.yoga.nameHi} (${TimeFormatters.formatTime(panchang.yoga.endTime)} तक)")
                    PanchangRow("करण", "${panchang.karana.nameHi} (${TimeFormatters.formatTime(panchang.karana.endTime)} तक)")
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PanchangRow("सूर्योदय / सूर्यास्त", "${TimeFormatters.formatTime(panchang.sunrise)} / ${TimeFormatters.formatTime(panchang.sunset)}")
                    PanchangRow("चंद्र राशि / सूर्य राशि", "${panchang.moonRashiHi} / ${panchang.sunRashiHi}")
                    PanchangRow("ऋतु / अयन / संवत", "${panchang.rituHi} • ${panchang.ayanaHi} • संवत ${panchang.vikramSamvat}")
                }

                // Smart Bhadra & Panchak
                RoyalCard {
                    Text("भद्रा व पंचक विचार", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    if (panchang.bhadraIntervals.isEmpty()) {
                        Text("आज कोई भद्रा नहीं है।", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        panchang.bhadraIntervals.forEach { b ->
                            SemanticStatusBadge(
                                label = "भद्रा (${b.moonRashiHi} चंद्र) — ${b.loka.labelHi}",
                                tone = if (b.loka.isInauspicious) SemanticTone.SAVDHANI else SemanticTone.MADHYAM
                            )
                            Text("अवधि: ${TimeFormatters.formatRange(b.startTime, b.endTime)}", style = MaterialTheme.typography.labelLarge)
                            Text("पुच्छ: ${TimeFormatters.formatRange(b.punchhStart, b.punchhEnd)} • मुख: ${TimeFormatters.formatRange(b.mukhStart, b.mukhEnd)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (panchang.panchak.isActive) {
                        Text("पंचक प्रकार: ${panchang.panchak.typeHi}", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                        Text("वर्जित कार्य: ${panchang.panchak.restrictedTasksHi.joinToString(" • ")}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("आज पंचक नहीं है।", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                // Tab 1: शुभ समय व यात्रा
                RoyalCard {
                    Text("प्रमुख शुभ व सावधानी समय", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    if (panchang.abhijit != null) {
                        PanchangRow("अभिजित मुहूर्त (शुभ)", TimeFormatters.formatRange(panchang.abhijit.startTime, panchang.abhijit.endTime))
                    } else {
                        PanchangRow("अभिजित मुहूर्त", panchang.abhijitNoteHi)
                    }
                    PanchangRow("राहुकाल (सावधानी)", TimeFormatters.formatRange(panchang.rahukaal.startTime, panchang.rahukaal.endTime))
                    PanchangRow("यमगंड (सावधानी)", TimeFormatters.formatRange(panchang.yamaganda.startTime, panchang.yamaganda.endTime))
                    PanchangRow("गुलिक काल", TimeFormatters.formatRange(panchang.gulika.startTime, panchang.gulika.endTime))
                }

                // 1-tap 4-direction 'यात्रा जांच'
                RoyalCard {
                    Text("1-टैप यात्रा जांच (दिशाशूल)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("पूर्व", "पश्चिम", "उत्तर", "दक्षिण").forEach { dir ->
                            val isSelected = selectedDirection == dir
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedDirection = dir },
                                label = { Text(dir) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }
                    selectedDirection?.let { dir ->
                        val hasShool = dir == panchang.dishaShool.directionHi
                        SemanticStatusBadge(
                            label = if (hasShool) "$dir दिशा में आज दिशाशूल है" else "$dir दिशा की यात्रा अनुकूल है",
                            tone = if (hasShool) SemanticTone.SAVDHANI else SemanticTone.SHUBH
                        )
                        if (hasShool) {
                            Text("घरेलू परिहार (उपाय): ${panchang.dishaShool.pariharHi}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                // Full 16 Day + Night Choghadiya
                RoyalCard {
                    Text("दिन के चौघड़िया (8)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    panchang.dayChoghadiya.forEach { slot ->
                        ChoghadiyaRow(slot)
                    }
                }
                RoyalCard {
                    Text("रात्रि के चौघड़िया (8)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    panchang.nightChoghadiya.forEach { slot ->
                        ChoghadiyaRow(slot)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PanchangRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.38f))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.62f))
    }
}

@Composable
private fun ChoghadiyaRow(slot: ChoghadiyaSlot) {
    val tone = when {
        slot.isVaraVela -> SemanticTone.SAVDHANI
        slot.tone == TrafficLightStatus.SHUBH -> SemanticTone.SHUBH
        slot.tone == TrafficLightStatus.MADHYAM -> SemanticTone.MADHYAM
        else -> SemanticTone.SAVDHANI
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (slot.isVaraVela) "${slot.nameHi} (वार वेला)" else slot.nameHi,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
            )
            Text(TimeFormatters.formatRange(slot.startTime, slot.endTime), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SemanticStatusBadge(
            label = when (tone) {
                SemanticTone.SHUBH -> "शुभ"
                SemanticTone.MADHYAM -> "सामान्य"
                SemanticTone.SAVDHANI -> "सावधानी"
            },
            tone = tone
        )
    }
}
