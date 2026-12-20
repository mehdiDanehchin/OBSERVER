package com.observer.feature.runner

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.observer.core.designsystem.InfoCard
import com.observer.core.designsystem.ObserverEyebrow
import com.observer.core.designsystem.ObserverLogo
import com.observer.core.designsystem.ObserverScreen
import com.observer.core.designsystem.ObserverSignalRule
import com.observer.core.designsystem.ObserverStatusPill
import com.observer.core.designsystem.PrimaryButton
import com.observer.core.designsystem.QuietButton
import com.observer.core.designsystem.Radius
import com.observer.core.designsystem.Spacing
import com.observer.core.designsystem.StatusTone
import com.observer.core.model.CaptureRole
import com.observer.core.model.CaptureShape
import com.observer.core.model.ConfirmationTrial
import com.observer.core.model.InkColor
import com.observer.core.model.ItemGeometry
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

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
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(Radius.panel.dp),
            tonalElevation = 0.dp,
            title = {
                Text(
                    stringResource(R.string.runner_abort_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    stringResource(R.string.runner_abort_confirm_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showAbortDialog = false
                    viewModel.abort()
                }) {
                    Text(
                        stringResource(R.string.runner_abort_yes),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAbortDialog = false }) {
                    Text(stringResource(R.string.runner_abort_no), style = MaterialTheme.typography.labelLarge)
                }
            },
        )
    }

    val isSearch = state.experimentId == "P02"
    val isDetection = state.experimentId == "P03"
    val isChangeDetection = state.experimentId == "P04"
    val isCapture = state.experimentId == "P05"
    val isReasoning = state.experimentId == "R01"
    val isBayes = state.experimentId == "R02"
    val isConfirmation = state.experimentId == "R03"
    when (state.phase) {
        RunnerPhase.LOADING -> LoadingScreen()
        RunnerPhase.INSTRUCTIONS -> if (isCapture) {
            CaptureInstructionsScreen(onStart = viewModel::beginPractice)
        } else if (isBayes) {
            BayesInstructionsScreen(onStart = viewModel::beginPractice)
        } else if (isConfirmation) {
            ConfirmationInstructionsScreen(onStart = viewModel::beginPractice)
        } else if (isReasoning) {
            ReasoningInstructionsScreen(onStart = viewModel::beginPractice)
        } else if (isSearch) {
            SearchInstructionsScreen(onStart = viewModel::beginPractice)
        } else if (isDetection) {
            DetectionInstructionsScreen(onStart = viewModel::beginPractice)
        } else if (isChangeDetection) {
            ChangeDetectionInstructionsScreen(onStart = viewModel::beginPractice)
        } else {
            InstructionsScreen(onStart = viewModel::beginPractice)
        }
        RunnerPhase.PRACTICE, RunnerPhase.READINESS, RunnerPhase.RUNNING -> if (isCapture) {
            CaptureStimulusScreen(
                state = state,
                onDrawn = viewModel::onStimulusDrawn,
                onAnswer = viewModel::answerText,
                onPause = viewModel::pause,
            )
        } else if (isBayes) {
            BayesStimulusScreen(
                state = state,
                onDrawn = viewModel::onStimulusDrawn,
                onAnswer = viewModel::answerText,
                onPause = viewModel::pause,
            )
        } else if (isConfirmation) {
            ConfirmationStimulusScreen(
                state = state,
                onDrawn = viewModel::onStimulusDrawn,
                onAnswer = viewModel::answerText,
                onPause = viewModel::pause,
            )
        } else if (isReasoning) {
            ReasoningStimulusScreen(
                state = state,
                onDrawn = viewModel::onStimulusDrawn,
                onAnswer = viewModel::answerText,
                onPause = viewModel::pause,
            )
        } else if (isSearch || isDetection) {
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
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(Radius.panel.dp),
            tonalElevation = 0.dp,
            title = { Text(stringResource(R.string.runner_save_error), style = MaterialTheme.typography.titleLarge) },
            text = { Text(state.error.orEmpty(), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = viewModel::retryPersist) {
                    Text(stringResource(R.string.runner_retry), color = MaterialTheme.colorScheme.primary)
                }
            },
        )
    }
}

@Composable
private fun LoadingScreen() {
    ObserverScreen {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ObserverLogo(size = 46.dp)
        }
    }
}

