package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.core.OperationException
import ao.co.isptec.aplm.geskitinfo.data.FakeLoans
import ao.co.isptec.aplm.geskitinfo.data.model.DtiArea
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile
import ao.co.isptec.aplm.geskitinfo.data.testOrder
import ao.co.isptec.aplm.geskitinfo.location.DevicePosition
import ao.co.isptec.aplm.geskitinfo.location.DtiPresence
import ao.co.isptec.aplm.geskitinfo.location.PositionResult
import ao.co.isptec.aplm.geskitinfo.location.PresenceException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardedLoanRepositoryTest {
    private val server = FakeLoans(testOrder(pickedUpAt = 1))

    private fun loans(role: ProfileRole?, atDti: Boolean) = GuardedLoanRepository(
        server,
        DtiPresence(
            { DtiArea(0.0, 0.0, radiusMeters = 50.0) },
            { PositionResult.Found(DevicePosition(if (atDti) 0.0 else 1.0, 0.0)) },
        ),
        MutableStateFlow(role?.let { UserProfile("Rui", "rui@isptec.co.ao", "Reitoria", it) }),
    )

    @Test
    fun `registar, levantar e receber exigem estar no DTI`() {
        val away = loans(ProfileRole.TECNICO, atDti = false)
        assertThrows(PresenceException::class.java) { runBlocking { away.createOrder("a@isptec.co.ao", listOf("EQ-0482"), 1, null) } }
        assertThrows(PresenceException::class.java) { runBlocking { away.pickup("7") } }
        assertThrows(PresenceException::class.java) { runBlocking { away.registerReturn("7") } }
        assertTrue("nada chega ao servidor", server.calls.isEmpty())
    }

    @Test
    fun `no DTI o tecnico pode fazer as tres operacoes`() = runBlocking {
        val here = loans(ProfileRole.TECNICO, atDti = true)
        here.createOrder("a@isptec.co.ao", listOf("EQ-0482"), 1, null)
        here.pickup("7")
        here.registerReturn("7")
        assertEquals(listOf("create [EQ-0482]", "pickup 7", "return 7"), server.calls)
    }

    @Test
    fun `solicitante e quem nao tem sessao nao registam, alteram nem recebem`() {
        listOf(ProfileRole.SOLICITANTE, null).forEach { role ->
            val denied = loans(role, atDti = true)
            assertThrows(OperationException::class.java) { runBlocking { denied.createOrder("a@isptec.co.ao", listOf("EQ-0482"), 1, null) } }
            assertThrows(OperationException::class.java) { runBlocking { denied.updateOrder("7", listOf("EQ-0482"), 1, null) } }
            assertThrows(OperationException::class.java) { runBlocking { denied.registerReturn("7") } }
        }
        assertTrue(server.calls.isEmpty())
    }

    @Test
    fun `cancelar, alterar e relatar problemas nao dependem do local`() = runBlocking {
        val away = loans(ProfileRole.TECNICO, atDti = false)
        away.updateOrder("7", listOf("EQ-0482"), 1, null)
        away.reportProblem("7", "EQ-0482", ProblemType.BATERIA, "", "op")
        away.cancel("7")
        assertEquals(3, server.calls.size)
    }
}
