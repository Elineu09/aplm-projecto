package ao.co.isptec.aplm.geskitinfo.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class OrderRulesTest {
    private val day = 24L * 60 * 60 * 1000
    private val due = 100 * day

    @Test
    fun `por devolver conta a hora actual`() {
        assertEquals(DeliveryStatus.NORMAL, deliveryStatus(due, returnedAt = null, now = due))
        assertEquals(DeliveryStatus.ATRASADA, deliveryStatus(due, returnedAt = null, now = due + 1))
    }

    @Test
    fun `devolvido conta a hora da recepcao`() {
        val muchLater = due + 30 * day
        assertEquals(DeliveryStatus.NORMAL, deliveryStatus(due, returnedAt = due - 1, now = muchLater))
        assertEquals(DeliveryStatus.ATRASADA, deliveryStatus(due, returnedAt = due + 1, now = muchLater))
    }

    @Test
    fun `dias de atraso`() {
        assertEquals(0, overdueDays(due, returnedAt = null, now = due))
        assertEquals(1, overdueDays(due, returnedAt = null, now = due + 1))
        assertEquals(3, overdueDays(due, returnedAt = null, now = due + 3 * day))
        assertEquals(2, overdueDays(due, returnedAt = due + 2 * day, now = due + 30 * day))
    }
}
