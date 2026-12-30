package ao.co.isptec.aplm.geskitinfo.ui.screens.transfer

import androidx.lifecycle.ViewModel
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.EquipmentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Equipamento que um Ajudador está a devolver ao solicitante. */
data class HelpReturn(
    val code: String,
    val orderCode: String,
    val helperName: String,
    val equipment: List<Equipment>,
)

data class ReceiveFromHelperUiState(
    val loading: Boolean = true,
    /** null depois de carregar: o código não corresponde a nenhuma ajuda. */
    val helpReturn: HelpReturn? = null,
    val confirmed: Boolean = false,
)

class ReceiveFromHelperViewModel : ViewModel() {

    private val _state = MutableStateFlow(ReceiveFromHelperUiState())
    val state: StateFlow<ReceiveFromHelperUiState> = _state.asStateFlow()

    fun load(code: String) {
        if (!_state.value.loading) return
        _state.value = ReceiveFromHelperUiState(loading = false, helpReturn = sample.takeIf { it.code == code })
    }

    /** Só muda o ecrã. O evento no histórico (RA1.5) entra com a gravação da ajuda no Room. */
    fun confirm() = _state.update { it.copy(confirmed = it.helpReturn != null) }

    /** Dados de exemplo, até a ajuda ser procurada no Room. */
    private val sample = HelpReturn(
        code = "AJU-0137", orderCode = "PED-0137", helperName = "Carlos Quissanga",
        equipment = listOf(
            Equipment("eq-1", "EQ-0482", "Portátil Dell Latitude 5420", EquipmentType.PORTATIL),
            Equipment("eq-2", "EQ-0519", "Cabo HDMI 2 m", EquipmentType.CABO),
            Equipment("eq-3", "EQ-0604", "Adaptador USB-C multiportas", EquipmentType.ADAPTADOR),
        ),
    )
}
