package com.abekazuki.koelog.feature.history.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.ui.components.summary
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("M/d (E)", Locale.JAPANESE)

@Composable
fun PracticeSessionCard(
    session: PracticeSession,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = session.date.format(dateFormatter),
                style = MaterialTheme.typography.titleMedium
            )

            if (session.warmupMemo.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = session.warmupMemo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (session.readingMemo.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = session.readingMemo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (session.drillRecords.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(session.drillRecords.size) { index ->
                        SuggestionChip(
                            onClick = onClick,
                            label = { Text(session.drillRecords[index].summary()) }
                        )
                    }
                }
            }

            if (session.voiceRecords.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(session.voiceRecords.size) { index ->
                        SuggestionChip(
                            onClick = onClick,
                            label = { Text(session.voiceRecords[index].summary()) }
                        )
                    }
                }
            }

            if (session.mistakes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(session.mistakes.size) { index ->
                        val mistake = session.mistakes[index]
                        SuggestionChip(
                            onClick = onClick,
                            label = { Text("${mistake.word}: ${mistake.correctAccent.displayName}→${mistake.wrongAccent.displayName}") }
                        )
                    }
                }
            }
        }
    }
}
