package ao.co.isptec.aplm.geskitinfo.data.local

import android.content.ContentValues
import android.database.Cursor
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.model.*
import java.util.UUID

class OrderDao(private val helper: GesKitDbHelper) {

    /** requesterId = null devolve todos os pedidos (técnico). Sem histórico: 2 queries no total. */
    fun list(requesterId: Long?, now: Long): List<Order> {
        val db = helper.readableDatabase
        val filter = if (requesterId != null) " WHERE o.requester_id = ?" else ""
        val args = requesterId?.let { arrayOf(it.toString()) }

        val items = db.rawQuery(
            """SELECT oi.order_id, e.id, e.code, e.name, e.type
               FROM order_items oi
               JOIN equipment e ON e.id = oi.equipment_id
               JOIN orders o ON o.id = oi.order_id$filter
               ORDER BY oi.order_id, e.id""", args
        ).use { c ->
            val map = HashMap<Long, MutableList<Equipment>>()
            while (c.moveToNext()) map.getOrPut(c.getLong(0)) { mutableListOf() }.add(c.toEquipment(1))
            map
        }

        return db.rawQuery("$ORDER_SELECT$filter ORDER BY o.registered_at DESC", args).use { c ->
            buildList {
                while (c.moveToNext()) add(c.toOrder(items[c.getLong(0)].orEmpty(), emptyList(), now))
            }
        }
    }

    /** Pedido completo com histórico. requesterId != null só devolve se o pedido for dessa pessoa. */
    fun get(id: Long, requesterId: Long?, now: Long): Order? {
        val db = helper.readableDatabase
        val extra = if (requesterId != null) " AND o.requester_id = ?" else ""
        val args = if (requesterId != null) arrayOf(id.toString(), requesterId.toString()) else arrayOf(id.toString())

        val base = db.rawQuery("$ORDER_SELECT WHERE o.id = ?$extra", args).use { c ->
            if (c.moveToFirst()) c.toOrder(emptyList(), emptyList(), now) else null
        } ?: return null

        val equipment = db.rawQuery(
            """SELECT e.id, e.code, e.name, e.type FROM order_items oi
               JOIN equipment e ON e.id = oi.equipment_id WHERE oi.order_id = ? ORDER BY e.id""",
            arrayOf(id.toString())
        ).use { c -> buildList { while (c.moveToNext()) add(c.toEquipment(0)) } }

        val events = db.rawQuery(
            """SELECT ev.type, ev.at, a.name, t.name
               FROM order_events ev
               LEFT JOIN users a ON a.id = ev.actor_id
               LEFT JOIN users t ON t.id = ev.target_id
               WHERE ev.order_id = ? ORDER BY ev.at, ev.id""",
            arrayOf(id.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(
                    OrderEvent(
                        type = OrderEventType.valueOf(c.getString(0)),
                        date = Dates.date(c.getLong(1)), time = Dates.time(c.getLong(1)),
                        actorName = c.getString(2), targetName = c.getString(3),
                    )
                )
            }
        }
        return base.copy(equipment = equipment, events = events)
    }

    /** Cria o pedido numa transacção. Já serve o "Novo pedido" do técnico mais tarde. */
    fun create(
        requesterId: Long, technicianId: Long, equipmentIds: List<Long>,
        registeredAt: Long, dueAt: Long, location: String, careNote: String?,
        status: OrderStatus = OrderStatus.PENDENTE,
    ): Long {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            val id = db.insertOrThrow("orders", null, ContentValues().apply {
                put("code", "TMP-" + UUID.randomUUID())
                put("requester_id", requesterId); put("technician_id", technicianId)
                put("status", status.name); put("registered_at", registeredAt)
                put("due_at", dueAt); put("location", location); put("care_note", careNote)
            })
            db.execSQL("UPDATE orders SET code = ? WHERE id = ?", arrayOf<Any?>("PED-%04d".format(id), id))
            equipmentIds.forEach { eq ->
                db.insertOrThrow("order_items", null, ContentValues().apply {
                    put("order_id", id); put("equipment_id", eq)
                })
            }
            db.setTransactionSuccessful()
            return id
        } finally {
            db.endTransaction()
        }
    }

    fun addEvent(orderId: Long, type: OrderEventType, actorId: Long?, targetId: Long?, at: Long) {
        helper.writableDatabase.insertOrThrow("order_events", null, ContentValues().apply {
            put("order_id", orderId); put("type", type.name); put("at", at)
            if (actorId != null) put("actor_id", actorId) else putNull("actor_id")
            if (targetId != null) put("target_id", targetId) else putNull("target_id")
        })
    }

    // ----------------------------- mapeamento -----------------------------

    private fun Cursor.toEquipment(o: Int) = Equipment(
        id = getLong(o).toString(), code = getString(o + 1), name = getString(o + 2),
        type = EquipmentType.valueOf(getString(o + 3)),
    )

    private fun Cursor.toOrder(equipment: List<Equipment>, events: List<OrderEvent>, now: Long): Order {
        val status = OrderStatus.valueOf(getString(2))
        val dueAt = getLong(4)
        val late = status == OrderStatus.PENDENTE && now > dueAt
        return Order(
            id = getLong(0).toString(), code = getString(1), status = status,
            delivery = if (late) DeliveryStatus.ATRASADA else DeliveryStatus.NORMAL,
            requesterName = getString(7), equipment = equipment,
            registeredDate = Dates.date(getLong(3)),
            dueDate = Dates.date(dueAt), dueTime = Dates.time(dueAt),
            location = getString(5),
            overdueDays = if (late) maxOf(1, ((now - dueAt) / Dates.DAY_MS).toInt()) else 0,
            technicianName = getString(8), careNote = getString(6), events = events,
        )
    }

    private companion object {
        const val ORDER_SELECT = """SELECT o.id, o.code, o.status, o.registered_at, o.due_at, o.location, o.care_note,
               r.name, t.name
               FROM orders o
               JOIN users r ON r.id = o.requester_id
               JOIN users t ON t.id = o.technician_id"""
    }
}