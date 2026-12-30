package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.local.dao.OrderEventWithPeople
import ao.co.isptec.aplm.geskitinfo.data.local.dao.OrderWithHistory
import ao.co.isptec.aplm.geskitinfo.data.local.dao.OrderWithItems
import ao.co.isptec.aplm.geskitinfo.data.local.entity.EquipmentEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.UserEntity
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.OrderEvent
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile
import ao.co.isptec.aplm.geskitinfo.data.model.deliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.overdueDays

/* Conversão das linhas do Room para os modelos da app. As entidades não saem dos repositórios. */

internal fun UserEntity.toModel() =
    UserProfile(name = name, email = email, department = department, role = role, id = id)

internal fun EquipmentEntity.toModel() =
    Equipment(id = id.toString(), code = code, name = name, type = type)

internal fun OrderWithItems.toModel(now: Long) = Order(
    id = order.id.toString(),
    code = order.code,
    status = order.status,
    delivery = deliveryStatus(order.dueAt, order.returnedAt, now),
    requesterName = requester.name,
    requesterId = requester.id,
    equipment = equipment.sortedBy { it.id }.map { it.toModel() },
    registeredDate = Dates.date(order.registeredAt),
    dueDate = Dates.date(order.dueAt),
    dueTime = Dates.time(order.dueAt),
    location = order.location,
    overdueDays = overdueDays(order.dueAt, order.returnedAt, now),
    technicianName = technician.name,
    careNote = order.careNote,
)

internal fun OrderWithHistory.toModel(now: Long) = summary.toModel(now).copy(
    events = events.sortedWith(compareBy({ it.event.at }, { it.event.id })).map { it.toModel() },
)

private fun OrderEventWithPeople.toModel() = OrderEvent(
    type = event.type,
    date = Dates.date(event.at),
    time = Dates.time(event.at),
    actorName = actor?.name,
    targetName = target?.name,
)
