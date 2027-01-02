package ao.co.isptec.aplm.geskitinfo.ui.screens.pickup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.core.OperationException
import ao.co.isptec.aplm.geskitinfo.data.repository.LoanRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ReceiptUiState(val loading: Boolean = true, val order: Order? = null, val error: String? = null)

/** Usado pelos dois comprovativos: o do solicitante e o do técnico. */
class ReceiptViewModel(private val loans: LoanRepository = ServiceLocator.loans) : ViewModel() {

    private val _state = MutableStateFlow(ReceiptUiState())
    val state: StateFlow<ReceiptUiState> = _state.asStateFlow()

    fun load(id: String) {
        if (_state.value.order?.id == id) return
        viewModelScope.launch {
            _state.value = ReceiptUiState()
            _state.value = try {
                ReceiptUiState(loading = false, order = loans.findById(id))
            } catch (e: OperationException) {
                ReceiptUiState(loading = false, error = e.message)
            }
        }
    }
}
