package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.MoneyMath
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGrowColors

@Composable
fun CashVsBankDonutChart(
    cashBalanceLaari: Long,
    bankBalanceLaari: Long,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalGrowColors.current
    val orange = MaterialTheme.colorScheme.primary
    val navy = semantic.info
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val safeCash = cashBalanceLaari.coerceAtLeast(0L)
    val safeBank = bankBalanceLaari.coerceAtLeast(0L)
    val total = safeCash + safeBank

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(116.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(116.dp)) {
                val stroke = 16.dp.toPx()
                val pad = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                if (total <= 0L) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                } else {
                    val cashSweep = (safeCash.toFloat() / total.toFloat()) * 360f
                    val bankSweep = 360f - cashSweep
                    drawArc(
                        color = navy,
                        startAngle = -90f,
                        sweepAngle = bankSweep,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt),
                    )
                    drawArc(
                        color = orange,
                        startAngle = -90f + bankSweep,
                        sweepAngle = cashSweep,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SPLIT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (total > 0L) "${MoneyMath.percentage(safeBank, total).toInt()}% Bank" else "0%",
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LegendLine(
                color = orange,
                label = "Physical Cash",
                amountLaari = cashBalanceLaari,
                percent = MoneyMath.percentage(safeCash, total),
            )
            LegendLine(
                color = navy,
                label = "Bank Balances",
                amountLaari = bankBalanceLaari,
                percent = MoneyMath.percentage(safeBank, total),
            )
        }
    }
}

@Composable
private fun LegendLine(
    color: Color,
    label: String,
    amountLaari: Long,
    percent: Double,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    String.format("%.1f%%", percent),
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MoneyText(laari = amountLaari, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DailyExpenseBarChart(
    points: List<Pair<String, Long>>,
    modifier: Modifier = Modifier,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val maxVal = points.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val count = points.size
            val gap = 10.dp.toPx()
            val totalGap = gap * (count - 1)
            val barWidth = (size.width - totalGap) / count.toFloat()

            points.forEachIndexed { idx, (_, value) ->
                val x = idx * (barWidth + gap)
                // Background track
                drawRoundRect(
                    color = emptyColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
                if (value > 0L) {
                    val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                    val h = size.height * ratio
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEach { (date, _) ->
                Text(
                    text = date.takeLast(5),
                    fontFamily = JetBrainsMono,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun CategoryBreakdownBars(
    categoryTotals: List<Pair<String, Long>>,
    totalExpensesLaari: Long,
    modifier: Modifier = Modifier,
) {
    val barColors = listOf(
        MaterialTheme.colorScheme.primary,
        LocalGrowColors.current.info,
        LocalGrowColors.current.positive,
        LocalGrowColors.current.warning,
        MaterialTheme.colorScheme.secondary,
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        categoryTotals.take(6).forEachIndexed { idx, (cat, amount) ->
            val pct = MoneyMath.percentage(amount, totalExpensesLaari)
            val ratio = (pct / 100.0).toFloat().coerceIn(0f, 1f)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        cat,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${MoneyMath.formatMvr(amount)} (${String.format("%.1f%%", pct)})",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = barColors[idx % barColors.size],
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
        }
    }
}
