package ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.core.OperationException
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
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

data class CheckReturnUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val loadError: String? = null,
    val checkedIds: Set<String> = emptySet(),
    val registering: Boolean = false,
    val registerError: String? = null,
    val problem: ProblemUiState = ProblemUiState(),
) {
    val total: Int get() = order?.equipment?.size ?: 0
    val uncheckedCount: Int get() = order?.equipment?.count { it.id !in checkedIds } ?: 0

    /** Levantado e ainda por devolver. */
    val returnable: Boolean get() = order?.status == OrderStatus.PENDENTE && order.pickedUpAt != null

    /** RN16: não há devolução parcial, por isso todos os equipamentos têm de estar conferidos. */
    val canRegister: Boolean get() = returnable && !registering && uncheckedCount == 0
}

class CheckReturnViewModel(private val loans: LoanRepository = ServiceLocator.loans) : ViewModel() {

    private val _state = MutableStateFlow(CheckReturnUiState())
    val state: StateFlow<CheckReturnUiState> = _state.asStateFlow()
    private var orderId: String? = null

    private val reporter = ProblemReporter(loans, viewModelScope) { problem, updated ->
        _state.update { it.copy(problem = problem, order = updated ?: it.order) }
    }

    fun load(id: String) {
        if (orderId == id) return
        orderId = id
        retry()
    }

    fun retry() {
        val id = orderId ?: return
        viewModelScope.launch {
            _state.value = CheckReturnUiState()
            _state.value = try {
                CheckReturnUiState(loading = false, order = loans.findById(id))
            } catch (e: OperationException) {
                CheckReturnUiState(loading = false, loadError = e.message)
            }
        }
    }

    fun toggleChecked(equipmentId: String) = _state.update {
        val checked = if (equipmentId in it.checkedIds) it.checkedIds - equipmentId else it.checkedIds + equipmentId
        it.copy(checkedIds = checked)
    }

    fun reportProblem(equipment: Equipment, type: ProblemType, description: String) {
        orderId?.let { reporter.report(it, equipment, type, description) }
    }

    fun retryProblem() = reporter.retry()

    /** [onDone] só corre depois de o servidor registar a recepção (RN14). */
    fun register(onDone: () -> Unit) {
        val id = orderId ?: return
        if (!_state.value.canRegister) return
        viewModelScope.launch {
            _state.update { it.copy(registering = true, registerError = null) }
            try {
                loans.registerReturn(id)
                _state.update { it.copy(registering = false) }
                onDone()
            } catch (e: OperationException) {
                _state.update { it.copy(registering = false, registerError = e.message) }
            }
        }
    }
}
