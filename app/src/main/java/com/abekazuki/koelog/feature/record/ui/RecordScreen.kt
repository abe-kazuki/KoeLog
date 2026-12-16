package com.abekazuki.koelog.feature.record.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch

/** 新規記録 */
@Composable
fun RecordScreen(
    viewModel: RecordViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is RecordEvent.Saved -> "記録しました"
                is RecordEvent.Error -> event.message
            }
            // 前の知らせの表示中でも、次の知らせをすぐ出す
            snackbarHostState.currentSnackbarData?.dismiss()
            launch { snackbarHostState.showSnackbar(message) }
        }
    }

    SessionForm(viewModel = viewModel, saveLabel = "記録する", showYear = false, modifier = modifier)
}
