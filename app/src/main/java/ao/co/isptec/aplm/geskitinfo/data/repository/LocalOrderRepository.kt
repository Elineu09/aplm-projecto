package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.data.local.OrderDao
import ao.co.isptec.aplm.geskitinfo.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext

class LocalOrderRepository(
    private val dao: OrderDao,
    auth: AuthRepository,
) : OrderRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val currentUser = auth.currentUser
    private val refreshTick = MutableStateFlow(0)

    /** Técnico vê todos; solicitante só os seus. Recarrega no login/logout e em refresh(). */
    override val orders: StateFlow<List<Order>> =
        combine(currentUser, refreshTick) { user, _ -> user }
            .map { user ->
                if (user == null) emptyList<Order>()
                else dao.list(requesterIdFor(user), System.currentTimeMillis())
            }
            .flowOn(Dispatchers.IO)
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    override suspend fun getOrder(id: String): Order? = withContext(Dispatchers.IO) {
        val user = currentUser.value ?: return@withContext null
        val orderId = id.toLongOrNull() ?: return@withContext null
        dao.get(orderId, requesterIdFor(user), System.currentTimeMillis())
    }

    override fun refresh() { refreshTick.update { it + 1 } }

    private fun requesterIdFor(user: UserProfile): Long? =
        if (user.role == ProfileRole.TECNICO) null else user.id
}