package ao.co.isptec.aplm.geskitinfo.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.data.repository.*
import kotlinx.coroutines.flow.*

data class HomeUiState(
    val firstName: String = "",
    val department: String = "",
    val connection: ConnectionMode = ConnectionMode.ONLINE,
    val unread: Int = 0,
    val pending: List<Order> = emptyList(),
    val recent: List<Order> = emptyList(),
) {
    /** Pedido em destaque no cartão preto: o pendente mais recente. */
    val hero: Order? get() = pending.firstOrNull()
}

class HomeViewModel(
    auth: AuthRepository = ServiceLocator.auth,
    private val orders: OrderRepository = ServiceLocator.orders,
    status: AppStatusRepository = ServiceLocator.status,
) : ViewModel() {

    /** O técnico pode ter registado uma devolução entretanto: actualiza sempre que o ecrã reaparece. */
    fun refresh() = orders.refresh()

    val state: StateFlow<HomeUiState> = combine(
        auth.currentUser, status.connection, status.unreadNotifications, orders.orders
    ) { user, conn, unread, all ->
        val mine = all.filter { it.requesterId == user?.id }.sortedByDescending { it.registeredKey }
        HomeUiState(
            firstName = user?.firstName.orEmpty(),
            department = user?.department.orEmpty(),
            connection = conn,
            unread = unread,
            pending = mine.filter { it.status == OrderStatus.PENDENTE },
            recent = mine.take(2),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}