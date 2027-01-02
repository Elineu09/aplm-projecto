package ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow

import androidx.lifecycle.ViewModel
import ao.co.isptec.aplm.geskitinfo.core.CodeType
import ao.co.isptec.aplm.geskitinfo.core.OperationException
import ao.co.isptec.aplm.geskitinfo.core.parseScannedCode
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.repository.LoanRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.ScanResult

class ScanReturnViewModel(private val loans: LoanRepository = ServiceLocator.loans) : ViewModel() {

    suspend fun resolve(raw: String): ScanResult {
        val code = parseScannedCode(raw)?.takeIf { it.type == CodeType.ORDER }
            ?: return ScanResult.Failure("Este código não é de um pedido.")
        return try {
            val order = loans.findByCode(code.value)
            when {
                order.cancelledAt != null -> ScanResult.Failure("Este pedido foi cancelado.")
                order.pickedUpAt == null -> ScanResult.Failure("Este pedido ainda não foi levantado.")
                order.status == OrderStatus.REPASSADO ->
                    ScanResult.Failure("Este pedido foi repassado. Leia o código do novo solicitante.")
                order.status != OrderStatus.PENDENTE -> ScanResult.Failure("Este pedido já foi devolvido.")
                else -> ScanResult.Found(order.id)
            }
        } catch (e: OperationException) {
            ScanResult.Failure(e.message)
        }
    }
}
