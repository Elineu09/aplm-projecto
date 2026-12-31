package ao.co.isptec.aplm.geskitinfo.ui.screens.pickup

import ao.co.isptec.aplm.geskitinfo.core.CodeType
import ao.co.isptec.aplm.geskitinfo.data.FakeLoans
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanPickupViewModelTest {
    private fun order(code: String, pickedUpAt: Long? = null, cancelledAt: Long? = null) = Order(
        id = "id-$code", code = code, status = OrderStatus.PENDENTE, delivery = DeliveryStatus.NORMAL,
        requesterName = "Ana Mbala", equipment = emptyList(),
        registeredDate = "03/12/2026", dueDate = "10/12/2026",
        pickedUpAt = pickedUpAt, cancelledAt = cancelledAt,
    )

    private val vm = ScanPickupViewModel(
        FakeLoans(order("PED-0137"), order("PED-0001", pickedUpAt = 1), order("PED-0002", cancelledAt = 1)),
    )

    private fun resolve(raw: String) = runBlocking { vm.resolve(raw) }

    @Test
    fun `repasse e devolucao do ajudador seguem com o proprio codigo`() {
        assertEquals(ScanResult.Found("REP-0009", CodeType.TRANSFER), resolve("REP-0009"))
        assertEquals(ScanResult.Found("AJU-0009", CodeType.HELP_RETURN), resolve("AJU-0009"))
    }

    @Test
    fun `o tipo vem do codigo lido e nao do botao escolhido`() {
        vm.selectType(CodeType.ORDER)
        assertEquals(ScanResult.Found("REP-0009", CodeType.TRANSFER), resolve("REP-0009"))
    }

    @Test
    fun `pedido por levantar abre pelo id`() {
        assertEquals(ScanResult.Found("id-PED-0137", CodeType.ORDER), resolve("PED-0137"))
    }

    @Test
    fun `pedido levantado, cancelado, desconhecido ou codigo estranho dao erro`() {
        listOf("PED-0001", "PED-0002", "PED-9999", "XYZ-0137").forEach { assertTrue(it, resolve(it) is ScanResult.Failure) }
    }
}
