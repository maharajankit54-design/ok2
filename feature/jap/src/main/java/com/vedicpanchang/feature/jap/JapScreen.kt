package com.vedicpanchang.feature.jap

import android.app.Activity
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vedicpanchang.core.astrology.PanchangDay
import com.vedicpanchang.core.designsystem.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.roundToInt

private data class FloatingMantraParticle(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val createdAt: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JapScreen(
    viewModel: JapViewModel,
    todayPanchang: PanchangDay,
    amoledNightMode: Boolean,
    onToggleAmoled: (Boolean) -> Unit,
    onOpenMalaShareCard: (String, Long, Boolean) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0=जप माला, 1=लिखित जप, 2=नित्य पाठ
    var blackoutFocusMode by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showCustomStartDialog by remember { mutableStateOf(false) }
    var showManualSyncDialog by remember { mutableStateOf(false) }
    var showSankalpDialog by remember { mutableStateOf(false) }
    var showResetHoldDialog by remember { mutableStateOf(false) }
    var showAddMantraDialog by remember { mutableStateOf(false) }
    var showMalaShareDialog by remember { mutableStateOf(false) }
    var hideCountOnShare by remember { mutableStateOf(false) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    val context = LocalContext.current
    val mantras by viewModel.mantras.collectAsState()
    val activeMantra by viewModel.activeMantra.collectAsState()
    val todayCount by viewModel.todayCount.collectAsState()
    val sankalps by viewModel.activeSankalps.collectAsState()
    val undoUntil by viewModel.lastUndoAvailableUntil.collectAsState()

    // Double-tap Back exit protection during active chanting
    BackHandler(enabled = selectedSubTab == 0 || blackoutFocusMode) {
        val now = System.currentTimeMillis()
        if (blackoutFocusMode) {
            blackoutFocusMode = false
        } else if (now - lastBackPressMs > 2000L) {
            lastBackPressMs = now
            Toast.makeText(context, "बाहर निकलने के लिए फिर से बैक दबाएँ", Toast.LENGTH_SHORT).show()
        }
    }

    // Keep screen on + dim brightness during Brahmamuhurta Blackout Focus Mode
    DisposableEffect(blackoutFocusMode) {
        val window = (context as? Activity)?.window
        val prevBrightness = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if (blackoutFocusMode && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window.attributes = window.attributes.apply { screenBrightness = 0.05f }
        }
        onDispose {
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                window.attributes = window.attributes.apply { screenBrightness = prevBrightness }
            }
        }
    }

    if (blackoutFocusMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .systemBarsPadding()
                .pointerInput(activeMantra?.id) {
                    while (true) {
                        awaitPointerEventScope {
                            awaitFirstDown(requireUnconsumed = false)
                            viewModel.incrementTap(context, 1L, "TAP")
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(activeMantra?.nameHi ?: "राधा", style = MaterialTheme.typography.headlineSmall, color = VedicColors.AmoledSoftGold)
                Text("${activeMantra?.currentSessionCount ?: 0}", style = MaterialTheme.typography.displaySmall.copy(fontSize = 48.sp), color = VedicColors.AmoledSoftGold)
                Text("माला: ${(activeMantra?.currentSessionCount ?: 0) / 108} • मनका: ${(activeMantra?.currentSessionCount ?: 0) % 108}/108", color = VedicColors.AmoledMutedSand)
                Spacer(Modifier.height(32.dp))
                TextButton(onClick = { blackoutFocusMode = false }) {
                    Text("ब्लैकआउट मोड बंद करें", color = VedicColors.AmoledMutedSand)
                }
            }
        }
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("जप व साधना", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary) },
                actions = {
                    IconButton(onClick = { onToggleAmoled(!amoledNightMode) }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            if (amoledNightMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "रात्रि जप मोड",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "विकल्प")
                        }
                        DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                            DropdownMenuItem(text = { Text("ब्लैकआउट एकाग्र मोड (AMOLED)") }, onClick = { showOverflowMenu = false; blackoutFocusMode = true })
                            DropdownMenuItem(text = { Text("प्रारंभिक संख्या सेट करें (Custom Start)") }, onClick = { showOverflowMenu = false; showCustomStartDialog = true })
                            DropdownMenuItem(text = { Text("संकल्प लक्ष्य बनाएँ") }, onClick = { showOverflowMenu = false; showSankalpDialog = true })
                            DropdownMenuItem(text = { Text("सत्र रीसेट (3-सेकंड लॉक)") }, onClick = { showOverflowMenu = false; showResetHoldDialog = true })
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RoyalSegmentedSwitch(
                options = listOf("जप माला", "लिखित जप", "नित्य पाठ"),
                selectedIndex = selectedSubTab,
                onSelect = { selectedSubTab = it }
            )

            when (selectedSubTab) {
                0 -> JapMalaContent(
                    mantras = mantras,
                    activeMantra = activeMantra,
                    todayCount = todayCount,
                    sankalpTarget = sankalps.firstOrNull()?.targetTotalCount,
                    chantsPerMin = sankalps.firstOrNull()?.chantsPerMinute ?: 30,
                    undoAvailable = System.currentTimeMillis() < undoUntil,
                    onSelectMantra = viewModel::selectMantra,
                    onAddMantra = { showAddMantraDialog = true },
                    onTapDown = { viewModel.incrementTap(context, 1L, "TAP") },
                    onManualSync = { showManualSyncDialog = true },
                    onUndo = viewModel::undoLastTap,
                    onShareMala = { showMalaShareDialog = true }
                )
                1 -> LikhitJapTab(
                    mantraName = activeMantra?.nameHi ?: "राधा",
                    todayCount = todayCount,
                    onCompleteStroke = { viewModel.incrementTap(context, 1L, "LIKHIT") }
                )
                2 -> NityaPathTab(todayPanchang = todayPanchang)
            }
        }
    }

    // Dialog 1: Custom Starting Count (20, 100, 1,00,000+)
    if (showCustomStartDialog) {
        var input by remember { mutableStateOf((activeMantra?.lifetimeCount ?: 0L).toString()) }
        AlertDialog(
            onDismissRequest = { showCustomStartDialog = false },
            title = { Text("प्रारंभिक जप संख्या सेट करें") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("पहले की गई जप संख्या (जैसे 20, 100, 11000 या 100000) दर्ज करें:")
                    OutlinedTextField(value = input, onValueChange = { input = it.filter(Char::isDigit) }, label = { Text("कुल प्रारंभिक संख्या") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    input.toLongOrNull()?.let { viewModel.setCustomStartingCount(it) }
                    showCustomStartDialog = false
                }) { Text("सहेजें") }
            },
            dismissButton = { TextButton(onClick = { showCustomStartDialog = false }) { Text("रद्द करें") } }
        )
    }

    // Dialog 2: Manual '+ जोड़ें' Physical Mala Sync with optional Date Backdating
    if (showManualSyncDialog) {
        var customAdd by remember { mutableStateOf("") }
        var backdateIso by remember { mutableStateOf(LocalDate.now().toString()) }
        AlertDialog(
            onDismissRequest = { showManualSyncDialog = false },
            title = { Text("+ जोड़ें (भौतिक माला सिंक)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(108L, 540L, 1080L).forEach { preset ->
                            AssistChip(
                                onClick = {
                                    viewModel.incrementTap(context, preset, "MANUAL_SYNC", backdateIso.trim().ifBlank { LocalDate.now().toString() })
                                    showManualSyncDialog = false
                                },
                                label = { Text("+$preset") }
                            )
                        }
                    }
                    OutlinedTextField(value = customAdd, onValueChange = { customAdd = it.filter(Char::isDigit) }, label = { Text("अन्य संख्या जोड़ें") })
                    OutlinedTextField(value = backdateIso, onValueChange = { backdateIso = it }, label = { Text("दिनांक (वैकल्पिक बैकडेट YYYY-MM-DD)") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    customAdd.toLongOrNull()?.takeIf { it > 0 }?.let {
                        viewModel.incrementTap(context, it, "MANUAL_SYNC", backdateIso.trim().ifBlank { LocalDate.now().toString() })
                    }
                    showManualSyncDialog = false
                }) { Text("जोड़ें") }
            },
            dismissButton = { TextButton(onClick = { showManualSyncDialog = false }) { Text("बंद करें") } }
        )
    }

    // Dialog 3: 3-Second Press-and-Hold Reset Lock (Current session ONLY)
    if (showResetHoldDialog) {
        var holdProgress by remember { mutableFloatStateOf(0f) }
        var isHolding by remember { mutableStateOf(false) }
        LaunchedEffect(isHolding) {
            if (isHolding) {
                val start = System.currentTimeMillis()
                while (isHolding && holdProgress < 1f) {
                    holdProgress = ((System.currentTimeMillis() - start) / 3000f).coerceIn(0f, 1f)
                    if (holdProgress >= 1f) {
                        viewModel.resetCurrentSessionOnly()
                        showResetHoldDialog = false
                    }
                    delay(40)
                }
            } else {
                holdProgress = 0f
            }
        }
        AlertDialog(
            onDismissRequest = { showResetHoldDialog = false },
            title = { Text("सत्र रीसेट सुरक्षा लॉक") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("केवल वर्तमान सत्र शून्य होगा — कुल आजीवन जप सुरक्षित रहेगा। पुष्टि हेतु नीचे बटन को 3 सेकंड दबाए रखें:")
                    LinearProgressIndicator(progress = { holdProgress }, modifier = Modifier.fillMaxWidth())
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(VedicColors.SavdhaniBg)
                            .border(1.dp, VedicColors.SavdhaniBorder, RoundedCornerShape(14.dp))
                            .pointerInput(Unit) {
                                while (true) {
                                    awaitPointerEventScope {
                                        awaitFirstDown()
                                        isHolding = true
                                        waitForUpOrCancellation()
                                        isHolding = false
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("3 सेकंड दबाए रखें — रीसेट करें", color = VedicColors.SavdhaniText, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showResetHoldDialog = false }) { Text("रद्द करें") } }
        )
    }

    // Dialog 4: Sankalp Goal Date Calculator with Presets
    if (showSankalpDialog) {
        var target by remember { mutableStateOf("125000") }
        var days by remember { mutableStateOf("40") }
        var cpm by remember { mutableStateOf("30") }
        AlertDialog(
            onDismissRequest = { showSankalpDialog = false },
            title = { Text("नया जप संकल्प व लक्ष्य कैलकुलेटर") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip(onClick = { target = "125000"; days = "40" }, label = { Text("1.25 लाख") })
                        AssistChip(onClick = { target = "10000000"; days = "365" }, label = { Text("1 करोड़") })
                        AssistChip(onClick = { days = "108" }, label = { Text("108 दिन") })
                    }
                    OutlinedTextField(value = target, onValueChange = { target = it.filter(Char::isDigit) }, label = { Text("लक्ष्य संख्या") })
                    OutlinedTextField(value = days, onValueChange = { days = it.filter(Char::isDigit) }, label = { Text("दिन (11/21/40/108)") })
                    OutlinedTextField(value = cpm, onValueChange = { cpm = it.filter(Char::isDigit) }, label = { Text("जप गति (प्रति मिनट)") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.createSankalp(
                        "संकल्प अनुष्ठान",
                        target.toLongOrNull() ?: 125000L,
                        days.toIntOrNull() ?: 40,
                        cpm.toIntOrNull() ?: 30
                    )
                    showSankalpDialog = false
                }) { Text("संकल्प आरंभ करें") }
            },
            dismissButton = { TextButton(onClick = { showSankalpDialog = false }) { Text("रद्द करें") } }
        )
    }

    // Dialog 5: Custom Mantra
    if (showAddMantraDialog) {
        var name by remember { mutableStateOf("") }
        var start by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAddMantraDialog = false },
            title = { Text("नया कस्टम मंत्र जोड़ें") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("मंत्र का नाम") })
                    OutlinedTextField(value = start, onValueChange = { start = it.filter(Char::isDigit) }, label = { Text("प्रारंभिक संख्या (वैकल्पिक)") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addCustomMantra(name, start.toLongOrNull() ?: 0L)
                    showAddMantraDialog = false
                }) { Text("जोड़ें") }
            },
            dismissButton = { TextButton(onClick = { showAddMantraDialog = false }) { Text("रद्द करें") } }
        )
    }

    // Dialog 6: Mala Status Share Card with 'संख्या छुपाएँ' humble toggle
    if (showMalaShareDialog) {
        val mName = activeMantra?.nameHi ?: "राधा"
        val malas = todayCount / 108
        AlertDialog(
            onDismissRequest = { showMalaShareDialog = false },
            title = { Text("माला स्टेटस शेयर कार्ड") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (hideCountOnShare) "आज मैंने श्री $mName नाम जप साधना की।" else "आज मैंने $malas माला ($todayCount) श्री $mName नाम जप किया।",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hideCountOnShare, onCheckedChange = { hideCountOnShare = it })
                        Text("संख्या छुपाएँ (विनम्र भाव)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showMalaShareDialog = false
                    onOpenMalaShareCard(mName, malas, hideCountOnShare)
                }) { Text("9:16 कार्ड बनाएँ") }
            },
            dismissButton = { TextButton(onClick = { showMalaShareDialog = false }) { Text("बंद करें") } }
        )
    }
}

