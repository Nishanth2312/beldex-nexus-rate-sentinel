package com.sentrix.beldex.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sentrix.beldex.data.PricePoint
import com.sentrix.beldex.ui.theme.BeldexBlack
import com.sentrix.beldex.ui.theme.BeldexBorder
import com.sentrix.beldex.ui.theme.BeldexBorderStrong
import com.sentrix.beldex.ui.theme.BeldexCard
import com.sentrix.beldex.ui.theme.BeldexElevated
import com.sentrix.beldex.ui.theme.BeldexGreen
import com.sentrix.beldex.ui.theme.BeldexGreenInk
import com.sentrix.beldex.ui.theme.BeldexLegBox
import com.sentrix.beldex.ui.theme.MonoFont
import com.sentrix.beldex.ui.theme.TextDim
import com.sentrix.beldex.ui.theme.TextMuted
import com.sentrix.beldex.ui.theme.TextPrimary

@Composable
fun SentrixShieldBadge(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val inkColor = BeldexGreenInk
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(BeldexGreen),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.58f)) {
            val w = this.size.width
            val h = this.size.height
            val shieldPath = Path().apply {
                moveTo(w * 0.5f, h * 0.06f)
                lineTo(w * 0.9f, h * 0.24f)
                lineTo(w * 0.9f, h * 0.52f)
                cubicTo(w * 0.9f, h * 0.76f, w * 0.68f, h * 0.90f, w * 0.5f, h * 0.96f)
                cubicTo(w * 0.32f, h * 0.90f, w * 0.1f, h * 0.76f, w * 0.1f, h * 0.52f)
                lineTo(w * 0.1f, h * 0.24f)
                close()
            }
            drawPath(
                path = shieldPath,
                color = inkColor,
                style = Stroke(width = w * 0.11f, join = StrokeJoin.Round),
            )
            val checkPath = Path().apply {
                moveTo(w * 0.31f, h * 0.52f)
                lineTo(w * 0.46f, h * 0.67f)
                lineTo(w * 0.71f, h * 0.38f)
            }
            drawPath(
                path = checkPath,
                color = inkColor,
                style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
fun SwapCardShell(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = BeldexCard,
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) BeldexGreen.copy(alpha = 0.65f) else BeldexBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun SwapLegContainer(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BeldexLegBox)
            .border(1.dp, BeldexBorderStrong, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun AssetPillBadge(
    symbol: String,
    monogram: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BeldexBlack)
            .border(1.dp, BeldexGreen.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(BeldexGreen.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = monogram,
                color = BeldexGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                fontFamily = MonoFont,
            )
        }
        Text(
            text = symbol,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun BeldexStatusPill(
    label: String,
    isActive: Boolean = true,
    accentColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
) {
    val resolvedAccent = if (accentColor == Color.Unspecified) BeldexGreen else accentColor
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(resolvedAccent.copy(alpha = 0.13f))
            .border(1.dp, resolvedAccent.copy(alpha = 0.42f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(resolvedAccent),
            )
        }
        Text(
            text = label,
            color = resolvedAccent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = MonoFont,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun QuickPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) BeldexGreen.copy(alpha = 0.18f) else BeldexBlack)
            .border(
                1.dp,
                if (selected) BeldexGreen.copy(alpha = 0.55f) else BeldexBorderStrong,
                RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = label,
            color = if (selected) BeldexGreen else TextMuted,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontFamily = MonoFont,
        )
    }
}

@Composable
fun BeldexPriceLineChart(
    points: List<PricePoint>,
    useInr: Boolean,
    modifier: Modifier = Modifier,
) {
    if (points.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(BeldexBlack),
            contentAlignment = Alignment.Center,
        ) {
            Text("Collecting live rate ticks...", color = TextMuted, fontSize = 12.sp)
        }
        return
    }

    val values = points.map { if (useInr) it.priceInr else it.priceUsd }
    val refs = points.map { if (useInr) it.refInr else it.refUsd }
    val allVals = values + refs
    val minVal = (allVals.minOrNull() ?: 0.0) * 0.997
    val maxVal = (allVals.maxOrNull() ?: 1.0) * 1.003
    val span = (maxVal - minVal).coerceAtLeast(if (useInr) 0.05 else 0.0005)
    val prefix = if (useInr) "₹" else "$"
    val decimals = if (useInr) 2 else 4

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BeldexBlack)
            .border(1.dp, BeldexBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "High: $prefix${String.format(java.util.Locale.US, "%.${decimals}f", maxVal)}",
                color = BeldexGreen,
                fontSize = 10.sp,
                fontFamily = MonoFont,
            )
            Text(
                text = "Ref 30m: $prefix${String.format(java.util.Locale.US, "%.${decimals}f", refs.last())}",
                color = TextDim,
                fontSize = 10.sp,
                fontFamily = MonoFont,
            )
            Text(
                text = "Low: $prefix${String.format(java.util.Locale.US, "%.${decimals}f", minVal)}",
                color = TextMuted,
                fontSize = 10.sp,
                fontFamily = MonoFont,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        val gridColor = BeldexBorder
        val refLineColor = TextMuted.copy(alpha = 0.65f)
        val lineGreen = BeldexGreen
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
        ) {
            val w = size.width
            val h = size.height
            val stepX = w / (points.size - 1).coerceAtLeast(1)

            // Subtle horizontal grid
            for (g in 0..3) {
                val y = (h / 3f) * g
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f,
                )
            }

            // 30m Reference dashed line
            val refY = h - (((refs.last() - minVal) / span).toFloat() * h).coerceIn(0f, h)
            drawLine(
                color = refLineColor,
                start = Offset(0f, refY),
                end = Offset(w, refY),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
            )

            // Main Beldex Green curve + fill gradient
            val linePath = Path()
            val fillPath = Path()
            values.forEachIndexed { idx, v ->
                val x = idx * stepX
                val y = h - (((v - minVal) / span).toFloat() * h).coerceIn(4f, h - 4f)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                if (idx == values.lastIndex) {
                    fillPath.lineTo(x, h)
                    fillPath.close()
                }
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineGreen.copy(alpha = 0.25f), Color.Transparent),
                ),
            )
            drawPath(
                path = linePath,
                color = lineGreen,
                style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Terminal live price dot
            val lastY = h - (((values.last() - minVal) / span).toFloat() * h).coerceIn(4f, h - 4f)
            drawCircle(color = lineGreen.copy(alpha = 0.28f), radius = 12f, center = Offset(w, lastY))
            drawCircle(color = lineGreen, radius = 5.5f, center = Offset(w, lastY))
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(points.first().label, color = TextDim, fontSize = 10.sp, fontFamily = MonoFont)
            Text(points[points.size / 2].label, color = TextDim, fontSize = 10.sp, fontFamily = MonoFont)
            Text(points.last().label, color = BeldexGreen, fontSize = 10.sp, fontFamily = MonoFont, fontWeight = FontWeight.Bold)
        }
    }
}
