package ao.co.isptec.aplm.geskitinfo.data.local

import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.model.*

/**
 * SÓ PARA DESENVOLVIMENTO. Enquanto o "Novo pedido" do técnico não grava na BD, dá 3 pedidos
 * reais (linhas na BD) a cada utilizador acabado de registar. Apagar quando o fluxo do técnico estiver ligado.
 */
class DemoSeeder(private val helper: GesKitDbHelper, private val orders: OrderDao) {

    private class Seed(val daysAgo: Int, val dueInDays: Int, val codes: List<String>, val returned: Boolean)

    fun seedOrdersFor(requesterId: Long) {
        val db = helper.readableDatabase
        val technicianId = db.rawQuery(
            "SELECT id FROM users WHERE role = 'TECNICO' ORDER BY id LIMIT 1", null
        ).use { if (it.moveToFirst()) it.getLong(0) else return }

        fun equipmentId(code: String): Long =
            db.rawQuery("SELECT id FROM equipment WHERE code = ?", arrayOf(code)).use {
                it.moveToFirst(); it.getLong(0)
            }

        val now = System.currentTimeMillis()
        val day = Dates.DAY_MS
        listOf(
            Seed(3, 4, listOf("EQ-0482", "EQ-0519", "EQ-0604"), false),   // pendente
            Seed(10, -2, listOf("EQ-0311", "EQ-0745"), false),            // pendente e atrasado
            Seed(20, -14, listOf("EQ-0812"), true),                       // devolvido
        ).forEach { s ->
            val registered = now - s.daysAgo * day
            val due = now + s.dueInDays * day
            val id = orders.create(
                requesterId, technicianId, s.codes.map { equipmentId(it) }, registered, due,
                "Balcão do DTI, Reitoria", "Equipamento frágil",
                if (s.returned) OrderStatus.DEVOLVIDO else OrderStatus.PENDENTE,
            )
            orders.addEvent(id, OrderEventType.REGISTADO, technicianId, null, registered)
            orders.addEvent(id, OrderEventType.LEVANTADO, requesterId, null, registered + 4 * 60_000)
            if (s.returned) orders.addEvent(id, OrderEventType.DEVOLVIDO, technicianId, null, due - day)
        }
    }
}