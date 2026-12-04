package com.ebsoft.shollu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ebsoft.shollu.data.model.PrayerType
import com.ebsoft.shollu.ui.screens.home.PrayerSlotStatus
import com.ebsoft.shollu.ui.screens.home.isObligatoryPrayer
import com.ebsoft.shollu.ui.theme.ExpressiveBadgeShape
import com.ebsoft.shollu.ui.theme.SholluExpressiveBadge
import com.ebsoft.shollu.ui.theme.sholluTitleMediumEmphasized
import com.ebsoft.shollu.ui.theme.tabular
import com.ebsoft.shollu.ui.util.icon

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrayerCard(
    prayerType: PrayerType,
    timeFormatted: String,
    isNext: Boolean,
    modifier: Modifier = Modifier,
    status: PrayerSlotStatus = if (isNext) PrayerSlotStatus.NEXT else PrayerSlotStatus.UPCOMING,
    shape: Shape = MaterialTheme.shapes.medium
) {
    val prayerName = prayerType.displayName
    val icon: ImageVector = prayerType.icon
    val colorScheme = MaterialTheme.colorScheme
    val isObligatory = isObligatoryPrayer(prayerType)
    val isPassed = status == PrayerSlotStatus.PASSED

    val containerColor = when {
        isNext -> colorScheme.primaryContainer
        isObligatory && !isPassed -> colorScheme.surfaceContainer
        else -> colorScheme.surfaceContainerLow
    }

    val titleColor = when {
        isNext -> colorScheme.onPrimaryContainer
        isPassed -> colorScheme.onSurfaceVariant
        else -> colorScheme.onSurface
    }

    val timeColor = when {
        isNext -> colorScheme.onPrimaryContainer
        isPassed -> colorScheme.onSurfaceVariant
        isObligatory -> colorScheme.onSurface
        else -> colorScheme.onSurfaceVariant
    }

    val subLabel = when {
        isNext -> null
        prayerType == PrayerType.IMSAK -> "Batas Sahur"
        prayerType == PrayerType.TERBIT -> "Syuruq"
        prayerType == PrayerType.DHUHA -> "Sholat Sunnah"
        else -> null
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                when {
                    isNext -> stateDescription = "Akan datang"
                    isPassed -> stateDescription = "Sudah lewat"
                }
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(42.dp)
                ) {
                    if (isNext) {
                        SholluExpressiveBadge(
                            shapeKind = ExpressiveBadgeShape.COOKIE_7,
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary,
                            size = 42.dp
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        val iconContainer = when {
                            isPassed -> colorScheme.surfaceContainerHigh
                            isObligatory -> colorScheme.secondaryContainer
                            else -> colorScheme.surfaceContainerHigh
                        }
                        val iconTint = when {
                            isPassed -> colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                            isObligatory -> colorScheme.onSecondaryContainer
                            else -> colorScheme.onSurfaceVariant
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .background(iconContainer, RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    FlowRow(
                        itemVerticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = prayerName,
                            fontWeight = when {
                                isNext -> FontWeight.Bold
                                isObligatory && !isPassed -> FontWeight.SemiBold
                                else -> FontWeight.Medium
                            },
                            style = if (isObligatory) sholluTitleMediumEmphasized() else MaterialTheme.typography.bodyLarge,
                            color = titleColor
                        )
                        if (isNext) {
                            Surface(
                                color = colorScheme.primary.copy(alpha = 0.14f),
                                contentColor = colorScheme.onPrimaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.clearAndSetSemantics {}
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Akan Datang",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    if (subLabel != null) {
                        Text(
                            text = subLabel,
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
                if (isPassed && !isNext) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = timeFormatted,
                    fontWeight = when {
                        isNext -> FontWeight.ExtraBold
                        isObligatory && !isPassed -> FontWeight.Bold
                        else -> FontWeight.SemiBold
                    },
                    style = (if (isNext) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium).tabular(),
                    color = timeColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
