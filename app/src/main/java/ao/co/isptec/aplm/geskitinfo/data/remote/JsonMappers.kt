package ao.co.isptec.aplm.geskitinfo.data.remote

import ao.co.isptec.aplm.geskitinfo.core.Dates
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.EquipmentType
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.OrderEvent
import ao.co.isptec.aplm.geskitinfo.data.model.OrderEventType
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile
import ao.co.isptec.aplm.geskitinfo.data.model.deliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.overdueDays
import org.json.JSONArray
import org.json.JSONObject

private fun JSONObject.stringOrNull(key: String): String? = if (isNull(key)) null else getString(key)
private fun JSONObject.longOrNull(key: String): Long? = if (isNull(key)) null else getLong(key)

fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> =
    (0 until length()).map { transform(getJSONObject(it)) }

fun JSONObject.toUserProfile() = UserProfile(
    name = getString("name"),
    email = getString("email"),
    department = getString("department"),
    role = ProfileRole.valueOf(getString("role")),
    id = getLong("id"),
)

fun UserProfile.toJson(): JSONObject = JSONObject()
    .put("id", id).put("name", name).put("email", email)
    .put("department", department).put("role", role.name)

fun JSONObject.toEquipment() = Equipment(
    id = getLong("id").toString(),
    code = getString("code"),
    name = getString("name"),
    type = EquipmentType.valueOf(getString("type")),
)

fun JSONObject.toOrder(now: Long = System.currentTimeMillis()): Order {
    val registeredAt = getLong("registeredAt")
    val dueAt = getLong("dueAt")
    val pickedUpAt = longOrNull("pickedUpAt")
    // Antes do levantamento o servidor devolve null; pickedUpAt == null distingue "por levantar"
    val status = stringOrNull("status")?.let { OrderStatus.valueOf(it) } ?: OrderStatus.PENDENTE
    val late = status == OrderStatus.PENDENTE && deliveryStatus(dueAt, null, now) == DeliveryStatus.ATRASADA
    val requester = getString("requesterName")
    val technician = getString("technicianName")

    fun event(type: OrderEventType, at: Long, actor: String) =
        OrderEvent(type, Dates.date(at), Dates.time(at), actor, null)

    return Order(
        id = getLong("id").toString(),
        code = getString("code"),
        status = status,
        delivery = if (late) DeliveryStatus.ATRASADA else DeliveryStatus.NORMAL,
        requesterName = requester,
        equipment = getJSONArray("equipment").mapObjects { it.toEquipment() },
        registeredDate = Dates.date(registeredAt),
        dueDate = Dates.date(dueAt),
        dueTime = Dates.time(dueAt),
        location = getString("location"),
        overdueDays = if (late) overdueDays(dueAt, null, now) else 0,
        technicianName = technician,
        careNote = stringOrNull("careNote"),
        events = listOfNotNull(
            event(OrderEventType.REGISTADO, registeredAt, technician),
            pickedUpAt?.let { event(OrderEventType.LEVANTADO, it, requester) },
        ),
        requesterId = getLong("requesterId"),
        requesterDepartment = getString("requesterDepartment"),
        registeredAt = registeredAt,
        pickedUpAt = pickedUpAt,
        cancelledAt = longOrNull("cancelledAt"),
    )
}
