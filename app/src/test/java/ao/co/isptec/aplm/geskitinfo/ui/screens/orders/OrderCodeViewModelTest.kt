package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import ao.co.isptec.aplm.geskitinfo.MainDispatcherRule
import ao.co.isptec.aplm.geskitinfo.data.FakeLoans
import ao.co.isptec.aplm.geskitinfo.data.await
import ao.co.isptec.aplm.geskitinfo.data.testOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OrderCodeViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val loans = FakeLoans(testOrder())
    private val vm by lazy { OrderCodeViewModel(loans).apply { load("7"); state.await { it.order != null } } }

    @Test
    fun `levantamento recusado mostra o motivo mesmo com a consulta periodica a correr`() {
        loans.failNext = "Está a 2,0 km do DTI."
        vm.pickupMyself()
        vm.state.await { it.actionError != null }
        Thread.sleep(300) // tempo para a consulta voltar a responder
        assertEquals("Está a 2,0 km do DTI.", vm.state.value.actionError)
        assertNotNull(vm.state.value.order)
    }

    @Test
    fun `levantar em nome do tecnico termina no comprovativo`() {
        vm.pickupMyself()
        assertTrue(vm.state.await { it.pickedUp }.pickedUp)
    }

    @Test
    fun `cancelar fica no estado`() {
        vm.cancel()
        assertTrue(vm.state.await { it.cancelled }.cancelled)
    }
}
