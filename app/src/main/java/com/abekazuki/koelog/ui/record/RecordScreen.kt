package com.abekazuki.koelog.ui.record

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier

/** 新規記録 */
@Composable
fun RecordScreen(
    viewModel: RecordViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is RecordEvent.Saved -> snackbarHostState.showSnackbar("記録しました")
                is RecordEvent.Error -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    SessionForm(viewModel = viewModel, saveLabel = "記録する", modifier = modifier)
}
