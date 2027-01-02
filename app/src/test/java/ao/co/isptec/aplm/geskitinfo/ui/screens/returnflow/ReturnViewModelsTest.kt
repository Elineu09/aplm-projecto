package ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow

import ao.co.isptec.aplm.geskitinfo.MainDispatcherRule
import ao.co.isptec.aplm.geskitinfo.data.CABLE
import ao.co.isptec.aplm.geskitinfo.data.FakeLoans
import ao.co.isptec.aplm.geskitinfo.data.LAPTOP
import ao.co.isptec.aplm.geskitinfo.data.await
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType
import ao.co.isptec.aplm.geskitinfo.data.testOrder
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.ScanResult
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ReturnViewModelsTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private fun check(loans: FakeLoans) = CheckReturnViewModel(loans).apply {
        load("7")
        state.await { !it.loading }
    }

    @Test
    fun `nada vem conferido e so com tudo conferido se regista`() {
        val loans = FakeLoans(testOrder(pickedUpAt = 1))
        val vm = check(loans)
        assertEquals(2, vm.state.value.uncheckedCount)
        vm.toggleChecked(LAPTOP.id)
        vm.register { }
        assertFalse(vm.state.value.canRegister)
        assertTrue(loans.calls.isEmpty())

        vm.toggleChecked(CABLE.id)
        val done = CountDownLatch(1)
        vm.register { done.countDown() }
        assertTrue(done.await(5, TimeUnit.SECONDS))
        assertEquals(listOf("return 7"), loans.calls)
    }

    @Test
    fun `recepcao recusada mostra o erro e mantem o que foi conferido`() {
        val loans = FakeLoans(testOrder(pickedUpAt = 1))
        val vm = check(loans)
        listOf(LAPTOP, CABLE).forEach { vm.toggleChecked(it.id) }
        loans.failNext = "Sem ligação"
        vm.register { }
        assertEquals("Sem ligação", vm.state.await { it.registerError != null }.registerError)
        assertTrue(vm.state.value.canRegister)
    }

    @Test
    fun `por levantar ou ja devolvido nao se recebe`() {
        listOf(testOrder(), testOrder(status = OrderStatus.DEVOLVIDO, pickedUpAt = 1, returnedAt = 2)).forEach {
            val vm = check(FakeLoans(it))
            listOf(LAPTOP, CABLE).forEach { eq -> vm.toggleChecked(eq.id) }
            assertFalse(vm.state.value.canRegister)
        }
    }

    @Test
    fun `problema fica no pedido e nao impede a recepcao`() {
        val vm = check(FakeLoans(testOrder(pickedUpAt = 1)))
        vm.reportProblem(LAPTOP, ProblemType.BATERIA, "Dura 10 minutos")
        val s = vm.state.await { it.problem.sent }
        assertEquals("Dura 10 minutos", s.order?.problemsOf(LAPTOP)?.single()?.description)
        listOf(LAPTOP, CABLE).forEach { vm.toggleChecked(it.id) }
        assertTrue(vm.state.value.canRegister)
    }

    @Test
    fun `o solicitante ve a confirmacao quando o tecnico regista`() {
        val loans = FakeLoans(testOrder(pickedUpAt = 1))
        val vm = ReturnCodeViewModel(loans).apply { load("7") }
        assertFalse(vm.state.await { !it.loading }.confirmed)
        runBlocking { loans.registerReturn("7") }
        assertTrue(vm.state.await { it.confirmed }.confirmed)
    }

    @Test
    fun `receber so abre pedidos por devolver`() {
        val vm = ScanReturnViewModel(
            FakeLoans(
                testOrder("1", pickedUpAt = 1), testOrder("2"), testOrder("3", cancelledAt = 1),
                testOrder("4", OrderStatus.DEVOLVIDO, pickedUpAt = 1, returnedAt = 2),
                testOrder("5", OrderStatus.REPASSADO, pickedUpAt = 1),
            ),
        )
        fun resolve(raw: String) = runBlocking { vm.resolve(raw) }
        assertEquals(ScanResult.Found("1"), resolve("PED-0001"))
        listOf("PED-0002", "PED-0003", "PED-0004", "PED-0005", "PED-9999", "EQ-0482", "REP-0001")
            .forEach { assertTrue(it, resolve(it) is ScanResult.Failure) }
    }
}
