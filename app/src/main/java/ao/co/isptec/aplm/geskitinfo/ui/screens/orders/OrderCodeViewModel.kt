package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.remote.ApiException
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
    val message: String? = null,
) {
    val error: Boolean get() = !loading && order == null
    val pickedUp: Boolean get() = order?.pickedUpAt != null
    val cancelled: Boolean get() = order?.cancelledAt != null
}

class OrderCodeViewModel(private val loans: LoanRepository = ServiceLocator.loans) : ViewModel() {

    private val _state = MutableStateFlow(OrderCodeUiState())
    val state: StateFlow<OrderCodeUiState> = _state.asStateFlow()

    private var orderId: String? = null
    private var job: Job? = null

    /** Enquanto o código está no ecrã, pergunta ao servidor se o solicitante já levantou. */
    fun load(id: String, force: Boolean = false) {
        if (!force && orderId == id) return
        orderId = id
        job?.cancel()
        _state.value = OrderCodeUiState()
        job = viewModelScope.launch {
            while (true) {
                try {
                    val order = loans.findById(id)
                    _state.update { it.copy(loading = false, order = order, message = null) }
                    if (order.pickedUpAt != null || order.cancelledAt != null) break
                } catch (e: ApiException) {
                    _state.update { it.copy(loading = false, message = e.message) }
                }
                delay(POLL_MS)
            }
        }
    }

    fun retry() { orderId?.let { load(it, force = true) } }

    fun pickupMyself() = act { loans.pickup(it) }

    /** onDone só corre se o servidor aceitar o cancelamento. */
    fun cancel(onDone: () -> Unit) = act(onDone) { loans.cancel(it) }

    private fun act(onDone: () -> Unit = {}, call: suspend (String) -> Order) {
        val id = orderId ?: return
        if (_state.value.working) return
        job?.cancel()
        viewModelScope.launch {
            _state.update { it.copy(working = true, message = null) }
            try {
                val order = call(id)
                _state.update { it.copy(working = false, order = order) }
                onDone()
            } catch (e: ApiException) {
                load(id, force = true)
                _state.update { it.copy(message = e.message) }
            }
        }
    }
}
