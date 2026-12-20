package com.abekazuki.koelog.feature.history.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abekazuki.koelog.feature.history.model.SessionSummary
import com.abekazuki.koelog.core.ui.components.ratingsLabel
import com.abekazuki.koelog.core.ui.components.weakSoundsLabel
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("yyyy/M/d (E)", Locale.JAPANESE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailScreen(
    viewModel: SessionDetailViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val session by viewModel.session.collectAsState()
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val deleting = session
    if (showDeleteDialog && deleting != null) {
        DeleteSessionDialog(
            session = deleting,
            onConfirm = {
                showDeleteDialog = false
                viewModel.delete(deleting)
                onBack()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(session?.date?.format(dateFormatter) ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
                    }
                },
                actions = {
                    session?.let { current ->
                        IconButton(onClick = { onEdit(current.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "編集")
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "削除")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val current = session
        if (current == null) {
            Box(modifier = Modifier.padding(innerPadding))
        } else {
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                SessionSummaryRow(summary = SessionSummary.from(current))
                Spacer(modifier = Modifier.height(20.dp))

                if (current.warmupMemo.isNotBlank()) {
                    Text(text = "ウォームアップ・滑舌", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = current.warmupMemo, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(20.dp))
                }

                if (current.readingMemo.isNotBlank()) {
                    Text(text = "音読・気づき", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = current.readingMemo, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(20.dp))
                }

                val hasMemo = current.warmupMemo.isNotBlank() || current.readingMemo.isNotBlank()

                if (current.drillRecords.isNotEmpty()) {
                    if (hasMemo) {
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    Text(text = "滑舌・種目記録", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    current.drillRecords.forEach { record ->
                        Card(modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = record.exerciseName, style = MaterialTheme.typography.bodyMedium)
                                    record.bpm?.let {
                                        Text(
                                            text = "${it}bpm",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                record.ratingsLabel()?.let {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = it, style = MaterialTheme.typography.bodySmall)
                                }
                                record.weakSoundsLabel()?.let {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(text = it, style = MaterialTheme.typography.bodySmall)
                                }
                                if (record.memo.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = record.memo,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                if (current.voiceRecords.isNotEmpty()) {
                    if (hasMemo || current.drillRecords.isNotEmpty()) {
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    Text(text = "発声", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    current.voiceRecords.forEach { record ->
                        Card(modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = record.exerciseName, style = MaterialTheme.typography.bodyMedium)
                                    record.seconds?.let {
                                        Text(
                                            text = "${it}秒",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                record.ratingsLabel()?.let {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = it, style = MaterialTheme.typography.bodySmall)
                                }
                                if (record.memo.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = record.memo,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                if (current.mistakes.isNotEmpty()) {
                    if (hasMemo || current.drillRecords.isNotEmpty() || current.voiceRecords.isNotEmpty()) {
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    Text(text = "気になったアクセント間違い", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    current.mistakes.forEach { mistake ->
                        Card(modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(text = mistake.word, style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SuggestionChip(onClick = {}, label = { Text("正: ${mistake.correctAccent.displayName}") })
                                    SuggestionChip(onClick = {}, label = { Text("誤: ${mistake.wrongAccent.displayName}") })
                                }
                                if (mistake.memo.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = mistake.memo,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** このセッションで記録した種目数・発声の数・アクセント間違いの数（同じ日付の別セッションは含まない） */
@Composable
private fun SessionSummaryRow(summary: SessionSummary) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SummaryItem(label = "種目", value = summary.drillCount)
            SummaryItem(label = "発声", value = summary.voiceCount)
            SummaryItem(label = "アクセント間違い", value = summary.mistakeCount)
        }
    }
}

@Composable
private fun SummaryItem(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "${value}件",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
