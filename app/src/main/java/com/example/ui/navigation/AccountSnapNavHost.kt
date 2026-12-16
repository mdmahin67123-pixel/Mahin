package com.example.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.repository.AccountRepository
import com.example.data.repository.DocumentAiRepository
import com.example.ui.screens.AccountDetailScreen
import com.example.ui.screens.AddEditAccountScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.viewmodel.AccountDetailViewModel
import com.example.ui.viewmodel.AccountListViewModel
import com.example.ui.viewmodel.AddEditAccountViewModel

object AccountRoutes {
    const val DASHBOARD = "dashboard"
    const val DETAIL = "detail/{recordId}"
    const val EDITOR = "editor?recordId={recordId}"

    fun detailRoute(recordId: Long): String = "detail/$recordId"
    fun editorRoute(recordId: Long? = null): String =
        if (recordId != null && recordId > 0L) "editor?recordId=$recordId" else "editor"
}

@Composable
fun AccountSnapNavHost(
    repository: AccountRepository,
    aiRepository: DocumentAiRepository
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = AccountRoutes.DASHBOARD
    ) {
        composable(AccountRoutes.DASHBOARD) {
            val listViewModel: AccountListViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { AccountListViewModel(repository) }
                }
            )
            DashboardScreen(
                viewModel = listViewModel,
                onAddClientClick = {
                    navController.navigate(AccountRoutes.editorRoute())
                },
                onRecordClick = { recordId ->
                    navController.navigate(AccountRoutes.detailRoute(recordId))
                }
            )
        }

        composable(
            route = AccountRoutes.DETAIL,
            arguments = listOf(navArgument("recordId") { type = NavType.LongType })
        ) { backStackEntry ->
            val recordId = backStackEntry.arguments?.getLong("recordId") ?: 0L
            val detailViewModel: AccountDetailViewModel = viewModel(
                key = "detail_$recordId",
                factory = viewModelFactory {
                    initializer { AccountDetailViewModel(recordId, repository) }
                }
            )
            AccountDetailScreen(
                viewModel = detailViewModel,
                onBack = { navController.popBackStack() },
                onEditClick = { editId ->
                    navController.navigate(AccountRoutes.editorRoute(editId))
                }
            )
        }

        composable(
            route = AccountRoutes.EDITOR,
            arguments = listOf(
                navArgument("recordId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { backStackEntry ->
            val argId = backStackEntry.arguments?.getLong("recordId") ?: -1L
            val editingId = if (argId > 0L) argId else null
            val editorViewModel: AddEditAccountViewModel = viewModel(
                key = "editor_${editingId ?: "new"}",
                factory = viewModelFactory {
                    initializer { AddEditAccountViewModel(editingId, repository, aiRepository) }
                }
            )
            AddEditAccountScreen(
                viewModel = editorViewModel,
                isEditing = editingId != null,
                onBack = { navController.popBackStack() },
                onSaved = { savedId ->
                    if (editingId == null) {
                        navController.navigate(AccountRoutes.detailRoute(savedId)) {
                            popUpTo(AccountRoutes.DASHBOARD)
                        }
                    } else {
                        navController.popBackStack()
                    }
                }
            )
        }
    }
}
