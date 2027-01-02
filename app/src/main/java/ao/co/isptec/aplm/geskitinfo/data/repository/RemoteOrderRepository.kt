package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.data.model.AvailableEquipment
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile
import ao.co.isptec.aplm.geskitinfo.data.remote.ApiClient
import ao.co.isptec.aplm.geskitinfo.data.remote.ApiException
import ao.co.isptec.aplm.geskitinfo.data.remote.mapObjects
import ao.co.isptec.aplm.geskitinfo.data.remote.toEquipment
import ao.co.isptec.aplm.geskitinfo.data.remote.toOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class RemoteOrderRepository(
    private val api: ApiClient,
    private val currentUser: StateFlow<UserProfile?>,
    private val scope: CoroutineScope,
) : OrderRepository, LoanRepository {

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    override val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _listStatus = MutableStateFlow(ListStatus(loading = true))
    override val listStatus: StateFlow<ListStatus> = _listStatus.asStateFlow()

    init {
        scope.launch {
            currentUser.collectLatest { user ->
                _orders.value = emptyList() // nunca mostrar pedidos da conta anterior
                if (user != null) load()
            }
        }
    }

    override fun refresh() { scope.launch { load() } }

    private suspend fun load() {
        val owner = currentUser.value ?: return
        _listStatus.value = ListStatus(loading = true)
        _listStatus.value = try {
            val loaded = api.getList("/orders").mapObjects { it.toOrder() }
            if (currentUser.value?.id == owner.id) _orders.value = loaded
            ListStatus()
        } catch (e: ApiException) {
            ListStatus(error = e.message) // mantém a última lista conhecida
        }
    }

    override suspend fun getOrder(id: String): Order? = findById(id)

    override suspend fun findEquipment(code: String): AvailableEquipment {
        val json = api.get("/equipment/$code")
        return AvailableEquipment(json.toEquipment(), json.getBoolean("available"))
    }

    override suspend fun createOrder(
        requesterEmail: String, codes: List<String>, dueAt: Long, careNote: String?,
    ): Order {
        val body = orderBody(codes, dueAt, careNote).put("requesterEmail", requesterEmail.trim())
        return api.post("/orders", body).toOrder()
    }

    override suspend fun updateOrder(id: String, codes: List<String>, dueAt: Long, careNote: String?): Order =
        api.put("/orders/$id", orderBody(codes, dueAt, careNote)).toOrder()

    private fun orderBody(codes: List<String>, dueAt: Long, careNote: String?): JSONObject {
        val body = JSONObject().put("equipmentCodes", JSONArray(codes)).put("dueAt", dueAt)
        careNote?.takeIf { it.isNotBlank() }?.let { body.put("careNote", it.trim()) }
        return body
    }

    override suspend fun findByCode(code: String): Order = api.get("/orders/by-code/$code").toOrder()

    override suspend fun findById(id: String): Order {
        // Os fluxos ainda simulados usam ids como "ord-137", que o servidor não conhece
        if (id.toLongOrNull() == null) throw ApiException(404, "Pedido não encontrado.")
        return api.get("/orders/$id").toOrder()
    }

    override suspend fun pickup(id: String): Order = api.post("/orders/$id/pickup").toOrder().also { refresh() }

    override suspend fun cancel(id: String): Order = api.post("/orders/$id/cancel").toOrder()

    override suspend fun registerReturn(id: String): Order =
        api.post("/orders/$id/return").toOrder().also { refresh() }

    override suspend fun reportProblem(
        orderId: String, equipmentCode: String, type: ProblemType, description: String, operationId: String,
    ): Order {
        val body = JSONObject().put("operationId", operationId).put("equipmentCode", equipmentCode)
            .put("type", type.name).put("description", description)
        return api.post("/orders/$orderId/problems", body).toOrder()
    }
}
