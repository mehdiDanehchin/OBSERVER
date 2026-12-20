package com.observer.feature.results

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.observer.core.model.ExportService
import com.observer.core.model.ExperimentSession
import com.observer.core.model.ObserverResult
import com.observer.core.model.SessionId
import com.observer.core.model.SessionRepository
import com.observer.core.model.TrialResponse
import com.observer.experiments.capture.CaptureAnalysis
import com.observer.experiments.capture.CaptureMetrics
import com.observer.experiments.capture.CaptureProtocol
import com.observer.experiments.baserate.BaseRateAnalysis
import com.observer.experiments.baserate.BaseRateMetrics
import com.observer.experiments.baserate.BaseRateProtocol
import com.observer.experiments.bayes.BayesAnalysis
import com.observer.experiments.bayes.BayesMetrics
import com.observer.experiments.bayes.BayesProtocol
import com.observer.experiments.confirmationbias.ConfirmationAnalysis
import com.observer.experiments.confirmationbias.ConfirmationBiasProtocol
import com.observer.experiments.confirmationbias.ConfirmationMetrics
import com.observer.experiments.stroop.StroopAnalysis
import com.observer.experiments.stroop.StroopMetrics
import com.observer.experiments.signaldetection.DetectionMetrics
import com.observer.experiments.signaldetection.SignalDetectionAnalysis
import com.observer.experiments.changedetection.ChangeDetectionMetrics
import com.observer.experiments.changedetection.ChangeDetectionAnalysis
import com.observer.experiments.visualsearch.SearchMetrics
import com.observer.experiments.visualsearch.VisualSearchAnalysis
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ResultsUiState(
    val loading: Boolean = true,
    val session: ExperimentSession? = null,
    val responses: List<TrialResponse> = emptyList(),
    val metrics: StroopMetrics? = null,
    val searchMetrics: SearchMetrics? = null,
    val detectionMetrics: DetectionMetrics? = null,
    val changeDetectionMetrics: ChangeDetectionMetrics? = null,
    val captureMetrics: CaptureMetrics? = null,
    val baseRateMetrics: BaseRateMetrics? = null,
    val bayesMetrics: BayesMetrics? = null,
    val confirmationMetrics: ConfirmationMetrics? = null,
    val error: String? = null,
    val exporting: Boolean = false,
    val showDeleteConfirm: Boolean = false,
)

sealed interface ResultsEffect {
    data class Share(val uri: String) : ResultsEffect
    data object Deleted : ResultsEffect
}

class ResultsViewModel(
    private val sessionId: String,
    private val repository: SessionRepository,
    private val exportService: ExportService,
) : ViewModel() {

    private val _state = MutableStateFlow(ResultsUiState())
    val state: StateFlow<ResultsUiState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<ResultsEffect>()
    val effects: SharedFlow<ResultsEffect> = _effects

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val session = repository.getSession(SessionId(sessionId))
            if (session is ObserverResult.Failure) {
                _state.value = ResultsUiState(loading = false, error = "جلسه پیدا نشد.")
                return@launch
            }
            val responses = repository.getResponses(SessionId(sessionId))
            val loadedSession = (session as ObserverResult.Success).value
            val loadedResponses = if (responses is ObserverResult.Success) responses.value else emptyList()
            _state.value = when (loadedSession.experimentId.value) {
                "P02" -> ResultsUiState(
                    loading = false,
                    session = loadedSession,
                    responses = loadedResponses,
                    searchMetrics = VisualSearchAnalysis.analyze(loadedResponses),
                )
                "P03" -> ResultsUiState(
                    loading = false,
                    session = loadedSession,
                    responses = loadedResponses,
                    detectionMetrics = SignalDetectionAnalysis.analyze(loadedResponses),
                )
                "P04" -> ResultsUiState(
                    loading = false,
                    session = loadedSession,
                    responses = loadedResponses,
                    changeDetectionMetrics = ChangeDetectionAnalysis.analyze(loadedResponses),
                )
                "P05" -> ResultsUiState(
                    loading = false,
                    session = loadedSession,
                    responses = loadedResponses,
                    captureMetrics = CaptureAnalysis.analyze(
                        loadedResponses,
                        CaptureProtocol.protocol,
                        loadedSession.protocolHash.value,
                    ),
                )
                "R01" -> ResultsUiState(
                    loading = false,
                    session = loadedSession,
                    responses = loadedResponses,
                    baseRateMetrics = BaseRateAnalysis.analyze(
                        loadedResponses,
                        BaseRateProtocol.protocol,
                        loadedSession.protocolHash.value,
                    ),
                )
                "R02" -> ResultsUiState(
                    loading = false,
                    session = loadedSession,
                    responses = loadedResponses,
                    bayesMetrics = BayesAnalysis.analyze(
                        loadedResponses,
                        BayesProtocol.protocol,
                        loadedSession.protocolHash.value,
                    ),
                )
                "R03" -> ResultsUiState(
                    loading = false,
                    session = loadedSession,
                    responses = loadedResponses,
                    confirmationMetrics = ConfirmationAnalysis.analyze(
                        loadedResponses,
                        ConfirmationBiasProtocol.protocol,
                        loadedSession.protocolHash.value,
                    ),
                )
                else -> ResultsUiState(
                    loading = false,
                    session = loadedSession,
                    responses = loadedResponses,
                    metrics = StroopAnalysis.analyze(loadedResponses),
                )
            }
        }
    }

    fun exportCsv() = export { exportService.exportCsv(SessionId(sessionId)) }

    fun exportJson() = export { exportService.exportJson(SessionId(sessionId)) }

    private fun export(block: suspend () -> ObserverResult<String>) {
        viewModelScope.launch {
            _state.value = _state.value.copy(exporting = true)
            when (val result = block()) {
                is ObserverResult.Success -> _effects.emit(ResultsEffect.Share(result.value))
                is ObserverResult.Failure -> _state.value = _state.value.copy(error = "ساخت فایل انجام نشد.")
            }
            _state.value = _state.value.copy(exporting = false)
        }
    }

    fun requestDelete() {
        _state.value = _state.value.copy(showDeleteConfirm = true)
    }

    fun cancelDelete() {
        _state.value = _state.value.copy(showDeleteConfirm = false)
    }

    fun confirmDelete() {
        viewModelScope.launch {
            when (exportService.deleteSession(SessionId(sessionId))) {
                is ObserverResult.Success -> _effects.emit(ResultsEffect.Deleted)
                is ObserverResult.Failure -> _state.value = _state.value.copy(error = "حذف انجام نشد.")
            }
            _state.value = _state.value.copy(showDeleteConfirm = false)
        }
    }
}
