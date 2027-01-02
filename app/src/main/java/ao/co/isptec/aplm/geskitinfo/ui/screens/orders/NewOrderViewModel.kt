package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.core.OperationException
import ao.co.isptec.aplm.geskitinfo.core.isInstitutionalEmail
import ao.co.isptec.aplm.geskitinfo.core.parseEquipmentCode
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.repository.LoanRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NewOrderUiState(
    /** Pedido já registado que está a ser alterado (RF3.5); null num pedido novo. */
    val editing: Order? = null,
    val loading: Boolean = false,
    val loadError: String? = null,
    val requesterEmail: String = "",
    @param:StringRes val requesterError: Int? = null,
    val items: List<Equipment> = emptyList(),
    val careNote: String = "",
    val showManual: Boolean = false,
    val digits: String = "",
    /** À espera do servidor para identificar um equipamento. */
    val searching: Boolean = false,
    /** À espera do servidor para registar, alterar ou cancelar o pedido. */
    val sending: Boolean = false,
    val notice: String? = null,
    /** Dia de devolução (meia-noite UTC, como no DatePicker). */
    val dueDay: Long? = null,
    val dueHour: Int = 16,
    val dueMinute: Int = 0,
    @param:StringRes val dueError: Int? = null,
    /** Preenchido quando o servidor aceita o pedido: o ecrã navega para o código. */
    val savedOrderId: String? = null,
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

    /** Abre um pedido ainda por levantar para o alterar. */
    fun edit(orderId: String) {
        val s = _state.value
        if (s.loading || s.editing?.id == orderId) return
        viewModelScope.launch {
            _state.value = NewOrderUiState(loading = true)
            _state.value = try {
                loans.findById(orderId).toForm()
            } catch (e: OperationException) {
                NewOrderUiState(loadError = e.message)
            }
        }
    }

    private fun Order.toForm(): NewOrderUiState {
        val due = Calendar.getInstance().apply { timeInMillis = dueAt }
        return NewOrderUiState(
            editing = this, items = equipment, careNote = careNote.orEmpty(),
            dueDay = Dates.toPicker(dueAt),
            dueHour = due.get(Calendar.HOUR_OF_DAY), dueMinute = due.get(Calendar.MINUTE),
        )
    }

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
            // Num pedido já registado o solicitante não muda
            val requesterOk = s.editing != null || s.requesterEmail.isInstitutionalEmail()
            s.withDueError().copy(requesterError = if (requesterOk) null else R.string.requester_error)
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

    fun addManual() = add("EQ-${_state.value.digits}")

    /** Texto de um QR lido pela câmara. */
    fun onScanned(raw: String) {
        val code = parseEquipmentCode(raw)
        if (code == null) _state.update { it.copy(notice = "Este código não é de um equipamento.") } else add(code)
    }

    private fun add(code: String) {
        val s = _state.value
        if (s.searching || s.sending) return
        if (s.items.any { it.code == code }) {
            _state.update { it.copy(notice = "$code já está neste pedido.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(searching = true, notice = null) }
            try {
                val found = loans.findEquipment(code)
                // Retirado da lista e lido outra vez: continua reservado, mas por este mesmo pedido
                val reservedHere = s.editing?.equipment.orEmpty().any { it.code == code }
                _state.update {
                    if (found.available || reservedHere) {
                        it.copy(searching = false, items = it.items + found.equipment, digits = "", showManual = false)
                    } else {
                        it.copy(searching = false, notice = "$code já está emprestado ou reservado.")
                    }
                }
            } catch (e: OperationException) {
                _state.update { it.copy(searching = false, notice = e.message) }
            }
        }
    }

    /** Regista o pedido ou, se já existir, grava as alterações. O resultado chega pelo estado. */
    fun submit() {
        if (!validate()) return
        val s = _state.value
        val dueAt = s.dueAt ?: return
        if (s.items.isEmpty()) return
        val codes = s.items.map { it.code }
        send {
            val order = if (s.editing == null) loans.createOrder(s.requesterEmail, codes, dueAt, s.careNote)
            else loans.updateOrder(s.editing.id, codes, dueAt, s.careNote)
            _state.update { it.copy(savedOrderId = order.id) }
        }
    }

    /** Um pedido ainda não registado só existe neste ecrã; um já registado tem de ser cancelado no servidor. */
    fun cancel(onDone: () -> Unit) {
        val order = _state.value.editing
        if (order == null) onDone() else send {
            loans.cancel(order.id)
            onDone()
        }
    }

    private fun send(call: suspend () -> Unit) {
        if (_state.value.sending) return
        viewModelScope.launch {
            _state.update { it.copy(sending = true, notice = null) }
            try {
                call()
            } catch (e: OperationException) {
                _state.update { it.copy(notice = e.message) }
            }
            _state.update { it.copy(sending = false) }
        }
    }

    fun onNavigated() = _state.update { it.copy(savedOrderId = null) }
}
