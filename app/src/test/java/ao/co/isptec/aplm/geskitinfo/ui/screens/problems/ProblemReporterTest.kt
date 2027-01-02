package ao.co.isptec.aplm.geskitinfo.ui.screens.problems

import ao.co.isptec.aplm.geskitinfo.data.FakeLoans
import ao.co.isptec.aplm.geskitinfo.data.LAPTOP
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType
import ao.co.isptec.aplm.geskitinfo.data.testOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProblemReporterTest {
    private val loans = FakeLoans(testOrder())
    private var state = ProblemUiState()
    private val reporter = ProblemReporter(loans, CoroutineScope(Dispatchers.Unconfined)) { s, _ -> state = s }

    @Test
    fun `repetir depois de uma falha usa o mesmo identificador`() {
        loans.failNext = "Sem ligação"
        reporter.report("7", LAPTOP, ProblemType.BATERIA, "")
        assertEquals("Sem ligação", state.error)
        reporter.retry()
        assertTrue(state.sent)
        assertEquals(2, loans.operationIds.size)
        assertEquals(loans.operationIds[0], loans.operationIds[1])

        reporter.retry() // já enviado: não repete
        assertEquals(2, loans.operationIds.size)
    }

    @Test
    fun `cada relato tem o seu identificador`() {
        repeat(2) { reporter.report("7", LAPTOP, ProblemType.OUTRO, "") }
        assertNotEquals(loans.operationIds[0], loans.operationIds[1])
    }
}
