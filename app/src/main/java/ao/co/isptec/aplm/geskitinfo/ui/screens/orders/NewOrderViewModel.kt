package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.core.isInstitutionalEmail
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemReport
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType
import ao.co.isptec.aplm.geskitinfo.data.remote.ApiException
import ao.co.isptec.aplm.geskitinfo.data.repository.LoanRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NewOrderUiState(
    val requesterEmail: String = "",
    @param:StringRes val requesterError: Int? = null,
    val items: List<Equipment> = emptyList(),
    val careNote: String = "",
    val showManual: Boolean = false,
    val digits: String = "",
    /** À espera do servidor para identificar um equipamento. */
    val searching: Boolean = false,
    /** À espera do servidor para registar o pedido. */
    val sending: Boolean = false,
    val notice: String? = null,
    /** Dia de devolução (meia-noite UTC, como no DatePicker). */
    val dueDay: Long? = null,
    val dueHour: Int = 16,
    val dueMinute: Int = 0,
    @param:StringRes val dueError: Int? = null,
    val problems: List<ProblemReport> = emptyList(),
    /** Preenchido quando o servidor aceita o pedido: o ecrã navega para o código. */
    val createdOrderId: String? = null,
) {
    /** Data/hora de devolução em milissegundos UTC (RN13). */
    val dueAt: Long? get() = dueDay?.let { Dates.fromPicker(it, dueHour, dueMinute) }
}

class NewOrderViewModel(
    private val loans: LoanRepository = ServiceLocator.loans,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _state = MutableStateFlow(NewOrderUiState())
    val state: StateFlow<NewOrderUiState> = _state.asStateFlow()

    fun onRequesterEmail(v: String) = _state.update { it.copy(requesterEmail = v, requesterError = null, notice = null) }
    fun onCareNote(v: String) = _state.update { it.copy(careNote = v.take(250)) }
    fun toggleManual() = _state.update { it.copy(showManual = !it.showManual, digits = "", notice = null) }
    fun onDigits(d: String) = _state.update { it.copy(digits = d) }
    fun remove(eq: Equipment) = _state.update { s -> s.copy(items = s.items.filterNot { it.id == eq.id }, notice = null) }

    fun onDueDay(day: Long) = _state.update { it.copy(dueDay = day).withDueError() }
    fun onDueTime(hour: Int, minute: Int) = _state.update { s ->
        // Escolher a hora antes da data não é erro: a data em falta só se assinala ao registar.
        s.copy(dueHour = hour, dueMinute = minute).let { if (it.dueDay == null) it else it.withDueError() }
    }

    /** Valida o que só se confirma ao registar. Devolve true se o pedido pode seguir. */
    fun validate(): Boolean {
        _state.update { s ->
            s.withDueError().copy(
                requesterError = if (s.requesterEmail.isInstitutionalEmail()) null else R.string.requester_error,
            )
        }
        return _state.value.dueError == null && _state.value.requesterError == null
    }

    private fun NewOrderUiState.withDueError(): NewOrderUiState {
        val due = dueAt
        return copy(
            dueError = when {
                due == null -> R.string.due_error_missing
                due <= now() -> R.string.due_error_past
                else -> null
            },
        )
    }

    /** Fica no estado do ecrã até o servidor aceitar relatos de problemas. */
    fun reportProblem(equipmentId: String, type: ProblemType, description: String) =
        _state.update { it.copy(problems = it.problems + ProblemReport(equipmentId, type, description)) }

    fun addManual() {
        val code = "EQ-${_state.value.digits}"
        if (_state.value.searching) return
        if (_state.value.items.any { it.code == code }) {
            _state.update { it.copy(notice = "$code já está neste pedido.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(searching = true, notice = null) }
            try {
                val found = loans.findEquipment(code)
                _state.update {
                    if (found.available) {
                        it.copy(searching = false, items = it.items + found.equipment, digits = "", showManual = false)
                    } else {
                        it.copy(searching = false, notice = "$code já está emprestado ou reservado.")
                    }
                }
            } catch (e: ApiException) {
                _state.update { it.copy(searching = false, notice = e.message) }
            }
        }
    }

    /** Devolve false se faltar algum dado; o resultado do servidor chega pelo estado. */
    fun submit(): Boolean {
        if (!validate()) return false
        val s = _state.value
        val dueAt = s.dueAt ?: return false
        if (s.sending || s.items.isEmpty()) return true
        viewModelScope.launch {
            _state.update { it.copy(sending = true, notice = null) }
            try {
                val order = loans.createOrder(s.requesterEmail, s.items.map { it.code }, dueAt, s.careNote)
                _state.update { it.copy(sending = false, createdOrderId = order.id) }
            } catch (e: ApiException) {
                _state.update { it.copy(sending = false, notice = e.message) }
            }
        }
        return true
    }

    fun onNavigated() = _state.update { it.copy(createdOrderId = null) }
}
