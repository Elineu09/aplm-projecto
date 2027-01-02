package ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow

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

data class ReturnCodeUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val error: String? = null,
) {
    /** O técnico já registou a recepção no telemóvel dele. */
    val confirmed: Boolean get() = order?.returnedAt != null
}

class ReturnCodeViewModel(private val loans: LoanRepository = ServiceLocator.loans) : ViewModel() {

    private val _state = MutableStateFlow(ReturnCodeUiState())
    val state: StateFlow<ReturnCodeUiState> = _state.asStateFlow()
    private var orderId: String? = null
    private var polling: Job? = null

    fun load(id: String) {
        if (orderId == id) return
        orderId = id
        _state.value = ReturnCodeUiState()
        poll(id)
    }

    fun retry() {
        val id = orderId ?: return
        _state.update { it.copy(loading = it.order == null, error = null) }
        poll(id)
    }

    /** Enquanto o código está no ecrã, pergunta ao servidor se o técnico já recebeu o equipamento. */
    private fun poll(id: String) {
        polling?.cancel()
        polling = viewModelScope.launch {
            while (true) {
                try {
                    val order = loans.findById(id)
                    _state.value = ReturnCodeUiState(loading = false, order = order)
                    if (order.returnedAt != null) break
                } catch (e: OperationException) {
                    _state.update { it.copy(loading = false, error = e.message) }
                }
                delay(POLL_MS)
            }
        }
    }
}
