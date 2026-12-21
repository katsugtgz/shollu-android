package com.ebsoft.shollu.ui.screens.qibla

import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.SyncProblem
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ebsoft.shollu.data.model.City
import com.ebsoft.shollu.engine.QiblaCalculator
import com.ebsoft.shollu.ui.theme.sholluHeadlineSmallEmphasized
import com.ebsoft.shollu.ui.theme.tabular
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Current display rotation (Surface.ROTATION_*), refreshed on configuration change. */
@Composable
private fun rememberDisplayRotation(context: Context): Int {
    val configuration = LocalConfiguration.current
    return remember(configuration) {
        @Suppress("DEPRECATION")
        (context as? Activity)?.windowManager?.defaultDisplay?.rotation
            ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display.rotation
            } else {
                null
            } ?: Surface.ROTATION_0
    }
}

private fun resolveCompassSensors(sensorManager: SensorManager): List<Sensor> {
    val rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    val accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val magneticSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        ?: sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED)
    @Suppress("DEPRECATION")
    val orientationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ORIENTATION)

    return when (
        compassSourceFor(
            hasRotationVector = rotationVectorSensor != null,
            hasAccel = accelerometerSensor != null,
            hasMagnetic = magneticSensor != null,
            hasOrientation = orientationSensor != null
        )
    ) {
        CompassSource.ROTATION_VECTOR -> listOf(rotationVectorSensor!!)
        CompassSource.ACCEL_MAG -> listOf(accelerometerSensor!!, magneticSensor!!)
        CompassSource.ORIENTATION -> listOf(orientationSensor!!)
        CompassSource.NO_COMPASS -> emptyList()
    }
}

