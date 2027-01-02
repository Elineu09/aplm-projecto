package ao.co.isptec.aplm.geskitinfo.ui.screens.pickup

import androidx.lifecycle.ViewModel
import ao.co.isptec.aplm.geskitinfo.core.CodeType
import ao.co.isptec.aplm.geskitinfo.core.parseScannedCode
import ao.co.isptec.aplm.geskitinfo.core.OperationException
import ao.co.isptec.aplm.geskitinfo.data.repository.LoanRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ScanPickupUiState(val type: CodeType = CodeType.ORDER)

class ScanPickupViewModel(private val loans: LoanRepository = ServiceLocator.loans) : ViewModel() {

    private val _state = MutableStateFlow(ScanPickupUiState())
    val state: StateFlow<ScanPickupUiState> = _state.asStateFlow()

    fun selectType(type: CodeType) = _state.update { it.copy(type = type) }

    /** O tipo vem do próprio código, e não do botão escolhido: um QR lido pela câmara traz sempre o prefixo. */
    suspend fun resolve(raw: String): ScanResult {
        val code = parseScannedCode(raw) ?: return ScanResult.Failure("Código não reconhecido. Confirme o número.")
        return when (code.type) {
            CodeType.ORDER -> resolveOrder(code.value)
            CodeType.TRANSFER, CodeType.HELP_RETURN -> ScanResult.Found(code.value, code.type)
        }
    }

    private suspend fun resolveOrder(code: String): ScanResult = try {
        val order = loans.findByCode(code)
        when {
            order.cancelledAt != null -> ScanResult.Failure("Este pedido foi cancelado.")
            order.pickedUpAt != null -> ScanResult.Failure("Este pedido já foi levantado.")
            else -> ScanResult.Found(order.id)
        }
    } catch (e: OperationException) {
        ScanResult.Failure(e.message)
    }
}
