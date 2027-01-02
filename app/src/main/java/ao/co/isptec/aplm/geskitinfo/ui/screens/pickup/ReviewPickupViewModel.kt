package ao.co.isptec.aplm.geskitinfo.ui.screens.pickup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.core.OperationException
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType
import ao.co.isptec.aplm.geskitinfo.data.repository.LoanRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import ao.co.isptec.aplm.geskitinfo.ui.screens.problems.ProblemReporter
import ao.co.isptec.aplm.geskitinfo.ui.screens.problems.ProblemUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReviewPickupUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val working: Boolean = false,
    val error: String? = null,
    val problem: ProblemUiState = ProblemUiState(),
)

class ReviewPickupViewModel(private val loans: LoanRepository = ServiceLocator.loans) : ViewModel() {

    private val _state = MutableStateFlow(ReviewPickupUiState())
    val state: StateFlow<ReviewPickupUiState> = _state.asStateFlow()
    private var orderId: String? = null

    private val reporter = ProblemReporter(loans, viewModelScope) { problem, updated ->
        _state.update { it.copy(problem = problem, order = updated ?: it.order) }
    }

    fun load(id: String) {
        if (orderId == id) return
        orderId = id
        viewModelScope.launch {
            _state.value = ReviewPickupUiState()
            try {
                val order = loans.findById(id)
                _state.update { it.copy(loading = false, order = order) }
            } catch (e: OperationException) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun reportProblem(equipment: Equipment, type: ProblemType, description: String) {
        orderId?.let { reporter.report(it, equipment, type, description) }
    }

    fun retryProblem() = reporter.retry()

    fun confirm(onDone: () -> Unit) = act(onDone) { loans.pickup(it) }

    fun cancel(onDone: () -> Unit) = act(onDone) { loans.cancel(it) }

    private fun act(onDone: () -> Unit, call: suspend (String) -> Order) {
        val id = orderId ?: return
        if (_state.value.working) return
        viewModelScope.launch {
            _state.update { it.copy(working = true, error = null) }
            try {
                call(id)
                _state.update { it.copy(working = false) }
                onDone()
            } catch (e: OperationException) {
                _state.update { it.copy(working = false, error = e.message) }
            }
        }
    }
}