@Composable
fun QiblaCompassScreen(
    selectedCity: City,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var azimuth by remember { mutableFloatStateOf(0f) }
    var sensorAccuracy by remember { mutableIntStateOf(UNRELIABLE) }
    val accuracyRegistry = remember { SensorAccuracyRegistry() }
    var sensorAvailable by remember { mutableStateOf(false) }
    var freshSample by remember { mutableStateOf(false) }
    val displayRotation = rememberDisplayRotation(context)

    val qiblaBearing = remember(selectedCity) {
        QiblaCalculator.calculateBearing(selectedCity.latitude, selectedCity.longitude).toFloat()
    }
    val distanceKm = remember(selectedCity) {
        QiblaCalculator.calculateDistanceKm(selectedCity.latitude, selectedCity.longitude)
    }

    val nowMillis = remember { System.currentTimeMillis() }
    val declination = remember(selectedCity, nowMillis) {
        QiblaCalculator.magneticDeclinationDegrees(selectedCity.latitude, selectedCity.longitude, nowMillis).toFloat()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, displayRotation) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensors = resolveCompassSensors(sensorManager)

        val listener = object : SensorEventListener {
            private val rotationMatrix = FloatArray(9)
            private val remappedMatrix = FloatArray(9)
            private val orientationValues = FloatArray(3)
            private val gravityValues = FloatArray(3)
            private val geomagneticValues = FloatArray(3)
            private var hasGravity = false
            private var hasGeomagnetic = false

            fun reset() {
                hasGravity = false
                hasGeomagnetic = false
            }

            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                freshSample = true

                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        updateAzimuthFromRotationMatrix()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravityValues, 0, 3)
                        hasGravity = true
                        if (hasGeomagnetic) {
                            if (SensorManager.getRotationMatrix(rotationMatrix, null, gravityValues, geomagneticValues)) {
                                updateAzimuthFromRotationMatrix()
                            }
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> {
                        System.arraycopy(event.values, 0, geomagneticValues, 0, 3)
                        hasGeomagnetic = true
                        if (hasGravity) {
                            if (SensorManager.getRotationMatrix(rotationMatrix, null, gravityValues, geomagneticValues)) {
                                updateAzimuthFromRotationMatrix()
                            }
                        }
                    }
                    @Suppress("DEPRECATION")
                    Sensor.TYPE_ORIENTATION -> {
                        val degree = (event.values[0] + 360f) % 360f
                        val delta = ((degree - azimuth + 540f) % 360f) - 180f
                        azimuth = (azimuth + 0.15f * delta + 360f) % 360f
                    }
                }
            }

            private fun updateAzimuthFromRotationMatrix() {
                val (axisX, axisY) = QiblaCalculator.remapAxesForDisplayRotation(displayRotation)
                SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
                SensorManager.getOrientation(remappedMatrix, orientationValues)
                var degree = Math.toDegrees(orientationValues[0].toDouble()).toFloat()
                degree = (degree + 360f) % 360f
                val delta = ((degree - azimuth + 540f) % 360f) - 180f
                azimuth = (azimuth + 0.15f * delta + 360f) % 360f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor == null) return
                accuracyRegistry.onAccuracyChanged(sensor.type, accuracy)
                sensorAccuracy = accuracyRegistry.effective
            }
        }

        fun unregisterAll() {
            for (sensor in sensors) {
                sensorManager.unregisterListener(listener, sensor)
            }
        }

        fun registerAll(): Boolean {
            var rotationVectorRegistered = false
            var accelRegistered = false
            var magRegistered = false
            var orientationRegistered = false
            for (sensor in sensors) {
                val registered = sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
                when (sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> rotationVectorRegistered = registered
                    Sensor.TYPE_ACCELEROMETER -> accelRegistered = registered
                    Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> magRegistered = registered
                    @Suppress("DEPRECATION")
                    Sensor.TYPE_ORIENTATION -> orientationRegistered = registered
                }
            }
            val ok = compassRegistrationOk(
                rotationVectorRegistered,
                accelRegistered,
                magRegistered,
                orientationRegistered
            )
            if (!ok) {
                unregisterAll()
            }
            return ok
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    listener.reset()
                    accuracyRegistry.reset()
                    sensorAccuracy = accuracyRegistry.effective
                    freshSample = false
                    sensorAvailable = registerAll()
                }
                Lifecycle.Event.ON_STOP -> {
                    unregisterAll()
                    sensorAvailable = false
                    freshSample = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregisterAll()
        }
    }

    val trueAzimuth = QiblaCalculator.qiblaTrueBearingFromMagnetic(azimuth.toDouble(), declination.toDouble()).toFloat()
    val diff = (trueAzimuth - qiblaBearing + 360f) % 360f
    val isAligned = freshSample && qiblaConfirmAllowed(sensorAvailable, sensorAccuracy, diff)

    // Haptic tick once on entering alignment
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    // Continuous unwrapped angles prevent 358-degree backward spin at 0/360 North
    val dialRef = remember { floatArrayOf(-azimuth) }
    val continuousDialTarget = remember(azimuth) {
        unwrapContinuousAngle(dialRef[0], -azimuth).also { dialRef[0] = it }
    }
    val needleRef = remember { floatArrayOf(qiblaBearing - trueAzimuth) }
    val continuousNeedleTarget = remember(qiblaBearing, trueAzimuth) {
        unwrapContinuousAngle(needleRef[0], qiblaBearing - trueAzimuth).also { needleRef[0] = it }
    }

    val animatedDialAngle by animateFloatAsState(
        targetValue = continuousDialTarget,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        label = "compassDial"
    )
    val animatedNeedleAngle by animateFloatAsState(
        targetValue = continuousNeedleTarget,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        label = "compassNeedle"
    )

    val configuration = LocalConfiguration.current
    val isWideLayout = configuration.screenWidthDp >= 600
    val isCompactHeight = configuration.screenHeightDp < 500
    val layoutDirection = LocalLayoutDirection.current
    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()

    val bearingLabel = remember(qiblaBearing) {
        formatIndonesianDegrees(qiblaBearing)
    }
    val sectorLabel = remember(qiblaBearing) {
        cardinalDirectionLabel(qiblaBearing)
    }
    val distanceLabel = remember(distanceKm) {
        formatIndonesianDistanceKm(distanceKm)
    }
    val guidanceLabel = qiblaTurnGuidance(qiblaBearing, trueAzimuth)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = startInset + 16.dp,
                top = topInset + 12.dp,
                end = endInset + 16.dp,
                bottom = bottomInset + 24.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            Text(
                text = "Arah Kiblat",
                style = sholluHeadlineSmallEmphasized(),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "${selectedCity.name} · menghadap Ka'bah (Makkah)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 20.dp))

        if (isWideLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    QiblaDial(
                        animatedDialAngle = animatedDialAngle,
                        animatedNeedleAngle = animatedNeedleAngle,
                        qiblaBearing = qiblaBearing,
                        declination = declination,
                        bearingLabel = bearingLabel,
                        guidanceLabel = guidanceLabel,
                        isAligned = isAligned,
                        sensorAvailable = sensorAvailable,
                        freshSample = freshSample,
                        sensorAccuracy = sensorAccuracy,
                        isCompactHeight = isCompactHeight
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricsRow(bearingLabel, sectorLabel, distanceLabel, selectedCity.name)
                    StatusAndGuidanceColumn(
                        sensorAvailable = sensorAvailable,
                        sensorAccuracy = sensorAccuracy,
                        isAligned = isAligned,
                        bearingLabel = bearingLabel,
                        trueAzimuth = trueAzimuth,
                        guidanceLabel = guidanceLabel
                    )
                }
            }
        } else {
            QiblaDial(
                animatedDialAngle = animatedDialAngle,
                animatedNeedleAngle = animatedNeedleAngle,
                qiblaBearing = qiblaBearing,
                declination = declination,
                bearingLabel = bearingLabel,
                guidanceLabel = guidanceLabel,
                isAligned = isAligned,
                sensorAvailable = sensorAvailable,
                freshSample = freshSample,
                sensorAccuracy = sensorAccuracy,
                isCompactHeight = isCompactHeight
            )

            Spacer(modifier = Modifier.height(24.dp))

            MetricsRow(bearingLabel, sectorLabel, distanceLabel, selectedCity.name)

            Spacer(modifier = Modifier.height(12.dp))

            StatusAndGuidanceColumn(
                sensorAvailable = sensorAvailable,
                sensorAccuracy = sensorAccuracy,
                isAligned = isAligned,
                bearingLabel = bearingLabel,
                trueAzimuth = trueAzimuth,
                guidanceLabel = guidanceLabel
            )
        }
    }
}

