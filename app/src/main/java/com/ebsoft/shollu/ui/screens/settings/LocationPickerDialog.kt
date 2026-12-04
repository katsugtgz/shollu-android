package com.ebsoft.shollu.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ebsoft.shollu.data.model.City
import com.ebsoft.shollu.data.repository.CityRepository
import com.ebsoft.shollu.receiver.AlarmTime
import com.ebsoft.shollu.ui.theme.SholluLoadingIndicator
import com.ebsoft.shollu.ui.theme.segmentedCardShape
import com.ebsoft.shollu.ui.theme.sholluTitleLargeEmphasized
import com.ebsoft.shollu.ui.theme.tabular
import kotlinx.coroutines.flow.map
import java.util.Locale

internal fun filterCities(cities: List<City>, query: String): List<City> {
    val terms = query.trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (terms.isEmpty()) return cities
    return cities.filter { city ->
        val name = city.name.lowercase(Locale.ROOT)
        val province = city.province.lowercase(Locale.ROOT)
        terms.all { term -> term in name || term in province }
    }
}

internal fun orderCitiesWithSelectedFirst(cities: List<City>, selectedCity: City, query: String): List<City> {
    if (query.isNotBlank() || cities.isEmpty()) return cities
    val selectedIndex = cities.indexOfFirst { it.name.equals(selectedCity.name, ignoreCase = true) }
    if (selectedIndex <= 0) return cities
    return buildList(cities.size) {
        add(cities[selectedIndex])
        cities.forEachIndexed { index, city ->
            if (index != selectedIndex) add(city)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerDialog(
    cityRepository: CityRepository,
    selectedCity: City,
    onCitySelected: (City) -> Unit,
    onAutoGpsClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val catalogFlow = remember(cityRepository) {
        cityRepository.allCities.map<List<City>, List<City>?> { it }
    }
    val catalog by catalogFlow.collectAsState(initial = null)
    val catalogLoaded = isCatalogLoaded(catalog)
    val allCities = catalog.orEmpty()
    var query by remember { mutableStateOf("") }
    var gpsFixPending by remember { mutableStateOf(false) }

    val cities = remember(allCities, selectedCity, query) {
        orderCitiesWithSelectedFirst(
            cities = filterCities(allCities, query),
            selectedCity = selectedCity,
            query = query
        )
    }
    val searchMessage = citySearchMessage(query, cities.size, catalogLoaded)

    val selectCity: (City) -> Unit = { city ->
        if (cityTapCommitsImmediately(gpsFixPending)) {
            onCitySelected(city)
            onDismiss()
        }
    }

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val isCompactHeight = LocalConfiguration.current.screenHeightDp < 500
    val colorScheme = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pilih Kota / Lokasi",
                        style = sholluTitleLargeEmphasized(),
                        color = colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Menentukan koordinat hisab dan zona waktu sholat",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup",
                        tint = colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val gpsButton: @Composable (Modifier, Boolean) -> Unit = { btnModifier, compact ->
                Button(
                    onClick = {
                        gpsFixPending = true
                        onAutoGpsClick()
                    },
                    enabled = !gpsFixPending,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = if (compact) 14.dp else 16.dp, vertical = 10.dp),
                    modifier = btnModifier.heightIn(min = 50.dp)
                ) {
                    if (gpsFixPending) {
                        SholluLoadingIndicator(
                            modifier = Modifier.size(20.dp),
                            color = colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.MyLocation, contentDescription = if (compact) "Deteksi GPS" else null)
                    }
                    if (!compact) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (gpsFixPending) "Mendeteksi GPS…" else "Deteksi Otomatis via GPS",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            val searchInput: @Composable (Modifier) -> Unit = { fieldModifier ->
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari kota atau provinsi…") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Bersihkan pencarian")
                            }
                        }
                    },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colorScheme.surfaceContainerHighest,
                        unfocusedContainerColor = colorScheme.surfaceContainerHighest,
                        disabledContainerColor = colorScheme.surfaceContainerHighest,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    shape = CircleShape,
                    modifier = fieldModifier
                )
            }

            if (isCompactHeight) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    searchInput(Modifier.weight(1f))
                    gpsButton(Modifier, true)
                }
            } else {
                gpsButton(Modifier.fillMaxWidth(), false)
                Spacer(modifier = Modifier.height(10.dp))
                searchInput(Modifier.fillMaxWidth())
            }

            Spacer(modifier = Modifier.height(12.dp))

            CityList(
                cities = cities,
                selectedCity = selectedCity,
                catalogLoaded = catalogLoaded,
                statusMessage = searchMessage,
                onCityClick = selectCity,
                onClearQuery = { query = "" },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun CityList(
    cities: List<City>,
    selectedCity: City,
    catalogLoaded: Boolean,
    statusMessage: String?,
    onCityClick: (City) -> Unit,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (statusMessage != null) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                if (!catalogLoaded) {
                    SholluLoadingIndicator(
                        modifier = Modifier.size(36.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (catalogLoaded) {
                    FilledTonalButton(
                        onClick = onClearQuery,
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Reset pencarian", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        return
    }

    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val unselectedCityBg = if (isDarkSurface) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    LazyColumn(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .selectableGroup(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        itemsIndexed(cities, key = { _, city -> city.id }) { index, city ->
            val shape = segmentedCardShape(index, cities.size, outerRadius = 20.dp)
            val tzLabel = AlarmTime.timezoneLabel(city.timezone)
            val isSelected = city.name.equals(selectedCity.name, ignoreCase = true)
            val colorScheme = MaterialTheme.colorScheme

            Surface(
                shape = shape,
                color = if (isSelected) colorScheme.primaryContainer else unselectedCityBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .clickable { onCityClick(city) }
                    .semantics {
                        selected = isSelected
                        role = Role.RadioButton
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                if (isSelected) colorScheme.primary else colorScheme.secondaryContainer,
                                RoundedCornerShape(10.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationCity,
                            contentDescription = null,
                            tint = if (isSelected) colorScheme.onPrimary else colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = city.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            // Keep "• <country>" phrasing required by CI release gate
                            text = "${city.province} • ${city.country}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelected) {
                                colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            } else {
                                colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatCoordinates(city.latitude, city.longitude),
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = if (isSelected) {
                                colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                            } else {
                                colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) colorScheme.surface.copy(alpha = 0.85f) else colorScheme.surfaceContainerHigh,
                        modifier = Modifier.widthIn(min = 48.dp)
                    ) {
                        Text(
                            text = tzLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (isSelected) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Lokasi aktif",
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
