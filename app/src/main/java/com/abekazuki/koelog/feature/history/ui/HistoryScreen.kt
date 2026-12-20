package com.abekazuki.koelog.feature.history.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abekazuki.koelog.core.model.AccentGroup
import com.abekazuki.koelog.core.model.RecordKind

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onSessionClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val sessions by viewModel.sessions.collectAsState()
    val query by viewModel.query.collectAsState()
    val period by viewModel.period.collectAsState()
    val accentGroup by viewModel.accentGroup.collectAsState()
    val recordKind by viewModel.recordKind.collectAsState()
    // 記録そのものではなく ID で持ち、確認に出す内容は最新の一覧から引く
    var deletingSessionId by rememberSaveable { mutableStateOf<Long?>(null) }

    sessions.find { it.id == deletingSessionId }?.let { session ->
        DeleteSessionDialog(
            session = session,
            onConfirm = {
                deletingSessionId = null
                viewModel.delete(session)
            },
            onDismiss = { deletingSessionId = null }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::updateQuery,
            label = { Text("気づき・課題・単語を検索") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HistoryPeriod.entries.forEach { option ->
                FilterChip(
                    selected = period == option,
                    onClick = { viewModel.updatePeriod(option) },
                    label = { Text(option.label) }
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${sessions.size}件",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 記録の種類で絞り込む（その種類の記録を含むセッション）。選べるのは 1 つだけで、もう一度押すと解除
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RecordKind.entries.forEach { kind ->
                FilterChip(
                    selected = recordKind == kind,
                    onClick = { viewModel.toggleRecordKind(kind) },
                    label = { Text(kind.label) }
                )
            }
        }

        // 正しいアクセント型の分類で絞り込む。選べるのは 1 つだけで、もう一度押すと解除
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AccentGroup.entries.forEach { group ->
                FilterChip(
                    selected = accentGroup == group,
                    onClick = { viewModel.toggleAccentGroup(group) },
                    label = { Text(group.label) }
                )
            }
        }

        if (sessions.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        query.isNotBlank() || accentGroup != null || recordKind != null -> "見つかりませんでした"
                        period != HistoryPeriod.ALL -> "この期間の記録はありません"
                        else -> "まだ記録がありません"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = sessions,
                    key = { it.id }
                ) { session ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            // スワイプでは消さずに確認を出し、false を返してカードを元の位置に戻す
                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                deletingSessionId = session.id
                                false
                            } else {
                                true
                            }
                        }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = "削除",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        enableDismissFromStartToEnd = false
                    ) {
                        PracticeSessionCard(session = session, onClick = { onSessionClick(session.id) })
                    }
                }
            }
        }
    }
}
