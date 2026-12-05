package com.vedicpanchang.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vedicpanchang.core.astrology.CityLocation
import com.vedicpanchang.core.data.city.CityDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun OfflineCityPickerDialog(
    cityDao: CityDao,
    onSelect: (CityLocation) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val defaultCities by cityDao.observeDefaultCities().collectAsState(initial = emptyList())
    var searchResults by remember { mutableStateOf<List<CityLocation>>(emptyList()) }

    LaunchedEffect(query, defaultCities) {
        searchResults = if (query.isBlank()) {
            defaultCities.map { it.toDomain() }
        } else {
            withContext(Dispatchers.IO) {
                cityDao.searchCities(query.trim()).map { it.toDomain() }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("शहर चुनें (ऑफ़लाइन)", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("शहर या राज्य खोजें (हिंदी/English)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(searchResults, key = { it.id }) { city ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(city) }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                        ) {
                            Text("${city.nameHi} (${city.nameEn})", style = MaterialTheme.typography.bodyLarge)
                            Text(city.stateHi, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("बंद करें") }
        }
    )
}
