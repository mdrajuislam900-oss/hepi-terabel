package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricRickshaw
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PaymentMethod
import com.example.data.model.RideStatus
import com.example.data.model.VehicleType
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandMuted
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.BrandYellowSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueSoft
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun VehicleType.icon(): ImageVector = when (this) {
    VehicleType.BIKE -> Icons.Rounded.TwoWheeler
    VehicleType.AUTO -> Icons.Rounded.ElectricRickshaw
    VehicleType.CAB -> Icons.Rounded.DirectionsCar
}

fun formatOnlineDuration(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    return when {
        hours > 0 -> String.format(Locale.US, "%d.%dh", hours, (minutes * 10) / 60)
        minutes > 0 -> "${minutes}m"
        else -> "${totalSeconds}s"
    }
}

fun formatTimestamp(timestampMs: Long): String {
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(timestampMs))
}

@Composable
fun BrandLogoImage(
    size: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    showSubtleBorder: Boolean = false
) {
    val shape = RoundedCornerShape(cornerRadius)
    Image(
        painter = painterResource(id = R.drawable.hepi_brand_logo),
        contentDescription = "Hepi Terabel logo",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(
                if (showSubtleBorder) {
                    Modifier.border(1.dp, BrandYellow.copy(alpha = 0.4f), shape)
                } else {
                    Modifier
                }
            )
    )
}

@Composable
fun BrandLogoMark(
    modifier: Modifier = Modifier,
    darkText: Boolean = true,
    compact: Boolean = false,
    onSecretMultiTap: (() -> Unit)? = null,
    onSecretTapProgress: ((remainingTaps: Int) -> Unit)? = null,
    tapWindowMillis: Long = 2_500L
) {
    val tapTimestamps = remember { mutableStateListOf<Long>() }
    val secretTapModifier = if (onSecretMultiTap != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) {
            val now = System.currentTimeMillis()
            tapTimestamps.removeAll { now - it > tapWindowMillis }
            tapTimestamps.add(now)
            val count = tapTimestamps.size
            if (count >= 5) {
                tapTimestamps.clear()
                onSecretTapProgress?.invoke(0)
                onSecretMultiTap()
            } else {
                onSecretTapProgress?.invoke(5 - count)
            }
        }
    } else {
        Modifier
    }

    Row(
        modifier = modifier.then(secretTapModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
    ) {
        BrandLogoImage(
            size = if (compact) 36.dp else 48.dp,
            cornerRadius = if (compact) 10.dp else 14.dp,
            showSubtleBorder = !darkText
        )
        Column {
            Text(
                text = "Hepi Terabel",
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (darkText) BrandBlack else Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RouteTimelineSummary(
    pickup: String,
    dropoff: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(BrandYellow)
                    .border(2.5.dp, BrandBlack, CircleShape)
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(26.dp)
                    .background(OutlineLight)
            )
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(BrandBlack)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = "PICKUP",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandMuted,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = pickup,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column {
                Text(
                    text = "DROP-OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandMuted,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = dropoff,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    status: RideStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status) {
        RideStatus.SEARCHING -> StatusAmberSoft to StatusAmber
        RideStatus.ACCEPTED -> BrandYellowSoft to BrandBlack
        RideStatus.IN_PROGRESS -> StatusBlueSoft to StatusBlue
        RideStatus.COMPLETED -> StatusGreenSoft to StatusGreen
        RideStatus.CANCELLED -> StatusRedSoft to StatusRed
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            maxLines = 1
        )
    }
}

@Composable
fun PaymentMethodBadge(
    paymentMethod: PaymentMethod,
    modifier: Modifier = Modifier
) {
    val (bg, fg, label) = when (paymentMethod) {
        PaymentMethod.CASH -> Triple(StatusGreenSoft, StatusGreen, "CASH")
        PaymentMethod.UPI -> Triple(StatusBlueSoft, StatusBlue, "UPI")
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            color = fg,
            letterSpacing = 0.6.sp,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
fun MonoBadge(
    text: String,
    backgroundColor: Color = BrandYellowSoft,
    textColor: Color = BrandBlack,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = backgroundColor
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = textColor,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun OtpDigitDisplay(
    otp: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        otp.take(4).forEach { digit ->
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BrandBlack),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = digit.toString(),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = BrandYellow
                )
            }
        }
    }
}
