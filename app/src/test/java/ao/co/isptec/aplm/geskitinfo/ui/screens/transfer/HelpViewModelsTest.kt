package ao.co.isptec.aplm.geskitinfo.ui.screens.transfer

import ao.co.isptec.aplm.geskitinfo.core.CodeType
import ao.co.isptec.aplm.geskitinfo.core.parseScannedCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpViewModelsTest {
    private val requests = HelpRequestsViewModel()

    @Test
    fun `aceitar passa o pedido para a seu cargo`() {
        val first = requests.state.value.pending.first()
        requests.accept(first.id)
        assertEquals(listOf(first.id), requests.state.value.accepted.map { it.id })
        assertFalse(requests.state.value.pending.any { it.id == first.id })
    }

    @Test
    fun `recusar retira o pedido e diz de quem era`() {
        val first = requests.state.value.pending.first()
        requests.decline(first.id)
        assertFalse(requests.state.value.requests.any { it.id == first.id })
        assertEquals(first.requesterName, requests.state.value.declinedName)
    }

    @Test
    fun `so ha codigo depois de aceitar`() {
        val first = requests.state.value.pending.first()
        requests.showCode(first.id, HelpDelivery.REQUESTER)
        assertNull(requests.state.value.code)
    }

    @Test
    fun `o codigo mostrado pelo ajudador abre o receber de volta`() {
        val first = requests.state.value.pending.first()
        requests.accept(first.id)
        requests.showCode(first.id, HelpDelivery.REQUESTER)
        val label = requests.state.value.code!!.label
        assertEquals(CodeType.HELP_RETURN, parseScannedCode(label)?.type)

        val receive = ReceiveFromHelperViewModel().apply { load(label) }
        assertNotNull(receive.state.value.helpReturn)
        receive.confirm()
        assertTrue(receive.state.value.confirmed)
    }

    @Test
    fun `codigo desconhecido nao pode ser confirmado`() {
        val receive = ReceiveFromHelperViewModel().apply { load("AJU-9999") }
        receive.confirm()
        assertNull(receive.state.value.helpReturn)
        assertFalse(receive.state.value.confirmed)
    }
}
