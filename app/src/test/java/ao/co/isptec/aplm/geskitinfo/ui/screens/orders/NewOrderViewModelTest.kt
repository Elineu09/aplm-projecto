package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import ao.co.isptec.aplm.geskitinfo.MainDispatcherRule
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.FakeLoans
import ao.co.isptec.aplm.geskitinfo.data.CABLE
import ao.co.isptec.aplm.geskitinfo.data.LAPTOP
import ao.co.isptec.aplm.geskitinfo.data.await
import ao.co.isptec.aplm.geskitinfo.data.model.AvailableEquipment
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.EquipmentType
import ao.co.isptec.aplm.geskitinfo.data.testOrder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NewOrderViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val today = 1_799_366_400_000L
    private var now = Dates.fromPicker(today, 10, 0)
    private val vm = NewOrderViewModel(FakeLoans(), now = { now }).apply { onRequesterEmail("ana@isptec.co.ao") }

    @Test
    fun `sem data nao regista e assinala o campo`() {
        assertNull(vm.state.value.dueError)
        assertFalse(vm.validate())
        assertEquals(R.string.due_error_missing, vm.state.value.dueError)
    }

    @Test
    fun `data futura e aceite com a hora por omissao`() {
        vm.onDueDay(today)
        assertTrue(vm.validate())
        assertEquals(Dates.fromPicker(today, 16, 0), vm.state.value.dueAt)
    }

    @Test
    fun `hora de hoje ja passada e recusada e depois corrigida`() {
        vm.onDueTime(9, 0)
        assertNull("escolher a hora primeiro não é erro", vm.state.value.dueError)
        vm.onDueDay(today)
        assertEquals(R.string.due_error_past, vm.state.value.dueError)
        assertFalse(vm.validate())
        vm.onDueTime(11, 0)
        assertTrue(vm.validate())
    }

    @Test
    fun `volta a validar ao registar`() {
        vm.onDueDay(today)
        now = Dates.fromPicker(today, 17, 0)
        assertFalse(vm.validate())
    }

    @Test
    fun `solicitante sem email institucional e assinalado`() {
        vm.onDueDay(today)
        vm.onRequesterEmail("ana@gmail.com")
        vm.submit()
        assertEquals(R.string.requester_error, vm.state.value.requesterError)
        vm.onRequesterEmail("ana@isptec.co.ao")
        assertNull(vm.state.value.requesterError)
    }

    private fun editing(loans: FakeLoans) = NewOrderViewModel(loans, now = { now }).apply {
        edit("7")
        state.await { it.editing != null }
    }

    @Test
    fun `alterar abre o pedido e grava no mesmo pedido`() {
        val due = Dates.fromPicker(today, 18, 30)
        val loans = FakeLoans(testOrder(dueAt = due))
        val vm = editing(loans)
        assertEquals(due, vm.state.value.dueAt)
        vm.remove(CABLE)
        vm.submit()
        assertEquals("7", vm.state.await { it.savedOrderId != null }.savedOrderId)
        assertEquals(listOf("update 7 [EQ-0482]"), loans.calls)
    }

    @Test
    fun `equipamento retirado do proprio pedido pode voltar, o de outro nao`() {
        val loans = FakeLoans(testOrder(dueAt = Dates.fromPicker(today, 18, 0)))
        val other = Equipment("3", "EQ-0604", "Adaptador", EquipmentType.ADAPTADOR)
        loans.equipment += listOf(AvailableEquipment(CABLE, available = false), AvailableEquipment(other, available = false))
        val vm = editing(loans)
        vm.remove(CABLE)
        vm.onScanned("EQ-0519")
        vm.state.await { it.items.size == 2 }
        vm.onScanned("EQ-0604")
        vm.state.await { it.notice != null }
        assertEquals(listOf(LAPTOP, CABLE), vm.state.value.items)
    }

    @Test
    fun `cancelar um pedido registado cancela no servidor`() {
        val loans = FakeLoans(testOrder(dueAt = 1))
        val done = CountDownLatch(1)
        editing(loans).cancel { done.countDown() }
        assertTrue(done.await(5, TimeUnit.SECONDS))
        assertEquals(listOf("cancel 7"), loans.calls)
    }

    @Test
    fun `qr de um pedido nao entra na lista`() {
        vm.onScanned("PED-0137")
        assertNotNull(vm.state.value.notice)
        assertTrue(vm.state.value.items.isEmpty())
    }
}
