package com.abekazuki.koelog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.abekazuki.koelog.feature.analytics.data.export.CsvFileExporter
import com.abekazuki.koelog.core.data.PracticeSessionRepository
import com.abekazuki.koelog.feature.analytics.ui.AnalyticsScreen
import com.abekazuki.koelog.feature.analytics.ui.AnalyticsViewModel
import com.abekazuki.koelog.feature.history.ui.HistoryScreen
import com.abekazuki.koelog.feature.history.ui.HistoryViewModel
import com.abekazuki.koelog.feature.history.ui.SessionDetailScreen
import com.abekazuki.koelog.feature.history.ui.SessionDetailViewModel
import com.abekazuki.koelog.navigation.KoeLogDestination
import com.abekazuki.koelog.feature.record.ui.RecordScreen
import com.abekazuki.koelog.feature.record.ui.RecordViewModel
import com.abekazuki.koelog.feature.record.ui.SessionEditScreen
import com.abekazuki.koelog.core.ui.theme.KoeLogTheme
import kotlinx.coroutines.launch

private const val SESSION_DETAIL_ROUTE = "session_detail/{sessionId}"
private const val SESSION_EDIT_ROUTE = "session_edit/{sessionId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as KoeLogApplication
        val repository = app.practiceSessionRepository
        val csvFileExporter = app.csvFileExporter
        setContent {
            KoeLogTheme {
                KoeLogApp(repository = repository, csvFileExporter = csvFileExporter)
            }
        }
    }
}

@Composable
fun KoeLogApp(repository: PracticeSessionRepository, csvFileExporter: CsvFileExporter) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    /** 編集画面を閉じて知らせる。続けて呼ばれても、その下の詳細までは閉じない */
    fun closeEdit(message: String? = null) {
        val closed = navController.popBackStack(SESSION_EDIT_ROUTE, inclusive = true)
        if (closed && message != null) {
            snackbarHostState.currentSnackbarData?.dismiss()
            scope.launch { snackbarHostState.showSnackbar(message) }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination

            val isTopLevelDestination = KoeLogDestination.entries.any { destination ->
                currentDestination?.hierarchy?.any { it.route == destination.route } == true
            }

            if (isTopLevelDestination) {
                NavigationBar {
                    KoeLogDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                            selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = KoeLogDestination.RECORD.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(KoeLogDestination.RECORD.route) {
                val vm: RecordViewModel = viewModel(
                    factory = viewModelFactory { RecordViewModel(repository) }
                )
                RecordScreen(viewModel = vm, snackbarHostState = snackbarHostState)
            }
            composable(KoeLogDestination.HISTORY.route) {
                val vm: HistoryViewModel = viewModel(
                    factory = viewModelFactory { HistoryViewModel(repository) }
                )
                HistoryScreen(
                    viewModel = vm,
                    onSessionClick = { sessionId ->
                        navController.navigate("session_detail/$sessionId")
                    }
                )
            }
            composable(KoeLogDestination.ANALYTICS.route) {
                val vm: AnalyticsViewModel = viewModel(
                    factory = viewModelFactory { AnalyticsViewModel(repository, csvFileExporter) }
                )
                AnalyticsScreen(viewModel = vm, snackbarHostState = snackbarHostState)
            }
            composable(
                route = SESSION_DETAIL_ROUTE,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { backStackEntry ->
                val sessionId = backStackEntry.arguments?.getLong("sessionId") ?: 0L
                val vm: SessionDetailViewModel = viewModel(
                    factory = viewModelFactory { SessionDetailViewModel(repository, sessionId) }
                )
                SessionDetailScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onEdit = { id ->
                        navController.navigate("session_edit/$id") { launchSingleTop = true }
                    }
                )
            }
            composable(
                route = SESSION_EDIT_ROUTE,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { backStackEntry ->
                val sessionId = backStackEntry.arguments?.getLong("sessionId") ?: 0L
                val vm: RecordViewModel = viewModel(
                    factory = viewModelFactory { RecordViewModel(repository, editSessionId = sessionId) }
                )
                SessionEditScreen(
                    viewModel = vm,
                    snackbarHostState = snackbarHostState,
                    onBack = { closeEdit() },
                    onSaved = { closeEdit("更新しました") },
                    onNotFound = { closeEdit("記録が見つかりません") }
                )
            }
        }
    }
}

@Suppress("UNCHECKED_CAST")
fun <VM : ViewModel> viewModelFactory(creator: () -> VM): ViewModelProvider.Factory {
    return object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
    }
}
