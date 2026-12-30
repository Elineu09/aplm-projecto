package ao.co.isptec.aplm.geskitinfo.ui.screens.pickup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemReport
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType
import ao.co.isptec.aplm.geskitinfo.data.remote.ApiException
import ao.co.isptec.aplm.geskitinfo.data.repository.LoanRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReviewPickupUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val problems: List<ProblemReport> = emptyList(),
    val working: Boolean = false,
    val error: String? = null,
    val problemRegistered: Boolean = false,
) {
    val reportedIds: Set<String> get() = problems.map { it.equipmentId }.toSet()
}

class ReviewPickupViewModel(private val loans: LoanRepository = ServiceLocator.loans) : ViewModel() {

    private val _state = MutableStateFlow(ReviewPickupUiState())
    val state: StateFlow<ReviewPickupUiState> = _state.asStateFlow()
    private var orderId: String? = null

    fun load(id: String) {
        if (orderId == id) return
        orderId = id
        viewModelScope.launch {
            _state.value = ReviewPickupUiState()
            try {
                val order = loans.findById(id)
                _state.update { it.copy(loading = false, order = order) }
            } catch (e: ApiException) {
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    /** Fica no estado do ecrã até o servidor aceitar relatos de problemas. */
    fun reportProblem(equipmentId: String, type: ProblemType, description: String) = _state.update {
        it.copy(problems = it.problems + ProblemReport(equipmentId, type, description), problemRegistered = true)
    }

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
            } catch (e: ApiException) {
                _state.update { it.copy(working = false, error = e.message) }
            }
        }
    }
}
