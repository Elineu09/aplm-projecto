package ao.co.isptec.aplm.geskitinfo.ui.screens.pickup

import androidx.lifecycle.ViewModel
import ao.co.isptec.aplm.geskitinfo.core.CodeType
import ao.co.isptec.aplm.geskitinfo.core.parseScannedCode
import ao.co.isptec.aplm.geskitinfo.data.repository.OrderRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ScanPickupUiState(val type: CodeType = CodeType.ORDER)

class ScanPickupViewModel(private val orders: OrderRepository = ServiceLocator.orders) : ViewModel() {

    private val _state = MutableStateFlow(ScanPickupUiState())
    val state: StateFlow<ScanPickupUiState> = _state.asStateFlow()

    fun selectType(type: CodeType) = _state.update { it.copy(type = type) }

    /** O tipo vem do próprio código, e não do botão escolhido: um QR lido pela câmara traz sempre o prefixo. */
    fun resolve(raw: String): ScanResult {
        val code = parseScannedCode(raw) ?: return ScanResult.Failure("Código não reconhecido. Confirme o número.")
        return when (code.type) {
            CodeType.ORDER -> resolveOrder(code.value)
            CodeType.TRANSFER, CodeType.HELP_RETURN -> ScanResult.Found(code.value, code.type)
        }
    }

    private fun resolveOrder(code: String): ScanResult {
        val order = orders.orders.value.firstOrNull { it.code == code }
        return when {
            order == null -> ScanResult.Failure("Pedido não encontrado. Confirme o número com o técnico.")
            order.code != PICKUP_ORDER_CODE -> ScanResult.Failure("Este pedido já foi levantado.")
            else -> ScanResult.Found(order.id)
        }
    }

    private companion object {
        /** Único pedido "por levantar" até o "Novo pedido" gravar na BD. */
        const val PICKUP_ORDER_CODE = "PED-0137"
    }
}
