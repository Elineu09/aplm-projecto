package ao.co.isptec.aplm.geskitinfo.ui.screens.pickup

import ao.co.isptec.aplm.geskitinfo.core.CodeType
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.repository.OrderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanPickupViewModelTest {
    private class FakeOrders(vararg codes: String) : OrderRepository {
        override val orders: StateFlow<List<Order>> = MutableStateFlow(
            codes.map { code ->
                Order(
                    id = "id-$code", code = code, status = OrderStatus.PENDENTE, delivery = DeliveryStatus.NORMAL,
                    requesterName = "Ana Mbala", equipment = emptyList(),
                    registeredDate = "03/12/2026", dueDate = "10/12/2026",
                )
            },
        )
    }

    private val vm = ScanPickupViewModel(FakeOrders("PED-0137", "PED-0001"))

    @Test
    fun `repasse e devolucao do ajudador seguem com o proprio codigo`() {
        assertEquals(ScanResult.Found("REP-0009", CodeType.TRANSFER), vm.resolve("REP-0009"))
        assertEquals(ScanResult.Found("AJU-0009", CodeType.HELP_RETURN), vm.resolve("AJU-0009"))
    }

    @Test
    fun `o tipo vem do codigo lido e nao do botao escolhido`() {
        vm.selectType(CodeType.ORDER)
        assertEquals(ScanResult.Found("REP-0009", CodeType.TRANSFER), vm.resolve("REP-0009"))
    }

    @Test
    fun `pedido por levantar abre pelo id`() {
        assertEquals(ScanResult.Found("id-PED-0137", CodeType.ORDER), vm.resolve("PED-0137"))
    }

    @Test
    fun `pedido levantado, desconhecido ou codigo estranho dao erro`() {
        listOf("PED-0001", "PED-9999", "XYZ-0137").forEach { assertTrue(it, vm.resolve(it) is ScanResult.Failure) }
    }
}
