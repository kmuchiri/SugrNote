package com.example.sugrnote.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.sugrnote.data.local.AppDatabase
import com.example.sugrnote.data.repository.GlucoseRepository
import com.example.sugrnote.data.repository.HbA1cRepository
import com.example.sugrnote.data.settings.SettingsRepository
import com.example.sugrnote.ui.entry.EntryScreen
import com.example.sugrnote.ui.entry.EntryViewModel
import com.example.sugrnote.ui.export.ExportScreen
import com.example.sugrnote.ui.export.ExportViewModel
import com.example.sugrnote.ui.hba1c.HbA1cScreen
import com.example.sugrnote.ui.hba1c.HbA1cViewModel
import com.example.sugrnote.ui.insights.InsightsScreen
import com.example.sugrnote.ui.insights.InsightsViewModel
import com.example.sugrnote.ui.logbook.LogbookScreen
import com.example.sugrnote.ui.logbook.LogbookViewModel
import com.example.sugrnote.ui.overview.OverviewScreen
import com.example.sugrnote.ui.overview.OverviewViewModel
import com.example.sugrnote.ui.settings.SettingsScreen
import com.example.sugrnote.ui.settings.SettingsViewModel
import com.example.sugrnote.ui.trends.TrendsScreen
import com.example.sugrnote.ui.trends.TrendsViewModel
import com.example.sugrnote.ui.you.YouScreen
import com.example.sugrnote.ui.you.YouViewModel

object Routes {
    const val OVERVIEW = "overview"
    const val INSIGHTS = "insights"
    const val LOGBOOK = "logbook"
    const val YOU = "you"
    const val SETTINGS = "settings"
    const val TRENDS = "trends"
    const val ENTRY = "entry"
    const val EXPORT = "export"
    const val HBA1C = "hba1c"
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: String = Routes.OVERVIEW
) {
    val context = LocalContext.current
    val database = AppDatabase.getInstance(context)
    val glucoseRepository = GlucoseRepository(database.glucoseEntryDao())
    val hbA1cRepository = HbA1cRepository(database.hbA1cTestDao())
    val settingsRepository = SettingsRepository(context)

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Routes.OVERVIEW) {
            val vm: OverviewViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        OverviewViewModel(glucoseRepository, settingsRepository) as T
                }
            )
            val trendsVm: TrendsViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        TrendsViewModel(glucoseRepository, settingsRepository) as T
                }
            )
            OverviewScreen(
                viewModel = vm,
                trendsViewModel = trendsVm,
                onAddEntry = {
                    navController.navigate(Routes.ENTRY)
                },
                onEntryClick = { entryId ->
                    navController.navigate("${Routes.ENTRY}?entryId=$entryId")
                },
                onNavigateToInsights = {
                    navController.navigate(Routes.INSIGHTS) {
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        composable(Routes.INSIGHTS) {
            val vm: InsightsViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        InsightsViewModel(glucoseRepository, hbA1cRepository, settingsRepository) as T
                }
            )
            InsightsScreen(viewModel = vm)
        }

        composable(Routes.LOGBOOK) {
            val vm: LogbookViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        LogbookViewModel(glucoseRepository, settingsRepository, context.applicationContext) as T
                }
            )
            LogbookScreen(
                viewModel = vm,
                onEntryClick = { entryId ->
                    navController.navigate("${Routes.ENTRY}?entryId=$entryId")
                },
                onAddEntry = {
                    navController.navigate(Routes.ENTRY)
                }
            )
        }

        composable(Routes.YOU) {
            val vm: YouViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        YouViewModel(settingsRepository, hbA1cRepository) as T
                }
            )
            YouScreen(
                viewModel = vm,
                onNavigateToSettings = {
                    navController.navigate(Routes.SETTINGS)
                },
                onNavigateToHbA1c = {
                    navController.navigate(Routes.HBA1C)
                },
                onNavigateToExport = {
                    navController.navigate(Routes.EXPORT)
                }
            )
        }

        composable(Routes.HBA1C) {
            val vm: HbA1cViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        HbA1cViewModel(hbA1cRepository, settingsRepository) as T
                }
            )
            HbA1cScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Routes.EXPORT) {
            val vm: ExportViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        ExportViewModel(glucoseRepository, settingsRepository) as T
                }
            )
            ExportScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            val vm: SettingsViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        SettingsViewModel(settingsRepository) as T
                }
            )
            SettingsScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "${Routes.ENTRY}?entryId={entryId}",
            arguments = listOf(
                navArgument("entryId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { backStackEntry ->
            val entryId = backStackEntry.arguments?.getLong("entryId") ?: -1L
            val actualEntryId = if (entryId == -1L) null else entryId

            val vm: EntryViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        EntryViewModel(
                            glucoseRepository,
                            settingsRepository,
                            context.applicationContext,
                            actualEntryId
                        ) as T
                }
            )
            EntryScreen(
                viewModel = vm,
                onNavigateBack = {
                    if (!navController.popBackStack()) {
                        (context as? android.app.Activity)?.finish()
                    }
                }
            )
        }
    }
}
