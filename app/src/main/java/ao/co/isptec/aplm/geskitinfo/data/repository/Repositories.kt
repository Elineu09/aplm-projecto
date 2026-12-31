package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.data.model.*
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

interface OrderRepository {
    val orders: StateFlow<List<Order>>

    suspend fun getOrder(id: String): Order? = orders.value.firstOrNull { it.id == id }

    /** Volta a pedir a lista a quem a tem. Sem efeito quando a lista já se actualiza sozinha. */
    fun refresh() {}
}

/** Registo do pedido e levantamento (F3), no servidor. Todas as funções podem lançar ApiException. */
interface LoanRepository {
    suspend fun findEquipment(code: String): AvailableEquipment
    suspend fun createOrder(requesterEmail: String, codes: List<String>, dueAt: Long, careNote: String?): Order
    suspend fun findByCode(code: String): Order
    suspend fun findById(id: String): Order
    suspend fun pickup(id: String): Order
    suspend fun cancel(id: String): Order
}

interface AppStatusRepository {
    val connection: StateFlow<ConnectionMode>
    val unreadNotifications: StateFlow<Int>
    val settings: StateFlow<UserSettings>
    fun setRemindersInOffice(value: Boolean)
    fun setOverdueAlerts(value: Boolean)
}