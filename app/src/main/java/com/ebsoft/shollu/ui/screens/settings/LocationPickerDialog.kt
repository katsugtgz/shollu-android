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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import kotlin.math.abs

private const val CITY_COORDINATE_MATCH_EPSILON = 1e-6

internal fun filterCities(cities: List<City>, query: String): List<City> {
    val terms = query.trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (terms.isEmpty()) return cities
    return cities.filter { city ->
        val name = city.name.lowercase(Locale.ROOT)
        val province = city.province.lowercase(Locale.ROOT)
        terms.all { term -> term in name || term in province }
    }
}

internal fun findSelectedCatalogCity(
    cities: List<City>,
    selectedCity: City,
    isSelectedCityGps: Boolean = false
): City? {
    if (isSelectedCityGps || cities.isEmpty()) return null
    return cities.firstOrNull { city ->
        city.name.equals(selectedCity.name, ignoreCase = true) &&
            abs(city.latitude - selectedCity.latitude) <= CITY_COORDINATE_MATCH_EPSILON &&
            abs(city.longitude - selectedCity.longitude) <= CITY_COORDINATE_MATCH_EPSILON
    }
}

internal fun pinSelectedCityFirst(
    cities: List<City>,
    selectedCityId: Long?,
    query: String
): List<City> {
    if (query.isNotBlank() || cities.isEmpty() || selectedCityId == null) return cities
    val selectedIndex = cities.indexOfFirst { it.id == selectedCityId }
    if (selectedIndex <= 0) return cities
    return buildList(cities.size) {
        add(cities[selectedIndex])
        cities.forEachIndexed { index, city ->
            if (index != selectedIndex) add(city)
        }
    }
}

internal fun orderCitiesWithSelectedFirst(
    cities: List<City>,
    selectedCity: City,
    query: String,
    isSelectedCityGps: Boolean = false
): List<City> {
    if (query.isNotBlank() || cities.isEmpty()) return cities
    val selectedId = findSelectedCatalogCity(cities, selectedCity, isSelectedCityGps)?.id
    return pinSelectedCityFirst(cities, selectedId, query)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerDialog(
    cityRepository: CityRepository,
    selectedCity: City,
    isSelectedCityGps: Boolean = false,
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
    var previousQuery by remember { mutableStateOf("") }
    var gpsFixPending by remember { mutableStateOf(false) }

    val selectedCatalogCityId = remember(allCities, selectedCity, isSelectedCityGps) {
        findSelectedCatalogCity(allCities, selectedCity, isSelectedCityGps)?.id
    }
    val cities = remember(allCities, selectedCatalogCityId, query) {
        pinSelectedCityFirst(
            cities = filterCities(allCities, query),
            selectedCityId = selectedCatalogCityId,
            query = query
        )
    }
    val searchMessage = citySearchMessage(query, cities.size, catalogLoaded)
    val listState = rememberLazyListState()

    LaunchedEffect(query) {
        if (shouldResetCityListScrollOnQueryChange(previousQuery, query)) {
            listState.scrollToItem(0)
        }
        previousQuery = query
    }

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
    val isDarkSurface = colorScheme.surface.luminance() < 0.5f
    val unselectedCityBg = if (isDarkSurface) {
        colorScheme.surfaceContainer
    } else {
        colorScheme.surfaceContainerLowest
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp)
                .selectableGroup(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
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
            }

            item(key = "controls") {
                val gpsButton: @Composable (Modifier, Boolean) -> Unit = { btnModifier, compact ->
                    val gpsContentDescription = gpsButtonContentDescription(compact)
                    val gpsStateDescription = gpsButtonStateDescription(compact, gpsFixPending)
                    Button(
                        onClick = {
                            gpsFixPending = true
                            onAutoGpsClick()
                        },
                        enabled = !gpsFixPending,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = if (compact) 14.dp else 16.dp, vertical = 10.dp),
                        modifier = btnModifier
                            .heightIn(min = 50.dp)
                            .semantics {
                                if (gpsContentDescription != null) {
                                    contentDescription = gpsContentDescription
                                }
                                if (gpsStateDescription != null) {
                                    stateDescription = gpsStateDescription
                                }
                            }
                    ) {
                        if (gpsFixPending) {
                            SholluLoadingIndicator(
                                modifier = Modifier.size(20.dp),
                                color = colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null)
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

                Column(modifier = Modifier.padding(bottom = 10.dp)) {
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
                }
            }

            if (searchMessage != null) {
                item(key = "status") {
                    CityListStatus(
                        catalogLoaded = catalogLoaded,
                        statusMessage = searchMessage,
                        onClearQuery = { query = "" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp)
                    )
                }
            } else {
                itemsIndexed(cities, key = { _, city -> city.id }) { index, city ->
                    val shape = segmentedCardShape(index, cities.size, outerRadius = 20.dp)
                    val tzLabel = AlarmTime.timezoneLabel(city.timezone, city.country)
                    val isSelected = selectedCatalogCityId != null && city.id == selectedCatalogCityId
                    CityRow(
                        city = city,
                        tzLabel = tzLabel,
                        isSelected = isSelected,
                        shape = shape,
                        unselectedBg = unselectedCityBg,
                        onClick = { selectCity(city) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CityListStatus(
    catalogLoaded: Boolean,
    statusMessage: String,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier
) {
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
}

@Composable
private fun CityRow(
    city: City,
    tzLabel: String,
    isSelected: Boolean,
    shape: RoundedCornerShape,
    unselectedBg: Color,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = if (isSelected) colorScheme.primaryContainer else unselectedBg,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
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
