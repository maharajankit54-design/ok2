package com.vedicpanchang.feature.kundali

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.vedicpanchang.core.astrology.*
import com.vedicpanchang.core.data.db.KundaliDao
import com.vedicpanchang.core.data.db.KundaliProfileEntity
import com.vedicpanchang.core.designsystem.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KundaliScreen(
    kundaliDao: KundaliDao,
    defaultCity: CityLocation,
    onOpenCityPicker: ((CityLocation) -> Unit) -> Unit,
    onOpenConsultation: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedProfiles by kundaliDao.observeProfiles().collectAsState(initial = emptyList())

    var editingProfileId by remember { mutableStateOf<Long?>(null) }
    var name by remember { mutableStateOf("") }
    var dobText by remember { mutableStateOf("1995-08-15") }
    var tobText by remember { mutableStateOf("10:30") }
    var birthTimeUnknown by remember { mutableStateOf(false) }
    var birthCity by remember { mutableStateOf(defaultCity) }
    var setAsPrimary by remember { mutableStateOf(true) }
    var profileSearchQuery by remember { mutableStateOf("") }
    var profilePendingDelete by remember { mutableStateOf<KundaliProfileEntity?>(null) }

    var activeReport by remember { mutableStateOf<KundaliReport?>(null) }
    var resultSubTab by remember { mutableIntStateOf(0) } // 0=लग्न व D9, 1=ग्रह अंश, 2=दशा, 3=साढ़ेसाती
    var pdfMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("कुंडली व दशा", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary) }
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
            if (activeReport == null) {
                RoyalCard {
                    Text(
                        if (editingProfileId != null) "कुंडली विवरण संपादित करें" else "नई जन्म कुंडली बनाएँ (100% ऑफ़लाइन)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("नाम (वैकल्पिक)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dobText, onValueChange = { dobText = it }, label = { Text("जन्म तिथि (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (!birthTimeUnknown) {
                        OutlinedTextField(value = tobText, onValueChange = { tobText = it }, label = { Text("जन्म समय (HH:mm, 24 घंटे)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = birthTimeUnknown, onCheckedChange = { birthTimeUnknown = it })
                        Text("जन्म समय पता नहीं (सूर्योदय आधारित सीमित गणना)", style = MaterialTheme.typography.labelLarge)
                    }
                    RoyalOutlinedButton(
                        text = "जन्म स्थान: ${birthCity.nameHi} • बदलें",
                        onClick = { onOpenCityPicker { birthCity = it } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = setAsPrimary, onCheckedChange = { setAsPrimary = it })
                        Text("मुख्य प्रोफाइल बनाएँ ('आपका आज' हेतु)", style = MaterialTheme.typography.labelLarge)
                    }
                    RoyalPrimaryButton(
                        text = if (editingProfileId != null) "संशोधन सहेजें व कुंडली देखें" else "कुंडली बनाएँ व सहेजें",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val d = runCatching { LocalDate.parse(dobText.trim()) }.getOrDefault(LocalDate.of(1995, 8, 15))
                            val t = if (birthTimeUnknown) LocalTime.of(6, 0) else runCatching { LocalTime.parse(tobText.trim()) }.getOrDefault(LocalTime.of(10, 30))
                            val report = PersonalAstrologyCalculator.generateKundali(
                                name.ifBlank { "जातक" }, ZonedDateTime.of(d, t, birthCity.zoneId), birthCity, birthTimeUnknown
                            )
                            activeReport = report
                            val saveId = editingProfileId ?: 0L
                            editingProfileId = null
                            scope.launch(Dispatchers.IO) {
                                if (setAsPrimary) kundaliDao.clearPrimaryFlags()
                                kundaliDao.upsertProfile(
                                    KundaliProfileEntity(
                                        id = saveId,
                                        name = report.nativeName,
                                        birthDateIso = d.toString(),
                                        birthTimeIso = t.toString(),
                                        birthTimeUnknown = birthTimeUnknown,
                                        cityId = birthCity.id,
                                        cityNameHi = birthCity.nameHi,
                                        latitude = birthCity.latitude,
                                        longitude = birthCity.longitude,
                                        timezoneId = birthCity.timezoneId,
                                        isPrimary = setAsPrimary
                                    )
                                )
                            }
                        }
                    )
                }

                // Unlimited Saved Local Profiles with Search, Edit, and Confirm-Delete
                if (savedProfiles.isNotEmpty()) {
                    val filtered = savedProfiles.filter {
                        profileSearchQuery.isBlank() ||
                            it.name.contains(profileSearchQuery, ignoreCase = true) ||
                            it.cityNameHi.contains(profileSearchQuery, ignoreCase = true)
                    }
                    RoyalCard {
                        Text("सहेजी गई कुंडलियाँ (${savedProfiles.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(
                            value = profileSearchQuery,
                            onValueChange = { profileSearchQuery = it },
                            label = { Text("नाम या शहर से खोजें") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        filtered.forEach { prof ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        val d = runCatching { LocalDate.parse(prof.birthDateIso) }.getOrDefault(LocalDate.of(1995, 1, 1))
                                        val t = runCatching { LocalTime.parse(prof.birthTimeIso) }.getOrDefault(LocalTime.NOON)
                                        val c = CityLocation(prof.cityId, prof.cityNameHi, prof.cityNameHi, "", prof.latitude, prof.longitude, prof.timezoneId)
                                        activeReport = PersonalAstrologyCalculator.generateKundali(prof.name, ZonedDateTime.of(d, t, c.zoneId), c, prof.birthTimeUnknown)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = if (prof.isPrimary) "${prof.name} (मुख्य)" else prof.name,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text("${prof.birthDateIso} • ${prof.birthTimeIso} • ${prof.cityNameHi}", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                IconButton(onClick = {
                                    editingProfileId = prof.id
                                    name = prof.name
                                    dobText = prof.birthDateIso
                                    tobText = prof.birthTimeIso
                                    birthTimeUnknown = prof.birthTimeUnknown
                                    birthCity = CityLocation(prof.cityId, prof.cityNameHi, prof.cityNameHi, "", prof.latitude, prof.longitude, prof.timezoneId)
                                    setAsPrimary = prof.isPrimary
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "संपादित करें")
                                }
                                IconButton(onClick = { profilePendingDelete = prof }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "हटाएँ")
                                }
                            }
                        }
                    }
                }
            } else {
                val report = activeReport!!
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { activeReport = null }) { Text("< नई कुंडली") }
                    Text(report.nativeName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }

                if (report.birthTimeUnknown) {
                    SemanticStatusBadge("नोट: जन्म समय अज्ञात — लग्न व भाव अनुमानित हैं", SemanticTone.MADHYAM)
                }

                RoyalSegmentedSwitch(
                    options = listOf("लग्न व D9", "ग्रह अंश", "दशा", "साढ़ेसाती"),
                    selectedIndex = resultSubTab,
                    onSelect = { resultSubTab = it }
                )

                when (resultSubTab) {
                    0 -> {
                        val d1ByHouse = remember(report) { report.planets.groupBy { it.houseFromLagna } }
                        val d9ByHouse = remember(report) {
                            report.planets.groupBy { ((it.navamshaRashiIndex - report.navamshaLagnaRashiIndex + 12) % 12) + 1 }
                        }
                        RoyalCard {
                            NorthIndianKundaliCanvas("लग्न कुंडली (D1) — किसी भाव को स्पर्श करें", report.lagnaRashiIndex, d1ByHouse)
                        }
                        RoyalCard {
                            NorthIndianKundaliCanvas("नवमांश कुंडली (D9)", report.navamshaLagnaRashiIndex, d9ByHouse)
                        }
                    }
                    1 -> {
                        RoyalCard {
                            Text("ग्रह स्पष्ट (लाहिड़ी अयनांश %.2f°)".format(report.ayanamsaDeg), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            report.planets.forEach { p ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${p.planet.hindiName} ${if (p.isRetrograde) "(व)" else ""}${if (p.isCombust) "*" else ""}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.28f))
                                    Text("${p.rashiHi} ${p.formatDms()}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(0.36f))
                                    Text("${p.nakshatraHi}-${p.pada} (भाव ${p.houseFromLagna})", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(0.36f))
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                    2 -> {
                        RoyalCard {
                            Text("विंशोत्तरी महादशा क्रम (365.2425 दिन/वर्ष)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            report.mahadashas.forEach { md ->
                                Text("${md.lordHi} महादशा: ${md.startDate} से ${md.endDate}", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                                md.antardashas.take(3).forEach { ad ->
                                    Text("   • ${ad.lordHi} अंतर्दशा: ${ad.startDate} – ${ad.endDate}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    3 -> {
                        RoyalCard {
                            Text("शनि साढ़ेसाती एवं ढैय्या (वक्री पुनरागमन सहित)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            report.sadeSatiPhases.take(15).forEach { s ->
                                val tag = if (s.isRetrogradeReentry) " [वक्री पुनरागमन]" else ""
                                Text("${s.phaseNameHi}$tag", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                Text("${s.startDate} से ${s.endDate}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }

                RoyalPrimaryButton(
                    text = "5-पृष्ठ शाही कुंडली PDF बनाएँ",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            val pdfFile = withContext(Dispatchers.IO) {
                                RoyalKundaliPdfGenerator.generate5PagePdf(context, report)
                            }
                            pdfMessage = "PDF सहेजी गई: ${pdfFile.name}"
                            runCatching {
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "application/pdf")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "कुंडली PDF खोलें"))
                            }
                        }
                    }
                )
                pdfMessage?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = VedicColors.ShubhText) }
                RoyalOutlinedButton(
                    text = "विस्तृत व्यक्तिगत परामर्श (1-ऑन-1)",
                    onClick = onOpenConsultation,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    profilePendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { profilePendingDelete = null },
            title = { Text("कुंडली हटाएँ?") },
            text = { Text("क्या आप '${target.name}' की सहेजी गई कुंडली स्थायी रूप से हटाना चाहते हैं?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch(Dispatchers.IO) { kundaliDao.deleteProfile(target) }
                    profilePendingDelete = null
                }) { Text("हाँ, हटाएँ", color = VedicColors.SavdhaniText) }
            },
            dismissButton = { TextButton(onClick = { profilePendingDelete = null }) { Text("रद्द करें") } }
        )
    }
}
