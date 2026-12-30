package ao.co.isptec.aplm.geskitinfo.ui.screens.transfer

import androidx.lifecycle.ViewModel
import ao.co.isptec.aplm.geskitinfo.core.CodeType
import ao.co.isptec.aplm.geskitinfo.core.codeForOrder
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.EquipmentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Pedido de ajuda visto por quem o recebe. */
data class HelpRequest(
    val id: String,
    val requesterName: String,
    val requesterDepartment: String,
    val orderCode: String,
    val dueLabel: String,
    val equipment: List<Equipment>,
    val accepted: Boolean = false,
)

/** O Ajudador só pode entregar ao DTI ou devolver ao solicitante (RN26). */
enum class HelpDelivery { DTI, REQUESTER }

/** Código que o Ajudador mostra a quem recebe o equipamento. */
data class HelpCode(val request: HelpRequest, val delivery: HelpDelivery) {
    /** Número a escrever à mão: o do pedido para o técnico, o de ajuda para o solicitante. */
    val label: String
        get() = when (delivery) {
            HelpDelivery.DTI -> request.orderCode
            HelpDelivery.REQUESTER -> codeForOrder(CodeType.HELP_RETURN, request.orderCode)
        }
}

data class HelpRequestsUiState(
    val loading: Boolean = false,
    val failed: Boolean = false,
    val requests: List<HelpRequest> = emptyList(),
    val code: HelpCode? = null,
    /** Nome de quem acabou de ser recusado, para o aviso no topo. */
    val declinedName: String? = null,
) {
    val pending: List<HelpRequest> get() = requests.filterNot { it.accepted }
    val accepted: List<HelpRequest> get() = requests.filter { it.accepted }
}

class HelpRequestsViewModel : ViewModel() {

    private val _state = MutableStateFlow(HelpRequestsUiState())
    val state: StateFlow<HelpRequestsUiState> = _state.asStateFlow()

    init { load() }

    fun load() = _state.update { it.copy(loading = false, failed = false, requests = sampleRequests()) }

    fun accept(id: String) = _state.update { s ->
        s.copy(requests = s.requests.map { if (it.id == id) it.copy(accepted = true) else it }, declinedName = null)
    }

    fun decline(id: String) = _state.update { s ->
        s.copy(
            requests = s.requests.filterNot { it.id == id },
            declinedName = s.requests.firstOrNull { it.id == id }?.requesterName,
        )
    }

    fun showCode(id: String, delivery: HelpDelivery) = _state.update { s ->
        s.copy(code = s.accepted.firstOrNull { it.id == id }?.let { HelpCode(it, delivery) })
    }

    fun closeCode() = _state.update { it.copy(code = null) }

    /** Dados de exemplo. Passam a vir do repositório de ajuda quando este gravar no Room. */
    private fun sampleRequests() = listOf(
        HelpRequest(
            id = "help-1", requesterName = "Ana Mbala",
            requesterDepartment = "Departamento de Engenharia e Tecnologia",
            orderCode = "PED-0137", dueLabel = "08/01/2027, 16:00",
            equipment = listOf(
                Equipment("eq-1", "EQ-0482", "Portátil Dell Latitude 5420", EquipmentType.PORTATIL),
                Equipment("eq-2", "EQ-0519", "Cabo HDMI 2 m", EquipmentType.CABO),
                Equipment("eq-3", "EQ-0604", "Adaptador USB-C multiportas", EquipmentType.ADAPTADOR),
            ),
        ),
        HelpRequest(
            id = "help-2", requesterName = "João Neto",
            requesterDepartment = "Departamento de Geociências",
            orderCode = "PED-0142", dueLabel = "11/01/2027, 12:00",
            equipment = listOf(Equipment("eq-4", "EQ-0311", "Projector Epson EB-X51", EquipmentType.PROJECTOR)),
        ),
    )
}
