package ao.co.isptec.aplm.geskitinfo.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ao.co.isptec.aplm.geskitinfo.data.model.OrderEventType
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus

/**
 * "Por levantar" = [pickedUpAt] a null. "Cancelado" = [cancelledAt] preenchido.
 * Nenhum dos dois é um [OrderStatus]. Datas em milissegundos UTC.
 */
@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["requesterId"]),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["technicianId"]),
        ForeignKey(entity = OrderEntity::class, parentColumns = ["id"], childColumns = ["parentOrderId"]),
    ],
    indices = [
        Index(value = ["code"], unique = true),
        Index(value = ["requesterId", "registeredAt"]),
        Index(value = ["technicianId"]),
        Index(value = ["parentOrderId"]),
    ],
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Atribuído a partir do id ao gravar (ver OrderDao.create). */
    val code: String = "",
    val requesterId: Long,
    val technicianId: Long,
    val status: OrderStatus = OrderStatus.PENDENTE,
    val registeredAt: Long,
    val dueAt: Long,
    val pickedUpAt: Long? = null,
    val returnedAt: Long? = null,
    val cancelledAt: Long? = null,
    val location: String,
    val careNote: String? = null,
    /** Pedido original, quando este nasceu de um repasse (RN21). */
    val parentOrderId: Long? = null,
)

@Entity(
    tableName = "order_items",
    primaryKeys = ["orderId", "equipmentId"],
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class, parentColumns = ["id"], childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(entity = EquipmentEntity::class, parentColumns = ["id"], childColumns = ["equipmentId"]),
    ],
    indices = [Index(value = ["equipmentId"])],
)
data class OrderItemEntity(val orderId: Long, val equipmentId: Long)

@Entity(
    tableName = "order_events",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class, parentColumns = ["id"], childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["actorId"]),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["targetId"]),
    ],
    indices = [Index(value = ["orderId", "at"]), Index(value = ["actorId"]), Index(value = ["targetId"])],
)
data class OrderEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val type: OrderEventType,
    val actorId: Long?,
    val targetId: Long? = null,
    val at: Long,
)
