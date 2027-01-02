package ao.co.isptec.aplm.geskitinfo.ui.screens.problems

import ao.co.isptec.aplm.geskitinfo.core.OperationException
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType
import ao.co.isptec.aplm.geskitinfo.data.repository.LoanRepository
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

data class ProblemUiState(val sending: Boolean = false, val sent: Boolean = false, val error: String? = null)

/**
 * Envio de problemas (RF3.7, RF3.13), comum ao levantamento, à devolução e ao detalhe do pedido.
 * [onChange] recebe o pedido actualizado quando o servidor aceita o relato, e null nos outros casos.
 */
class ProblemReporter(
    private val loans: LoanRepository,
    private val scope: CoroutineScope,
    private val onChange: (state: ProblemUiState, updated: Order?) -> Unit,
) {
    private data class Report(
        val orderId: String, val equipmentCode: String, val type: ProblemType, val description: String,
        /** Nasce com o relato: se a resposta se perder, repetir o envio não o grava duas vezes. */
        val operationId: String = UUID.randomUUID().toString(),
    )

    private var unsent: Report? = null
    private var sending = false

    fun report(orderId: String, equipment: Equipment, type: ProblemType, description: String) {
        if (!sending) send(Report(orderId, equipment.code, type, description))
    }

    fun retry() {
        if (!sending) unsent?.let { send(it) }
    }

    private fun send(report: Report) {
        unsent = report
        sending = true
        onChange(ProblemUiState(sending = true), null)
        scope.launch {
            try {
                val updated = loans.reportProblem(
                    report.orderId, report.equipmentCode, report.type, report.description, report.operationId,
                )
                unsent = null
                sending = false
                onChange(ProblemUiState(sent = true), updated)
            } catch (e: OperationException) {
                sending = false
                onChange(ProblemUiState(error = e.message), null)
            }
        }
    }
}
