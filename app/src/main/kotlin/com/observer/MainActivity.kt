package com.observer

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.observer.core.designsystem.ObserverTheme
import com.observer.core.model.ExperimentId
import com.observer.experiments.stroop.StroopTrialGenerator
import com.observer.feature.history.HistoryScreen
import com.observer.feature.home.HomeScreen
import com.observer.feature.onboarding.OnboardingScreen
import com.observer.feature.results.ResultsScreen
import com.observer.feature.runner.RunnerScreen
import com.observer.feature.runner.RunnerViewModel
import com.observer.feature.settings.SettingsScreen

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(persianContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val graph = (application as ObserverApplication).graph
        setContent {
            val dark by graph.preferences.darkTheme.collectAsState(initial = true)
            val consent by graph.preferences.hasCurrentConsent.collectAsState(initial = null)
            ObserverTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when (consent) {
                        null -> Box(Modifier.fillMaxSize())
                        true -> ObserverNavHost(graph, startOnboarding = false)
                        false -> ObserverNavHost(graph, startOnboarding = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun ObserverNavHost(graph: AppGraph, startOnboarding: Boolean) {
    val navController = rememberNavController()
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
                onStart = { navController.navigate("runner") },
                onResume = { sessionId -> navController.navigate("runner?sessionId=$sessionId") },
                onHistory = { navController.navigate("history") },
                onSettings = { navController.navigate("settings") },
            )
        }
        composable(
            route = "runner?sessionId={sessionId}",
            arguments = listOf(navArgument("sessionId") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) { entry ->
            val sessionId = entry.arguments?.getString("sessionId")
            val factory = viewModelFactory {
                initializer {
                    RunnerViewModel(
                        existingSessionId = sessionId,
                        repository = graph.repository,
                        clock = graph.clock,
                        frameTimer = graph.frameTimer,
                        participantId = graph.participantId,
                        deviceProfile = graph.deviceProfile,
                        applicationVersion = graph.applicationVersion,
                        generator = StroopTrialGenerator(),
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
            )
        }
    }
}
