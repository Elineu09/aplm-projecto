package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.data.model.*
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val currentUser: StateFlow<UserProfile?>
    val departments: List<String>
    fun emailExists(email: String): Boolean
    suspend fun login(email: String, password: String): AuthResult
    suspend fun loginWithGoogle(): AuthResult
    suspend fun register(name: String, email: String, department: String, password: String): AuthResult
    suspend fun registerWithGoogle(): AuthResult
    fun logout()
}

interface OrderRepository {
    val orders: StateFlow<List<Order>>
}

interface AppStatusRepository {
    val connection: StateFlow<ConnectionMode>
    val unreadNotifications: StateFlow<Int>
    val settings: StateFlow<UserSettings>
    fun setRemindersInOffice(value: Boolean)
    fun setOverdueAlerts(value: Boolean)
}