package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricRickshaw
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.model.DEFAULT_LANDMARKS
import com.example.data.model.Landmark
import com.example.data.model.RideStatus
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.BrandYellowDeep
import com.example.ui.theme.MapBlock
import com.example.ui.theme.MapGround
import com.example.ui.theme.MapPark
import com.example.ui.theme.MapRoadMain
import com.example.ui.theme.MapRoadSecondary
import com.example.ui.theme.MapWater
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun InteractiveMockMap(
    pickup: Landmark,
    dropoff: Landmark,
    rideStatus: RideStatus?,
    onLandmarkTap: (Landmark) -> Unit,
    modifier: Modifier = Modifier
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    val transition = rememberInfiniteTransition(label = "map_vehicles")
    val patrolPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "patrol_phase"
    )
    val radarPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_pulse"
    )

    val isSearching = rideStatus == RideStatus.SEARCHING
    val isInProgress = rideStatus == RideStatus.IN_PROGRESS
    val isAccepted = rideStatus == RideStatus.ACCEPTED

    Box(
        modifier = modifier
            .background(MapGround)
            .onSizeChanged { boxSize = it }
            .semantics { contentDescription = "Interactive ride route map showing pickup, drop-off, and nearby vehicles" }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft city blocks
            val blocks = listOf(
                Triple(0.05f, 0.08f, 0.16f to 0.15f),
                Triple(0.28f, 0.06f, 0.18f to 0.13f),
                Triple(0.55f, 0.08f, 0.22f to 0.14f),
                Triple(0.82f, 0.28f, 0.14f to 0.19f),
                Triple(0.06f, 0.34f, 0.14f to 0.19f),
                Triple(0.29f, 0.30f, 0.18f to 0.16f),
                Triple(0.54f, 0.32f, 0.20f to 0.15f),
                Triple(0.26f, 0.56f, 0.21f to 0.18f),
                Triple(0.58f, 0.58f, 0.18f to 0.20f),
                Triple(0.06f, 0.72f, 0.15f to 0.18f),
                Triple(0.81f, 0.58f, 0.14f to 0.22f)
            )
            blocks.forEachIndexed { idx, (bx, by, bs) ->
                val color = when {
                    idx == 2 || idx == 7 -> MapPark
                    idx == 4 -> MapWater
                    else -> MapBlock
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * bx, h * by),
                    size = Size(w * bs.first, h * bs.second),
                    cornerRadius = CornerRadius(18f, 18f)
                )
            }

            // Secondary grid streets
            listOf(0.23f, 0.50f, 0.77f).forEach { rx ->
                drawLine(
                    color = MapRoadSecondary,
                    start = Offset(w * rx, 0f),
                    end = Offset(w * rx, h),
                    strokeWidth = 10f
                )
            }
            listOf(0.26f, 0.52f, 0.80f).forEach { ry ->
                drawLine(
                    color = MapRoadSecondary,
                    start = Offset(0f, h * ry),
                    end = Offset(w, h * ry),
                    strokeWidth = 10f
                )
            }

            // Major arterial white roads
            drawLine(
                color = MapRoadMain,
                start = Offset(0f, h * 0.42f),
                end = Offset(w, h * 0.28f),
                strokeWidth = 22f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = MapRoadMain,
                start = Offset(w * 0.16f, 0f),
                end = Offset(w * 0.62f, h),
                strokeWidth = 20f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = MapRoadMain,
                start = Offset(0f, h * 0.72f),
                end = Offset(w, h * 0.62f),
                strokeWidth = 16f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = MapRoadMain,
                start = Offset(w * 0.76f, 0f),
                end = Offset(w * 0.44f, h),
                strokeWidth = 14f,
                cap = StrokeCap.Round
            )

            // Route Curve connecting Pickup -> Dropoff
            val start = Offset(w * pickup.mapX, h * pickup.mapY)
            val end = Offset(w * dropoff.mapX, h * dropoff.mapY)
            val mid = Offset(
                (start.x + end.x) / 2f + (end.y - start.y) * 0.14f,
                (start.y + end.y) / 2f - (end.x - start.x) * 0.14f
            )
            val routePath = Path().apply {
                moveTo(start.x, start.y)
                quadraticTo(mid.x, mid.y, end.x, end.y)
            }

            // Yellow outer glow on route
            drawPath(
                path = routePath,
                color = BrandYellow.copy(alpha = 0.55f),
                style = Stroke(width = 16f, cap = StrokeCap.Round)
            )
            // Crisp dark dashed route line
            drawPath(
                path = routePath,
                color = BrandBlack,
                style = Stroke(
                    width = 6f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                )
            )

            // Animated Radar Pulse while searching for nearby Captains
            if (isSearching) {
                listOf(0f, 0.33f, 0.66f).forEach { offset ->
                    val p = (radarPulse + offset) % 1f
                    drawCircle(
                        color = BrandYellowDeep.copy(alpha = (1f - p) * 0.55f),
                        radius = 24f + p * (minOf(w, h) * 0.42f),
                        center = start,
                        style = Stroke(width = 4f)
                    )
                    drawCircle(
                        color = BrandYellow.copy(alpha = (1f - p) * 0.18f),
                        radius = 24f + p * (minOf(w, h) * 0.42f),
                        center = start
                    )
                }
            }

            // Subtle clickable landmark dots
            DEFAULT_LANDMARKS.forEach { lm ->
                val lmPos = Offset(w * lm.mapX, h * lm.mapY)
                if (lm.id != pickup.id && lm.id != dropoff.id) {
                    drawCircle(
                        color = BrandBlack.copy(alpha = 0.25f),
                        radius = 7f,
                        center = lmPos
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 4f,
                        center = lmPos
                    )
                }
            }
        }

        // Animated nearby vehicles when box is measured
        if (boxSize.width > 0 && boxSize.height > 0) {
            val w = boxSize.width.toFloat()
            val h = boxSize.height.toFloat()

            val vehicles = listOf(
                Triple(
                    Icons.Rounded.TwoWheeler,
                    BrandYellow,
                    Pair(
                        0.32f + 0.16f * cos(patrolPhase * 2 * PI).toFloat(),
                        0.35f + 0.10f * sin(patrolPhase * 2 * PI).toFloat()
                    )
                ),
                Triple(
                    Icons.Rounded.ElectricRickshaw,
                    BrandYellow,
                    Pair(
                        0.66f - 0.14f * cos((patrolPhase + 0.35f) * 2 * PI).toFloat(),
                        0.55f + 0.12f * sin((patrolPhase + 0.35f) * 2 * PI).toFloat()
                    )
                ),
                Triple(
                    Icons.Rounded.DirectionsCar,
                    BrandBlack,
                    Pair(
                        0.26f + 0.22f * sin((patrolPhase + 0.6f) * 2 * PI).toFloat(),
                        0.68f - 0.08f * cos((patrolPhase + 0.6f) * 2 * PI).toFloat()
                    )
                )
            )

            vehicles.forEach { (icon, tintBg, pos) ->
                val targetX = if (isInProgress) {
                    // Ride in progress: move marker along pickup -> dropoff
                    val t = (patrolPhase * 2f) % 1f
                    pickup.mapX + (dropoff.mapX - pickup.mapX) * t
                } else if (isAccepted && icon == Icons.Rounded.TwoWheeler) {
                    // Accepted captain approaching pickup
                    val t = (patrolPhase * 2f) % 1f
                    (pickup.mapX + 0.16f * (1f - t)).coerceIn(0.08f, 0.92f)
                } else {
                    pos.first
                }
                val targetY = if (isInProgress) {
                    val t = (patrolPhase * 2f) % 1f
                    pickup.mapY + (dropoff.mapY - pickup.mapY) * t
                } else if (isAccepted && icon == Icons.Rounded.TwoWheeler) {
                    val t = (patrolPhase * 2f) % 1f
                    (pickup.mapY - 0.12f * (1f - t)).coerceIn(0.10f, 0.88f)
                } else {
                    pos.second
                }

                val badgePx = with(density) { 16.dp.toPx() }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (w * targetX - badgePx).roundToInt(),
                                (h * targetY - badgePx).roundToInt()
                            )
                        }
                        .size(32.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(tintBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = "Nearby vehicle",
                        tint = if (tintBg == BrandYellow) BrandBlack else BrandYellow,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Interactive invisible tap hotspots for landmarks
            DEFAULT_LANDMARKS.forEach { lm ->
                val tapHalfPx = with(density) { 24.dp.toPx() }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (w * lm.mapX - tapHalfPx).roundToInt(),
                                (h * lm.mapY - tapHalfPx).roundToInt()
                            )
                        }
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onLandmarkTap(lm) }
                        .semantics { contentDescription = "Select ${lm.name} on map" }
                )
            }

            // Pickup Pin
            val pinHalfW = with(density) { 16.dp.toPx() }
            val pinH = with(density) { 36.dp.toPx() }
            MapPinLabel(
                label = pickup.name.substringBefore(" "),
                isPickup = true,
                modifier = Modifier.offset {
                    IntOffset(
                        (w * pickup.mapX - pinHalfW).roundToInt().coerceIn(8, (w - 170f).roundToInt().coerceAtLeast(8)),
                        (h * pickup.mapY - pinH).roundToInt().coerceAtLeast(16)
                    )
                }
            )

            // Drop-off Pin
            MapPinLabel(
                label = dropoff.name.substringBefore(" "),
                isPickup = false,
                modifier = Modifier.offset {
                    IntOffset(
                        (w * dropoff.mapX - pinHalfW).roundToInt().coerceIn(8, (w - 170f).roundToInt().coerceAtLeast(8)),
                        (h * dropoff.mapY - pinH).roundToInt().coerceAtLeast(16)
                    )
                }
            )
        }
    }
}

@Composable
private fun MapPinLabel(
    label: String,
    isPickup: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.shadow(6.dp, RoundedCornerShape(50)),
        shape = RoundedCornerShape(50),
        color = if (isPickup) BrandYellow else BrandBlack
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = if (isPickup) "Pickup pin" else "Drop-off pin",
                    tint = if (isPickup) BrandBlack else BrandYellow,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isPickup) BrandBlack else Color.White,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        }
    }
}