@Composable
private fun QiblaDial(
    animatedDialAngle: Float,
    animatedNeedleAngle: Float,
    qiblaBearing: Float,
    declination: Float,
    bearingLabel: String,
    guidanceLabel: String,
    isAligned: Boolean,
    sensorAvailable: Boolean,
    freshSample: Boolean,
    sensorAccuracy: Int,
    isCompactHeight: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val primaryColor = colorScheme.primary
    val tertiaryColor = colorScheme.tertiary
    val surfaceHigh = colorScheme.surfaceContainerHigh
    val surfaceLow = colorScheme.surfaceContainerLow
    val surfaceLowest = colorScheme.surfaceContainerLowest
    val outlineVariant = colorScheme.outlineVariant
    val onSurface = colorScheme.onSurface
    val onSurfaceVariant = colorScheme.onSurfaceVariant
    val errorColor = colorScheme.error
    val primaryContainer = colorScheme.primaryContainer
    val scrimColor = colorScheme.scrim
    val outlineColor = colorScheme.outline

    val isLightDial = surfaceLowest.luminance() > 0.5f
    val leftGold = when {
        isAligned -> primaryColor
        isLightDial -> lerp(tertiaryColor, colorScheme.onTertiaryContainer, 0.14f)
        else -> tertiaryColor
    }
    val rightGold = when {
        isAligned -> lerp(primaryColor, colorScheme.onPrimaryContainer, 0.18f)
        isLightDial -> lerp(tertiaryColor, colorScheme.onTertiaryContainer, 0.34f)
        else -> lerp(tertiaryColor, colorScheme.onTertiary, 0.34f)
    }
    val needleStrokeColor = when {
        isAligned -> primaryColor
        isLightDial -> lerp(tertiaryColor, colorScheme.onTertiaryContainer, 0.56f)
        else -> lerp(tertiaryColor, colorScheme.onTertiary, 0.54f)
    }
    val pointerColor = if (isAligned) primaryColor else needleStrokeColor
    val dialOuterSize = if (isCompactHeight) 220.dp else 304.dp
    val bezelSize = dialOuterSize * 0.904f
    val needleSize = dialOuterSize * 0.74f

    val needsCalibration = sensorAccuracy == UNRELIABLE || sensorAccuracy == LOW
    val dialAccessibilityDescription = qiblaDialAccessibilityLabel(
        bearingLabel = bearingLabel,
        guidanceLabel = guidanceLabel,
        sensorAvailable = sensorAvailable,
        freshSample = freshSample,
        needsCalibration = needsCalibration
    )

    val density = LocalDensity.current
    val cardinalFontSize = with(density) { (bezelSize * 0.056f).toSp() }
    val textMeasurer = rememberTextMeasurer()
    val cardinalStyle = MaterialTheme.typography.titleSmall.copy(
        fontWeight = FontWeight.ExtraBold,
        fontSize = cardinalFontSize
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(dialOuterSize)
            .clearAndSetSemantics {
                contentDescription = dialAccessibilityDescription
            }
    ) {
        if (isAligned) {
            Box(
                modifier = Modifier
                    .size(dialOuterSize)
                    .background(
                        Brush.radialGradient(
                            listOf(primaryColor.copy(alpha = 0.24f), Color.Transparent)
                        ),
                        CircleShape
                    )
            )
        }

        // Fixed top lubber marker (phone heading index — neutral ink distinct from Qibla needle)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topCenterX = size.width / 2f
            val markerPath = Path().apply {
                moveTo(topCenterX, 14.dp.toPx())
                lineTo(topCenterX - 7.dp.toPx(), 2.dp.toPx())
                lineTo(topCenterX + 7.dp.toPx(), 2.dp.toPx())
                close()
            }
            drawPath(markerPath, if (isAligned) primaryColor else onSurface)
        }

        // Rotating degree bezel + cardinal labels + Kaaba rim marker (GPU layer rotation)
        Canvas(
            modifier = Modifier
                .size(bezelSize)
                .graphicsLayer { rotationZ = animatedDialAngle }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension / 2f

            drawCircle(
                color = surfaceHigh,
                radius = outerRadius,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(surfaceLowest, surfaceLow),
                    center = center,
                    radius = (outerRadius - 18.dp.toPx()).coerceAtLeast(1f)
                ),
                radius = outerRadius - 18.dp.toPx(),
                center = center
            )
            drawCircle(
                color = outlineVariant.copy(alpha = 0.65f),
                radius = outerRadius - 18.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = if (isAligned) primaryColor else outlineVariant,
                radius = outerRadius,
                center = center,
                style = Stroke(width = if (isAligned) 3.dp.toPx() else 1.5.dp.toPx())
            )

            // 72 ticks around perimeter
            for (deg in 0 until 360 step 5) {
                val isMajor = deg % 30 == 0
                val isMedium = deg % 15 == 0
                val tickLength = when {
                    isMajor -> 12.dp.toPx()
                    isMedium -> 8.dp.toPx()
                    else -> 4.dp.toPx()
                }
                val rad = Math.toRadians(deg.toDouble() - 90.0)
                val startR = outerRadius - 3.dp.toPx()
                val endR = startR - tickLength
                val start = Offset(
                    center.x + (startR * cos(rad)).toFloat(),
                    center.y + (startR * sin(rad)).toFloat()
                )
                val end = Offset(
                    center.x + (endR * cos(rad)).toFloat(),
                    center.y + (endR * sin(rad)).toFloat()
                )
                drawLine(
                    color = when {
                        deg == 0 -> errorColor
                        isMajor -> onSurface.copy(alpha = 0.72f)
                        else -> onSurfaceVariant.copy(alpha = 0.45f)
                    },
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Cardinal letters: U (North), T (East), S (South), B (West)
            val cardinals = listOf(
                0 to "U",
                90 to "T",
                180 to "S",
                270 to "B"
            )
            val labelRadius = outerRadius - 31.dp.toPx()
            cardinals.forEach { (deg, label) ->
                val rad = Math.toRadians(deg.toDouble() - 90.0)
                val measured = textMeasurer.measure(
                    text = label,
                    style = cardinalStyle.copy(
                        color = if (deg == 0) errorColor else onSurfaceVariant
                    )
                )
                val pos = Offset(
                    center.x + (labelRadius * cos(rad)).toFloat() - measured.size.width / 2f,
                    center.y + (labelRadius * sin(rad)).toFloat() - measured.size.height / 2f
                )
                drawText(measured, topLeft = pos)
            }

            // Upright Kaaba marker anchored to Qibla true bearing on magnetic dial (always dark Kiswah + gold band)
            val qiblaOnMagneticDial = qiblaBearing - declination
            rotate(degrees = qiblaOnMagneticDial, pivot = center) {
                val kaabaSize = 24.dp.toPx()
                val kaabaCenter = Offset(center.x, center.y - (outerRadius - 12.dp.toPx()))
                val kaabaTopLeft = Offset(
                    kaabaCenter.x - kaabaSize / 2f,
                    kaabaCenter.y - kaabaSize / 2f
                )
                rotate(degrees = -(animatedDialAngle + qiblaOnMagneticDial), pivot = kaabaCenter) {
                    drawRoundRect(
                        color = scrimColor,
                        topLeft = kaabaTopLeft,
                        size = Size(kaabaSize, kaabaSize),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        color = outlineColor,
                        topLeft = kaabaTopLeft,
                        size = Size(kaabaSize, kaabaSize),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    drawLine(
                        color = tertiaryColor,
                        start = Offset(kaabaTopLeft.x + 2.5.dp.toPx(), kaabaTopLeft.y + 6.5.dp.toPx()),
                        end = Offset(kaabaTopLeft.x + kaabaSize - 2.5.dp.toPx(), kaabaTopLeft.y + 6.5.dp.toPx()),
                        strokeWidth = 2.6.dp.toPx()
                    )
                }
            }
        }

        // Qibla Target Needle (faceted 2-tone gold with high-contrast stroke on light dials)
        Canvas(
            modifier = Modifier
                .size(needleSize)
                .rotate(animatedNeedleAngle)
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val needleLength = size.minDimension / 2f - 8.dp.toPx()

            val northLeftFacet = Path().apply {
                moveTo(center.x, center.y - needleLength)
                lineTo(center.x, center.y - 8.dp.toPx())
                lineTo(center.x - 14.dp.toPx(), center.y)
                close()
            }
            val northRightFacet = Path().apply {
                moveTo(center.x, center.y - needleLength)
                lineTo(center.x + 14.dp.toPx(), center.y)
                lineTo(center.x, center.y - 8.dp.toPx())
                close()
            }
            val northOutline = Path().apply {
                moveTo(center.x, center.y - needleLength)
                lineTo(center.x + 14.dp.toPx(), center.y)
                lineTo(center.x, center.y - 8.dp.toPx())
                lineTo(center.x - 14.dp.toPx(), center.y)
                close()
            }
            drawPath(northLeftFacet, leftGold)
            drawPath(northRightFacet, rightGold)
            drawPath(northOutline, needleStrokeColor, style = Stroke(width = 1.6.dp.toPx()))

            val southTail = Path().apply {
                moveTo(center.x, center.y + needleLength * 0.58f)
                lineTo(center.x + 10.dp.toPx(), center.y)
                lineTo(center.x, center.y + 8.dp.toPx())
                lineTo(center.x - 10.dp.toPx(), center.y)
                close()
            }
            drawPath(southTail, outlineColor)

            drawCircle(color = primaryContainer, radius = 14.dp.toPx(), center = center)
            drawCircle(color = primaryColor, radius = 9.dp.toPx(), center = center)
            drawCircle(color = pointerColor, radius = 4.dp.toPx(), center = center)
        }
    }
}

@Composable
private fun MetricsRow(
    bearingLabel: String,
    sectorLabel: String,
    distanceLabel: String,
    cityName: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Arah Kiblat",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = bearingLabel,
                    style = sholluHeadlineSmallEmphasized().tabular(),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = sectorLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Jarak Ka'bah",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = distanceLabel,
                    style = sholluHeadlineSmallEmphasized().tabular(),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Dari $cityName",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatusAndGuidanceColumn(
    sensorAvailable: Boolean,
    sensorAccuracy: Int,
    isAligned: Boolean,
    bearingLabel: String,
    trueAzimuth: Float,
    guidanceLabel: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            !sensorAvailable -> {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.errorContainer,
                    contentColor = colorScheme.onErrorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SensorsOff,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Kompas tidak tersedia pada perangkat ini. Arah kiblat: $bearingLabel dari utara sejati.",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            sensorAccuracy == UNRELIABLE || sensorAccuracy == LOW -> {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.tertiaryContainer,
                    contentColor = colorScheme.onTertiaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SyncProblem,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Kalibrasi kompas",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Gerakkan ponsel membentuk angka 8 untuk akurasi sensor.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            isAligned -> {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Tepat Menghadap Ka'bah! ($bearingLabel)",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
            else -> {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceContainerLow,
                    contentColor = colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "$guidanceLabel · Arah ponsel ${trueAzimuth.roundToInt()}°",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium.tabular()
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Letakkan ponsel pada permukaan datar dan jauhkan dari benda bermagnet untuk hasil optimal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
