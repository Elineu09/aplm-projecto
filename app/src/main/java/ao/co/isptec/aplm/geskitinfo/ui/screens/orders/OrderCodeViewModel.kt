package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.core.OperationException
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.repository.LoanRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val POLL_MS = 3_000L

data class OrderCodeUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val working: Boolean = false,
    /** Falha ao consultar o pedido; desaparece quando a ligação volta. */
    val loadError: String? = null,
    /** Levantamento ou cancelamento recusado; fica até à próxima acção. */
    val actionError: String? = null,
) {
    val notFound: Boolean get() = !loading && order == null
    val pickedUp: Boolean get() = order?.pickedUpAt != null
    val cancelled: Boolean get() = order?.cancelledAt != null
}

class OrderCodeViewModel(private val loans: LoanRepository = ServiceLocator.loans) : ViewModel() {

    private val _state = MutableStateFlow(OrderCodeUiState())
    val state: StateFlow<OrderCodeUiState> = _state.asStateFlow()

    private var orderId: String? = null
    private var polling: Job? = null

    fun load(id: String) {
        if (orderId == id) return
        orderId = id
        _state.value = OrderCodeUiState()
        poll(id)
    }

    fun retry() {
        val id = orderId ?: return
        _state.update { it.copy(loading = it.order == null, loadError = null) }
        poll(id)
    }

    /** Enquanto o código está no ecrã, pergunta ao servidor se o solicitante já levantou. */
    private fun poll(id: String) {
        polling?.cancel()
        polling = viewModelScope.launch {
            while (true) {
                try {
                    val order = loans.findById(id)
                    _state.update { it.copy(loading = false, order = order, loadError = null) }
                    if (order.pickedUpAt != null || order.cancelledAt != null) break
                } catch (e: OperationException) {
                    _state.update { it.copy(loading = false, loadError = e.message) }
                }
                delay(POLL_MS)
            }
        }
    }

    fun pickupMyself() = act { loans.pickup(it) }

    fun cancel() = act { loans.cancel(it) }

    /** O resultado chega pelo estado: [OrderCodeUiState.pickedUp] ou [OrderCodeUiState.cancelled]. */
    private fun act(call: suspend (String) -> Order) {
        val id = orderId ?: return
        if (_state.value.working) return
        polling?.cancel()
        viewModelScope.launch {
            _state.update { it.copy(working = true, actionError = null) }
            try {
                val order = call(id)
                _state.update { it.copy(working = false, order = order) }
            } catch (e: OperationException) {
                _state.update { it.copy(working = false, actionError = e.message) }
                poll(id)
            }
        }
    }
}
