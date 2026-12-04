package com.ebsoft.shollu.ui.screens.settings.health

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ebsoft.shollu.ui.theme.tabular
import com.ebsoft.shollu.ui.util.icon
import java.time.LocalTime
import java.util.Locale

/**
 * "Pusat Kesehatan Alarm" — the expandable Settings card rendering an [AlarmHealthReport].
 * Pure presentation preserving all accessibility, non-color-only, and honest-placeholder contracts.
 */
@Composable
internal fun AlarmHealthSection(
    report: AlarmHealthReport?,
    repairOutcome: RepairOutcome?,
    expanded: Boolean,
    stale: Boolean,
    refreshFailed: Boolean,
    isRepairing: Boolean,
    onToggleExpanded: () -> Unit,
    onRetryRefresh: () -> Unit,
    onRepair: () -> Unit,
    onRunVibrationTest: () -> Unit,
    onRemediation: (RemediationIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            HeaderRow(
                report = report,
                stale = stale,
                expanded = expanded,
                onToggleExpanded = onToggleExpanded
            )

            if (refreshFailed) {
                RefreshFailedRow(onRetryRefresh = onRetryRefresh)
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = spatialSpec) + fadeIn(animationSpec = effectsSpec),
                exit = shrinkVertically(animationSpec = spatialSpec) + fadeOut(animationSpec = effectsSpec)
            ) {
                Column {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    if (report == null) {
                        Text(
                            text = "Memeriksa status alarm…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        ReportBody(
                            report = report,
                            stale = stale,
                            repairOutcome = repairOutcome,
                            isRepairing = isRepairing,
                            onRepair = onRepair,
                            onRunVibrationTest = onRunVibrationTest,
                            onRemediation = onRemediation
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderRow(
    report: AlarmHealthReport?,
    stale: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val (badgeBg, badgeFg) = when {
        report == null -> colorScheme.surfaceContainerHigh to colorScheme.onSurfaceVariant
        report.readiness == AlarmReadiness.READY -> colorScheme.primaryContainer to colorScheme.onPrimaryContainer
        report.readiness == AlarmReadiness.DEGRADED -> colorScheme.tertiaryContainer to colorScheme.onTertiaryContainer
        else -> colorScheme.errorContainer to colorScheme.onErrorContainer
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(
                value = expanded,
                onValueChange = { changed -> if (changed != expanded) onToggleExpanded() }
            )
            .semantics {
                stateDescription = if (expanded) "Dibuka" else "Ditutup"
                if (expanded) {
                    collapse { onToggleExpanded(); true }
                } else {
                    expand { onToggleExpanded(); true }
                }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .background(badgeBg, RoundedCornerShape(12.dp))
        ) {
            Icon(
                imageVector = if (report == null) Icons.Rounded.HealthAndSafety else readinessIcon(report.readiness),
                contentDescription = null,
                tint = badgeFg,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                itemVerticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Pusat Kesehatan Alarm",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface
                )
                if (report != null) {
                    Surface(
                        shape = CircleShape,
                        color = badgeBg,
                        contentColor = badgeFg
                    ) {
                        Text(
                            text = readinessLabel(report.readiness),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = subtitleText(report, stale),
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun RefreshFailedRow(onRetryRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onRetryRefresh)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Error,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "Gagal memeriksa — ketuk untuk ulangi",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun ReportBody(
    report: AlarmHealthReport,
    stale: Boolean,
    repairOutcome: RepairOutcome?,
    isRepairing: Boolean,
    onRepair: () -> Unit,
    onRunVibrationTest: () -> Unit,
    onRemediation: (RemediationIntent) -> Unit
) {
    val activeIssues = report.checks.count {
        it.status == AlarmCheckStatus.DEGRADED ||
            it.status == AlarmCheckStatus.UNAVAILABLE ||
            it.status == AlarmCheckStatus.UNKNOWN
    }
    if (report.readiness != AlarmReadiness.READY &&
        report.headlineReason != null &&
        activeIssues > 1
    ) {
        val status = headlineCheck(report).status
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = checkContainerColor(status),
            contentColor = checkContentColor(status),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = checkIcon(status),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = reasonLabel(report.headlineReason).orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }

    if (report.checks.first { it.topic == AlarmHealthTopic.ARMED_FLEET }.status !=
        AlarmCheckStatus.UNKNOWN
    ) {
        Text(
            text = "Alarm sholat terpasang: ${report.armedTriggerCount} dari ${report.expectedTriggerCount}",
            style = MaterialTheme.typography.bodyMedium.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        report.checks.forEach { check ->
            CheckRow(check = check, onRemediation = onRemediation)
        }
    }

    val polarNote = polarExcludedNote(report.polarExcludedPrayers.map { it.displayName })
    if (polarNote != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = polarNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (report.upcomingTriggers.isNotEmpty()) {
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = previewHeaderLabel(report.cityName, report.timezoneLabel),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            report.upcomingTriggers.forEach { trigger ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = trigger.prayerType.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = previewTriggerLabel(trigger),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = trigger.firesAtCityWall.toLocalTime().toClockLabel(),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    repairOutcome?.let { outcome ->
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = repairOutcomeLabel(outcome),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = when (outcome) {
                is RepairOutcome.Success -> MaterialTheme.colorScheme.primary
                is RepairOutcome.Failure -> MaterialTheme.colorScheme.error
            }
        )
    }

    Spacer(modifier = Modifier.height(14.dp))

    Button(
        onClick = onRepair,
        enabled = !isRepairing,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
    ) {
        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Perbaiki Jadwal Alarm", fontWeight = FontWeight.Bold)
    }
    Spacer(modifier = Modifier.height(8.dp))
    FilledTonalButton(
        onClick = onRunVibrationTest,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Tes Getar Alarm (30 Detik)")
    }
}

@Composable
private fun CheckRow(
    check: AlarmHealthCheck,
    onRemediation: (RemediationIntent) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (check.status == AlarmCheckStatus.DEGRADED) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape)
            ) {
                Icon(
                    imageVector = checkIcon(check.status),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(15.dp)
                )
            }
        } else {
            Icon(
                imageVector = checkIcon(check.status),
                contentDescription = null,
                tint = checkIconTint(check.status),
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = topicLabel(check.topic),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            val reason = reasonLabel(check.reason)
            Text(
                text = reason ?: statusLabel(check.status),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (check.remediation != RemediationIntent.NONE) {
            FilledTonalButton(
                onClick = { onRemediation(check.remediation) },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = if (check.remediation == RemediationIntent.RUN_REPAIR) "Perbaiki" else "Buka",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Pure label/icon mapping (JVM-tested in AlarmHealthSectionLabelTest).
// ---------------------------------------------------------------------------

internal fun previewHeaderLabel(cityName: String, timezoneLabel: String): String =
    "Jadwal berikutnya · $cityName · $timezoneLabel"

internal fun polarExcludedNote(names: List<String>): String? =
    if (names.isEmpty()) null else "${names.joinToString(", ")} tidak dihitung di lintang ini"

private fun readinessIcon(readiness: AlarmReadiness): ImageVector = when (readiness) {
    AlarmReadiness.READY -> Icons.Rounded.CheckCircle
    AlarmReadiness.DEGRADED -> Icons.Rounded.Warning
    AlarmReadiness.BLOCKED -> Icons.Rounded.Error
}

private fun checkIcon(status: AlarmCheckStatus): ImageVector = when (status) {
    AlarmCheckStatus.HEALTHY -> Icons.Rounded.CheckCircle
    AlarmCheckStatus.DEGRADED -> Icons.Rounded.Warning
    AlarmCheckStatus.UNAVAILABLE -> Icons.Rounded.Error
    AlarmCheckStatus.NOT_APPLICABLE -> Icons.Rounded.Block
    AlarmCheckStatus.UNKNOWN -> Icons.AutoMirrored.Rounded.HelpOutline
}

@Composable
private fun checkIconTint(status: AlarmCheckStatus): Color = when (status) {
    AlarmCheckStatus.HEALTHY -> MaterialTheme.colorScheme.primary
    AlarmCheckStatus.DEGRADED -> MaterialTheme.colorScheme.onTertiaryContainer
    AlarmCheckStatus.UNAVAILABLE -> MaterialTheme.colorScheme.error
    AlarmCheckStatus.NOT_APPLICABLE, AlarmCheckStatus.UNKNOWN ->
        MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun checkContainerColor(status: AlarmCheckStatus): Color = when (status) {
    AlarmCheckStatus.HEALTHY -> MaterialTheme.colorScheme.primaryContainer
    AlarmCheckStatus.DEGRADED -> MaterialTheme.colorScheme.tertiaryContainer
    AlarmCheckStatus.UNAVAILABLE -> MaterialTheme.colorScheme.errorContainer
    AlarmCheckStatus.NOT_APPLICABLE, AlarmCheckStatus.UNKNOWN ->
        MaterialTheme.colorScheme.surfaceContainerHigh
}

@Composable
private fun checkContentColor(status: AlarmCheckStatus): Color = when (status) {
    AlarmCheckStatus.HEALTHY -> MaterialTheme.colorScheme.onPrimaryContainer
    AlarmCheckStatus.DEGRADED -> MaterialTheme.colorScheme.onTertiaryContainer
    AlarmCheckStatus.UNAVAILABLE -> MaterialTheme.colorScheme.onErrorContainer
    AlarmCheckStatus.NOT_APPLICABLE, AlarmCheckStatus.UNKNOWN ->
        MaterialTheme.colorScheme.onSurfaceVariant
}

private fun subtitleText(report: AlarmHealthReport?, stale: Boolean): String {
    if (report == null) return "Memeriksa status alarm…"
    return "Diperiksa ${report.evaluatedAtCityWall.toLocalTime().toClockLabel()} · " +
        report.timezoneLabel + if (stale) " · usang" else ""
}

private fun readinessLabel(readiness: AlarmReadiness): String = when (readiness) {
    AlarmReadiness.READY -> "Siap"
    AlarmReadiness.DEGRADED -> "Perlu tindakan"
    AlarmReadiness.BLOCKED -> "Ada masalah"
}

private fun statusLabel(status: AlarmCheckStatus): String = when (status) {
    AlarmCheckStatus.HEALTHY -> "Normal"
    AlarmCheckStatus.DEGRADED -> "Perlu tindakan"
    AlarmCheckStatus.UNAVAILABLE -> "Bermasalah"
    AlarmCheckStatus.NOT_APPLICABLE -> "Tidak berlaku"
    AlarmCheckStatus.UNKNOWN -> "Tidak diketahui"
}

private fun topicLabel(topic: AlarmHealthTopic): String = when (topic) {
    AlarmHealthTopic.EXACT_ALARM -> "Izin Alarm Presisi"
    AlarmHealthTopic.NOTIFICATIONS -> "Notifikasi"
    AlarmHealthTopic.BATTERY -> "Baterai"
    AlarmHealthTopic.BOOT_REPAIR -> "Perbaikan Setelah Reboot"
    AlarmHealthTopic.ARMED_FLEET -> "Jadwal Terpasang"
}

private fun reasonLabel(reason: AlarmHealthReason): String? = when (reason) {
    AlarmHealthReason.NONE -> null
    AlarmHealthReason.PROBE_UNKNOWN -> "Pemeriksaan sistem gagal; coba segarkan"
    AlarmHealthReason.EXACT_ALARM_NOT_GRANTED ->
        "Izin alarm presisi belum aktif; pengingat bisa terlambat"
    AlarmHealthReason.NOTIFICATIONS_APP_DENIED ->
        "Notifikasi dimatikan; getaran tetap berbunyi tanpa notifikasi"
    AlarmHealthReason.NOTIFICATIONS_CHANNEL_OFF -> "Kanal notifikasi sholat dimatikan"
    AlarmHealthReason.BATTERY_OPTIMIZED ->
        "Aplikasi masih dioptimalkan baterai; alarm bisa tertunda"
    AlarmHealthReason.BOOT_RECEIVER_DISABLED -> "Perbaikan otomatis setelah reboot dimatikan"
    AlarmHealthReason.FLEET_NOT_ARMED -> "Belum ada alarm sholat terpasang"
    AlarmHealthReason.FLEET_MISSING_SLOTS -> "Sebagian alarm sholat hilang"
    AlarmHealthReason.FLEET_STALE_SETTINGS ->
        "Jadwal terpasang tidak sesuai pengaturan terbaru"
}

private fun repairOutcomeLabel(outcome: RepairOutcome): String = when (outcome) {
    is RepairOutcome.Success -> "Perbaikan selesai — jadwal disegarkan"
    is RepairOutcome.Failure -> when (outcome.kind) {
        RepairFailureKind.PERMISSION_DENIED ->
            "Izin sistem menolak — periksa izin alarm presisi"
        RepairFailureKind.SCHEDULING_ERROR ->
            "Gagal menjadwalkan: ${outcome.detail ?: "tidak diketahui"}"
    }
}

private fun previewTriggerLabel(trigger: AlarmHealthTrigger): String {
    val prefix = when (trigger.kind) {
        TriggerKind.MAIN -> ""
        TriggerKind.PRE_PRAYER -> "Pra-Sholat "
    }
    return "$prefix${trigger.prayerType.displayName}"
}

private fun headlineCheck(report: AlarmHealthReport): AlarmHealthCheck =
    report.checks.firstOrNull { it.topic == report.headlineTopic }
        ?: report.checks.first()

private fun LocalTime.toClockLabel(): String =
    String.format(Locale.US, "%02d:%02d", hour, minute)
