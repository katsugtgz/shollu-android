package com.ebsoft.shollu.ui.screens.scheduler

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness3
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.ebsoft.shollu.SholluApplication
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ebsoft.shollu.data.db.entity.DaysOfWeek
import com.ebsoft.shollu.data.db.entity.ReminderEntity
import com.ebsoft.shollu.data.db.entity.ReminderType
import com.ebsoft.shollu.data.model.City
import com.ebsoft.shollu.data.repository.IReminderRepository
import com.ebsoft.shollu.receiver.AlarmTime
import com.ebsoft.shollu.receiver.ReminderAlarmScheduler
import com.ebsoft.shollu.ui.theme.ConnectedExclusiveToggleRow
import com.ebsoft.shollu.ui.theme.SholluSectionHeader
import com.ebsoft.shollu.ui.theme.segmentedCardShape
import com.ebsoft.shollu.ui.theme.sholluHeadlineSmallEmphasized
import com.ebsoft.shollu.ui.theme.sholluTitleLargeEmphasized
import com.ebsoft.shollu.ui.theme.tabular
import kotlinx.coroutines.launch

@Composable
fun SchedulerScreen(
    reminderRepository: IReminderRepository,
    selectedCity: City,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val appScope = (context.applicationContext as? SholluApplication)?.applicationScope ?: coroutineScope
    val reminders by reminderRepository.allReminders.collectAsState(initial = emptyList())
    var showAddSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val timezoneLabel = remember(selectedCity.timezone) { AlarmTime.timezoneLabel(selectedCity.timezone) }

    val presetReminders = remember(reminders) { reminders.filter { it.reminderType.isPreset } }
    val customReminders = remember(reminders) { reminders.filter { !it.reminderType.isPreset } }
    val activeCount = remember(reminders) { reminders.count { it.isEnabled } }

    fun toggleReminder(reminder: ReminderEntity, isChecked: Boolean) {
        appScope.launch {
            val updated = reminder.copy(isEnabled = isChecked)
            reminderRepository.updateReminder(updated)
            if (isChecked) {
                try {
                    ReminderAlarmScheduler.scheduleReminder(context, updated)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            } else {
                try {
                    ReminderAlarmScheduler.cancelReminder(context, updated.id)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        coroutineScope.launch {
            appScope.launch {
                reminderRepository.deleteReminder(reminder)
                try {
                    ReminderAlarmScheduler.cancelReminder(context, reminder.id)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }.join()
            val result = snackbarHostState.showSnackbar(
                message = "\"${reminder.title}\" dihapus",
                actionLabel = "Urungkan",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                appScope.launch {
                    val restoredId = reminderRepository.insertReminder(reminder.copy(id = 0))
                    val restored = if (restoredId > 0) reminder.copy(id = restoredId) else reminder
                    if (restored.isEnabled) {
                        try {
                            ReminderAlarmScheduler.scheduleReminder(context, restored)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }
        }
    }

    val layoutDirection = LocalLayoutDirection.current
    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomInset)
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.fillMaxSize()
    ) { scaffoldPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding),
            contentPadding = PaddingValues(
                start = startInset + 16.dp,
                top = topInset + 12.dp,
                end = endInset + 16.dp,
                bottom = bottomInset + 28.dp
            )
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pengingat Islami",
                                style = sholluHeadlineSmallEmphasized(),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Amalan sunnah otomatis dan pengingat kustom sesuai zona ${selectedCity.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { showAddSheet = true },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tambah",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Text(
                            text = "$activeCount aktif · $timezoneLabel",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }

            if (presetReminders.isNotEmpty()) {
                item {
                    SholluSectionHeader(title = "Amalan Sunnah")
                    Spacer(modifier = Modifier.height(8.dp))
                }

                itemsIndexed(presetReminders, key = { _, item -> item.id }) { index, reminder ->
                    ReminderItemCard(
                        reminder = reminder,
                        timezoneLabel = timezoneLabel,
                        shape = segmentedCardShape(index, presetReminders.size),
                        onToggle = { isChecked -> toggleReminder(reminder, isChecked) },
                        onDelete = {},
                        modifier = Modifier.padding(bottom = if (index < presetReminders.lastIndex) 2.dp else 0.dp)
                    )
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }

            item {
                SholluSectionHeader(title = "Pengingat Kustom")
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (customReminders.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        RoundedCornerShape(12.dp)
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Belum ada pengingat kustom",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Ketuk tombol + Tambah di atas untuk menjadwalkan doa, tilawah, atau agenda harian.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(customReminders, key = { _, item -> item.id }) { index, reminder ->
                    ReminderItemCard(
                        reminder = reminder,
                        timezoneLabel = timezoneLabel,
                        shape = segmentedCardShape(index, customReminders.size),
                        onToggle = { isChecked -> toggleReminder(reminder, isChecked) },
                        onDelete = { deleteReminder(reminder) },
                        modifier = Modifier.padding(bottom = if (index < customReminders.lastIndex) 2.dp else 0.dp)
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddReminderSheet(
            timezoneLabel = timezoneLabel,
            onDismiss = { showAddSheet = false },
            onSave = { title, desc, hour, minute, days ->
                appScope.launch {
                    val newReminder = ReminderEntity(
                        title = title,
                        description = desc,
                        timeHour = hour.coerceIn(0, 23),
                        timeMinute = minute.coerceIn(0, 59),
                        reminderType = ReminderType.CUSTOM,
                        daysOfWeek = DaysOfWeek.fromString(days),
                        isEnabled = true,
                        isMaxVibration = false
                    )
                    val id = reminderRepository.insertReminder(newReminder)
                    val saved = if (id > 0) newReminder.copy(id = id) else newReminder
                    try {
                        ReminderAlarmScheduler.scheduleReminder(context, saved)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                showAddSheet = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderItemCard(
    reminder: ReminderEntity,
    timezoneLabel: String,
    shape: Shape,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedTime = reminderClockLabel(reminder)
    val isPreset = reminder.reminderType.isPreset
    val colorScheme = MaterialTheme.colorScheme

    val cardContainer = if (reminder.isEnabled) {
        colorScheme.surfaceContainer
    } else {
        colorScheme.surfaceContainerLow
    }
    val badgeBg = if (reminder.isEnabled) {
        colorScheme.primaryContainer
    } else {
        colorScheme.surfaceContainerHigh
    }
    val badgeTint = if (reminder.isEnabled) {
        colorScheme.onPrimaryContainer
    } else {
        colorScheme.onSurfaceVariant
    }

    val scheduleText = if (reminder.reminderType == ReminderType.PRESET_TAHAJJUD) {
        formattedTime
    } else {
        "$formattedTime $timezoneLabel"
    }

    val rowToggleModifier = if (isPreset) {
        Modifier
            .clip(shape)
            .toggleable(
                value = reminder.isEnabled,
                role = Role.Switch,
                onValueChange = onToggle
            )
    } else {
        Modifier
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = cardContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(rowToggleModifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .background(badgeBg, RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = reminderIcon(reminder.reminderType),
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reminder.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (reminder.isEnabled) {
                            colorScheme.onSurface
                        } else {
                            colorScheme.onSurfaceVariant
                        }
                    )
                    if (reminder.description.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = reminder.description.replace("Hijriah", "Hijriyah"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        itemVerticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (reminder.isEnabled) {
                                colorScheme.secondaryContainer
                            } else {
                                colorScheme.surfaceContainerHigh
                            },
                            contentColor = if (reminder.isEnabled) {
                                colorScheme.onSecondaryContainer
                            } else {
                                colorScheme.onSurfaceVariant
                            }
                        ) {
                            Text(
                                text = scheduleText,
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = reminderRecurrenceLabel(reminder),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isPreset) {
                    Switch(
                        checked = reminder.isEnabled,
                        onCheckedChange = null
                    )
                } else {
                    Switch(
                        checked = reminder.isEnabled,
                        onCheckedChange = onToggle,
                        modifier = Modifier.semantics {
                            contentDescription = "Aktifkan ${reminder.title}"
                        }
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus ${reminder.title}",
                            tint = colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

private fun reminderIcon(type: ReminderType): ImageVector = when (type) {
    ReminderType.PRESET_ALKAHFI -> Icons.AutoMirrored.Rounded.MenuBook
    ReminderType.PRESET_SENIN_KAMIS -> Icons.Rounded.Bedtime
    ReminderType.PRESET_AYYAMUL_BIDH -> Icons.Rounded.Brightness3
    ReminderType.PRESET_TAHAJJUD -> Icons.Rounded.AutoAwesome
    ReminderType.PRESET_DHUHA -> Icons.Rounded.WbSunny
    ReminderType.CUSTOM -> Icons.Rounded.Alarm
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddReminderSheet(
    timezoneLabel: String,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var once by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var hourError by remember { mutableStateOf<String?>(null) }
    var minuteError by remember { mutableStateOf<String?>(null) }
    val hourField = remember { TimeFieldState(maxValue = 23, initialText = "06") }
    val minuteField = remember { TimeFieldState(maxValue = 59, initialText = "00") }
    var hourText by remember { mutableStateOf(hourField.text) }
    var minuteText by remember { mutableStateOf(minuteField.text) }
    val repeatChoices = remember { listOf(false, true) }
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Tambah Pengingat Kustom",
                style = sholluTitleLargeEmphasized(),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    titleError = null
                },
                label = { Text("Judul Agenda / Doa") },
                placeholder = { Text("Contoh: Membaca Al-Qur'an 1 Juz") },
                singleLine = true,
                isError = titleError != null,
                supportingText = titleError?.let { message -> { Text(message) } },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text("Catatan / Keterangan (Opsional)") },
                maxLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Waktu Pengingat (24 Jam · $timezoneLabel)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = hourText,
                    onValueChange = {
                        hourField.onValueChange(it)
                        hourText = hourField.text
                        hourError = null
                    },
                    label = { Text("Jam (0-23)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = hourError != null,
                    supportingText = hourError?.let { message -> { Text(message) } },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ":",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = 18.dp)
                )
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = {
                        minuteField.onValueChange(it)
                        minuteText = minuteField.text
                        minuteError = null
                    },
                    label = { Text("Menit (0-59)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = minuteError != null,
                    supportingText = minuteError?.let { message -> { Text(message) } },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            ConnectedExclusiveToggleRow(
                items = repeatChoices,
                selected = once,
                onSelect = { once = it },
                label = { isOnce -> if (isOnce) "Sekali saja" else "Setiap hari" }
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                ) {
                    Text("Batal", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        when (val result = validateReminderDraft(title, hourField.text, minuteField.text)) {
                            is ReminderDraftResult.Accepted -> {
                                val draft = CustomReminderDraft(
                                    title = title,
                                    description = desc,
                                    hour = result.hour,
                                    minute = result.minute,
                                    once = once
                                )
                                onSave(
                                    draft.title,
                                    draft.description,
                                    draft.hour,
                                    draft.minute,
                                    draft.daysRaw()
                                )
                            }
                            is ReminderDraftResult.Rejected -> {
                                titleError = result.titleError
                                hourError = result.hourError
                                minuteError = result.minuteError
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(2f)
                        .heightIn(min = 50.dp)
                ) {
                    Text("Simpan Pengingat", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
