package ao.co.isptec.aplm.geskitinfo.ui.screens.home

import ao.co.isptec.aplm.geskitinfo.MainDispatcherRule
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.await
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.AuthResult
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile
import ao.co.isptec.aplm.geskitinfo.data.repository.AuthRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ListStatus
import ao.co.isptec.aplm.geskitinfo.data.repository.OrderRepository
import ao.co.isptec.aplm.geskitinfo.data.testOrder
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TechnicianHomeViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val now = Dates.fromPicker(1_799_366_400_000L, 12, 0)
    private val hour = 3_600_000L

    private class FakeAuth : AuthRepository {
        override val currentUser = MutableStateFlow<UserProfile?>(
            UserProfile("Luis Almeida", "luis@isptec.co.ao", "DTI", ProfileRole.TECNICO),
        )
        override val departments = emptyList<String>()
        override suspend fun login(email: String, password: String) = AuthResult.Failure("")
        override suspend fun loginWithGoogle(idToken: String, department: String?) = AuthResult.Failure("")
        override suspend fun register(name: String, email: String, department: String, password: String) =
            AuthResult.Failure("")
        override fun logout() = Unit
    }

    private class FakeOrders(list: List<Order>, status: ListStatus) : OrderRepository {
        override val orders = MutableStateFlow(list)
        override val listStatus = MutableStateFlow(status)
    }

    private fun home(list: List<Order>, status: ListStatus = ListStatus()) =
        TechnicianHomeViewModel(FakeAuth(), FakeOrders(list, status), MockRepository) { now }.state
            .await { it.firstName.isNotEmpty() }

    @Test
    fun `contadores e movimentos saem dos pedidos reais`() {
        val s = home(
            listOf(
                testOrder("1", pickedUpAt = now - hour).copy(dueDate = Dates.date(now)),
                testOrder("2", pickedUpAt = now - 48 * hour).copy(delivery = DeliveryStatus.ATRASADA),
                testOrder("3", OrderStatus.DEVOLVIDO, pickedUpAt = now - 72 * hour, returnedAt = now)
                    .copy(delivery = DeliveryStatus.ATRASADA),
            ),
        )
        assertEquals(listOf(2, 1, 1), listOf(s.pending, s.dueToday, s.overdue))
        assertEquals(listOf("PED-0003", "PED-0001", "PED-0002"), s.movements.map { it.code })
        assertEquals("12:00", s.movements[0].time)
        assertEquals(Dates.date(now - 48 * hour), s.movements[2].time)
    }

    @Test
    fun `sem pedidos mostra zeros e so carrega enquanto o servidor responde`() {
        assertTrue(home(emptyList(), ListStatus(loading = true)).loading)
        val empty = home(emptyList())
        assertFalse(empty.loading)
        assertEquals(0, empty.pending + empty.dueToday + empty.overdue + empty.movements.size)
        assertEquals("Sem ligação", home(emptyList(), ListStatus(error = "Sem ligação")).error)
    }
}
