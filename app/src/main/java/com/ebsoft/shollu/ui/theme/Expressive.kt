@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.ebsoft.shollu.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemColors
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Thin wrappers around still-experimental Expressive APIs (issue #15 confinement):
 * `@OptIn` stays here, never sprayed across screens.
 */

@Composable
fun sholluDisplaySmallEmphasized(): TextStyle = MaterialTheme.typography.displaySmallEmphasized

@Composable
fun sholluHeadlineSmallEmphasized(): TextStyle = MaterialTheme.typography.headlineSmallEmphasized

@Composable
fun sholluTitleLargeEmphasized(): TextStyle = MaterialTheme.typography.titleLargeEmphasized

@Composable
fun sholluTitleMediumEmphasized(): TextStyle = MaterialTheme.typography.titleMediumEmphasized

@Composable
fun sholluLabelLargeEmphasized(): TextStyle = MaterialTheme.typography.labelLargeEmphasized

/** Unified M3 Expressive section header used across all screens. */
@Composable
fun SholluSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = sholluLabelLargeEmphasized(),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SholluLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = LoadingIndicatorDefaults.indicatorColor
) {
    LoadingIndicator(modifier = modifier, color = color)
}

/**
 * Exclusive connected [ToggleButton] row (issue #17) — replaces deprecated
 * `SegmentedButton`. Tapping the already-selected item is a no-op (never collapses
 * to zero selection). Single-line ellipsis + compact horizontal padding prevents clipping on
 * narrow devices.
 */
@Composable
fun <T> ConnectedExclusiveToggleRow(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        items.forEachIndexed { index, item ->
            val checked = selected == item
            ToggleButton(
                checked = checked,
                onCheckedChange = { isChecked -> if (isChecked) onSelect(item) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .semantics { role = Role.RadioButton },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                colors = ToggleButtonDefaults.toggleButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    items.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
            ) {
                Text(
                    text = label(item),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (checked) FontWeight.Bold else FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Expressive determinate wavy linear progress bar confined inside `ui/theme/`. */
@Composable
fun SholluWavyLinearProgress(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = WavyProgressIndicatorDefaults.indicatorColor,
    trackColor: Color = WavyProgressIndicatorDefaults.trackColor
) {
    val motionReduced = rememberAnimatorDurationScale() == 0f
    LinearWavyProgressIndicator(
        progress = progress,
        modifier = modifier,
        color = color,
        trackColor = trackColor,
        amplitude = { p -> if (motionReduced || p <= 0f || p >= 1f) 0f else 0.7f },
        waveSpeed = if (motionReduced) 0.dp else WavyProgressIndicatorDefaults.LinearDeterminateWavelength
    )
}

enum class ExpressiveBadgeShape {
    COOKIE_7,
    SOFT_BURST,
    CLOVER_4,
    SUNNY,
    PILL,
    ARCH
}

@Composable
fun expressivePolygonShape(kind: ExpressiveBadgeShape): Shape = when (kind) {
    ExpressiveBadgeShape.COOKIE_7 -> MaterialShapes.Cookie7Sided.toShape()
    ExpressiveBadgeShape.SOFT_BURST -> MaterialShapes.SoftBurst.toShape()
    ExpressiveBadgeShape.CLOVER_4 -> MaterialShapes.Clover4Leaf.toShape()
    ExpressiveBadgeShape.SUNNY -> MaterialShapes.Sunny.toShape()
    ExpressiveBadgeShape.PILL -> MaterialShapes.Pill.toShape()
    ExpressiveBadgeShape.ARCH -> MaterialShapes.Arch.toShape()
}

/** Organic Material 3 Expressive icon badge backed by [MaterialShapes]. */
@Composable
fun SholluExpressiveBadge(
    shapeKind: ExpressiveBadgeShape,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = expressivePolygonShape(shapeKind),
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center, content = content)
    }
}

/**
 * Android 16/17 Expressive segmented card stack corners: outer corners are deeply rounded
 * ([outerRadius]) while shared interior seams tighten to [innerRadius] with a `2.dp` gap
 * between sibling cards.
 */
fun segmentedCardShape(
    index: Int,
    count: Int,
    outerRadius: Dp = 24.dp,
    innerRadius: Dp = 6.dp
): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(outerRadius)
    index == 0 -> RoundedCornerShape(
        topStart = outerRadius,
        topEnd = outerRadius,
        bottomStart = innerRadius,
        bottomEnd = innerRadius
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = innerRadius,
        topEnd = innerRadius,
        bottomStart = outerRadius,
        bottomEnd = outerRadius
    )
    else -> RoundedCornerShape(innerRadius)
}

/** Confined wrapper for Material 3 Expressive [ShortNavigationBar]. */
@Composable
fun SholluShortNavigationBar(
    modifier: Modifier = Modifier,
    containerColor: Color = ShortNavigationBarDefaults.containerColor,
    contentColor: Color = ShortNavigationBarDefaults.contentColor,
    windowInsets: WindowInsets = ShortNavigationBarDefaults.windowInsets,
    content: @Composable () -> Unit
) {
    ShortNavigationBar(
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor,
        windowInsets = windowInsets,
        content = content
    )
}

/** Confined wrapper for Material 3 Expressive [ShortNavigationBarItem]. */
@Composable
fun SholluShortNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: @Composable (() -> Unit)?,
    modifier: Modifier = Modifier,
    colors: NavigationItemColors = ShortNavigationBarItemDefaults.colors()
) {
    ShortNavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        label = label,
        modifier = modifier,
        iconPosition = NavigationItemIconPosition.Top,
        colors = colors
    )
}

@Composable
fun sholluShortNavigationBarItemColors(
    selectedIconColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    selectedTextColor: Color = MaterialTheme.colorScheme.onSurface,
    selectedIndicatorColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    unselectedIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
): NavigationItemColors = ShortNavigationBarItemDefaults.colors(
    selectedIconColor = selectedIconColor,
    selectedTextColor = selectedTextColor,
    selectedIndicatorColor = selectedIndicatorColor,
    unselectedIconColor = unselectedIconColor,
    unselectedTextColor = unselectedTextColor
)
