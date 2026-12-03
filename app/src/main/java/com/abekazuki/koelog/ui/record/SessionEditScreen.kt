package com.abekazuki.koelog.ui.record

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.abekazuki.koelog.ui.components.ConfirmDialog
import kotlinx.coroutines.launch

/**
 * 保存済みの記録の編集。
 *
 * [onSaved] と [onNotFound] は画面を閉じる側で知らせを出す（この画面の中で出すと、閉じたときに一緒に消えるため）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionEditScreen(
    viewModel: RecordViewModel,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onNotFound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            // 前のエラーの表示中でも、次のエラーをすぐ出す
            if (event is RecordEvent.Error) {
                snackbarHostState.currentSnackbarData?.dismiss()
                launch { snackbarHostState.showSnackbar(event.message) }
            }
        }
    }

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onSaved()
    }

    LaunchedEffect(state.loadState) {
        if (state.loadState == RecordLoadState.NOT_FOUND) onNotFound()
    }

    fun requestBack() {
        when {
            // 再描画を待たず、今の状態で判定する（保存を押した直後に戻られても閉じないため）
            viewModel.uiState.value.isSaving -> Unit
            viewModel.hasUnsavedChanges() -> showDiscardDialog = true
            else -> onBack()
        }
    }

    BackHandler { requestBack() }

    if (showDiscardDialog) {
        ConfirmDialog(
            title = "変更を破棄しますか？",
            text = "保存していない変更は失われます。",
            confirmLabel = "破棄",
            dismissLabel = "編集を続ける",
            onConfirm = {
                showDiscardDialog = false
                onBack()
            },
            onDismiss = { showDiscardDialog = false }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("記録を編集") },
                navigationIcon = {
                    IconButton(onClick = { requestBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.loadState == RecordLoadState.READY) {
            SessionForm(
                viewModel = viewModel,
                saveLabel = "更新する",
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
