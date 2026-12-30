package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.data.local.dao.OrderDao
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class LocalOrderRepository(
    private val dao: OrderDao,
    auth: AuthRepository,
) : OrderRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val currentUser = auth.currentUser

    /** Técnico vê todos; solicitante só os seus. O Room volta a emitir sempre que os dados mudam. */
    @OptIn(ExperimentalCoroutinesApi::class)
    override val orders: StateFlow<List<Order>> = currentUser
        .flatMapLatest { user ->
            when {
                user == null -> flowOf(emptyList())
                user.role == ProfileRole.TECNICO -> dao.observeAll()
                else -> dao.observeByRequester(user.id)
            }
        }
        .map { rows ->
            val now = System.currentTimeMillis()
            rows.map { it.toModel(now) }
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    override suspend fun getOrder(id: String): Order? {
        val user = currentUser.value ?: return null
        val row = id.toLongOrNull()?.let { dao.findById(it) } ?: return null
        return if (user.canSee(row.summary.order.requesterId)) row.toModel(System.currentTimeMillis()) else null
    }

    private fun UserProfile.canSee(requesterId: Long) = role == ProfileRole.TECNICO || id == requesterId
}
