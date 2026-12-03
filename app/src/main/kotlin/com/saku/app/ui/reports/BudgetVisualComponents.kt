package com.saku.app.ui.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.formatLedgerAmount
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.sakuColors
import com.saku.app.util.SakuDateUtils
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

internal val ReportsTabularTextStyle = TextStyle(fontFeatureSettings = "tnum")

/** Computed metrics for a monthly budget or pocket budget item. */
data class BudgetMetrics(
    val budget: Long,
    val spent: Long,
    val remaining: Long,
    val remainingPercent: Float,
    val remainingFraction: Float,
    val isOverBudget: Boolean,
    val isWarning: Boolean
)

/** Computes remaining amount, remaining percentage, and alert state from [budget] and [spent]. */
internal fun computeBudgetMetrics(budget: Long, spent: Long): BudgetMetrics {
    val safeBudget = budget.coerceAtLeast(0L)
    val safeSpent = spent.coerceAtLeast(0L)
    val remaining = safeBudget - safeSpent
    if (safeBudget <= 0L) {
        return BudgetMetrics(
            budget = 0L,
            spent = safeSpent,
            remaining = remaining,
            remainingPercent = 0f,
            remainingFraction = 0f,
            isOverBudget = safeSpent > 0L,
            isWarning = false
        )
    }
    val rawRemainingPercent = (remaining.toDouble() / safeBudget.toDouble()) * 100.0
    val clampedPercent = rawRemainingPercent.coerceIn(0.0, 100.0).toFloat()
    val fraction = (remaining.toFloat() / safeBudget.toFloat()).coerceIn(0f, 1f)
    val usedRatio = safeSpent.toDouble() / safeBudget.toDouble()
    return BudgetMetrics(
        budget = safeBudget,
        spent = safeSpent,
        remaining = remaining,
        remainingPercent = clampedPercent,
        remainingFraction = fraction,
        isOverBudget = remaining < 0L,
        isWarning = remaining >= 0L && usedRatio >= 0.80
    )
}

/** Formats remaining percentage (e.g. "100%", "99,93%", "80,82%"), matching localized decimal separator. */
internal fun formatRemainingPercentText(metrics: BudgetMetrics, isEn: Boolean): String {
    if (metrics.budget <= 0L) return "--"
    if (metrics.isOverBudget) return "0%"
    val pct = metrics.remainingPercent
    val roundedInt = pct.roundToInt()
    if (abs(pct - roundedInt.toFloat()) < 0.005f) {
        return "$roundedInt%"
    }
    val formatted = String.format(Locale.US, "%.2f", pct)
        .trimEnd('0')
        .trimEnd('.')
    val localized = if (isEn) formatted else formatted.replace('.', ',')
    return "$localized%"
}

/** Resolves SAKU header palette matching [ReportsHeader] and [MoneyManagerHeader]. */
@Composable
internal fun rememberReportsHeaderColors(): ReportsHeaderPalette {
    val isDark = sakuColors.isDark
    return remember(isDark) {
        if (isDark) {
            ReportsHeaderPalette(
                container = Color(0xFF16382C),
                border = Color(0xFF203A2F),
                ink = Color(0xFFF3F5F4),
                mutedInk = Color(0xFF9CB1A7)
            )
        } else {
            ReportsHeaderPalette(
                container = Color(0xFFDCF0E6),
                border = Color(0xFFC5E0D2),
                ink = SakuDarkGreen,
                mutedInk = Color(0xFF3A6050)
            )
        }
    }
}

internal data class ReportsHeaderPalette(
    val container: Color,
    val border: Color,
    val ink: Color,
    val mutedInk: Color
)

/** Standard top app bar for sub-screens under Reports / Analysis. */
@Composable
internal fun ReportsSubScreenTopBar(
    title: String,
    topInset: Dp,
    maxContentWidth: Dp,
    horizontalPadding: Dp,
    onBack: () -> Unit,
    trailingContent: @Composable () -> Unit = {}
) {
    val palette = rememberReportsHeaderColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.container)
            .padding(top = topInset)
    ) {
        AdaptiveCenteredItem(
            maxWidth = maxContentWidth,
            horizontalPadding = horizontalPadding
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = SakuIcons.Back),
                        contentDescription = "Kembali",
                        tint = palette.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = title,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 56.dp)
                )

                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    trailingContent()
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.border)
        )
    }
}

