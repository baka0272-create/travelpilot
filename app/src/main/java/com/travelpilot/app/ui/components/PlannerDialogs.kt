package com.travelpilot.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.travelpilot.app.ui.state.TravelPresets

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateTripDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        city: String,
        country: String,
        latitude: Double,
        longitude: Double,
        startDate: String,
        endDate: String,
        totalDays: Int,
        totalBudgetKrw: Long,
        bannerKey: String,
        notes: String
    ) -> Unit
) {
    var selectedPreset by remember { mutableStateOf(TravelPresets.cities[1]) }
    var title by remember { mutableStateOf("파리 감성 예술 여행") }
    var city by remember { mutableStateOf(selectedPreset.cityKo) }
    var country by remember { mutableStateOf(selectedPreset.countryKo) }
    var startDate by remember { mutableStateOf("2027-12-01") }
    var endDate by remember { mutableStateOf("2027-12-05") }
    var daysText by remember { mutableStateOf("5") }
    var budgetText by remember { mutableStateOf("2500000") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "새 여행 만들기",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "추천 목적지 빠른 선택",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TravelPresets.cities.forEach { preset ->
                        FilterChip(
                            selected = selectedPreset.cityKo == preset.cityKo,
                            onClick = {
                                selectedPreset = preset
                                city = preset.cityKo
                                country = preset.countryKo
                                title = "${preset.cityKo} 스마트 여행"
                            },
                            label = { Text(preset.cityKo) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("여행 제목") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trip_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("도시") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("국가") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("시작일") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("종료일") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { daysText = it.filter(Char::isDigit) },
                        label = { Text("일수(일)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it.filter(Char::isDigit) },
                        label = { Text("총 예산(원)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("메모 (선택)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeTitle = title.ifBlank { "$city 여행" }
                    val safeDays = daysText.toIntOrNull()?.coerceIn(1, 30) ?: 3
                    val safeBudget = budgetText.toLongOrNull() ?: 1_000_000L
                    onConfirm(
                        safeTitle,
                        city.ifBlank { selectedPreset.cityKo },
                        country.ifBlank { selectedPreset.countryKo },
                        selectedPreset.latitude,
                        selectedPreset.longitude,
                        startDate,
                        endDate,
                        safeDays,
                        safeBudget,
                        selectedPreset.bannerKey,
                        notes
                    )
                },
                modifier = Modifier.testTag("confirm_create_trip_button")
            ) {
                Text("생성")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddItineraryItemDialog(
    totalDays: Int,
    defaultLatitude: Double,
    defaultLongitude: Double,
    initialDay: Int = 1,
    onDismiss: () -> Unit,
    onConfirm: (
        dayNumber: Int,
        timeSlot: String,
        title: String,
        placeName: String,
        category: String,
        latitude: Double,
        longitude: Double,
        estimatedCostKrw: Long,
        notes: String
    ) -> Unit
) {
    var dayNumber by remember { mutableIntStateOf(initialDay.coerceIn(1, totalDays.coerceAtLeast(1))) }
    var timeSlot by remember { mutableStateOf("11:00") }
    var title by remember { mutableStateOf("") }
    var placeName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("관광지") }
    var costText by remember { mutableStateOf("20000") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "새 일정 추가",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "일자 선택",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (d in 1..totalDays.coerceIn(1, 14)) {
                        FilterChip(
                            selected = dayNumber == d,
                            onClick = { dayNumber = d },
                            label = { Text("Day $d") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = timeSlot,
                        onValueChange = { timeSlot = it },
                        label = { Text("시간 (예: 14:30)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it.filter(Char::isDigit) },
                        label = { Text("예상 비용(원)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("일정 제목 *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("itinerary_title_input")
                )
                OutlinedTextField(
                    value = placeName,
                    onValueChange = { placeName = it },
                    label = { Text("장소명") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "카테고리",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TravelPresets.itineraryCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("메모 / 예약 번호") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val jitter = ((dayNumber * 7) % 10 - 5) * 0.004
                    onConfirm(
                        dayNumber,
                        timeSlot.ifBlank { "10:00" },
                        title.trim(),
                        placeName.ifBlank { title.trim() },
                        category,
                        defaultLatitude + jitter,
                        defaultLongitude - jitter,
                        costText.toLongOrNull() ?: 0L,
                        notes
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_itinerary_button")
            ) {
                Text("추가")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseDialog(
    totalDays: Int,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        category: String,
        amountKrw: Long,
        dayNumber: Int,
        note: String
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("식비") }
    var dayNumber by remember { mutableIntStateOf(1) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "지출 기록 추가",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("지출 항목명 *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("금액 (원) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )
                Text(
                    text = "카테고리",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TravelPresets.budgetCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Text(
                    text = "여행 일차",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (d in 1..totalDays.coerceIn(1, 10)) {
                        FilterChip(
                            selected = dayNumber == d,
                            onClick = { dayNumber = d },
                            label = { Text("Day $d") }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("메모 (결제 수단 등)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        title.trim(),
                        category,
                        amountText.toLongOrNull() ?: 0L,
                        dayNumber,
                        note
                    )
                },
                enabled = title.isNotBlank() && (amountText.toLongOrNull() ?: 0L) > 0L,
                modifier = Modifier.testTag("confirm_add_expense_button")
            ) {
                Text("저장")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}
