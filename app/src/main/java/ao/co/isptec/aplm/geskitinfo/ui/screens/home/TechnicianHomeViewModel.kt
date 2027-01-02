package ao.co.isptec.aplm.geskitinfo.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.model.ConnectionMode
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.repository.AppStatusRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.AuthRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.OrderRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

private const val MAX_MOVEMENTS = 3

/** Último movimento de um pedido. [time] é a hora, se foi hoje, ou a data. */
data class MovementRow(
    val orderId: String, val code: String, val status: OrderStatus, val requesterName: String, val time: String,
)

data class TechnicianHomeUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val firstName: String = "",
    val connection: ConnectionMode = ConnectionMode.ONLINE,
    val unread: Int = 0,
    val today: String = "",
    val pending: Int = 0,
    val dueToday: Int = 0,
    val overdue: Int = 0,
    val movements: List<MovementRow> = emptyList(),
) {
    val isOffline: Boolean get() = connection != ConnectionMode.ONLINE
}

class TechnicianHomeViewModel(
    auth: AuthRepository = ServiceLocator.auth,
    private val orders: OrderRepository = ServiceLocator.orders,
    status: AppStatusRepository = ServiceLocator.status,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    val state: StateFlow<TechnicianHomeUiState> = combine(
        auth.currentUser, status.connection, status.unreadNotifications, orders.orders, orders.listStatus,
    ) { user, connection, unread, all, list ->
        val today = Dates.date(now())
        val pending = all.filter { it.status == OrderStatus.PENDENTE }
        TechnicianHomeUiState(
            loading = list.loading && all.isEmpty(), // ao actualizar, mantém os números que já tem
            error = list.error,
            firstName = user?.firstName.orEmpty(),
            connection = connection,
            unread = unread,
            today = today,
            pending = pending.size,
            dueToday = pending.count { it.dueDate == today },
            overdue = pending.count { it.delivery == DeliveryStatus.ATRASADA },
            movements = all.sortedByDescending { it.lastMovementAt }.take(MAX_MOVEMENTS).map { it.toMovement(today) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TechnicianHomeUiState())

    /** O levantamento e a devolução acontecem noutros telemóveis: actualiza sempre que o ecrã reaparece. */
    fun refresh() = orders.refresh()

    private val Order.lastMovementAt: Long get() = returnedAt ?: pickedUpAt ?: registeredAt

    private fun Order.toMovement(today: String): MovementRow {
        val date = Dates.date(lastMovementAt)
        return MovementRow(id, code, status, requesterName, if (date == today) Dates.time(lastMovementAt) else date)
    }
}