@Composable
private fun ColumnScope.JapMalaContent(
    mantras: List<com.vedicpanchang.core.data.db.JapMantraEntity>,
    activeMantra: com.vedicpanchang.core.data.db.JapMantraEntity?,
    todayCount: Long,
    sankalpTarget: Long?,
    chantsPerMin: Int,
    undoAvailable: Boolean,
    onSelectMantra: (Long) -> Unit,
    onAddMantra: () -> Unit,
    onTapDown: () -> Unit,
    onManualSync: () -> Unit,
    onUndo: () -> Unit,
    onShareMala: () -> Unit
) {
    val particles = remember { mutableStateListOf<FloatingMantraParticle>() }
    var animTick by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(particles.size) {
        while (particles.isNotEmpty()) {
            animTick = System.currentTimeMillis()
            particles.removeAll { animTick - it.createdAt > 750L }
            delay(32L)
        }
    }

    // Mantra Selector Row
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        mantras.take(3).forEach { m ->
            FilterChip(
                selected = m.id == activeMantra?.id,
                onClick = { onSelectMantra(m.id) },
                label = { Text(m.nameHi) }
            )
        }
        AssistChip(onClick = onAddMantra, label = { Text("+ मंत्र") })
    }

    // Compact Stats Strip
    RoyalCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text("आज: $todayCount (${todayCount / 108} माला)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                val graceTag = if (activeMantra?.graceUsedThisWeek == true) " (विश्राम सक्रिय)" else ""
                Text("कुल: ${activeMantra?.lifetimeCount ?: 0} • Streak: ${activeMantra?.currentStreakDays ?: 0} दिन$graceTag", style = MaterialTheme.typography.labelLarge)
                if (sankalpTarget != null && activeMantra != null) {
                    val remaining = (sankalpTarget - activeMantra.lifetimeCount).coerceAtLeast(0L)
                    val dailyRate = (chantsPerMin * 30).coerceAtLeast(108)
                    val estDate = LocalDate.now().plusDays((remaining / dailyRate).coerceAtLeast(0L))
                    Text("संकल्प: $sankalpTarget • अनुमानित पूर्ण: $estDate", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AssistChip(onClick = onManualSync, label = { Text("+ जोड़ें") })
                if (undoAvailable) {
                    AssistChip(onClick = onUndo, label = { Text("-1 सुधार") })
                }
            }
        }
    }

    // Lower 65-75% ACTION_DOWN Full Tap Zone with rising mantra particles at touch coordinates
    val risePx = with(LocalDensity.current) { 96.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            .pointerInput(activeMantra?.id, activeMantra?.nameHi) {
                while (true) {
                    awaitPointerEventScope {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val now = System.currentTimeMillis()
                        particles.add(
                            FloatingMantraParticle(
                                id = now,
                                x = down.position.x,
                                y = down.position.y,
                                text = activeMantra?.nameHi ?: "राधा",
                                createdAt = now
                            )
                        )
                        onTapDown()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(activeMantra?.nameHi ?: "राधा", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp), color = MaterialTheme.colorScheme.primary)
            Text("${(activeMantra?.currentSessionCount ?: 0L) % 108L} / 108", style = MaterialTheme.typography.displaySmall.copy(fontSize = 44.sp), color = MaterialTheme.colorScheme.onSurface)
            Text("सत्र माला: ${(activeMantra?.currentSessionCount ?: 0L) / 108L} • कहीं भी स्पर्श करें या वॉल्यूम बटन दबाएँ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Rising Mantra Animation Particles at exact touch coordinates
        particles.forEach { p ->
            val progress = ((animTick - p.createdAt) / 750f).coerceIn(0f, 1f)
            Text(
                text = p.text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            (p.x - 40f).roundToInt(),
                            (p.y - progress * risePx - 20f).roundToInt()
                        )
                    }
                    .alpha(1f - progress)
            )
        }

        TextButton(onClick = onShareMala, modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("माला स्टेटस")
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun ColumnScope.LikhitJapTab(
    mantraName: String,
    todayCount: Long,
    onCompleteStroke: () -> Unit
) {
    var typedInput by remember { mutableStateOf("") }
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    RoyalCard {
        Text("लिखित जप ($mantraName) • आज: $todayCount", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text("नीचे उंगली से '$mantraName' लिखें (स्ट्रोक्स पूर्ण होते ही '+1' होगा) या कीबोर्ड से लिखें:", style = MaterialTheme.typography.labelLarge)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(VedicColors.KundaliCanvasFill)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset -> currentStroke = listOf(offset) },
                    onDrag = { change, _ ->
                        change.consume()
                        currentStroke = currentStroke + change.position
                    },
                    onDragEnd = {
                        if (currentStroke.size > 4) strokes.add(currentStroke)
                        currentStroke = emptyList()
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val all = strokes + listOf(currentStroke)
            all.forEach { pts ->
                if (pts.size > 1) {
                    val path = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        pts.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(path, color = VedicColors.TempleMaroon, style = Stroke(width = 9f, cap = StrokeCap.Round))
                }
            }
        }
        Text(
            text = mantraName,
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 56.sp),
            color = VedicColors.HairlineGold.copy(alpha = 0.4f),
            modifier = Modifier.align(Alignment.Center)
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RoyalOutlinedButton(text = "साफ़ करें", onClick = { strokes.clear() }, modifier = Modifier.weight(1f))
        RoyalPrimaryButton(
            text = "पूर्ण (+1 जप)",
            onClick = {
                val totalPts = strokes.sumOf { it.size }
                if (totalPts >= 10 || typedInput.isNotBlank()) {
                    onCompleteStroke()
                    strokes.clear()
                    typedInput = ""
                }
            },
            modifier = Modifier.weight(1f)
        )
    }
    OutlinedTextField(
        value = typedInput,
        onValueChange = {
            typedInput = it
            if (it.trim() == mantraName) {
                onCompleteStroke()
                typedInput = ""
            }
        },
        label = { Text("या टाइप करें: $mantraName") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    )
}

@Composable
private fun ColumnScope.NityaPathTab(todayPanchang: PanchangDay) {
    val items = remember(todayPanchang) { NityaPathContent.allTexts(todayPanchang) }
    var selectedItem by remember { mutableStateOf<NityaPathItem?>(null) }
    var showRadha28 by remember { mutableStateOf(false) }
    var radha28Index by remember { mutableIntStateOf(0) }
    var showBhavarth by remember { mutableStateOf(false) }
    var repeatCount by remember { mutableIntStateOf(1) }
    var readerFontSp by remember { mutableFloatStateOf(18f) }
    var autoScroll by remember { mutableStateOf(false) }
    var nightReader by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    LaunchedEffect(autoScroll, selectedItem) {
        while (autoScroll && selectedItem != null) {
            if (scrollState.value < scrollState.maxValue) {
                scrollState.scrollTo(scrollState.value + 2)
            }
            delay(45L)
        }
    }

    if (showRadha28) {
        RoyalCard {
            Text("श्री राधा 28 नाम (टैप-टू-नेक्स्ट)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(NityaPathContent.RADHA_28_NAMES[radha28Index], style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoyalOutlinedButton(text = "वापस", onClick = { showRadha28 = false })
                RoyalPrimaryButton(text = "अगला नाम (${radha28Index + 1}/28)", onClick = { radha28Index = (radha28Index + 1) % 28 })
            }
        }
        return
    }

    if (selectedItem != null) {
        val item = selectedItem!!
        val bg = if (nightReader) Color.Black else MaterialTheme.colorScheme.surface
        val fg = if (nightReader) VedicColors.AmoledSoftGold else MaterialTheme.colorScheme.onSurface

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { autoScroll = false; selectedItem = null }) { Text("< सूची") }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(selected = autoScroll, onClick = { autoScroll = !autoScroll }, label = { Text("ऑटो-स्क्रॉल") })
                FilterChip(selected = nightReader, onClick = { nightReader = !nightReader }, label = { Text("रात्रि") })
                AssistChip(onClick = { repeatCount = if (repeatCount >= 11) 1 else repeatCount + 1 }, label = { Text("$repeatCount/11") })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("अक्षर:", style = MaterialTheme.typography.labelLarge)
            Slider(value = readerFontSp, onValueChange = { readerFontSp = it }, valueRange = 15f..28f, modifier = Modifier.weight(1f))
        }
        Column(modifier = Modifier.weight(1f).verticalScroll(scrollState)) {
            RoyalCard(containerColor = bg) {
                Text(item.titleHi, style = MaterialTheme.typography.headlineSmall, color = if (nightReader) VedicColors.AmoledSoftGold else MaterialTheme.colorScheme.primary)
                Text(item.textHi, fontSize = readerFontSp.sp, lineHeight = (readerFontSp * 1.55f).sp, color = fg)
                if (item.bhavarthHi != null) {
                    TextButton(onClick = { showBhavarth = !showBhavarth }) {
                        Text(if (showBhavarth) "भावार्थ छुपाएँ" else "सरल हिंदी भावार्थ देखें")
                    }
                    if (showBhavarth) {
                        Text(item.bhavarthHi, fontSize = (readerFontSp - 1f).sp, lineHeight = (readerFontSp * 1.45f).sp, color = fg.copy(alpha = 0.85f))
                    }
                }
            }
        }
    } else {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEach { item ->
                RoyalCard(onClick = { selectedItem = item }) {
                    Text(item.titleHi, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(item.subtitleHi, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            RoyalCard(onClick = { showRadha28 = true }) {
                Text("श्री राधा 28 नाम", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text("टैप-टू-नेक्स्ट ध्यान विधि • 100% ऑफ़लाइन", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
