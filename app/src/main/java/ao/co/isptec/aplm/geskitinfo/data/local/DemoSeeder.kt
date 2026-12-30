package ao.co.isptec.aplm.geskitinfo.data.local

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.local.dao.EquipmentDao
import ao.co.isptec.aplm.geskitinfo.data.local.dao.OrderDao
import ao.co.isptec.aplm.geskitinfo.data.local.dao.UserDao
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderEventEntity
import ao.co.isptec.aplm.geskitinfo.data.model.EquipmentType
import ao.co.isptec.aplm.geskitinfo.data.model.OrderEventType
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole

/**
 * SÓ PARA DESENVOLVIMENTO. Enquanto o "Novo pedido" do técnico não grava na BD, dá pedidos de
 * exemplo (linhas reais na BD) a quem se regista. Apagar quando esse fluxo estiver ligado.
 */
class DemoSeeder(
    private val users: UserDao,
    private val equipment: EquipmentDao,
    private val orders: OrderDao,
) {
    private class Seed(val daysAgo: Int, val dueInDays: Int, val codes: List<String>, val returned: Boolean = false)

    suspend fun seedOrdersFor(requesterId: Long) {
        val technicianId = users.firstIdByRole(ProfileRole.TECNICO) ?: return
        listOf(
            Seed(3, 4, listOf("EQ-0482", "EQ-0519", "EQ-0604")),        // pendente
            Seed(10, -2, listOf("EQ-0311", "EQ-0745")),                 // pendente e atrasado
            Seed(20, -14, listOf("EQ-0812"), returned = true),          // devolvido
        ).forEach { create(it, requesterId, technicianId) }

        // Um pedido levantado pelo técnico em seu próprio nome (RF3.5).
        if (!orders.hasOrders(technicianId)) {
            create(Seed(1, 6, listOf("EQ-0812")), requesterId = technicianId, technicianId = technicianId)
        }
    }

    private suspend fun create(seed: Seed, requesterId: Long, technicianId: Long) {
        val now = System.currentTimeMillis()
        val registeredAt = now - seed.daysAgo * Dates.DAY_MS
        val dueAt = now + seed.dueInDays * Dates.DAY_MS
        val pickedUpAt = registeredAt + 4 * 60_000
        val returnedAt = if (seed.returned) dueAt - Dates.DAY_MS else null

        fun event(type: OrderEventType, actorId: Long, at: Long) =
            OrderEventEntity(orderId = 0, type = type, actorId = actorId, at = at)

        orders.create(
            order = OrderEntity(
                requesterId = requesterId, technicianId = technicianId,
                status = if (seed.returned) OrderStatus.DEVOLVIDO else OrderStatus.PENDENTE,
                registeredAt = registeredAt, dueAt = dueAt, pickedUpAt = pickedUpAt, returnedAt = returnedAt,
                location = "Balcão do DTI, Reitoria", careNote = "Equipamento frágil",
            ),
            equipmentIds = equipment.findByCodes(seed.codes).map { it.id },
            events = listOfNotNull(
                event(OrderEventType.REGISTADO, technicianId, registeredAt),
                event(OrderEventType.LEVANTADO, requesterId, pickedUpAt),
                returnedAt?.let { event(OrderEventType.DEVOLVIDO, technicianId, it) },
            ),
        )
    }

    /**
     * Conta de técnico e catálogo, gravados uma única vez, quando o ficheiro da BD é criado.
     * Corre dentro da transacção de criação, onde os DAOs ainda não podem ser usados.
     * Sai do APK quando o servidor fornecer estes dados (etapa 3).
     */
    object ReferenceData : RoomDatabase.Callback() {
        private val equipment = listOf(
            Triple("EQ-0482", "Portátil Dell Latitude 5420", EquipmentType.PORTATIL),
            Triple("EQ-0519", "Cabo HDMI 2 m", EquipmentType.CABO),
            Triple("EQ-0604", "Adaptador USB-C multiportas", EquipmentType.ADAPTADOR),
            Triple("EQ-0311", "Projector Epson EB-X51", EquipmentType.PROJECTOR),
            Triple("EQ-0745", "Extensão eléctrica 5 m", EquipmentType.EXTENSAO),
            Triple("EQ-0812", "Portátil Lenovo ThinkPad L14", EquipmentType.PORTATIL),
        )

        override fun onCreate(db: SupportSQLiteDatabase) {
            val salt = PasswordHasher.newSalt()
            db.execSQL(
                """INSERT INTO users (email, name, department, role, passwordHash, passwordSalt, createdAt)
                   VALUES (?, ?, ?, ?, ?, ?, ?)""",
                arrayOf<Any?>(
                    "luis.almeida@isptec.co.ao", "Luis Almeida", "Departamento de Tecnologias de Informação",
                    ProfileRole.TECNICO.name, PasswordHasher.hash("Tecnico123", salt), salt, System.currentTimeMillis(),
                ),
            )
            equipment.forEach { (code, name, type) ->
                db.execSQL(
                    "INSERT INTO equipment (code, name, type) VALUES (?, ?, ?)",
                    arrayOf<Any?>(code, name, type.name),
                )
            }
        }
    }
}