/**
 * Circular liquid-wave progress indicator showing remaining budget percentage.
 * Uses semantic SAKU colors: Emerald (healthy), Amber (>=80% used), Red (overbudget).
 */
@Composable
internal fun LiquidWaveProgressCircle(
    totalBudget: Long,
    spentAmount: Long,
    isEn: Boolean,
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalSakuColors.current
    val metrics = remember(totalBudget, spentAmount) {
        computeBudgetMetrics(totalBudget, spentAmount)
    }
    val hasBudget = metrics.budget > 0L

    val ringColor = when {
        !hasBudget -> if (colors.isDark) Color(0xFF2B4D3F) else Color(0xFFD1D5DB)
        metrics.isOverBudget -> SakuExpenseRed
        metrics.isWarning -> SakuAmber
        colors.isDark -> SakuEmeraldLight
        else -> SakuEmerald
    }
    val waveColor = when {
        !hasBudget -> Color.Transparent
        metrics.isOverBudget -> SakuExpenseRed.copy(alpha = if (colors.isDark) 0.28f else 0.18f)
        metrics.isWarning -> SakuAmber.copy(alpha = if (colors.isDark) 0.30f else 0.22f)
        else -> SakuEmerald.copy(alpha = if (colors.isDark) 0.34f else 0.24f)
    }
    val bgColor = if (colors.isDark) Color(0xFF183127) else Color(0xFFF6F4EC)

    val percentText = remember(metrics, isEn) {
        formatRemainingPercentText(metrics, isEn)
    }
    val subLabel = when {
        !hasBudget -> if (isEn) "Set" else "Atur"
        metrics.isOverBudget -> if (isEn) "Over" else "Melebihi"
        else -> if (isEn) "Left" else "Tersisa"
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            if (hasBudget) {
                val fillFraction = if (metrics.isOverBudget) 0.14f else metrics.remainingFraction.coerceIn(0f, 1f)
                if (fillFraction >= 0.995f) {
                    drawRect(color = waveColor)
                } else if (fillFraction > 0.01f) {
                    val baseY = h * (1f - fillFraction)
                    val amplitude = (h * 0.045f).coerceAtMost(baseY.coerceAtMost(h - baseY))
                    val wavePath = Path().apply {
                        moveTo(0f, baseY)
                        val steps = 32
                        for (i in 0..steps) {
                            val t = i / steps.toFloat()
                            val x = w * t
                            val y = baseY + (sin(t * 2.0 * PI + 0.6) * amplitude).toFloat()
                            lineTo(x, y)
                        }
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = wavePath, color = waveColor)
                }
            }
            val strokePx = 2.5.dp.toPx()
            drawCircle(
                color = ringColor,
                radius = (w - strokePx) / 2f,
                style = Stroke(width = strokePx)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            AutoFitSingleLineText(
                text = percentText,
                color = if (metrics.isOverBudget && hasBudget) SakuExpenseRed else colors.textDark,
                maxFontSize = 13.5.sp,
                minFontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subLabel,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (metrics.isOverBudget && hasBudget) SakuExpenseRed else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** 3x4 Year grid picker dialog (2018-2029) used by Statistik Bulanan -> Lainnya. */
@Composable
internal fun YearGridPickerDialog(
    initialYear: Int,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val colors = LocalSakuColors.current
    var tempYear by remember(initialYear) { mutableIntStateOf(initialYear) }
    val years = remember { (2018..2029).toList() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = tempYear.toString(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.title,
                    style = ReportsTabularTextStyle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0 until 4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until 3) {
                                val yr = years[row * 3 + col]
                                val selected = yr == tempYear
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) colors.primary else Color.Transparent)
                                        .border(
                                            1.dp,
                                            if (selected) colors.primary else colors.border,
                                            CircleShape
                                        )
                                        .clickable(role = Role.Button) { tempYear = yr },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = yr.toString(),
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.chipActiveText else colors.textDark,
                                        style = ReportsTabularTextStyle
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.trackBg)
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isEn) "Cancel" else "Batalkan",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primary)
                            .clickable(role = Role.Button) { onConfirm(tempYear) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isEn) "Confirm" else "Konfirmasi",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.chipActiveText
                        )
                    }
                }
            }
        }
    }
}

