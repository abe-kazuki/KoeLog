package com.abekazuki.koelog.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.ui.graphics.vector.ImageVector

enum class KoeLogDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    RECORD("record", "記録", Icons.Default.Add),
    HISTORY("history", "履歴", Icons.Default.List),
    ANALYTICS("analytics", "分析", Icons.Default.Info)
}
