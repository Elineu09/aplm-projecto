package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.data.repository.*
import kotlinx.coroutines.flow.*

data class OrdersFilter(
    val query: String = "",
    val status: OrderStatus? = null,
    val sort: OrderSort = OrderSort.RECENTES,
    val delivery: DeliveryStatus? = null,
) {
    val hasActiveFilters: Boolean get() = sort != OrderSort.RECENTES || delivery != null
}

data class OrdersUiState(
    val isTechnician: Boolean = false,
    val filter: OrdersFilter = OrdersFilter(),
    val total: Int = 0,
    val counts: Map<OrderStatus, Int> = emptyMap(),
    val orders: List<Order> = emptyList(),
    val showFilters: Boolean = false,
)

class OrdersViewModel(
    auth: AuthRepository = MockRepository,
    orders: OrderRepository = MockRepository,
) : ViewModel() {

    private val _filter = MutableStateFlow(OrdersFilter())
    private val _showSheet = MutableStateFlow(false)

    val state: StateFlow<OrdersUiState> = combine(_filter, _showSheet, auth.currentUser, orders.orders) { f, sheet, user, all ->
        val isTech = user?.role == ProfileRole.TECNICO
        val base = if (isTech) all else all.filter { it.requesterName == user?.name }
        val q = f.query.trim()
        val filtered = base
            .filter { f.status == null || it.status == f.status }
            .filter { f.delivery == null || it.delivery == f.delivery }
            .filter { q.isEmpty() || it.code.contains(q, true) || it.requesterName.contains(q, true) || it.equipment.any { e -> e.name.contains(q, true) } }
        val sorted = when (f.sort) {
            OrderSort.RECENTES -> filtered.sortedByDescending { it.registeredKey }
            OrderSort.ANTIGOS -> filtered.sortedBy { it.registeredKey }
            OrderSort.ENTREGA -> filtered.sortedBy { it.dueKey }
        }
        OrdersUiState(
            isTechnician = isTech, filter = f, total = base.size,
            counts = base.groupingBy { it.status }.eachCount(),
            orders = sorted, showFilters = sheet,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrdersUiState())

    fun onQuery(v: String) = _filter.update { it.copy(query = v) }
    fun onStatus(s: OrderStatus?) = _filter.update { it.copy(status = s) }
    fun openFilters() { _showSheet.value = true }
    fun closeFilters() { _showSheet.value = false }
    fun applyFilters(sort: OrderSort, delivery: DeliveryStatus?) {
        _filter.update { it.copy(sort = sort, delivery = delivery) }
        _showSheet.value = false
    }
    fun clearFilters() = _filter.update { OrdersFilter() }
}