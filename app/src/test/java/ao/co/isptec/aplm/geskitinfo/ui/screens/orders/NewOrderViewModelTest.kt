package ao.co.isptec.aplm.geskitinfo.ui.screens.orders

import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemReport
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType
import ao.co.isptec.aplm.geskitinfo.data.repository.OrderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewOrderViewModelTest {
    private object NoOrders : OrderRepository {
        override val orders: StateFlow<List<Order>> = MutableStateFlow(emptyList())
    }

    private val today = 1_799_366_400_000L
    private var now = Dates.fromPicker(today, 10, 0)
    private val vm = NewOrderViewModel(NoOrders, now = { now })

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
    fun `problema guarda tipo e descricao`() {
        vm.reportProblem("eq-1", ProblemType.BATERIA, "Dura 10 minutos")
        assertEquals(listOf(ProblemReport("eq-1", ProblemType.BATERIA, "Dura 10 minutos")), vm.state.value.problems)
    }
}