/** 4x3 Month-Year grid picker dialog used in Budget Analysis screen (Des 2026 -> modal). */
@Composable
internal fun BudgetMonthYearPickerDialog(
    initialYear: Int,
    initialMonth: Int,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val colors = LocalSakuColors.current
    var tempYear by remember(initialYear) { mutableIntStateOf(initialYear) }
    var tempMonth by remember(initialMonth) { mutableIntStateOf(initialMonth) }
    val shortMonths = remember(isEn) { SakuDateUtils.monthShortNames(isEn) }
    val fullMonths = remember(isEn) { SakuDateUtils.monthFullNames(isEn) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "${fullMonths[(tempMonth - 1).coerceIn(0, 11)]} $tempYear",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.title,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tempYear.toString(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textDark,
                        style = ReportsTabularTextStyle
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { tempYear -= 1 }) {
                            Icon(
                                painter = painterResource(id = SakuIcons.ChevronLeft),
                                contentDescription = if (isEn) "Previous year" else "Tahun sebelumnya",
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { tempYear += 1 }) {
                            Icon(
                                painter = painterResource(id = SakuIcons.ChevronRight),
                                contentDescription = if (isEn) "Next year" else "Tahun berikutnya",
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0 until 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until 4) {
                                val mIdx = row * 4 + col + 1
                                val selected = mIdx == tempMonth
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) colors.primary else Color.Transparent)
                                        .border(
                                            1.dp,
                                            if (selected) colors.primary else colors.border,
                                            CircleShape
                                        )
                                        .clickable(role = Role.Button) { tempMonth = mIdx },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = shortMonths[mIdx - 1],
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.chipActiveText else colors.textDark
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.trackBg)
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isEn) "Cancel" else "Batalkan",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primary)
                            .clickable(role = Role.Button) { onConfirm(tempYear, tempMonth) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isEn) "Confirm" else "Konfirmasi",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.chipActiveText
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom 4x4 numeric keypad bottom sheet for fast budget editing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BudgetNumpadBottomSheet(
    title: String,
    initialAmount: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val colors = LocalSakuColors.current
    var rawDigits by remember(title, initialAmount) {
        mutableStateOf(if (initialAmount > 0L) initialAmount.toString() else "")
    }
    val numericValue = rawDigits.toLongOrNull() ?: 0L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                AutoFitSingleLineText(
                    text = formatLedgerAmount(numericValue),
                    color = colors.textDark,
                    maxFontSize = 20.sp,
                    minFontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                )
            }

            val keys = listOf(
                listOf("7", "8", "9", "COLLAPSE"),
                listOf("4", "5", "6", "CLEAR"),
                listOf("1", "2", "3", "EMPTY"),
                listOf("000", "0", "BACK", "CONFIRM")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                keys.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { key ->
                            when (key) {
                                "EMPTY" -> Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                )
                                "COLLAPSE" -> NumpadActionButton(
                                    onClick = onDismiss,
                                    containerColor = colors.surface,
                                    borderColor = colors.border,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Tutup",
                                        tint = colors.textDark,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                "CLEAR" -> NumpadActionButton(
                                    onClick = { rawDigits = "" },
                                    containerColor = colors.surface,
                                    borderColor = colors.border,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        painter = painterResource(id = SakuIcons.Delete),
                                        contentDescription = "Kosongkan",
                                        tint = SakuExpenseRed,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                "BACK" -> NumpadActionButton(
                                    onClick = {
                                        if (rawDigits.isNotEmpty()) {
                                            rawDigits = rawDigits.dropLast(1)
                                        }
                                    },
                                    containerColor = colors.surface,
                                    borderColor = colors.border,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Hapus digit",
                                        tint = colors.textDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                "CONFIRM" -> NumpadActionButton(
                                    onClick = { onConfirm(numericValue) },
                                    containerColor = colors.primary,
                                    borderColor = colors.primary,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        painter = painterResource(id = SakuIcons.Check),
                                        contentDescription = "Simpan",
                                        tint = colors.chipActiveText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                else -> NumpadActionButton(
                                    onClick = {
                                        val candidate = if (rawDigits == "0") key else rawDigits + key
                                        if (candidate.length <= 12) {
                                            rawDigits = candidate
                                        }
                                    },
                                    containerColor = colors.surface,
                                    borderColor = colors.border,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = key,
                                        fontSize = if (key == "000") 15.sp else 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textDark,
                                        style = ReportsTabularTextStyle
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun NumpadActionButton(
    onClick: () -> Unit,
    containerColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
