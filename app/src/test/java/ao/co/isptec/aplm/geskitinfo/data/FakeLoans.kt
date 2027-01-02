package ao.co.isptec.aplm.geskitinfo.data

import ao.co.isptec.aplm.geskitinfo.data.model.AvailableEquipment
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.Equipment
import ao.co.isptec.aplm.geskitinfo.data.model.EquipmentType
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemReport
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType
import ao.co.isptec.aplm.geskitinfo.data.remote.ApiException
import ao.co.isptec.aplm.geskitinfo.data.repository.LoanRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/** Servidor falso para os testes: só responde aos pedidos que recebe no construtor. */
class FakeLoans(vararg orders: Order) : LoanRepository {
    private val orders = orders.toMutableList()
    val equipment = mutableListOf<AvailableEquipment>()

    /** Operações de escrita recebidas, pela ordem. */
    val calls = mutableListOf<String>()
    val operationIds = mutableListOf<String>()

    /** Se não for null, a próxima escrita falha com esta mensagem. */
    var failNext: String? = null

    override suspend fun findByCode(code: String) = find { it.code == code }
    override suspend fun findById(id: String) = find { it.id == id }
    override suspend fun pickup(id: String) = write("pickup $id", id) { copy(pickedUpAt = 1) }
    override suspend fun cancel(id: String) = write("cancel $id", id) { copy(cancelledAt = 1) }
    override suspend fun registerReturn(id: String) =
        write("return $id", id) { copy(status = OrderStatus.DEVOLVIDO, returnedAt = 2) }

    override suspend fun findEquipment(code: String): AvailableEquipment =
        equipment.firstOrNull { it.equipment.code == code } ?: throw ApiException(404, "Equipamento não encontrado.")

    override suspend fun createOrder(requesterEmail: String, codes: List<String>, dueAt: Long, careNote: String?): Order =
        write("create $codes", orders.first().id) { this }

    override suspend fun updateOrder(id: String, codes: List<String>, dueAt: Long, careNote: String?): Order =
        write("update $id $codes", id) { this }

    override suspend fun reportProblem(
        orderId: String, equipmentCode: String, type: ProblemType, description: String, operationId: String,
    ): Order {
        operationIds += operationId
        return write("problem $equipmentCode", orderId) {
            val id = equipment.first { it.code == equipmentCode }.id
            copy(problems = problems + ProblemReport(id, type, description))
        }
    }

    private suspend fun write(call: String, id: String, change: Order.() -> Order): Order {
        calls += call
        failNext?.let { failNext = null; throw ApiException(0, it) }
        val updated = findById(id).change()
        orders[orders.indexOfFirst { it.id == id }] = updated
        return updated
    }

    private fun find(match: (Order) -> Boolean): Order =
        orders.firstOrNull(match) ?: throw ApiException(404, "Pedido não encontrado.")
}

val LAPTOP = Equipment("1", "EQ-0482", "Portátil", EquipmentType.PORTATIL)
val CABLE = Equipment("2", "EQ-0519", "Cabo HDMI", EquipmentType.CABO)

fun testOrder(
    id: String = "7", status: OrderStatus = OrderStatus.PENDENTE, pickedUpAt: Long? = null,
    cancelledAt: Long? = null, returnedAt: Long? = null, dueAt: Long = 0, registeredAt: Long = 0,
) = Order(
    id = id, code = "PED-${id.padStart(4, '0')}", status = status, delivery = DeliveryStatus.NORMAL,
    requesterName = "Ana Mbala", equipment = listOf(LAPTOP, CABLE),
    registeredDate = "03/12/2026", dueDate = "10/12/2026", registeredAt = registeredAt, dueAt = dueAt,
    pickedUpAt = pickedUpAt, cancelledAt = cancelledAt, returnedAt = returnedAt,
)

/** Espera que o estado de um ViewModel cumpra a condição. */
fun <T> StateFlow<T>.await(condition: (T) -> Boolean): T =
    runBlocking { withTimeout(5_000) { first(condition) } }
