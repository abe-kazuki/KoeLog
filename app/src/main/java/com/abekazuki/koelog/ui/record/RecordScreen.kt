package com.abekazuki.koelog.ui.record

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.DatePicker
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abekazuki.koelog.ui.components.AccentTypeSelector
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("M/d (E)", Locale.JAPANESE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(
    viewModel: RecordViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is RecordEvent.Saved -> snackbarHostState.showSnackbar("記録しました")
                is RecordEvent.Error -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.updateDate(
                            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                        )
                    }
                    showDatePicker = false
                }) { Text("決定") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDatePicker = false }) { Text("キャンセル") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value = state.date.format(dateFormatter),
            onValueChange = {},
            readOnly = true,
            label = { Text("日付") },
            trailingIcon = {
                IconButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "日付を変更")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = state.warmupMemo,
            onValueChange = viewModel::updateWarmupMemo,
            label = { Text("ウォームアップ・滑舌") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = state.readingMemo,
            onValueChange = viewModel::updateReadingMemo,
            label = { Text("音読・気づき") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))

        Text(text = "BPM記録", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = state.bpmExerciseInput,
                onValueChange = viewModel::updateBpmExerciseInput,
                label = { Text("種目名") },
                singleLine = true,
                modifier = Modifier.weight(2f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedTextField(
                value = state.bpmValueInput,
                onValueChange = viewModel::updateBpmValueInput,
                label = { Text("BPM") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = viewModel::addBpmEntry) {
                Icon(Icons.Default.Add, contentDescription = "BPMを追加")
            }
        }

        if (state.bpmEntries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow {
                items(state.bpmEntries.size) { index ->
                    val entry = state.bpmEntries[index]
                    InputChip(
                        selected = false,
                        onClick = {},
                        label = { Text("${entry.exerciseName} ${entry.bpm}bpm") },
                        trailingIcon = {
                            IconButton(onClick = { viewModel.removeBpmEntry(index) }) {
                                Icon(Icons.Default.Close, contentDescription = "削除", modifier = Modifier.width(16.dp))
                            }
                        },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))

        Text(text = "気になったアクセント間違い", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = state.mistakeWordInput,
            onValueChange = viewModel::updateMistakeWordInput,
            label = { Text("単語") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        AccentTypeSelector(
            label = "正しいアクセント",
            selected = state.mistakeCorrectInput,
            onSelect = viewModel::updateMistakeCorrectInput,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        AccentTypeSelector(
            label = "間違えたアクセント",
            selected = state.mistakeWrongInput,
            onSelect = viewModel::updateMistakeWrongInput,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = state.mistakeMemoInput,
            onValueChange = viewModel::updateMistakeMemoInput,
            label = { Text("メモ（任意）") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(onClick = viewModel::addMistakeEntry, modifier = Modifier.fillMaxWidth()) {
            Text("この間違いを追加")
        }

        if (state.mistakeEntries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            state.mistakeEntries.forEachIndexed { index, entry ->
                InputChip(
                    selected = false,
                    onClick = {},
                    label = { Text("${entry.word}: ${entry.correctAccent.displayName}→${entry.wrongAccent.displayName}") },
                    trailingIcon = {
                        IconButton(onClick = { viewModel.removeMistakeEntry(index) }) {
                            Icon(Icons.Default.Close, contentDescription = "削除", modifier = Modifier.width(16.dp))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = viewModel::save,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("記録する")
        }
    }
}
