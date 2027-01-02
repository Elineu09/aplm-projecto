package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.core.OperationException
import ao.co.isptec.aplm.geskitinfo.data.model.ConnectionMode
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole
import ao.co.isptec.aplm.geskitinfo.data.repository.AppStatusRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.AuthRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.LoanRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import ao.co.isptec.aplm.geskitinfo.ui.screens.problems.ProblemReporter
import ao.co.isptec.aplm.geskitinfo.ui.screens.problems.ProblemUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrderDetailUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val error: String? = null,
    val isTechnician: Boolean = false,
    /** O pedido está em nome de quem tem a sessão aberta, seja solicitante ou técnico. */
    val isOwner: Boolean = false,
    val connection: ConnectionMode = ConnectionMode.ONLINE,
    val problem: ProblemUiState = ProblemUiState(),
) {
    val offline: Boolean get() = connection != ConnectionMode.ONLINE

    /** O servidor só aceita problemas enquanto o pedido não estiver fechado. */
    val canReport: Boolean
        get() = order?.status == OrderStatus.PENDENTE && order.cancelledAt == null && !problem.sending
}

class OrderDetailViewModel(
    auth: AuthRepository = ServiceLocator.auth,
    private val loans: LoanRepository = ServiceLocator.loans,
    status: AppStatusRepository = ServiceLocator.status,
) : ViewModel() {

    private data class Loaded(
        val loading: Boolean = true,
        val order: Order? = null,
        val error: String? = null,
        val problem: ProblemUiState = ProblemUiState(),
    )

    private var orderId: String? = null
    private val loaded = MutableStateFlow(Loaded())
    private var job: Job? = null

    private val reporter = ProblemReporter(loans, viewModelScope) { problem, updated ->
        loaded.update { it.copy(problem = problem, order = updated ?: it.order) }
    }

    fun load(id: String) {
        if (orderId == id) return
        orderId = id
        retry()
    }

    fun retry() {
        val id = orderId ?: return
        job?.cancel()
        job = viewModelScope.launch {
            loaded.value = Loaded()
            loaded.value = try {
                Loaded(loading = false, order = loans.findById(id))
            } catch (e: OperationException) {
                Loaded(loading = false, error = e.message)
            }
        }
    }

    fun reportProblem(equipment: Equipment, type: ProblemType, description: String) {
        orderId?.let { reporter.report(it, equipment, type, description) }
    }

    fun retryProblem() = reporter.retry()

    val state: StateFlow<OrderDetailUiState> = combine(
        auth.currentUser, status.connection, loaded,
    ) { user, connection, l ->
        OrderDetailUiState(
            loading = l.loading, order = l.order, error = l.error,
            isTechnician = user?.role == ProfileRole.TECNICO,
            isOwner = user != null && user.id == l.order?.requesterId,
            connection = connection, problem = l.problem,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrderDetailUiState())
}
