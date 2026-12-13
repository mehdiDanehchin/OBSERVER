package com.observer.feature.runner

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.observer.core.designsystem.InfoCard
import com.observer.core.designsystem.ObserverScreen
import com.observer.core.designsystem.PrimaryButton
import com.observer.core.designsystem.QuietButton
import com.observer.core.designsystem.Spacing
import com.observer.core.model.InkColor
import kotlinx.coroutines.delay

object StimulusColors {
    val red = Color(0xFFE5484D)
    val blue = Color(0xFF3B82F6)
    val green = Color(0xFF22C55E)
    val yellow = Color(0xFFEAB308)

    fun of(ink: InkColor): Color = when (ink) {
        InkColor.RED -> red
        InkColor.BLUE -> blue
        InkColor.GREEN -> green
        InkColor.YELLOW -> yellow
    }
}

@Composable
fun RunnerScreen(
    viewModel: RunnerViewModel,
    onExit: () -> Unit,
    onResults: (String) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var showAbortDialog by remember { mutableStateOf(false) }
    val view = LocalView.current

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is RunnerEffect.Exit -> onExit()
                is RunnerEffect.ShowResults -> onResults(effect.sessionId)
            }
        }
    }

    // Keyed on the phase: the bars must hide when the practice block starts, not only
    // when the screen first composes during instructions.
    DisposableEffect(view, state.phase) {
        val activity = view.context.findActivity()
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = activity?.window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        val hideBars = state.phase == RunnerPhase.RUNNING || state.phase == RunnerPhase.PRACTICE
        if (hideBars) {
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    BackHandler(enabled = state.phase != RunnerPhase.COMPLETED) { showAbortDialog = true }

    if (showAbortDialog) {
        AlertDialog(
            onDismissRequest = { showAbortDialog = false },
            title = { Text(stringResource(R.string.runner_abort_confirm_title)) },
            text = { Text(stringResource(R.string.runner_abort_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showAbortDialog = false
                    viewModel.abort()
                }) { Text(stringResource(R.string.runner_abort_yes)) }
            },
            dismissButton = {
                TextButton(onClick = { showAbortDialog = false }) {
                    Text(stringResource(R.string.runner_abort_no))
                }
            },
        )
    }

    val isSearch = state.experimentId == "P02"
    val isDetection = state.experimentId == "P03"
    val isChangeDetection = state.experimentId == "P04"
    when (state.phase) {
        RunnerPhase.LOADING -> LoadingScreen()
        RunnerPhase.INSTRUCTIONS -> if (isSearch) {
            SearchInstructionsScreen(onStart = viewModel::beginPractice)
        } else if (isDetection) {
            DetectionInstructionsScreen(onStart = viewModel::beginPractice)
        } else if (isChangeDetection) {
            ChangeDetectionInstructionsScreen(onStart = viewModel::beginPractice)
        } else {
            InstructionsScreen(onStart = viewModel::beginPractice)
        }
        RunnerPhase.PRACTICE, RunnerPhase.READINESS, RunnerPhase.RUNNING -> if (isSearch || isDetection) {
            SearchStimulusScreen(
                state = state,
                onDrawn = viewModel::onStimulusDrawn,
                onAnswer = viewModel::answerText,
                onPause = viewModel::pause,
            )
        } else if (isChangeDetection) {
            ChangeDetectionStimulusScreen(
                state = state,
                onDrawn = viewModel::onStimulusDrawn,
                onAnswer = viewModel::answerText,
                onPause = viewModel::pause,
            )
        } else {
            StimulusScreen(
                state = state,
                onDrawn = viewModel::onStimulusDrawn,
                onAnswer = viewModel::answer,
                onPause = viewModel::pause,
            )
        }
        RunnerPhase.READY -> CountdownScreen(
            onFinished = viewModel::onCountdownFinished,
            onAbort = { showAbortDialog = true },
        )
        RunnerPhase.PAUSED -> PausedScreen(
            onResume = viewModel::resume,
            onAbort = { showAbortDialog = true },
        )
        RunnerPhase.COMPLETED -> LoadingScreen()
        RunnerPhase.ABORTED -> LoadingScreen()
        RunnerPhase.ERROR -> ErrorScreen(message = state.error ?: "خطای نامشخص", onExit = onExit)
    }

    if (state.error != null && state.phase != RunnerPhase.ERROR) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.runner_save_error)) },
            text = { Text(state.error.orEmpty()) },
            confirmButton = {
                TextButton(onClick = viewModel::retryPersist) { Text(stringResource(R.string.runner_retry)) }
            },
        )
    }
}

