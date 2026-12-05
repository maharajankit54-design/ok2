package com.vedicpanchang.feature.more

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vedicpanchang.core.astrology.*
import com.vedicpanchang.core.config.AppBrandConfig
import com.vedicpanchang.core.data.backup.JsonBackupManager
import com.vedicpanchang.core.data.db.FamilyTithiDao
import com.vedicpanchang.core.data.db.FamilyTithiEntity
import com.vedicpanchang.core.data.db.ReminderConfigEntity
import com.vedicpanchang.core.data.db.ReminderDao
import com.vedicpanchang.core.designsystem.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

enum class MoreDestination {
    HUB, CALENDAR, FAMILY_TITHI, SHARE_STUDIO, REMINDERS, CONSULTATION, BACKUP, SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    initialDestination: MoreDestination = MoreDestination.HUB,
    malaSharePayload: MalaSharePayload? = null,
    city: CityLocation,
    ekadashiTradition: EkadashiTradition,
    onEkadashiTraditionChange: (EkadashiTradition) -> Unit,
    familyTithiDao: FamilyTithiDao,
    reminderDao: ReminderDao,
    backupManager: JsonBackupManager
) {
    var dest by remember(initialDestination) { mutableStateOf(initialDestination) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Text(
                        text = when (dest) {
                            MoreDestination.HUB -> "अधिक व सेटिंग्स"
                            MoreDestination.CALENDAR -> "हिंदू कैलेंडर व एकादशी"
                            MoreDestination.FAMILY_TITHI -> "परिवार तिथि डायरी"
                            MoreDestination.SHARE_STUDIO -> "शेयर कार्ड स्टूडियो"
                            MoreDestination.REMINDERS -> "रिमाइंडर केंद्र"
                            MoreDestination.CONSULTATION -> "व्यक्तिगत परामर्श"
                            MoreDestination.BACKUP -> "1-टैप लोकल बैकअप"
                            MoreDestination.SETTINGS -> "सेटिंग्स व DPDP गोपनीयता"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                navigationIcon = {
                    if (dest != MoreDestination.HUB) {
                        TextButton(onClick = { dest = MoreDestination.HUB }) { Text("< वापस") }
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
            when (dest) {
                MoreDestination.HUB -> {
                    val items = listOf(
                        Triple(MoreDestination.CALENDAR, "1. हिंदू कैलेंडर व त्योहार", "मासिक ग्रिड, स्मार्त/वैष्णव एकादशी व पारण (हरिवासर छोड़कर)"),
                        Triple(MoreDestination.FAMILY_TITHI, "2. परिवार तिथि डायरी", "जन्मदिन व बरसी का 10-वर्षीय अंग्रेजी दिनांक + पितृपक्ष श्राद्ध"),
                        Triple(MoreDestination.SHARE_STUDIO, "3. शेयर कार्ड स्टूडियो", "1:1 ग्रुप व 9:16 स्टेटस: पंचांग, एकादशी, चौघड़िया, नाम जप"),
                        Triple(MoreDestination.REMINDERS, "4. रिमाइंडर केंद्र", "दशमी संध्या एकादशी, पारण, चौघड़िया, पंचांग व ब्रह्ममुहूर्त जप"),
                        Triple(MoreDestination.CONSULTATION, "5. व्यक्तिगत परामर्श", "सीधा 1-ऑन-1 लाइव परामर्श (Play-Compliant, बिना पॉपअप)"),
                        Triple(MoreDestination.BACKUP, "6. 1-टैप लोकल बैकअप व रिस्टोर", "जप संख्या, संकल्प, कुंडली व तिथि डायरी का SAF JSON बैकअप"),
                        Triple(MoreDestination.SETTINGS, "7. सेटिंग्स, गणना व DPDP गोपनीयता", "अयनांश जानकारी व 1-टैप 'मेरा सारा डेटा स्थायी रूप से हटाएँ'")
                    )
                    items.forEach { (d, title, sub) ->
                        RoyalCard(onClick = { dest = d }) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(sub, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                MoreDestination.CALENDAR -> HinduCalendarView(city, ekadashiTradition, onEkadashiTraditionChange)
                MoreDestination.FAMILY_TITHI -> FamilyTithiView(city, familyTithiDao)
                MoreDestination.SHARE_STUDIO -> ShareStudioView(city, malaSharePayload)
                MoreDestination.REMINDERS -> ReminderCenterView(reminderDao)
                MoreDestination.CONSULTATION -> ConsultationView()
                MoreDestination.BACKUP -> BackupRestoreView(backupManager)
                MoreDestination.SETTINGS -> SettingsPrivacyView(backupManager)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HinduCalendarView(
    city: CityLocation,
    tradition: EkadashiTradition,
    onTraditionChange: (EkadashiTradition) -> Unit
) {
    var monthDate by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1)) }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, EKADASHI, PURNIMA_AMAVASYA
    val ekadashis = remember(monthDate, city, tradition) {
        PersonalAstrologyCalculator.calculateMonthEkadashis(monthDate.year, monthDate.monthValue, city, tradition)
    }
    val monthDays = remember(monthDate, city) {
        (1..monthDate.lengthOfMonth()).map { d ->
            val ld = monthDate.withDayOfMonth(d)
            ld to PanchangCalculator.calculatePanchang(ld, city)
        }
    }

    RoyalCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { monthDate = monthDate.minusMonths(1) }) { Text("< पिछला") }
            Text("${monthDate.month} ${monthDate.year}", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { monthDate = monthDate.plusMonths(1) }) { Text("अगला >") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = tradition == EkadashiTradition.SMARTA, onClick = { onTraditionChange(EkadashiTradition.SMARTA) }, label = { Text("स्मार्त एकादशी") })
            FilterChip(selected = tradition == EkadashiTradition.VAISHNAVA, onClick = { onTraditionChange(EkadashiTradition.VAISHNAVA) }, label = { Text("वैष्णव एकादशी") })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = filterMode == "ALL", onClick = { filterMode = "ALL" }, label = { Text("सभी") })
            FilterChip(selected = filterMode == "EKADASHI", onClick = { filterMode = "EKADASHI" }, label = { Text("एकादशी") })
            FilterChip(selected = filterMode == "PURNIMA_AMAVASYA", onClick = { filterMode = "PURNIMA_AMAVASYA" }, label = { Text("पूर्णिमा/अमावस्या") })
        }
    }

    // 7-Column Month Grid
    RoyalCard {
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("रवि", "सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि").forEach { d ->
                Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        val firstOffset = monthDate.dayOfWeek.value % 7
        val totalCells = firstOffset + monthDays.size
        val rows = (totalCells + 6) / 7
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (c in 0 until 7) {
                    val idx = r * 7 + c - firstOffset
                    if (idx in monthDays.indices) {
                        val (ld, p) = monthDays[idx]
                        val isEk = p.tithi.index == 11 || p.tithi.index == 26
                        val isPa = p.tithi.index == 15 || p.tithi.index == 30
                        val highlight = (filterMode == "ALL" && (isEk || isPa)) ||
                            (filterMode == "EKADASHI" && isEk) ||
                            (filterMode == "PURNIMA_AMAVASYA" && isPa)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (highlight) VedicColors.MadhyamBg else MaterialTheme.colorScheme.surface)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${ld.dayOfMonth}", style = MaterialTheme.typography.labelLarge, fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal)
                                Text(p.tithi.nameHi.take(4), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    ekadashis.forEach { ek ->
        val hoursUntilParana = Duration.between(ZonedDateTime.now(city.zoneId), ek.paranaStart).toHours()
        RoyalCard {
            Text(ek.nameHi, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text("व्रत दिनांक: ${ek.date}", style = MaterialTheme.typography.bodyLarge)
            Text("हरिवासर समाप्ति: ${ek.hariVasaraEnd.toLocalTime()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SemanticStatusBadge("पारण समय: ${ek.paranaStart.toLocalTime()} – ${ek.paranaEnd.toLocalTime()}", SemanticTone.SHUBH)
            if (hoursUntilParana > 0) {
                Text("पारण प्रारंभ होने में लगभग $hoursUntilParana घंटे शेष", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun FamilyTithiView(city: CityLocation, dao: FamilyTithiDao) {
    val scope = rememberCoroutineScope()
    val saved by dao.observeAll().collectAsState(initial = emptyList())
    var person by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf("1990-05-12") }
    var eventType by remember { mutableStateOf("जन्मदिन") }
    var remind7 by remember { mutableStateOf(true) }
    var remind1 by remember { mutableStateOf(true) }
    var preview10Yr by remember { mutableStateOf<List<FamilyTithiOccurrence>>(emptyList()) }
    var pitrupakshaNote by remember { mutableStateOf<String?>(null) }

    RoyalCard {
        Text("नई परिवार तिथि जोड़ें", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(value = person, onValueChange = { person = it }, label = { Text("व्यक्ति का नाम") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("अंग्रेजी दिनांक (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = eventType == "जन्मदिन", onClick = { eventType = "जन्मदिन" }, label = { Text("जन्मदिन") })
            FilterChip(selected = eventType == "बरसी / पुण्यतिथि", onClick = { eventType = "बरसी / पुण्यतिथि" }, label = { Text("बरसी / पुण्यतिथि") })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = remind7, onCheckedChange = { remind7 = it })
            Text("7 दिन पूर्व", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(12.dp))
            Checkbox(checked = remind1, onCheckedChange = { remind1 = it })
            Text("1 दिन पूर्व रिमाइंडर", style = MaterialTheme.typography.labelLarge)
        }
        RoyalPrimaryButton(
            text = "तिथि निकालें व सहेजें (10 वर्ष)",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val d = runCatching { LocalDate.parse(dateIso.trim()) }.getOrDefault(LocalDate.of(1990, 5, 12))
                val p = PanchangCalculator.calculatePanchang(d, city)
                preview10Yr = PersonalAstrologyCalculator.findNext10YearsFamilyTithi(d, LocalDate.now().year, city)
                pitrupakshaNote = if (eventType.startsWith("बरसी")) {
                    "पितृपक्ष श्राद्ध तिथि: आश्विन कृष्ण ${p.tithi.nameHi} (प्रत्येक वर्ष पितृपक्ष में)"
                } else null
                if (person.isNotBlank()) {
                    scope.launch(Dispatchers.IO) {
                        dao.upsert(
                            FamilyTithiEntity(
                                personName = person.trim(),
                                eventTypeHi = eventType,
                                originalDateIso = d.toString(),
                                masaHi = p.masaPurnimantaHi,
                                pakshaHi = p.pakshaHi,
                                tithiHi = p.tithi.nameHi,
                                remind7DaysBefore = remind7,
                                remind1DayBefore = remind1
                            )
                        )
                    }
                }
            }
        )
    }
    pitrupakshaNote?.let {
        RoyalCard(containerColor = VedicColors.Parchment) {
            Text("पितृपक्ष श्राद्ध ट्रैकर", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(it, style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (preview10Yr.isNotEmpty()) {
        RoyalCard {
            Text("आगामी 10 वर्षों की अंग्रेजी तिथियाँ (अधिक मास सजग)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            preview10Yr.forEach { occ ->
                Text("${occ.year}: ${occ.englishDate} (${occ.masaHi} ${occ.pakshaHi} ${occ.tithiHi})", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    saved.forEach { item ->
        RoyalCard {
            Text("${item.personName} (${item.eventTypeHi})", style = MaterialTheme.typography.titleMedium)
            Text("${item.masaHi} • ${item.pakshaHi} • ${item.tithiHi}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ShareStudioView(city: CityLocation, malaSharePayload: MalaSharePayload?) {
    val context = LocalContext.current
    val todayP = remember(city) { PanchangCalculator.calculatePanchang(LocalDate.now(), city) }
    var format by remember { mutableStateOf(ShareCardFormat.STATUS_9_16) }
    var templateIdx by remember { mutableIntStateOf(0) } // 0=Panchang, 1=Ekadashi, 2=Choghadiya, 3=Naam Jap
    var hideJapCount by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    RoyalCard {
        Text("कार्ड प्रकार व आकार चुनें", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = format == ShareCardFormat.SQUARE_1_1, onClick = { format = ShareCardFormat.SQUARE_1_1 }, label = { Text("1:1 ग्रुप") })
            FilterChip(selected = format == ShareCardFormat.STATUS_9_16, onClick = { format = ShareCardFormat.STATUS_9_16 }, label = { Text("9:16 स्टेटस") })
        }
        val templates = listOf("दैनिक पंचांग", "एकादशी पारण", "शुभ चौघड़िया", "राधा नाम जप")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            templates.take(2).forEachIndexed { i, label ->
                FilterChip(selected = templateIdx == i, onClick = { templateIdx = i }, label = { Text(label) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            templates.drop(2).forEachIndexed { idx, label ->
                val i = idx + 2
                FilterChip(selected = templateIdx == i, onClick = { templateIdx = i }, label = { Text(label) })
            }
        }
        if (templateIdx == 3) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = hideJapCount, onCheckedChange = { hideJapCount = it })
                Text("माला कार्ड पर 'संख्या छुपाएँ' (विनम्र भाव)", style = MaterialTheme.typography.labelLarge)
            }
        }
        RoyalPrimaryButton(
            text = "कार्ड बनाएँ और गैलरी में सहेजें",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val (title, sub, lines) = when (templateIdx) {
                    0 -> Triple(
                        "आज का वैदिक पंचांग",
                        "${todayP.vaarHi} • ${todayP.city.nameHi} • संवत ${todayP.vikramSamvat}",
                        listOf(
                            "${todayP.masaPurnimantaHi} • ${todayP.pakshaHi} • ${todayP.tithi.nameHi}",
                            "नक्षत्र: ${todayP.nakshatra.nameHi} • योग: ${todayP.yoga.nameHi}",
                            "दिशाशूल: ${todayP.dishaShool.directionHi}",
                            "परिहार: ${todayP.dishaShool.pariharHi}"
                        )
                    )
                    1 -> Triple(
                        "एकादशी व्रत एवं पारण",
                        "${todayP.masaPurnimantaHi} • ${todayP.city.nameHi}",
                        listOf("हरिवासर छोड़कर शुद्ध पारण समय", "स्मार्त व वैष्णव पंचांग अनुसार", "ॐ नमो भगवते वासुदेवाय")
                    )
                    2 -> Triple(
                        "आज के शुभ चौघड़िया",
                        "${todayP.vaarHi} • ${todayP.city.nameHi}",
                        todayP.dayChoghadiya.filter { it.tone == TrafficLightStatus.SHUBH }.take(4).map {
                            "${it.nameHi}: ${it.startTime.toLocalTime()} – ${it.endTime.toLocalTime()}"
                        }
                    )
                    else -> {
                        val mName = malaSharePayload?.mantraName ?: "श्री राधा"
                        val malas = malaSharePayload?.completedMalas ?: 1L
                        Triple(
                            "$mName नाम जप साधना",
                            "${todayP.vaarHi} • ${todayP.date}",
                            listOf(
                                if (hideJapCount) "आज मैंने भक्तिभाव से $mName नाम जप किया।" else "आज $malas माला (${malas * 108} जप) अर्पित — राधे राधे!",
                                "नित्य नाम स्मरण ही परम शांति का मार्ग है।"
                            )
                        )
                    }
                }
                val bmp = ShareCardRenderer.renderCard(context, format, title, sub, lines)
                val uri = ShareCardRenderer.saveBitmapToGallery(context, bmp, "VedicCard_${todayP.date}_$templateIdx")
                statusMsg = if (uri != null) "कार्ड सुरक्षित सहेजा गया! (Safe-Zone Watermark सहित)" else "सहेजने में त्रुटि"
            }
        )
        RoyalOutlinedButton(
            text = "WhatsApp / अन्य ऐप पर शेयर करें",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val (title, sub, lines) = when (templateIdx) {
                    0 -> Triple("आज का पंचांग", "${todayP.date} • ${city.nameHi}", listOf("तिथि: ${todayP.tithi.nameHi}", "नक्षत्र: ${todayP.nakshatra.nameHi}", "योग: ${todayP.yoga.nameHi}", "राहुकाल: ${todayP.rahuKaal.startTime.toLocalTime()} – ${todayP.rahuKaal.endTime.toLocalTime()}"))
                    1 -> Triple("एकादशी व्रत एवं पारण", "${todayP.masaPurnimantaHi} • ${city.nameHi}", listOf("हरिवासर छोड़कर शुद्ध पारण समय", "स्मार्त व वैष्णव पंचांग अनुसार", "ॐ नमो भगवते वासुदेवाय"))
                    2 -> Triple("आज के शुभ चौघड़िया", "${todayP.vaarHi} • ${city.nameHi}", todayP.dayChoghadiya.filter { it.tone == TrafficLightStatus.SHUBH }.take(4).map { "${it.nameHi}: ${it.startTime.toLocalTime()} – ${it.endTime.toLocalTime()}" })
                    else -> {
                        val mName = malaSharePayload?.mantraName ?: "श्री राधा"
                        val malas = malaSharePayload?.completedMalas ?: 1L
                        Triple("$mName नाम जप साधना", "${todayP.vaarHi} • ${todayP.date}", listOf(if (hideJapCount) "आज मैंने भक्तिभाव से $mName नाम जप किया।" else "आज $malas माला (${malas * 108} जप) अर्पित — राधे राधे!", "नित्य नाम स्मरण ही परम शांति का मार्ग है।"))
                    }
                }
                val bmp = ShareCardRenderer.renderCard(context, format, title, sub, lines)
                val uri = ShareCardRenderer.saveBitmapToGallery(context, bmp, "VedicShare_${todayP.date}_$templateIdx")
                if (uri != null) {
                    ShareCardRenderer.launchShareIntent(context, uri, "$title — ${AppBrandConfig.shareWatermark()}")
                } else {
                    statusMsg = "शेयर करने के लिए कार्ड नहीं बन सका"
                }
            }
        )
        statusMsg?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = VedicColors.ShubhText) }
    }
}

@Composable
private fun ReminderCenterView(dao: ReminderDao) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configs by dao.observeAll().collectAsState(initial = emptyList())
    val exactAllowed = ReminderScheduler.canScheduleExactAlarms(context)
    var notifGranted by remember { mutableStateOf(ReminderScheduler.hasNotificationPermission(context)) }
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
    }

    if (!exactAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        RoyalCard(containerColor = VedicColors.MadhyamBg) {
            Text("सटीक समय अलर्ट (Android 14+)", style = MaterialTheme.typography.titleMedium)
            Text("एकादशी पारण और चौघड़िया के सटीक समय पर अलर्ट पाने हेतु 'Exact Alarms' की अनुमति दें, अन्यथा सामान्य बैकग्राउंड रिमाइंडर चलेगा।")
            RoyalOutlinedButton(text = "सेटिंग्स खोलें", onClick = {
                runCatching { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) }
            })
        }
    }

    val defaults = listOf(
        ReminderConfigEntity("EKADASHI_EVE", "दशमी संध्या एकादशी अलर्ट (सायं 4–7 बजे)", true, 17, 0),
        ReminderConfigEntity("PARANA", "द्वादशी पारण रिमाइंडर", true, 6, 30),
        ReminderConfigEntity("CHOGHADIYA", "शुभ चौघड़िया अलर्ट", false, 9, 0),
        ReminderConfigEntity("MORNING_PANCHANG", "प्रातः दैनिक पंचांग (प्रातः 6:30)", false, 6, 30),
        ReminderConfigEntity("BRAHMAMUHURTA_JAP", "ब्रह्ममुहूर्त / संध्या नाम जप (प्रातः 4:30)", false, 4, 30)
    )
    val merged = defaults.map { def -> configs.firstOrNull { it.key == def.key } ?: def }

    merged.forEach { cfg ->
        RoyalCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(cfg.titleHi, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(
                    checked = cfg.enabled,
                    onCheckedChange = { on ->
                        scope.launch(Dispatchers.IO) { dao.upsert(cfg.copy(enabled = on)) }
                        if (on) ReminderScheduler.scheduleDailyWorkFallback(context, cfg.key, cfg.titleHi)
                        else ReminderScheduler.cancelReminder(context, cfg.key)
                    }
                )
            }
        }
    }
}

@Composable
private fun ConsultationView() {
    val context = LocalContext.current
    RoyalCard {
        Text("व्यक्तिगत लाइव ज्योतिषीय परामर्श (1-ऑन-1)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text("${AppBrandConfig.BRAND_NAME} — ${AppBrandConfig.EXPERT_NAME}", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
        Text("स्थान: ${AppBrandConfig.CONSULTATION_CITY}", style = MaterialTheme.typography.bodyMedium)
        Text("परामर्श समय: ${AppBrandConfig.CONSULTATION_HOURS}", style = MaterialTheme.typography.bodyMedium)
        Text("यह एक लाइव, अनरिकॉर्डेड व्यक्तिगत परामर्श सेवा है। ऐप के भीतर कोई डिजिटल पेवॉल या जबरन पॉपअप नहीं है।", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        RoyalPrimaryButton(
            text = "WhatsApp पर समय बुक करें (${AppBrandConfig.WHATSAPP_NUMBER})",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val uri = Uri.parse("https://wa.me/${AppBrandConfig.WHATSAPP_DIGITS_ONLY}")
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(AppBrandConfig.MANDATORY_DISCLAIMER_HINDI, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BackupRestoreView(backupManager: JsonBackupManager) {
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf<String?>(null) }

    val createDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val res = backupManager.exportToUri(uri)
                msg = res.fold(
                    onSuccess = { "बैकअप सफल! कुल $it मुख्य रिकॉर्ड सुरक्षित किए गए।" },
                    onFailure = { "बैकअप त्रुटि: ${it.message}" }
                )
            }
        }
    }
    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = backupManager.importFromUri(uri)
                msg = res.fold(
                    onSuccess = { "रिस्टोर सफल! ${it.mantras.size} मंत्र व ${it.kundaliProfiles.size} कुंडलियाँ पुनः प्राप्त।" },
                    onFailure = { "रिस्टोर त्रुटि: ${it.message}" }
                )
            }
        }
    }

    RoyalCard {
        Text("1-टैप लोकल JSON बैकअप व रिस्टोर (बिना लॉगिन)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text("आपका सारा जप इतिहास, संकल्प, सहेजी गई कुंडलियाँ और परिवार तिथि डायरी एक सुरक्षित JSON फ़ाइल में सहेजें।", style = MaterialTheme.typography.bodyMedium)
        RoyalPrimaryButton(text = "बैकअप फ़ाइल बनाएँ (Export JSON)", modifier = Modifier.fillMaxWidth(), onClick = {
            createDoc.launch("VedicPanchang_Backup_${LocalDate.now()}.json")
        })
        RoyalOutlinedButton(text = "बैकअप से रिस्टोर करें (Import JSON)", modifier = Modifier.fillMaxWidth(), onClick = {
            openDoc.launch(arrayOf("application/json"))
        })
        msg?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = VedicColors.ShubhText) }
    }
}

@Composable
private fun SettingsPrivacyView(backupManager: JsonBackupManager) {
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var deletedDone by remember { mutableStateOf(false) }

    RoyalCard {
        Text("गणना पद्धति", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text("• अयनांश: मानक लाहिड़ी / चित्रापक्ष (23.857° @ J2000.0 + अयनांश गति)", style = MaterialTheme.typography.bodyMedium)
        Text("• सूर्योदय: ऊपरी बिंब (-0.8333°), सूर्योदय-से-सूर्योदय वैदिक दिवस", style = MaterialTheme.typography.bodyMedium)
        Text("• विंशोत्तरी दशा: 365.2425 दिन/वर्ष (ग्रेगोरियन सौर वर्ष)", style = MaterialTheme.typography.bodyMedium)
    }

    RoyalCard {
        Text("DPDP गोपनीयता व डेटा नियंत्रण", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(AppBrandConfig.DPDP_PRIVACY_SUMMARY_HINDI, style = MaterialTheme.typography.bodyMedium)
        Text(AppBrandConfig.MANDATORY_DISCLAIMER_HINDI, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(
            onClick = { confirmDelete = true },
            colors = ButtonDefaults.buttonColors(containerColor = VedicColors.SavdhaniText),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Text("मेरा सारा डेटा स्थायी रूप से हटाएँ")
        }
        if (deletedDone) {
            Text("आपका सारा स्थानीय डेटा स्थायी रूप से हटा दिया गया है।", color = VedicColors.SavdhaniText, style = MaterialTheme.typography.labelLarge)
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("क्या आप सुनिश्चित हैं?") },
            text = { Text("इससे आपके फ़ोन से सभी जप संख्या, संकल्प, कुंडलियाँ और परिवार तिथियाँ स्थायी रूप से मिट जाएँगी।") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        backupManager.deleteAllUserData()
                        deletedDone = true
                        confirmDelete = false
                    }
                }) { Text("हाँ, सब हटाएँ", color = VedicColors.SavdhaniText) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("रद्द करें") } }
        )
    }
}
