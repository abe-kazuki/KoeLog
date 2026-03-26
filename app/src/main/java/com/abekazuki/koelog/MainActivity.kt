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
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.abekazuki.koelog.data.repository.MistakeRepository
import com.abekazuki.koelog.ui.analytics.AnalyticsScreen
import com.abekazuki.koelog.ui.analytics.AnalyticsViewModel
import com.abekazuki.koelog.ui.history.HistoryScreen
import com.abekazuki.koelog.ui.history.HistoryViewModel
import com.abekazuki.koelog.ui.navigation.KoeLogDestination
import com.abekazuki.koelog.ui.record.RecordScreen
import com.abekazuki.koelog.ui.record.RecordViewModel
import com.abekazuki.koelog.ui.theme.KoeLogTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as KoeLogApplication).repository
        setContent {
            KoeLogTheme {
                KoeLogApp(repository = repository)
            }
        }
    }
}

@Composable
fun KoeLogApp(repository: MistakeRepository) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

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
                HistoryScreen(viewModel = vm)
            }
            composable(KoeLogDestination.ANALYTICS.route) {
                val vm: AnalyticsViewModel = viewModel(
                    factory = viewModelFactory { AnalyticsViewModel(repository) }
                )
                AnalyticsScreen(viewModel = vm)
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
