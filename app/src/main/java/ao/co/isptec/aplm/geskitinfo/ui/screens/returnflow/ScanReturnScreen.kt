package ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow

import androidx.compose.runtime.Composable
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.repository.OrderRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.*

/* ------------------------------------------------------------------------------------------
 * E16: Receber equipamento, ler código (técnico), rota scan_return.
 * Reutiliza o CodeScanScreen do E09 com textos e validação próprios da devolução.
 * ---------------------------------------------------------------------------------------- */

@Composable
fun ScanReturnScreen(
    onBack: () -> Unit,
    onFound: (orderId: String) -> Unit,
    orders: OrderRepository = ServiceLocator.orders,
) {
    CodeScanScreen(
        title = "Receber equipamento",
        hint = "Aponte ao QR do solicitante",
        openingText = "A abrir pedido…",
        prefix = "PED-",
        placeholder = "0137",
        submitLabel = "Abrir devolução",
        simulatedDigits = "0137",
        resolve = { digits ->
            val order = orders.orders.value.firstOrNull { it.code == "PED-$digits" }
            when {
                order == null ->
                    ScanResult.Failure("Pedido não encontrado. Confirme o número com o solicitante.")
                order.status == OrderStatus.REPASSADO ->
                    ScanResult.Failure("Este pedido foi repassado. Leia o código do novo solicitante.")
                order.status != OrderStatus.PENDENTE ->
                    ScanResult.Failure("Este pedido não está pendente.")
                else -> ScanResult.Found(order.id)
            }
        },
        onFound = { onFound(it.value) },
        onBack = onBack,
    )
}