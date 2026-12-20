package com.abekazuki.koelog.feature.analytics.ui

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * @param snackbarHostState 書き出しの結果（記録なし・失敗）を知らせるために受け取る
 */
@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val exportState by viewModel.exportState.collectAsState()
    val context = LocalContext.current
    // Snackbar は表示が終わるまで戻らないので、結果の処理とは別のコルーチンで出す
    val snackbarScope = rememberCoroutineScope()

    /** 前の知らせが残っていると新しい結果が後回しになるので、消してから出す */
    fun showExportMessage(message: String) {
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarScope.launch { snackbarHostState.showSnackbar(message) }
    }

    // 結果は状態で届くので、処理したらすぐ消す。画面が作り直されても共有シートや Snackbar を出し直さないため
    LaunchedEffect(exportState.result) {
        when (val result = exportState.result) {
            is ExportResult.Ready -> {
                try {
                    context.startActivity(buildShareIntent(Uri.parse(result.uri)))
                } catch (e: Exception) {
                    // 受け取れるアプリが無い（ActivityNotFoundException）などで開けなかった。書き出しは失敗として知らせる
                    Log.w(TAG, "共有シートを開けませんでした", e)
                    showExportMessage(FAILED_MESSAGE)
                } finally {
                    // どの場合でも結果を残さない。残ると画面が作り直されるたびに共有シートが開き直る
                    viewModel.onExportResultHandled()
                }
            }
            ExportResult.NoRecords -> {
                showExportMessage("書き出す記録がありません")
                viewModel.onExportResultHandled()
            }
            ExportResult.Failed -> {
                showExportMessage(FAILED_MESSAGE)
                viewModel.onExportResultHandled()
            }
            null -> Unit
        }
    }

    val accentCounts by viewModel.accentCounts.collectAsState()
    val topWords by viewModel.topWords.collectAsState()
    val bpmHistory by viewModel.bpmHistory.collectAsState()
    val bestBpmByExercise by viewModel.bestBpmByExercise.collectAsState()
    val voiceSecondsTrends by viewModel.voiceSecondsTrends.collectAsState()
    val ratingHistory by viewModel.ratingHistory.collectAsState()
    val weakSoundCounts by viewModel.weakSoundCounts.collectAsState()
    val practiceStats by viewModel.practiceStats.collectAsState()

    val ratedDays = ratingHistory.filter {
        it.vowelClarity != null || it.consonantClarity != null || it.resonance != null
    }
    val hasRatings = ratedDays.isNotEmpty()

    if (accentCounts.isEmpty() && topWords.isEmpty() && bpmHistory.isEmpty() &&
        voiceSecondsTrends.isEmpty() && !hasRatings && weakSoundCounts.isEmpty() && practiceStats.totalDays == 0
    ) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "データが溜まると分析結果が表示されます",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                // 分析に出る項目が無くても記録はありうるので、ここでも書き出せるようにする
                ExportCsvButton(
                    isExporting = exportState.isExporting,
                    onClick = viewModel::exportCsv
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            ExportCsvButton(
                isExporting = exportState.isExporting,
                onClick = viewModel::exportCsv,
                modifier = Modifier.align(Alignment.End)
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (practiceStats.totalDays > 0) {
                Text(
                    text = "練習の継続",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatItem(label = "連続", value = practiceStats.currentStreak)
                    StatItem(label = "最長", value = practiceStats.longestStreak)
                    StatItem(label = "今週", value = practiceStats.daysThisWeek)
                    StatItem(label = "今月", value = practiceStats.daysThisMonth)
                }
                if (practiceStats.currentStreak == 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "今日練習すると連続記録がスタートします",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            if (accentCounts.isNotEmpty()) {
                Text(
                    text = "アクセント型別ミス数",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                val maxCount = accentCounts.maxOf { it.second }.toFloat()
                accentCounts.forEach { (accentType, count) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = accentType.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1.2f)
                        )
                        LinearProgressIndicator(
                            progress = { count / maxCount },
                            modifier = Modifier
                                .weight(2f)
                                .height(12.dp)
                        )
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(0.3f)
                        )
                    }
                }
            }

            if (topWords.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "よく間違える単語",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                topWords.forEachIndexed { index, (word, count) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${index + 1}. $word",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${count}回",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (bpmHistory.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "BPM推移",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                val byExercise = bpmHistory.groupBy { it.exerciseName }
                byExercise.forEach { (exerciseName, points) ->
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = exerciseName,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            bestBpmByExercise[exerciseName]?.let { best ->
                                Text(
                                    text = "自己ベスト $best",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = points.takeLast(6).joinToString(" → ") { "${it.bpm}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 発声は新しい記録の種類なので、秒数の記録がまだ無くても見出しと案内を出して入力できることを知らせる
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "発声の秒数の推移",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (voiceSecondsTrends.isEmpty()) {
                Text(
                    text = "発声の記録で秒数を入れると、種目ごとの推移が表示されます",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                voiceSecondsTrends.forEach { trend ->
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = trend.exerciseName,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "最長 ${trend.bestSeconds}秒",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = trend.recentSeconds.joinToString(" → ") { "${it}秒" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (hasRatings) {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "滑舌の評価推移",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "日ごとの平均（1〜5・直近14日分）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                RatingLineChart(points = ratedDays.takeLast(14))
            }

            if (weakSoundCounts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "崩れやすい音",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                val maxWeakCount = weakSoundCounts.maxOf { it.second }.toFloat()
                weakSoundCounts.forEach { (row, count) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = row.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1.2f)
                        )
                        LinearProgressIndicator(
                            progress = { count / maxWeakCount },
                            modifier = Modifier
                                .weight(2f)
                                .height(12.dp)
                        )
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(0.3f)
                        )
                    }
                }
            }
        }
    }
}

private const val TAG = "AnalyticsScreen"
private const val FAILED_MESSAGE = "書き出しに失敗しました。もう一度お試しください"

/**
 * 全記録を CSV で書き出すボタン。書き出し中は二重に押せないよう無効にし、
 * 回転表示と文言で処理中であることを伝える
 */
@Composable
private fun ExportCsvButton(
    isExporting: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = !isExporting,
        modifier = modifier
    ) {
        // 文言がそのまま読み上げられるので、アイコンと回転表示は飾りとして説明を付けない
        if (isExporting) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize)
            )
        }
        Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
        Text(if (isExporting) "書き出し中…" else "CSV で書き出す")
    }
}

@Composable
private fun StatItem(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "${value}日",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
