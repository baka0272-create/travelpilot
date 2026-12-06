package com.travelpilot.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.travelpilot.app.data.local.BudgetExpenseEntity
import com.travelpilot.app.data.local.TripEntity
import com.travelpilot.app.data.repository.AiBudgetAdvice
import com.travelpilot.app.data.repository.TripContextSnapshot
import com.travelpilot.app.ui.components.CategoryPill
import com.travelpilot.app.ui.components.FirebaseSampleAiNoticeBanner
import com.travelpilot.app.ui.components.PixelCoinBadge
import com.travelpilot.app.ui.components.RetroCardTone
import com.travelpilot.app.ui.components.RetroPixelCard
import com.travelpilot.app.ui.components.RetroPixelDottedDivider
import com.travelpilot.app.ui.components.categoryColor
import com.travelpilot.app.ui.components.formatKrw
import com.travelpilot.app.ui.state.UiState
import com.travelpilot.app.ui.theme.RoseAlert
import com.travelpilot.app.ui.theme.TealSeafoam

private data class QuickExpenseOption(
    val chipLabel: String,
    val title: String,
    val category: String,
    val amountKrw: Long
)

private val quickExpenseOptions = listOf(
    QuickExpenseOption("☕ 커피 6천원", "카페 · 커피", "식비", 6_000L),
    QuickExpenseOption("🍜 식사 2만원", "현지 식사", "식비", 20_000L),
    QuickExpenseOption("🚇 교통 1만원", "교통 패스/택시", "교통", 10_000L),
    QuickExpenseOption("🎟️ 입장 2만원", "전망대/입장권", "관광", 20_000L)
)

@Composable
fun BudgetScreen(
    activeTrip: TripEntity?,
    expenses: List<BudgetExpenseEntity>,
    itineraryCount: Int,
    budgetAdviceState: UiState<AiBudgetAdvice>,
    onRequestBudgetAdvice: (TripContextSnapshot) -> Unit,
    onQuickAddExpense: (title: String, category: String, amountKrw: Long) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onOpenAddExpenseDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalBudget = activeTrip?.totalBudgetKrw ?: 0L
    val totalSpent = expenses.sumOf { it.amountKrw }
    val remaining = totalBudget - totalSpent
    val usageRatio = if (totalBudget > 0L) (totalSpent.toFloat() / totalBudget.toFloat()).coerceIn(0f, 1.5f) else 0f

    val categoryTotals = expenses
        .groupBy { it.category }
        .mapValues { (_, list) -> list.sumOf { it.amountKrw } }
        .entries
        .sortedByDescending { it.value }

    val tripContext = TripContextSnapshot(
        tripTitle = activeTrip?.title ?: "내 여행",
        destinationCity = activeTrip?.destinationCity ?: "도쿄",
        totalDays = activeTrip?.totalDays ?: 3,
        totalBudgetKrw = totalBudget,
        spentKrw = totalSpent,
        itineraryCount = itineraryCount,
        currentWeatherSummary = null,
        baseLatitude = activeTrip?.latitude ?: 35.6762,
        baseLongitude = activeTrip?.longitude ?: 139.6503
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // iOS Large Title
            item {
                Column {
                    Text(
                        text = "예산",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = activeTrip?.title ?: "여행을 선택해 주세요",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Retro Pixel Parchment Budget Overview Card
            item {
                RetroPixelCard(
                    modifier = Modifier.fillMaxWidth(),
                    tone = RetroCardTone.Parchment,
                    cornerRadius = 16.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(104.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 12.dp.toPx()
                                    drawArc(
                                        color = trackColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    if (totalSpent > 0L) {
                                        var currentStart = -90f
                                        categoryTotals.forEach { entry ->
                                            val sweep = (entry.value.toFloat() / totalSpent.toFloat()) * 360f
                                            drawArc(
                                                color = categoryColor(entry.key),
                                                startAngle = currentStart,
                                                sweepAngle = (sweep - 3f).coerceAtLeast(2f),
                                                useCenter = false,
                                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                            )
                                            currentStart += sweep
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${(usageRatio * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "사용",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PixelCoinBadge(animateSpin = true)
                                    Text(
                                        text = "총 예산 ${formatKrw(totalBudget)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatKrw(totalSpent),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (remaining < 0L) RoseAlert else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (remaining >= 0L) {
                                        "남은 예산 ${formatKrw(remaining)}"
                                    } else {
                                        "초과 ${formatKrw(-remaining)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (remaining >= 0L) TealSeafoam else RoseAlert
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                LinearProgressIndicator(
                                    progress = { usageRatio.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = if (remaining < 0L) RoseAlert else MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }

                        if (categoryTotals.isNotEmpty()) {
                            RetroPixelDottedDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                categoryTotals.forEach { (category, amount) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(categoryColor(category))
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(category, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            text = formatKrw(amount),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1-Tap Quick Expense Pills
            if (activeTrip != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            PixelCoinBadge(animateSpin = false, modifier = Modifier.size(16.dp))
                            Text(
                                text = "원탭 빠른 지출",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickExpenseOptions) { option ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .clickable {
                                            onQuickAddExpense(option.title, option.category, option.amountKrw)
                                        }
                                        .testTag("quick_expense_${option.title}")
                                ) {
                                    Text(
                                        text = "+ ${option.chipLabel}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Retro Pixel AI Budget Coach Card
            item {
                RetroPixelCard(
                    modifier = Modifier.fillMaxWidth(),
                    tone = RetroCardTone.IvoryClean,
                    cornerRadius = 16.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "AI 예산 코치",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            TextButton(
                                onClick = { onRequestBudgetAdvice(tripContext) },
                                modifier = Modifier.testTag("analyze_budget_button")
                            ) {
                                Text("진단하기")
                            }
                        }

                        when (budgetAdviceState) {
                            is UiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text("지출 패턴 분석 중...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is UiState.Success -> {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = budgetAdviceState.data.headline,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        budgetAdviceState.data.tips.forEach { tip ->
                                            Text(
                                                text = "• $tip",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            is UiState.Error -> {
                                Text(
                                    text = budgetAdviceState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            UiState.Idle -> Unit
                        }

                        FirebaseSampleAiNoticeBanner()
                    }
                }
            }

            item {
                Text(
                    text = "지출 내역 (${expenses.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            if (expenses.isEmpty()) {
                item {
                    RetroPixelCard(
                        modifier = Modifier.fillMaxWidth(),
                        tone = RetroCardTone.IvoryClean,
                        cornerRadius = 16.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                            Text("기록된 지출이 없습니다", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "상단 원탭 버튼이나 + 버튼으로 지출을 기록해 보세요.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                // Retro Pixel Grouped List Card for Expenses
                item {
                    RetroPixelCard(
                        modifier = Modifier.fillMaxWidth(),
                        tone = RetroCardTone.IvoryClean,
                        cornerRadius = 16.dp
                    ) {
                        Column {
                            expenses.forEachIndexed { idx, expense ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CategoryPill(category = expense.category)
                                            Text(
                                                text = "Day ${expense.dayNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = expense.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (expense.note.isNotBlank()) {
                                            Text(
                                                text = expense.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatKrw(expense.amountKrw),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(
                                        onClick = { onDeleteExpense(expense.id) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_expense_${expense.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "지출 삭제",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (idx < expenses.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 16.dp),
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeTrip != null) {
            FloatingActionButton(
                onClick = onOpenAddExpenseDialog,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(2.dp, 4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("add_expense_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "지출 추가")
            }
        }
    }
}
