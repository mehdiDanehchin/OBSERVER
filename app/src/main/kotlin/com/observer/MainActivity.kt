package com.observer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import androidx.core.view.WindowCompat
import com.observer.core.datastore.LanguageStore
import com.observer.core.designsystem.ObserverTheme
import com.observer.core.model.ExperimentId
import com.observer.experiments.registry.ObserverExperiments
import com.observer.feature.history.HistoryScreen
import com.observer.feature.home.HomeScreen
import com.observer.feature.onboarding.OnboardingScreen
import com.observer.feature.results.ResultsScreen
import com.observer.feature.runner.RunnerScreen
import com.observer.feature.runner.RunnerViewModel
import com.observer.feature.settings.SettingsScreen

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(localizedContext(newBase, LanguageStore.read(newBase)))
    }

    /** Rebuilds the activity so the new language and text direction apply everywhere. */
    private fun applyLanguageChange() {
        recreate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val graph = (application as ObserverApplication).graph
        setContent {
            val dark by graph.preferences.darkTheme.collectAsState(initial = true)
            val consent by graph.preferences.hasCurrentConsent.collectAsState(initial = null)
            val view = LocalView.current
            SideEffect {
                val activity = view.context.findActivity() ?: return@SideEffect
                val controller = WindowCompat.getInsetsController(activity.window, view)
                // Light backgrounds need dark status and navigation icons.
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            ObserverTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when (consent) {
                        null -> Box(Modifier.fillMaxSize())
                        true -> ObserverNavHost(
                            graph = graph,
                            startOnboarding = false,
                            onLanguageChanged = { applyLanguageChange() },
                        )
                        false -> ObserverNavHost(
                            graph = graph,
                            startOnboarding = true,
                            onLanguageChanged = { applyLanguageChange() },
                        )
                    }
                }
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
private fun ObserverNavHost(
    graph: AppGraph,
    startOnboarding: Boolean,
    onLanguageChanged: () -> Unit,
) {
    val navController = rememberNavController()
    // One validated registry per screen lifetime; the runner never imports a protocol.
    val experiments = remember { ObserverExperiments.default() }
    NavHost(
        navController = navController,
        startDestination = if (startOnboarding) "onboarding" else "home",
    ) {
        composable("onboarding") {
            OnboardingScreen(
                preferences = graph.preferences,
                onDone = {
                    navController.navigate("home") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                },
            )
        }
        composable("home") {
            HomeScreen(
                repository = graph.repository,
                onStart = { navController.navigate("runner?experimentId=P01") },
                onStartSearch = { navController.navigate("runner?experimentId=P02") },
                onStartDetection = { navController.navigate("runner?experimentId=P03") },
                onStartChange = { navController.navigate("runner?experimentId=P04") },
                onResume = { sessionId, experimentId ->
                    navController.navigate("runner?sessionId=$sessionId&experimentId=$experimentId")
                },
                onHistory = { navController.navigate("history") },
                onSettings = { navController.navigate("settings") },
            )
        }
        composable(
            route = "runner?sessionId={sessionId}&experimentId={experimentId}",
            arguments = listOf(
                navArgument("sessionId") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("experimentId") { type = NavType.StringType; nullable = true; defaultValue = "P01" },
            ),
        ) { entry ->
            val sessionId = entry.arguments?.getString("sessionId")
            val experimentId = entry.arguments?.getString("experimentId") ?: "P01"
            val factory = viewModelFactory {
                initializer {
                    val experiment = experiments.require(experimentId)
                    RunnerViewModel(
                        existingSessionId = sessionId,
                        repository = graph.repository,
                        clock = graph.clock,
                        frameTimer = graph.frameTimer,
                        participantId = graph.participantId,
                        deviceProfile = graph.deviceProfile,
                        applicationVersion = graph.applicationVersion,
                        protocol = experiment.protocol,
                        generator = experiment.generator,
                    )
                }
            }
            val runnerViewModel: RunnerViewModel = viewModel(factory = factory)
            RunnerScreen(
                viewModel = runnerViewModel,
                onExit = { navController.popBackStack("home", inclusive = false) },
                onResults = { id ->
                    navController.navigate("results/$id") {
                        popUpTo("home") { inclusive = false }
                    }
                },
            )
        }
        composable("results/{sessionId}") { entry ->
            ResultsScreen(
                sessionId = entry.arguments?.getString("sessionId").orEmpty(),
                repository = graph.repository,
                exportService = graph.exportService,
                onBack = { navController.popBackStack() },
                onDeleted = { navController.popBackStack("home", inclusive = false) },
            )
        }
        composable("history") {
            HistoryScreen(
                repository = graph.repository,
                onOpen = { id ->
                    navController.navigate("results/$id") {
                        popUpTo("home") { inclusive = false }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable("settings") {
            SettingsScreen(
                preferences = graph.preferences,
                appVersion = graph.applicationVersion,
                onBack = { navController.popBackStack() },
                onLanguageChanged = onLanguageChanged,
            )
        }
    }
}
