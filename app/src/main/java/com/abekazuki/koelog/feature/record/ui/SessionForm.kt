package com.abekazuki.koelog.feature.record.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.core.ui.components.summary
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("M/d (E)", Locale.JAPANESE)
private val dateWithYearFormatter = DateTimeFormatter.ofPattern("yyyy/M/d (E)", Locale.JAPANESE)

/**
 * 記録の入力欄。新規（[RecordScreen]）と編集（[SessionEditScreen]）で共用する
 *
 * @param showYear 日付に年を出すか。編集では古い記録も開くので出す
 */
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun SessionForm(
    viewModel: RecordViewModel,
    saveLabel: String,
    showYear: Boolean,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val exerciseSuggestions by viewModel.exerciseSuggestions.collectAsState()
    var showDatePicker by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val drillSection = remember { BringIntoViewRequester() }
    val voiceSection = remember { BringIntoViewRequester() }
    val mistakeSection = remember { BringIntoViewRequester() }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            // Material3のDatePickerは日付をUTC 0時のミリ秒で扱う
            initialSelectedDateMillis = state.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.updateDate(
                            Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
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
            value = state.date.format(if (showYear) dateWithYearFormatter else dateFormatter),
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

        Text(
            text = "滑舌・種目記録",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.bringIntoViewRequester(drillSection)
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = state.drillNameInput,
            onValueChange = viewModel::updateDrillNameInput,
            label = { Text("種目名") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(exerciseSuggestions) { name ->
                SuggestionChip(
                    onClick = { viewModel.updateDrillNameInput(name) },
                    label = { Text(name) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = state.drillBpmInput,
            onValueChange = viewModel::updateDrillBpmInput,
            label = { Text("BPM（任意）") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        RatingSelector(
            label = "母音の明瞭さ",
            value = state.drillVowelInput,
            onValueChange = viewModel::updateDrillVowel
        )
        Spacer(modifier = Modifier.height(8.dp))
        RatingSelector(
            label = "子音の明瞭さ",
            value = state.drillConsonantInput,
            onValueChange = viewModel::updateDrillConsonant
        )
        Spacer(modifier = Modifier.height(8.dp))
        RatingSelector(
            label = "響き",
            value = state.drillResonanceInput,
            onValueChange = viewModel::updateDrillResonance
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "崩れた音（行）",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KanaRow.entries.forEach { row ->
                FilterChip(
                    selected = row in state.drillWeakSoundsInput,
                    onClick = { viewModel.toggleDrillWeakSound(row) },
                    label = { Text(row.displayName) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = state.drillMemoInput,
            onValueChange = viewModel::updateDrillMemoInput,
            label = { Text("種目メモ（任意）") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        InputActions(
            applyLabel = if (state.editingDrillIndex == null) "この種目を追加" else "この種目を更新",
            isEditing = state.editingDrillIndex != null,
            hasPendingInput = state.hasPendingDrillInput(),
            onApply = viewModel::applyDrillInput,
            onClear = viewModel::clearDrillInput
        )

        if (state.drillEntries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            EntriesHint()
            state.drillEntries.forEachIndexed { index, entry ->
                InputChip(
                    selected = index == state.editingDrillIndex,
                    onClick = {
                        viewModel.startEditDrill(index)
                        // 入力欄は一覧より上にあるので、画面の外なら見える位置まで動かす
                        if (viewModel.uiState.value.editingDrillIndex == index) {
                            scope.launch { drillSection.bringIntoView() }
                        }
                    },
                    label = { Text(entry.summary(), maxLines = 2) },
                    trailingIcon = {
                        IconButton(onClick = { viewModel.removeDrillEntry(index) }) {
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
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "発声",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.bringIntoViewRequester(voiceSection)
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = state.voiceNameInput,
            onValueChange = viewModel::updateVoiceNameInput,
            label = { Text("種目名") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(viewModel.voiceExerciseSuggestions) { name ->
                SuggestionChip(
                    onClick = { viewModel.updateVoiceNameInput(name) },
                    label = { Text(name) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = state.voiceSecondsInput,
            onValueChange = viewModel::updateVoiceSecondsInput,
            label = { Text("秒数（任意）") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        RatingSelector(
            label = "息の支え",
            value = state.voiceBreathInput,
            onValueChange = viewModel::updateVoiceBreath
        )
        Spacer(modifier = Modifier.height(8.dp))
        RatingSelector(
            label = "声量",
            value = state.voiceVolumeInput,
            onValueChange = viewModel::updateVoiceVolume
        )
        Spacer(modifier = Modifier.height(8.dp))
        RatingSelector(
            label = "音程の安定",
            value = state.voicePitchInput,
            onValueChange = viewModel::updateVoicePitch
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = state.voiceMemoInput,
            onValueChange = viewModel::updateVoiceMemoInput,
            label = { Text("発声メモ（任意）") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        InputActions(
            applyLabel = if (state.editingVoiceIndex == null) "この発声を追加" else "この発声を更新",
            isEditing = state.editingVoiceIndex != null,
            hasPendingInput = state.hasPendingVoiceInput(),
            onApply = viewModel::applyVoiceInput,
            onClear = viewModel::clearVoiceInput
        )

        if (state.voiceEntries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            EntriesHint()
            state.voiceEntries.forEachIndexed { index, entry ->
                InputChip(
                    selected = index == state.editingVoiceIndex,
                    onClick = {
                        viewModel.startEditVoice(index)
                        if (viewModel.uiState.value.editingVoiceIndex == index) {
                            scope.launch { voiceSection.bringIntoView() }
                        }
                    },
                    label = { Text(entry.summary(), maxLines = 2) },
                    trailingIcon = {
                        IconButton(onClick = { viewModel.removeVoiceEntry(index) }) {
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
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "気になったアクセント間違い",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.bringIntoViewRequester(mistakeSection)
        )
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

        InputActions(
            applyLabel = if (state.editingMistakeIndex == null) "この間違いを追加" else "この間違いを更新",
            isEditing = state.editingMistakeIndex != null,
            hasPendingInput = state.hasPendingMistakeInput(),
            onApply = viewModel::applyMistakeInput,
            onClear = viewModel::clearMistakeInput
        )

        if (state.mistakeEntries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            EntriesHint()
            state.mistakeEntries.forEachIndexed { index, entry ->
                InputChip(
                    selected = index == state.editingMistakeIndex,
                    onClick = {
                        viewModel.startEditMistake(index)
                        if (viewModel.uiState.value.editingMistakeIndex == index) {
                            scope.launch { mistakeSection.bringIntoView() }
                        }
                    },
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
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(saveLabel)
        }
    }
}

/** 入力欄の内容を反映するボタンと、書きかけを消す（1件を直している間は、直すのをやめる）ボタン */
@Composable
private fun InputActions(
    applyLabel: String,
    isEditing: Boolean,
    hasPendingInput: Boolean,
    onApply: () -> Unit,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(onClick = onApply, modifier = Modifier.weight(1f)) {
            Text(applyLabel)
        }
        if (isEditing || hasPendingInput) {
            TextButton(onClick = onClear) {
                Text(if (isEditing) "やめる" else "入力を消す")
            }
        }
    }
}

@Composable
private fun EntriesHint() {
    Text(
        text = "押すと中身を直せます",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
