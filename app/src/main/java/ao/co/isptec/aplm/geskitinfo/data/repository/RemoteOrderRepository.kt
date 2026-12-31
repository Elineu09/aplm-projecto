package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.data.model.AvailableEquipment
import ao.co.isptec.aplm.geskitinfo.data.model.Order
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
        try {
            val loaded = api.getList("/orders").mapObjects { it.toOrder() }
            if (currentUser.value?.id == owner.id) _orders.value = loaded
        } catch (e: ApiException) {
            // Mantém a última lista conhecida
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
        val body = JSONObject().put("requesterEmail", requesterEmail.trim())
            .put("equipmentCodes", JSONArray(codes)).put("dueAt", dueAt)
        careNote?.takeIf { it.isNotBlank() }?.let { body.put("careNote", it.trim()) }
        return api.post("/orders", body).toOrder()
    }

    override suspend fun findByCode(code: String): Order = api.get("/orders/by-code/$code").toOrder()

    override suspend fun findById(id: String): Order {
        // Os fluxos ainda simulados usam ids como "ord-137", que o servidor não conhece
        if (id.toLongOrNull() == null) throw ApiException(404, "Pedido não encontrado.")
        return api.get("/orders/$id").toOrder()
    }

    override suspend fun pickup(id: String): Order = api.post("/orders/$id/pickup").toOrder().also { refresh() }

    override suspend fun cancel(id: String): Order = api.post("/orders/$id/cancel").toOrder()
}
