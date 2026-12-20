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
import com.observer.core.model.CognitiveDomain
import com.observer.core.model.ExperimentId
import com.observer.experiments.registry.ObserverExperiments
import com.observer.feature.history.HistoryScreen
import com.observer.feature.home.DomainScreen
import com.observer.feature.home.ExperimentDescriptor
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
    val experimentDescriptors = remember(experiments) {
        experiments.all().map { entry ->
            ExperimentDescriptor(
                id = entry.protocol.experimentId.value,
                titleEn = entry.protocol.titleEn,
                titleFa = entry.protocol.titleFa,
                domain = entry.protocol.domain,
            )
        }
    }
    NavHost(
        navController = navController,
        startDestination = if (startOnboarding) "onboarding" else "home",
    ) {
        composable("onboarding") {
            OnboardingScreen(
                preferences = graph.preferences,
                repository = graph.repository,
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
                experiments = experimentDescriptors,
                onOpenDomain = { domain ->
                    navController.navigate("domain/${domain.name}")
                },
                onResume = { sessionId, experimentId ->
                    navController.navigate("runner?sessionId=$sessionId&experimentId=$experimentId")
                },
                onHistory = { navController.navigate("history") },
                onSettings = { navController.navigate("settings") },
            )
        }
        composable(
            route = "domain/{domain}",
            arguments = listOf(navArgument("domain") { type = NavType.StringType }),
        ) { entry ->
            val domain = runCatching {
                CognitiveDomain.valueOf(entry.arguments?.getString("domain").orEmpty())
            }.getOrNull()
            if (domain == null) {
                navController.popBackStack()
            } else {
                DomainScreen(
                    domain = domain,
                    experiments = experimentDescriptors,
                    onOpenExperiment = { id ->
                        navController.navigate("runner?experimentId=$id")
                    },
                    onBack = { navController.popBackStack() },
                )
            }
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
            // Resolved once per destination and shared by the factory: the same registry entry
            // supplies the protocol, the generator and the optional geometry.
            val experiment = experiments.require(experimentId)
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
                        protocol = experiment.protocol,
                        generator = experiment.generator,
                        itemGeometry = experiment.itemGeometry,
                    )
                }
            }
            val runnerViewModel: RunnerViewModel = viewModel(factory = factory)
            RunnerScreen(
                viewModel = runnerViewModel,
                onExit = { navController.popBackStack() },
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
