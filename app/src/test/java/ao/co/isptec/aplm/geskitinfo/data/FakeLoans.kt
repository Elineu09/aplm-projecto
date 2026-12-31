package ao.co.isptec.aplm.geskitinfo.data

import ao.co.isptec.aplm.geskitinfo.data.model.AvailableEquipment
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.remote.ApiException
import ao.co.isptec.aplm.geskitinfo.data.repository.LoanRepository

/** Servidor falso para os testes: só responde aos pedidos que recebe no construtor. */
class FakeLoans(private vararg val orders: Order) : LoanRepository {
    override suspend fun findByCode(code: String) = find { it.code == code }
    override suspend fun findById(id: String) = find { it.id == id }
    override suspend fun pickup(id: String) = findById(id).copy(pickedUpAt = 1)
    override suspend fun cancel(id: String) = findById(id).copy(cancelledAt = 1)
    override suspend fun findEquipment(code: String): AvailableEquipment =
        throw ApiException(404, "Equipamento não encontrado.")
    override suspend fun createOrder(requesterEmail: String, codes: List<String>, dueAt: Long, careNote: String?): Order =
        orders.first()

    private fun find(match: (Order) -> Boolean): Order =
        orders.firstOrNull(match) ?: throw ApiException(404, "Pedido não encontrado.")
}