@Composable
private fun ErrorScreen(message: String, onExit: () -> Unit) {
    ObserverScreen {
        Spacer(Modifier.height(Spacing.lg.dp))
        ObserverLogo(size = 40.dp)
        Spacer(Modifier.height(Spacing.md.dp))
        Text(stringResource(R.string.runner_error_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(Spacing.sm.dp))
        InfoCard {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(Spacing.lg.dp))
        PrimaryButton(stringResource(R.string.runner_exit), onExit)
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun TrialTopBar(
    badge: String,
    progress: String,
    onPause: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ObserverStatusPill(
            text = badge,
            tone = if (badge == stringResource(R.string.runner_main_badge)) StatusTone.ACTIVE else StatusTone.NEUTRAL,
        )
        Text(
            progress,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onPause, modifier = Modifier.testTag("pause_button")) {
            Text(
                stringResource(R.string.runner_pause),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExperimentInstructions(
    title: String,
    body: String,
    rule: String,
    onStart: () -> Unit,
    extraCard: (@Composable () -> Unit)? = null,
    note: String? = null,
) {
    ObserverScreen {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ObserverLogo(size = 30.dp)
            Spacer(Modifier.width(Spacing.sm.dp))
            Text(
                "OBSERVER",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 2.sp,
            )
        }
        Spacer(Modifier.height(Spacing.lg.dp))
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        ) {
            Text(title, style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(Spacing.sm.dp))
            ObserverSignalRule()
            Spacer(Modifier.height(Spacing.md.dp))
            InfoCard {
                Text(body, style = MaterialTheme.typography.bodyLarge)
            }
            if (extraCard != null) {
                Spacer(Modifier.height(Spacing.sm.dp))
                extraCard()
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            InfoCard {
                ObserverEyebrow(stringResource(R.string.runner_protocol_label))
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(rule, style = MaterialTheme.typography.bodyMedium)
            }
            if (note != null) {
                Spacer(Modifier.height(Spacing.sm.dp))
                Text(
                    note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.md.dp))
        }
        PrimaryButton(stringResource(R.string.runner_start_practice), onStart)
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun InstructionsScreen(onStart: () -> Unit) {
    ExperimentInstructions(
        title = stringResource(R.string.runner_instruction_title),
        body = stringResource(R.string.runner_instruction_body),
        rule = stringResource(R.string.runner_instruction_rule),
        onStart = onStart,
    )
}

@Composable
private fun SearchInstructionsScreen(onStart: () -> Unit) {
    ExperimentInstructions(
        title = stringResource(R.string.runner_search_title),
        body = stringResource(R.string.runner_search_body),
        rule = stringResource(R.string.runner_search_rule),
        onStart = onStart,
    )
}

@Composable
private fun DetectionInstructionsScreen(onStart: () -> Unit) {
    ExperimentInstructions(
        title = stringResource(R.string.runner_detection_title),
        body = stringResource(R.string.runner_detection_body),
        rule = stringResource(R.string.runner_detection_rule),
        onStart = onStart,
    )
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
    ObserverScreen(applySystemBarInsets = false) {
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
                enabled = state.stimulusPresented && !state.isSubmitting,
                modifier = Modifier.weight(1f),
                onAnswer = onAnswer,
            )
            SearchAnswerButton(
                label = stringResource(R.string.runner_search_absent),
                tag = "answer_ABSENT",
                enabled = state.stimulusPresented && !state.isSubmitting,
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
    ObserverScreen(applySystemBarInsets = false) {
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
        AnswerGrid(enabled = state.stimulusPresented && !state.isSubmitting, onAnswer = onAnswer)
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
    ExperimentInstructions(
        title = stringResource(R.string.runner_cd_title),
        body = stringResource(R.string.runner_cd_body),
        rule = stringResource(R.string.runner_cd_rule),
        onStart = onStart,
    )
}

@Composable
private fun CaptureInstructionsScreen(onStart: () -> Unit) {
    ExperimentInstructions(
        title = stringResource(R.string.runner_capture_title),
        body = stringResource(R.string.runner_capture_body),
        rule = stringResource(R.string.runner_capture_rule),
        onStart = onStart,
    )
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
    ObserverScreen(applySystemBarInsets = false) {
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
                    .pointerInput(phase, state.isSubmitting, state.stimulusPresented) {
                        if (phase != 3 || state.isSubmitting || !state.stimulusPresented) return@pointerInput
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
                    .pointerInput(phase, state.isSubmitting, state.stimulusPresented) {
                        if (phase != 3 || state.isSubmitting || !state.stimulusPresented) return@pointerInput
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
private fun CaptureStimulusScreen(
    state: RunnerUiState,
    onDrawn: () -> Unit,
    onAnswer: (String, Long) -> Unit,
    onPause: () -> Unit,
) {
    val trial = state.trial
    // 500 ms fixation cross, then the array stays visible until the response (§3.4).
    var arrayVisible by remember(trial?.index) { mutableStateOf(false) }
    LaunchedEffect(trial?.index) {
        arrayVisible = false
        if (trial == null) return@LaunchedEffect
        delay(state.fixationMs)
        arrayVisible = true
        // Let the frame that draws the array finish before posting the presentation callback.
        withFrameNanos { }
        onDrawn()
    }

    // The typed spec arrives through RunnerUiState; the runner never parses a P05 key or
    // applies its own clamp. A null spec is unreachable for a registered P05 entry, so fail
    // loud instead of rendering at a fabricated size (§15.6 rule 4).
    val geometry = requireNotNull(state.itemGeometry) {
        "P05 capture trial requires an ItemGeometrySpec in RunnerUiState"
    }
    val configuration = LocalConfiguration.current
    val shorterSideDp = minOf(configuration.screenWidthDp, configuration.screenHeightDp).toDouble()
    val stimulusDescription = stringResource(R.string.runner_capture_stimulus_description)

    ObserverScreen(applySystemBarInsets = false) {
        TrialTopBar(
            badge = when (state.phase) {
                RunnerPhase.PRACTICE -> stringResource(R.string.runner_practice_badge)
                RunnerPhase.READINESS -> stringResource(R.string.runner_readiness_badge)
                else -> stringResource(R.string.runner_main_badge)
            },
            progress = stringResource(R.string.runner_trial_counter, state.trialNumber, state.totalInBlock),
            onPause = onPause,
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("stimulus_${trial?.index ?: -1}")
                .semantics { contentDescription = stimulusDescription },
            contentAlignment = Alignment.Center,
        ) {
            val layout = trial?.stimulus?.capture
            if (layout != null) {
                Box(Modifier.fillMaxSize().background(Color(layout.backgroundColor)).border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))) {
                    Canvas(Modifier.fillMaxSize()) {
                        // The one approved calculation: typed spec + live shorter side. The
                        // payload supplies the colours; no P05 radius literal and no clamp here.
                        val radius = ItemGeometry.radiusDp(geometry, shorterSideDp).dp.toPx()
                        if (arrayVisible) {
                            for (item in layout.items) {
                                val center = Offset(item.x * size.width, item.y * size.height)
                                val color = Color(
                                    when (item.role) {
                                        CaptureRole.DISTRACTOR -> layout.distractorColor
                                        CaptureRole.TARGET, CaptureRole.BASE -> layout.baseColor
                                    },
                                )
                                if (item.shape == CaptureShape.DIAMOND) {
                                    val diamond = Path().apply {
                                        moveTo(center.x, center.y - radius)
                                        lineTo(center.x + radius, center.y)
                                        lineTo(center.x, center.y + radius)
                                        lineTo(center.x - radius, center.y)
                                        close()
                                    }
                                    drawPath(diamond, color)
                                } else {
                                    drawCircle(color = color, radius = radius, center = center)
                                }
                            }
                        } else {
                            // Neutral fixation cross; no items before the array appears.
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val arm = Spacing.md.dp.toPx()
                            drawLine(Color.Gray, Offset(cx - arm, cy), Offset(cx + arm, cy), 2f)
                            drawLine(Color.Gray, Offset(cx, cy - arm), Offset(cx, cy + arm), 2f)
                        }
                    }
                }
            }
        }
        Text(
            stringResource(R.string.runner_capture_prompt),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Spacing.sm.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm.dp)) {
            CaptureAnswerButton(
                label = stringResource(R.string.runner_capture_present),
                answer = "PRESENT",
                tag = "answer_PRESENT",
                enabled = state.stimulusPresented && !state.isSubmitting,
                primary = true,
                modifier = Modifier.weight(1f),
                onAnswer = onAnswer,
            )
            CaptureAnswerButton(
                label = stringResource(R.string.runner_capture_absent),
                answer = "ABSENT",
                tag = "answer_ABSENT",
                enabled = state.stimulusPresented && !state.isSubmitting,
                modifier = Modifier.weight(1f),
                onAnswer = onAnswer,
            )
        }
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun CaptureAnswerButton(
    label: String,
    answer: String,
    tag: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onAnswer: (String, Long) -> Unit,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 64.dp)
            .testTag(tag)
            .semantics { contentDescription = label }
            .pointerInput(answer, enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onAnswer(answer, down.uptimeMillis * 1_000_000)
                }
            },
        shape = RoundedCornerShape(12.dp),
        color = if (primary) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (primary) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.sm.dp, vertical = Spacing.sm.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                color = if (primary) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ReasoningInstructionsScreen(onStart: () -> Unit) {
    ExperimentInstructions(
        title = stringResource(R.string.runner_reasoning_title),
        body = stringResource(R.string.runner_reasoning_body),
        rule = stringResource(R.string.runner_reasoning_rule),
        note = stringResource(R.string.runner_reasoning_no_feedback),
        onStart = onStart,
    )
}

/**
 * One R01 scenario. The prompt, the prevalence line and the test profile come from the trial's
 * typed reasoning content; the four options are the exact percentages the generator ordered for
 * this session, so the stored payload and the screen cannot disagree.
 */
@Composable
private fun ReasoningStimulusScreen(
    state: RunnerUiState,
    onDrawn: () -> Unit,
    onAnswer: (String, Long) -> Unit,
    onPause: () -> Unit,
) {
    val trial = state.trial
    val scenario = trial?.stimulus?.reasoning
    var ready by remember(trial?.index) { mutableStateOf(false) }
    LaunchedEffect(trial?.index) {
        ready = false
        if (trial == null) return@LaunchedEffect
        // The reaction time starts on the first frame that shows the scenario.
        withFrameNanos { }
        ready = true
        onDrawn()
    }
    val language = LocalConfiguration.current.locales[0].language

    ObserverScreen(applySystemBarInsets = false) {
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
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .testTag("reasoning_scenario_${trial?.index ?: -1}"),
        ) {
            InfoCard {
                Text(
                    stringResource(R.string.runner_reasoning_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    scenario?.prompt(language) ?: "",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            InfoCard {
                Text(
                    scenario?.population(language) ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    scenario?.evidence(language) ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Spacer(Modifier.height(Spacing.sm.dp))
        val options = scenario?.options.orEmpty()
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm.dp)) {
            for (row in options.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm.dp)) {
                    for (value in row) {
                        ReasoningOptionButton(
                            label = stringResource(R.string.runner_reasoning_option, value),
                            answer = value.toString(),
                            tag = "reasoning_option_$value",
                            enabled = ready && state.stimulusPresented && !state.isSubmitting,
                            modifier = Modifier.weight(1f),
                            onAnswer = onAnswer,
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun ReasoningOptionButton(
    label: String,
    answer: String,
    tag: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onAnswer: (String, Long) -> Unit,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 64.dp)
            .testTag(tag)
            .semantics { contentDescription = label }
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
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.sm.dp, vertical = Spacing.sm.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun BayesInstructionsScreen(onStart: () -> Unit) {
    ExperimentInstructions(
        title = stringResource(R.string.runner_bayes_title),
        body = stringResource(R.string.runner_bayes_body),
        rule = stringResource(R.string.runner_bayes_rule),
        note = stringResource(R.string.runner_reasoning_no_feedback),
        extraCard = {
            InfoCard {
                Text(
                    stringResource(R.string.runner_bayes_independence),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        onStart = onStart,
    )
}

/**
 * One R02 step. The scenario, prior and evidence up to this step come from the trial's typed
 * content. The slider is the response control; the normative posterior is never shown here.
 */
@Composable
private fun BayesStimulusScreen(
    state: RunnerUiState,
    onDrawn: () -> Unit,
    onAnswer: (String, Long) -> Unit,
    onPause: () -> Unit,
) {
    val trial = state.trial
    val scenario = trial?.stimulus?.bayes
    val priorEstimate = state.previousAnswer?.toIntOrNull()
    var ready by remember(trial?.index) { mutableStateOf(false) }
    var estimate by remember(trial?.index) {
        val carryOver = if ((scenario?.stepIndex ?: 1) > 1) priorEstimate else null
        mutableFloatStateOf((carryOver ?: 50).coerceIn(0, 100).toFloat())
    }
    LaunchedEffect(trial?.index) {
        ready = false
        if (trial == null) return@LaunchedEffect
        withFrameNanos { }
        ready = true
        onDrawn()
    }
    val language = LocalConfiguration.current.locales[0].language
    val sliderLabel = stringResource(R.string.runner_bayes_estimate_label)

    ObserverScreen(applySystemBarInsets = false) {
        TrialTopBar(
            badge = when (state.phase) {
                RunnerPhase.PRACTICE -> stringResource(R.string.runner_practice_badge)
                RunnerPhase.READINESS -> stringResource(R.string.runner_readiness_badge)
                else -> stringResource(R.string.runner_main_badge)
            },
            progress = stringResource(
                R.string.runner_bayes_step_counter,
                scenario?.stepIndex ?: 0,
                scenario?.totalSteps ?: 0,
                state.trialNumber,
                state.totalInBlock,
            ),
            onPause = onPause,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .testTag("bayes_scenario_${trial?.index ?: -1}"),
        ) {
            InfoCard {
                Text(
                    scenario?.context(language) ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(Spacing.sm.dp))
            InfoCard {
                Text(
                    stringResource(R.string.runner_bayes_hypothesis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    scenario?.hypothesis(language) ?: "",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    stringResource(R.string.runner_bayes_alternative),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    scenario?.alternative(language) ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(
                    stringResource(
                        R.string.runner_bayes_prior,
                        ((scenario?.prior ?: 0.0) * 100.0).roundToInt(),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(Spacing.md.dp))
            Text(
                stringResource(R.string.runner_bayes_evidence_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(Spacing.xs.dp))
            val visible = scenario?.evidence.orEmpty()
            visible.forEachIndexed { index, item ->
                InfoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            stringResource(R.string.runner_bayes_evidence_item, index + 1),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        if (index == visible.lastIndex) {
                            ObserverStatusPill(
                                text = stringResource(R.string.runner_bayes_new_evidence),
                                tone = StatusTone.ACTIVE,
                            )
                        }
                    }
                    Spacer(Modifier.height(Spacing.xs.dp))
                    Text(item.label(language), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(Spacing.xs.dp))
                    Text(
                        stringResource(
                            R.string.runner_bayes_evidence_probability,
                            (item.givenHypothesis * 100.0).roundToInt(),
                            (item.givenAlternative * 100.0).roundToInt(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(Spacing.sm.dp))
            }
        }
        Text(
            sliderLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.runner_bayes_estimate_value, estimate.roundToInt()),
                style = MaterialTheme.typography.headlineSmall,
            )
            if (scenario != null && scenario.stepIndex > 1 && priorEstimate != null) {
                Text(
                    stringResource(R.string.runner_bayes_previous, priorEstimate),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Slider(
            value = estimate,
            onValueChange = { estimate = it },
            valueRange = 0f..100f,
            steps = 19,
            enabled = ready && state.stimulusPresented && !state.isSubmitting,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outline,
                activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f),
                inactiveTickColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bayes_slider")
                .semantics { contentDescription = sliderLabel },
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xs.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(R.string.runner_bayes_range_min), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.runner_bayes_range_max), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        BayesSubmitButton(
            enabled = ready && state.stimulusPresented && !state.isSubmitting,
            estimate = estimate.roundToInt(),
            onAnswer = onAnswer,
        )
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun BayesSubmitButton(
    enabled: Boolean,
    estimate: Int,
    onAnswer: (String, Long) -> Unit,
) {
    val label = stringResource(R.string.runner_bayes_submit)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("bayes_submit")
            .semantics { contentDescription = label }
            .pointerInput(estimate, enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onAnswer(estimate.toString(), down.uptimeMillis * 1_000_000)
                }
            },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primary,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.md.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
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
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outline
    ObserverScreen {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(176.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 6.dp.toPx()
                        val radius = (size.minDimension - stroke) / 2f
                        drawCircle(track, radius = radius, style = Stroke(stroke))
                        drawArc(
                            color = primary,
                            startAngle = -90f,
                            sweepAngle = 360f * (countdown / 3f),
                            useCenter = false,
                            topLeft = Offset(stroke / 2f, stroke / 2f),
                            size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = if (countdown > 0) countdown.toString() else "",
                        style = MaterialTheme.typography.displaySmall,
                        fontSize = 64.sp,
                        color = primary,
                    )
                }
                Spacer(Modifier.height(Spacing.lg.dp))
                Text(
                    stringResource(R.string.runner_ready_body),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        QuietButton(stringResource(R.string.runner_abort), onAbort)
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun PausedScreen(onResume: () -> Unit, onAbort: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val tile = MaterialTheme.colorScheme.surfaceVariant
    ObserverScreen {
        Spacer(Modifier.height(Spacing.xl.dp))
        Box(
            Modifier.size(72.dp).background(tile, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(22.dp)) {
                val stroke = 4.dp.toPx()
                drawLine(primary, Offset(size.width * 0.34f, size.height * 0.16f), Offset(size.width * 0.34f, size.height * 0.84f), stroke, StrokeCap.Round)
                drawLine(primary, Offset(size.width * 0.66f, size.height * 0.16f), Offset(size.width * 0.66f, size.height * 0.84f), stroke, StrokeCap.Round)
            }
        }
        Spacer(Modifier.height(Spacing.lg.dp))
        Text(stringResource(R.string.runner_paused_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(Spacing.sm.dp))
        Text(
            stringResource(R.string.runner_paused_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        PrimaryButton(stringResource(R.string.runner_resume), onResume)
        Spacer(Modifier.height(Spacing.sm.dp))
        QuietButton(stringResource(R.string.runner_abort), onAbort)
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun ConfirmationInstructionsScreen(onStart: () -> Unit) {
    ExperimentInstructions(
        title = stringResource(R.string.runner_confirmation_title),
        body = stringResource(R.string.runner_confirmation_body),
        rule = stringResource(R.string.runner_confirmation_rule),
        note = stringResource(R.string.runner_confirmation_no_feedback),
        extraCard = {
            InfoCard {
                Text(
                    stringResource(R.string.runner_confirmation_scale_note),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        onStart = onStart,
    )
}

/** Position of a phase inside its six-trial scenario, used to read earlier selections. */
private fun confirmationPositionInScenario(trial: ConfirmationTrial): Int = when (trial.phase) {
    ConfirmationTrial.PHASE_INITIAL -> 0
    ConfirmationTrial.PHASE_SELECT -> 2 * trial.round - 1
    ConfirmationTrial.PHASE_EVAL -> 2 * trial.round
    else -> 2 * trial.budget + 1
}

/**
 * Option ids selected so far in this scenario. Persisted answers are stored in trial order, so
 * the SELECT answer of round r is at `start + 2r - 1`. Reading from [RunnerUiState.answers]
 * means a resumed scenario reconstructs the same selection state without transient UI memory.
 */
private fun confirmationSelectedIds(
    state: RunnerUiState,
    trial: ConfirmationTrial,
    trialIndex: Int,
): List<String> {
    val start = trialIndex - confirmationPositionInScenario(trial)
    val completed = when (trial.phase) {
        ConfirmationTrial.PHASE_SELECT -> trial.round - 1
        ConfirmationTrial.PHASE_EVAL -> trial.round
        ConfirmationTrial.PHASE_FINAL -> trial.budget
        else -> 0
    }
    return (1..completed).mapNotNull { round -> state.answers.getOrNull(start + 2 * round - 1) }
}

private fun confirmationInitialAnswer(
    state: RunnerUiState,
    trial: ConfirmationTrial,
    trialIndex: Int,
): Int? {
    val start = trialIndex - confirmationPositionInScenario(trial)
    return state.answers.getOrNull(start)?.toIntOrNull()
}

/**
 * One R03 trial. The typed [ConfirmationTrial] supplies the scenario, the four neutral options
 * and the phase; the screen never reads a direction or an authored strength, so the internal
 * classification cannot leak to the participant. The same stimulus screen renders the four
 * phases of the fixed sequence and routes by [ConfirmationTrial.phase].
 */
@Composable
private fun ConfirmationStimulusScreen(
    state: RunnerUiState,
    onDrawn: () -> Unit,
    onAnswer: (String, Long) -> Unit,
    onPause: () -> Unit,
) {
    val trial = state.trial
    val scenario = trial?.stimulus?.confirmation
    var ready by remember(trial?.index) { mutableStateOf(false) }
    LaunchedEffect(trial?.index) {
        ready = false
        if (trial == null) return@LaunchedEffect
        withFrameNanos { }
        ready = true
        onDrawn()
    }
    val language = LocalConfiguration.current.locales[0].language

    ObserverScreen(applySystemBarInsets = false) {
        TrialTopBar(
            badge = when (state.phase) {
                RunnerPhase.PRACTICE -> stringResource(R.string.runner_practice_badge)
                RunnerPhase.READINESS -> stringResource(R.string.runner_readiness_badge)
                else -> stringResource(R.string.runner_main_badge)
            },
            progress = stringResource(R.string.runner_trial_counter, state.trialNumber, state.totalInBlock),
            onPause = onPause,
        )
        if (trial != null && scenario != null) {
            when (scenario.phase) {
                ConfirmationTrial.PHASE_SELECT -> ConfirmationSelectionContent(
                    state = state,
                    trialIndex = trial.index,
                    scenario = scenario,
                    language = language,
                    ready = ready,
                    onAnswer = onAnswer,
                )
                ConfirmationTrial.PHASE_EVAL -> ConfirmationEvaluationContent(
                    state = state,
                    trialIndex = trial.index,
                    scenario = scenario,
                    language = language,
                    ready = ready,
                    onAnswer = onAnswer,
                )
                else -> ConfirmationConfidenceContent(
                    state = state,
                    trialIndex = trial.index,
                    scenario = scenario,
                    isFinal = scenario.phase == ConfirmationTrial.PHASE_FINAL,
                    language = language,
                    ready = ready,
                    onAnswer = onAnswer,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.ConfirmationConfidenceContent(
    state: RunnerUiState,
    trialIndex: Int,
    scenario: ConfirmationTrial,
    isFinal: Boolean,
    language: String,
    ready: Boolean,
    onAnswer: (String, Long) -> Unit,
) {
    val initialAnswer = confirmationInitialAnswer(state, scenario, trialIndex)
    var confidence by remember(trialIndex) {
        mutableFloatStateOf((initialAnswer ?: 50).coerceIn(0, 100).toFloat())
    }
    val selectedIds = if (isFinal) confirmationSelectedIds(state, scenario, trialIndex) else emptyList()
    val sliderLabel = stringResource(R.string.runner_confirmation_slider_label)
    val enabled = ready && state.stimulusPresented && !state.isSubmitting

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .testTag("confirmation_scenario_$trialIndex"),
    ) {
        InfoCard {
            ObserverEyebrow(stringResource(R.string.runner_confirmation_context))
            Spacer(Modifier.height(Spacing.xs.dp))
            Text(scenario.context(language), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(Spacing.sm.dp))
        InfoCard {
            Text(
                stringResource(R.string.runner_confirmation_hypothesis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(scenario.hypothesis(language), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(Spacing.xs.dp))
            Text(
                stringResource(R.string.runner_confirmation_alternative),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(scenario.alternative(language), style = MaterialTheme.typography.bodyMedium)
        }
        if (isFinal && selectedIds.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.sm.dp))
            InfoCard {
                ObserverEyebrow(stringResource(R.string.runner_confirmation_final_evidence))
                Spacer(Modifier.height(Spacing.xs.dp))
                selectedIds.forEachIndexed { index, id ->
                    val option = scenario.option(id)
                    if (option != null) {
                        if (index > 0) Spacer(Modifier.height(Spacing.sm.dp))
                        Text(option.label(language), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            option.finding(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(Spacing.md.dp))
        ObserverEyebrow(
            stringResource(
                if (isFinal) R.string.runner_confirmation_phase_final
                else R.string.runner_confirmation_phase_initial,
            ),
        )
        Spacer(Modifier.height(Spacing.xs.dp))
        Text(
            stringResource(
                if (isFinal) R.string.runner_confirmation_final_prompt
                else R.string.runner_confirmation_initial_prompt,
            ),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(Spacing.xs.dp))
        Text(
            if (isFinal && initialAnswer != null) {
                stringResource(R.string.runner_confirmation_final_previous, initialAnswer)
            } else {
                stringResource(R.string.runner_confirmation_initial_hint)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.sm.dp))
        Text(
            stringResource(R.string.runner_confirmation_confidence_value, confidence.roundToInt()),
            style = MaterialTheme.typography.headlineSmall,
        )
        Slider(
            value = confidence,
            onValueChange = { confidence = it },
            valueRange = 0f..100f,
            steps = 19,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outline,
                activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f),
                inactiveTickColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(if (isFinal) "confirmation_final_slider" else "confirmation_initial_slider")
                .semantics { contentDescription = sliderLabel },
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xs.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                stringResource(R.string.runner_confirmation_confidence_min),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.runner_confirmation_confidence_max),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    ConfirmationSubmitButton(
        label = stringResource(
            if (isFinal) R.string.runner_confirmation_submit_final else R.string.runner_confirmation_submit_initial,
        ),
        answer = confidence.roundToInt().toString(),
        enabled = enabled,
        tag = if (isFinal) "confirmation_final_submit" else "confirmation_initial_submit",
        onAnswer = onAnswer,
    )
    Spacer(Modifier.height(Spacing.md.dp))
}

@Composable
private fun ColumnScope.ConfirmationSelectionContent(
    state: RunnerUiState,
    trialIndex: Int,
    scenario: ConfirmationTrial,
    language: String,
    ready: Boolean,
    onAnswer: (String, Long) -> Unit,
) {
    val selectedIds = confirmationSelectedIds(state, scenario, trialIndex)
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .testTag("confirmation_select_$trialIndex"),
    ) {
        InfoCard {
            ObserverEyebrow(stringResource(R.string.runner_confirmation_context))
            Spacer(Modifier.height(Spacing.xs.dp))
            Text(scenario.context(language), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(Spacing.sm.dp))
        InfoCard {
            Text(
                stringResource(R.string.runner_confirmation_hypothesis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(scenario.hypothesis(language), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(Spacing.xs.dp))
            Text(
                stringResource(R.string.runner_confirmation_alternative),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(scenario.alternative(language), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(Spacing.md.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ObserverEyebrow(stringResource(R.string.runner_confirmation_phase_select))
            ObserverStatusPill(
                text = stringResource(
                    R.string.runner_confirmation_select_progress,
                    scenario.round,
                    scenario.budget,
                ),
                tone = StatusTone.ACTIVE,
            )
        }
        Spacer(Modifier.height(Spacing.xs.dp))
        Text(
            stringResource(R.string.runner_confirmation_select_prompt),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(Spacing.xs.dp))
        Text(
            stringResource(
                R.string.runner_confirmation_select_remaining,
                scenario.budget - (scenario.round - 1),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.sm.dp))
        for ((index, option) in scenario.options.withIndex()) {
            val selected = option.id in selectedIds
            ConfirmationOptionCard(
                index = index + 1,
                answer = option.id,
                label = option.label(language),
                selected = selected,
                enabled = ready && state.stimulusPresented && !state.isSubmitting && !selected,
                tag = "confirmation_option_${option.id}",
                onAnswer = onAnswer,
            )
            Spacer(Modifier.height(Spacing.sm.dp))
        }
    }
}

@Composable
private fun ConfirmationOptionCard(
    index: Int,
    answer: String,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    tag: String,
    onAnswer: (String, Long) -> Unit,
) {
    val accent = if (selected) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag(tag)
            .semantics { contentDescription = label }
            .pointerInput(answer, enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onAnswer(answer, down.uptimeMillis * 1_000_000)
                }
            },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.outline
            else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.sm.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(accent.copy(alpha = 0.10f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(index.toString(), style = MaterialTheme.typography.labelMedium, color = accent)
            }
            Spacer(Modifier.width(Spacing.sm.dp))
            Text(
                label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
            )
            if (selected) {
                Spacer(Modifier.width(Spacing.xs.dp))
                ObserverStatusPill(
                    text = stringResource(R.string.runner_confirmation_inspected),
                    tone = StatusTone.NEUTRAL,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.ConfirmationEvaluationContent(
    state: RunnerUiState,
    trialIndex: Int,
    scenario: ConfirmationTrial,
    language: String,
    ready: Boolean,
    onAnswer: (String, Long) -> Unit,
) {
    val selectedId = confirmationSelectedIds(state, scenario, trialIndex).lastOrNull()
    val option = selectedId?.let { scenario.option(it) }
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .testTag("confirmation_eval_$trialIndex"),
    ) {
        InfoCard {
            ObserverEyebrow(stringResource(R.string.runner_confirmation_context))
            Spacer(Modifier.height(Spacing.xs.dp))
            Text(scenario.context(language), style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(Spacing.sm.dp))
        if (option != null) {
            InfoCard {
                ObserverEyebrow(stringResource(R.string.runner_confirmation_eval_selected_label))
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(option.label(language), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(Spacing.sm.dp))
                Text(
                    stringResource(R.string.runner_confirmation_eval_finding_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.xs.dp))
                Text(option.finding(language), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Spacer(Modifier.height(Spacing.md.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ObserverEyebrow(stringResource(R.string.runner_confirmation_phase_eval))
            ObserverStatusPill(
                text = stringResource(
                    R.string.runner_confirmation_eval_progress,
                    scenario.round,
                    scenario.budget,
                ),
                tone = StatusTone.ACTIVE,
            )
        }
        Spacer(Modifier.height(Spacing.xs.dp))
        Text(
            stringResource(R.string.runner_confirmation_eval_prompt),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(Spacing.sm.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (value in 1..5) {
                ConfirmationRatingButton(
                    value = value,
                    enabled = ready && state.stimulusPresented && !state.isSubmitting && option != null,
                    modifier = Modifier.weight(1f),
                    onAnswer = onAnswer,
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                stringResource(R.string.runner_confirmation_eval_scale_low),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(Spacing.sm.dp))
            Text(
                stringResource(R.string.runner_confirmation_eval_scale_high),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
        Spacer(Modifier.height(Spacing.md.dp))
    }
}

@Composable
private fun ConfirmationRatingButton(
    value: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onAnswer: (String, Long) -> Unit,
) {
    val description = stringResource(R.string.runner_confirmation_rating_description, value)
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .testTag("confirmation_rating_$value")
            .semantics { contentDescription = description }
            .pointerInput(value, enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onAnswer(value.toString(), down.uptimeMillis * 1_000_000)
                }
            },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.sm.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                value.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ConfirmationSubmitButton(
    label: String,
    answer: String,
    enabled: Boolean,
    tag: String,
    onAnswer: (String, Long) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(tag)
            .semantics { contentDescription = label }
            .pointerInput(answer, enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onAnswer(answer, down.uptimeMillis * 1_000_000)
                }
            },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primary,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.md.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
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