@Composable
private fun LoadingScreen() {
    ObserverScreen {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("…") }
    }
}

@Composable
private fun ErrorScreen(message: String, onExit: () -> Unit) {
    ObserverScreen {
        Spacer(Modifier.height(Spacing.xl.dp))
        Text(stringResource(R.string.runner_error_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(Spacing.sm.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(Spacing.lg.dp))
        PrimaryButton(stringResource(R.string.runner_exit), onExit)
    }
}

@Composable
private fun InstructionsScreen(onStart: () -> Unit) {
    ObserverScreen {
        Spacer(Modifier.height(Spacing.lg.dp))
        Text(
            stringResource(R.string.runner_instruction_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(Modifier.height(Spacing.md.dp))
        InfoCard {
            Text(
                stringResource(R.string.runner_instruction_body),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Spacer(Modifier.height(Spacing.md.dp))
        InfoCard {
            Text(
                stringResource(R.string.runner_instruction_rule),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.weight(1f))
        PrimaryButton(stringResource(R.string.runner_start_practice), onStart)
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun SearchInstructionsScreen(onStart: () -> Unit) {
    ObserverScreen {
        Spacer(Modifier.height(Spacing.lg.dp))
        Text(stringResource(R.string.runner_search_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(Spacing.md.dp))
        InfoCard {
            Text(stringResource(R.string.runner_search_body), style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(Spacing.md.dp))
        InfoCard {
            Text(stringResource(R.string.runner_search_rule), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.weight(1f))
        PrimaryButton(stringResource(R.string.runner_start_practice), onStart)
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun DetectionInstructionsScreen(onStart: () -> Unit) {
    ObserverScreen {
        Spacer(Modifier.height(Spacing.lg.dp))
        Text(stringResource(R.string.runner_detection_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(Spacing.md.dp))
        InfoCard {
            Text(stringResource(R.string.runner_detection_body), style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(Spacing.md.dp))
        InfoCard {
            Text(stringResource(R.string.runner_detection_rule), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.weight(1f))
        PrimaryButton(stringResource(R.string.runner_start_practice), onStart)
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun SearchStimulusScreen(
    state: RunnerUiState,
    onDrawn: () -> Unit,
    onAnswer: (String, Long) -> Unit,
    onPause: () -> Unit,
) {
    val trial = state.trial
    LaunchedEffect(state.phase, trial?.index) {
        if (trial != null) onDrawn()
    }
    ObserverScreen {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when (state.phase) {
                    RunnerPhase.PRACTICE -> stringResource(R.string.runner_practice_badge)
                    RunnerPhase.READINESS -> stringResource(R.string.runner_readiness_badge)
                    else -> stringResource(R.string.runner_main_badge)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.runner_trial_counter, state.trialNumber, state.totalInBlock),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onPause, modifier = Modifier.testTag("pause_button")) {
                Text(stringResource(R.string.runner_pause), style = MaterialTheme.typography.bodySmall)
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("stimulus_${trial?.index ?: -1}"),
            contentAlignment = Alignment.Center,
        ) {
            val layout = trial?.stimulus?.search
            if (layout != null) {
                Canvas(Modifier.fillMaxSize()) {
                    val radius = size.minDimension * 0.032f
                    for (item in layout.items) {
                        drawCircle(
                            color = if (item.isTarget) StimulusColors.red else StimulusColors.green,
                            radius = radius,
                            center = Offset(item.x * size.width, item.y * size.height),
                        )
                    }
                }
            }
        }
        Text(
            stringResource(R.string.runner_search_find),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Spacing.sm.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm.dp)) {
            SearchAnswerButton(
                label = stringResource(R.string.runner_search_present),
                tag = "answer_PRESENT",
                enabled = !state.isSubmitting,
                modifier = Modifier.weight(1f),
                onAnswer = onAnswer,
            )
            SearchAnswerButton(
                label = stringResource(R.string.runner_search_absent),
                tag = "answer_ABSENT",
                enabled = !state.isSubmitting,
                modifier = Modifier.weight(1f),
                onAnswer = onAnswer,
            )
        }
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun SearchAnswerButton(
    label: String,
    tag: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onAnswer: (String, Long) -> Unit,
) {
    val answer = if (tag == "answer_PRESENT") "PRESENT" else "ABSENT"
    Surface(
        modifier = modifier
            .height(64.dp)
            .testTag(tag)
            .pointerInput(answer, enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onAnswer(answer, down.uptimeMillis * 1_000_000)
                }
            },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun StimulusScreen(
    state: RunnerUiState,
    onDrawn: () -> Unit,
    onAnswer: (InkColor, Long) -> Unit,
    onPause: () -> Unit,
) {
    val trial = state.trial
    LaunchedEffect(state.phase, trial?.index) {
        if (trial != null) onDrawn()
    }
    ObserverScreen {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when (state.phase) {
                    RunnerPhase.PRACTICE -> stringResource(R.string.runner_practice_badge)
                    RunnerPhase.READINESS -> stringResource(R.string.runner_readiness_badge)
                    else -> stringResource(R.string.runner_main_badge)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.runner_trial_counter, state.trialNumber, state.totalInBlock),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onPause, modifier = Modifier.testTag("pause_button")) {
                Text(stringResource(R.string.runner_pause), style = MaterialTheme.typography.bodySmall)
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            if (trial != null) {
                Text(
                    text = trial.stimulus.word,
                    color = StimulusColors.of(trial.stimulus.ink),
                    fontSize = 76.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("stimulus_${trial.index}"),
                )
            }
        }
        Text(
            stringResource(R.string.runner_choose_instruction),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Spacing.sm.dp))
        AnswerGrid(enabled = !state.isSubmitting, onAnswer = onAnswer)
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun AnswerGrid(enabled: Boolean, onAnswer: (InkColor, Long) -> Unit) {
    val colors = listOf(InkColor.RED, InkColor.BLUE, InkColor.GREEN, InkColor.YELLOW)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm.dp)) {
        for (row in 0..1) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm.dp)) {
                for (column in 0..1) {
                    val color = colors[row * 2 + column]
                    AnswerButton(
                        color = color,
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                        onAnswer = onAnswer,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnswerButton(
    color: InkColor,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onAnswer: (InkColor, Long) -> Unit,
) {
    val label = when (color) {
        InkColor.RED -> stringResource(R.string.runner_color_red)
        InkColor.BLUE -> stringResource(R.string.runner_color_blue)
        InkColor.GREEN -> stringResource(R.string.runner_color_green)
        InkColor.YELLOW -> stringResource(R.string.runner_color_yellow)
    }
    Surface(
        modifier = modifier
            .height(64.dp)
            .testTag("answer_${color.name}")
            .pointerInput(color, enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onAnswer(color, down.uptimeMillis * 1_000_000)
                }
            },
        shape = RoundedCornerShape(12.dp),
        color = StimulusColors.of(color),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(label, color = Color(0xFF0B0F14), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun ChangeDetectionInstructionsScreen(onStart: () -> Unit) {
    ObserverScreen {
        Spacer(Modifier.height(Spacing.lg.dp))
        Text(stringResource(R.string.runner_cd_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(Spacing.md.dp))
        InfoCard {
            Text(stringResource(R.string.runner_cd_body), style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(Spacing.md.dp))
        InfoCard {
            Text(stringResource(R.string.runner_cd_rule), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.weight(1f))
        PrimaryButton(stringResource(R.string.runner_start_practice), onStart)
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun ChangeDetectionStimulusScreen(
    state: RunnerUiState,
    onDrawn: () -> Unit,
    onAnswer: (String, Long) -> Unit,
    onPause: () -> Unit,
) {
    val trial = state.trial
    // 0 fixation, 1 sample, 2 retention, 3 test. Every duration comes from the protocol.
    var phase by remember(trial?.index) { mutableStateOf(0) }
    LaunchedEffect(trial?.index) {
        phase = 0
        if (trial != null) {
            kotlinx.coroutines.delay(state.fixationMs)
            phase = 1
            kotlinx.coroutines.delay(state.encodingMs)
            phase = 2
            kotlinx.coroutines.delay(state.retentionMs)
            phase = 3
            onDrawn()
        }
    }
    val layout = trial?.stimulus?.changeDetection
    val cdColors = (layout?.palette ?: com.observer.core.model.ChangeDetectionPalette.DEFAULT)
        .map { Color(it) }
    ObserverScreen {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when (state.phase) {
                    RunnerPhase.PRACTICE -> stringResource(R.string.runner_practice_badge)
                    RunnerPhase.READINESS -> stringResource(R.string.runner_readiness_badge)
                    else -> stringResource(R.string.runner_main_badge)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.runner_trial_counter, state.trialNumber, state.totalInBlock),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onPause, modifier = Modifier.testTag("pause_button")) {
                Text(stringResource(R.string.runner_pause), style = MaterialTheme.typography.bodySmall)
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("stimulus_${trial?.index ?: -1}"),
            contentAlignment = Alignment.Center,
        ) {
            if (layout != null) {
                Canvas(Modifier.fillMaxSize()) {
                    val items = when (phase) {
                        1 -> layout.sample
                        3 -> layout.test
                        else -> emptyList()
                    }
                    val side = (size.minDimension * 0.05f).coerceAtLeast(24.dp.toPx())
                        .coerceAtMost(48.dp.toPx())
                    for (item in items) {
                        val color = cdColors.getOrElse(item.color) { Color.Gray }
                        drawRect(
                            color = color,
                            topLeft = Offset(item.x * size.width - side / 2f, item.y * size.height - side / 2f),
                            size = androidx.compose.ui.geometry.Size(side, side),
                        )
                    }
                    if (phase == 0 || phase == 2) {
                        // fixation cross
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val len = 12.dp.toPx()
                        drawLine(Color.Gray, Offset(cx - len, cy), Offset(cx + len, cy), 2f)
                        drawLine(Color.Gray, Offset(cx, cy - len), Offset(cx, cy + len), 2f)
                    }
                }
            }
        }
        if (phase == 3) {
            Text(
                stringResource(R.string.runner_cd_changed) + " / " + stringResource(R.string.runner_cd_unchanged),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(Spacing.sm.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm.dp)) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .testTag("answer_CHANGED")
                    .pointerInput(phase, state.isSubmitting) {
                        if (phase != 3 || state.isSubmitting) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            onAnswer("CHANGED", down.uptimeMillis * 1_000_000)
                        }
                    },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.runner_cd_changed), style = MaterialTheme.typography.titleMedium)
                }
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .testTag("answer_UNCHANGED")
                    .pointerInput(phase, state.isSubmitting) {
                        if (phase != 3 || state.isSubmitting) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            onAnswer("UNCHANGED", down.uptimeMillis * 1_000_000)
                        }
                    },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.runner_cd_unchanged), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun CountdownScreen(onFinished: () -> Unit, onAbort: () -> Unit) {
    var countdown by remember { mutableIntStateOf(3) }
    LaunchedEffect(Unit) {
        while (countdown > 0) {
            delay(1_000)
            countdown -= 1
        }
        onFinished()
    }
    ObserverScreen {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.runner_ready_body), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Spacing.md.dp))
                Text(
                    text = if (countdown > 0) countdown.toString() else "",
                    style = MaterialTheme.typography.displaySmall,
                    fontSize = 64.sp,
                )
            }
        }
        QuietButton(stringResource(R.string.runner_abort), onAbort)
    }
}

@Composable
private fun PausedScreen(onResume: () -> Unit, onAbort: () -> Unit) {
    ObserverScreen {
        Spacer(Modifier.height(Spacing.xl.dp))
        Text(stringResource(R.string.runner_paused_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(Spacing.sm.dp))
        Text(stringResource(R.string.runner_paused_body), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.weight(1f))
        PrimaryButton(stringResource(R.string.runner_resume), onResume)
        Spacer(Modifier.height(Spacing.sm.dp))
        QuietButton(stringResource(R.string.runner_abort), onAbort)
    }
}

private fun Context.findActivity(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}
