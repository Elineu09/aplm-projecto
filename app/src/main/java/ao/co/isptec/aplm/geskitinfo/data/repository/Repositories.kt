package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val currentUser: StateFlow<UserProfile?>
    val departments: List<String>
    suspend fun login(email: String, password: String): AuthResult
    /** Entra ou cria conta. department só vai na segunda chamada, depois de NeedsDepartment. */
    suspend fun loginWithGoogle(idToken: String, department: String? = null): AuthResult
    suspend fun register(name: String, email: String, department: String, password: String): AuthResult
    fun logout()
}

/** Estado do último pedido da lista ao servidor. */
data class ListStatus(val loading: Boolean = false, val error: String? = null)

private val LOCAL_LIST = MutableStateFlow(ListStatus())

interface OrderRepository {
    val orders: StateFlow<List<Order>>

    /** As listas locais estão sempre prontas. */
    val listStatus: StateFlow<ListStatus> get() = LOCAL_LIST

    suspend fun getOrder(id: String): Order? = orders.value.firstOrNull { it.id == id }

    /** Volta a pedir a lista a quem a tem. Sem efeito quando a lista já se actualiza sozinha. */
    fun refresh() {}
}

/** Empréstimo e devolução (F3), no servidor. Todas as funções podem lançar OperationException. */
interface LoanRepository {
    suspend fun findEquipment(code: String): AvailableEquipment
    suspend fun createOrder(requesterEmail: String, codes: List<String>, dueAt: Long, careNote: String?): Order
    /** Só antes do levantamento (RF3.5). O código e o solicitante não mudam. */
    suspend fun updateOrder(id: String, codes: List<String>, dueAt: Long, careNote: String?): Order
    suspend fun findByCode(code: String): Order
    suspend fun findById(id: String): Order
    suspend fun pickup(id: String): Order
    suspend fun cancel(id: String): Order
    suspend fun registerReturn(id: String): Order

    /** [operationId] é gerado uma vez por relato e repetido em cada nova tentativa, para não gravar duas vezes. */
    suspend fun reportProblem(
        orderId: String, equipmentCode: String, type: ProblemType, description: String, operationId: String,
    ): Order
}

interface AppStatusRepository {
    val connection: StateFlow<ConnectionMode>
    val unreadNotifications: StateFlow<Int>
    val settings: StateFlow<UserSettings>
    fun setRemindersInOffice(value: Boolean)
    fun setOverdueAlerts(value: Boolean)
}