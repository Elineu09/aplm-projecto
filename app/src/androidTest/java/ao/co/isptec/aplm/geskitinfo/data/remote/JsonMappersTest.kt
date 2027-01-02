package ao.co.isptec.aplm.geskitinfo.data.remote

import androidx.test.ext.junit.runners.AndroidJUnit4
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.OrderEventType
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Instrumentado porque o org.json só existe a sério no Android. */
@RunWith(AndroidJUnit4::class)
class JsonMappersTest {
    private val day = 24L * 60 * 60 * 1000

    private fun order(status: String?, pickedUpAt: Long?, returnedAt: Long?) = JSONObject(
        """{"id":8,"code":"PED-0008","status":${status?.let { "\"$it\"" }},"requesterId":6,"requesterName":"Ana Mbala",
        "requesterDepartment":"Reitoria","technicianName":"Luis Almeida",
        "equipment":[{"id":1,"code":"EQ-0482","name":"Portátil","type":"PORTATIL"}],
        "registeredAt":$day,"dueAt":${2 * day},"pickedUpAt":$pickedUpAt,"cancelledAt":null,"returnedAt":$returnedAt,
        "receivedByName":${returnedAt?.let { "\"Rui Técnico\"" }},"location":"DTI","careNote":null,
        "problems":[{"equipmentCode":"EQ-0482","type":"BATERIA","description":"Descarrega"}]}""",
    ).toOrder(now = 30 * day)

    @Test
    fun devolvidoTardeContinuaAtrasadoPelaHoraDaRecepcao() {
        val order = order("DEVOLVIDO", day, 5 * day)
        assertEquals(OrderStatus.DEVOLVIDO, order.status)
        assertEquals(DeliveryStatus.ATRASADA, order.delivery)
        assertEquals(3, order.overdueDays)
        assertEquals("Rui Técnico", order.receivedByName)
        assertEquals(OrderEventType.DEVOLVIDO, order.events.last().type)
        assertEquals("Rui Técnico", order.events.last().actorName)
    }

    @Test
    fun devolvidoATempoFicaNormal() {
        assertEquals(DeliveryStatus.NORMAL, order("DEVOLVIDO", day, 2 * day).delivery)
    }

    @Test
    fun porLevantarTrazOsProblemasPeloIdDoEquipamento() {
        val order = order(null, null, null)
        assertNull(order.pickedUpAt)
        assertNull(order.receivedByName)
        assertTrue(order.events.none { it.type == OrderEventType.DEVOLVIDO })
        assertEquals(ProblemType.BATERIA, order.problemsOf(order.equipment.single()).single().type)
    }
}
