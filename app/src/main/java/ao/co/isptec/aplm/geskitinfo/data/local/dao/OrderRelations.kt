package ao.co.isptec.aplm.geskitinfo.data.local.dao

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import ao.co.isptec.aplm.geskitinfo.data.local.entity.EquipmentEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderEventEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderItemEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.UserEntity

/** Só o que os pedidos mostram de uma pessoa: nunca traz o hash da palavra-passe. */
data class PersonRow(val id: Long, val name: String)

data class OrderWithItems(
    @Embedded val order: OrderEntity,
    @Relation(entity = UserEntity::class, parentColumn = "requesterId", entityColumn = "id", projection = ["id", "name"])
    val requester: PersonRow,
    @Relation(entity = UserEntity::class, parentColumn = "technicianId", entityColumn = "id", projection = ["id", "name"])
    val technician: PersonRow,
    @Relation(
        parentColumn = "id", entityColumn = "id",
        associateBy = Junction(OrderItemEntity::class, parentColumn = "orderId", entityColumn = "equipmentId"),
    )
    val equipment: List<EquipmentEntity>,
)

data class OrderEventWithPeople(
    @Embedded val event: OrderEventEntity,
    @Relation(entity = UserEntity::class, parentColumn = "actorId", entityColumn = "id", projection = ["id", "name"])
    val actor: PersonRow?,
    @Relation(entity = UserEntity::class, parentColumn = "targetId", entityColumn = "id", projection = ["id", "name"])
    val target: PersonRow?,
)

data class OrderWithHistory(
    @Embedded val summary: OrderWithItems,
    @Relation(entity = OrderEventEntity::class, parentColumn = "id", entityColumn = "orderId")
    val events: List<OrderEventWithPeople>,
)
