package ao.co.isptec.aplm.geskitinfo.data.mock

import ao.co.isptec.aplm.geskitinfo.core.isInstitutionalEmail
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.data.repository.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*

object MockRepository : AuthRepository, OrderRepository, AppStatusRepository {

    private const val DEFAULT_DEPT = "Departamento de Tecnologia e Informação"
    private class Account(val profile: UserProfile, val password: String?)

    override val departments = listOf(
        DEFAULT_DEPT, "Departamento de Geociências", "Departamento de Engenharia e Tecnologia",
        "Reitoria", "Serviços Administrativos", "Biblioteca", "Outra área",
    )

    private val accounts = mutableMapOf(
        "20230812@isptec.co.ao" to Account(UserProfile("Elineu Tomás", "20230812@isptec.co.ao", DEFAULT_DEPT, ProfileRole.SOLICITANTE), null),
        "luis.almeida@isptec.co.ao" to Account(UserProfile("Luis Almeida", "luis.almeida@isptec.co.ao", "Departamento de Tecnologias de Informação", ProfileRole.TECNICO), null),
    )

    // ---------- Auth ----------
    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    override val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    override suspend fun emailExists(email: String) = accounts.containsKey(email.trim().lowercase())

    override suspend fun login(email: String, password: String): AuthResult {
        delay(350)
        val key = email.trim().lowercase()
        val acc = accounts[key]
        val profile = when {
            acc == null -> UserProfile(nameFromEmail(key), key, DEFAULT_DEPT, ProfileRole.SOLICITANTE) // demo: aceita qualquer @isptec.co.ao
            acc.password != null && acc.password != password ->
                return AuthResult.Failure("Email ou palavra-passe incorrectos. Verifique e tente de novo.")
            else -> acc.profile
        }
        _currentUser.value = profile
        return AuthResult.Success(profile)
    }

    override suspend fun loginWithGoogle(): AuthResult {
        delay(350)
        val p = accounts.getValue("20230812@isptec.co.ao").profile
        _currentUser.value = p
        return AuthResult.Success(p)
    }

    override suspend fun register(name: String, email: String, department: String, password: String): AuthResult {
        delay(400)
        val key = email.trim().lowercase()
        if (!key.isInstitutionalEmail()) return AuthResult.Failure("Use o email @isptec.co.ao.", true)
        if (accounts.containsKey(key)) return AuthResult.Failure("Este email já tem conta.", true)
        val p = UserProfile(name.trim(), key, department, ProfileRole.SOLICITANTE)
        accounts[key] = Account(p, password)
        return AuthResult.Success(p)
    }

    override suspend fun registerWithGoogle(): AuthResult {
        delay(400)
        return AuthResult.Success(accounts.getValue("20230812@isptec.co.ao").profile)
    }

    override fun logout() { _currentUser.value = null }

    private fun nameFromEmail(email: String) =
        email.substringBefore("@").split(".", "_").filter { it.isNotBlank() }
            .joinToString(" ") { it.replaceFirstChar(Char::uppercase) }

    // ---------- Estado da app ----------
    private val _connection = MutableStateFlow(ConnectionMode.ONLINE)
    override val connection: StateFlow<ConnectionMode> = _connection.asStateFlow()
    fun setConnection(mode: ConnectionMode) { _connection.value = mode } // útil para demonstrar offline

    private val _unread = MutableStateFlow(2)
    override val unreadNotifications: StateFlow<Int> = _unread.asStateFlow()

    private val _settings = MutableStateFlow(UserSettings())
    override val settings: StateFlow<UserSettings> = _settings.asStateFlow()
    override fun setRemindersInOffice(value: Boolean) = _settings.update { it.copy(remindersInOffice = value) }
    override fun setOverdueAlerts(value: Boolean) = _settings.update { it.copy(overdueAlerts = value) }

    // ---------- Pedidos ----------
    private val catalog = mapOf(
        "eq-1" to Equipment("eq-1", "EQ-0482", "Portátil Dell Latitude 5420", EquipmentType.PORTATIL),
        "eq-2" to Equipment("eq-2", "EQ-0519", "Cabo HDMI 2 m", EquipmentType.CABO),
        "eq-3" to Equipment("eq-3", "EQ-0604", "Adaptador USB-C multiportas", EquipmentType.ADAPTADOR),
        "eq-4" to Equipment("eq-4", "EQ-0311", "Projector Epson EB-X51", EquipmentType.PROJECTOR),
        "eq-5" to Equipment("eq-5", "EQ-0745", "Extensão eléctrica 5 m", EquipmentType.EXTENSAO),
        "eq-6" to Equipment("eq-6", "EQ-0812", "Portátil Lenovo ThinkPad L14", EquipmentType.PORTATIL),
    )

    private fun order(
        n: Int, status: OrderStatus, registered: String, due: String, vararg eq: String,
        delivery: DeliveryStatus = DeliveryStatus.NORMAL, lateDays: Int = 0,
    ) = Order(
        id = "ord-%03d".format(n), code = "PED-%04d".format(n), status = status, delivery = delivery,
        requesterName = "Ana Mbala", equipment = eq.map { catalog.getValue(it) },
        registeredDate = registered, dueDate = due, overdueDays = lateDays,
    )

    private val _orders = MutableStateFlow(
        listOf(
            order(137, OrderStatus.PENDENTE, "03/12/2026", "10/12/2026", "eq-1", "eq-2", "eq-3"),
            order(129, OrderStatus.PENDENTE, "27/11/2026", "01/12/2026", "eq-4", "eq-5", delivery = DeliveryStatus.ATRASADA, lateDays = 2),
            order(121, OrderStatus.REPASSADO, "21/11/2026", "25/11/2026", "eq-6", "eq-5"),
            order(118, OrderStatus.REPASSADO, "18/11/2026", "21/11/2026", "eq-4"),
            order(115, OrderStatus.DEVOLVIDO, "14/11/2026", "17/11/2026", "eq-1", "eq-2"),
            order(110, OrderStatus.DEVOLVIDO, "10/11/2026", "13/11/2026", "eq-6"),
            order(106, OrderStatus.DEVOLVIDO, "06/11/2026", "09/11/2026", "eq-4", "eq-5"),
            order(102, OrderStatus.DEVOLVIDO, "02/11/2026", "05/11/2026", "eq-1"),
            order(98, OrderStatus.DEVOLVIDO, "29/10/2026", "01/11/2026", "eq-2", "eq-3"),
            order(94, OrderStatus.DEVOLVIDO, "25/10/2026", "28/10/2026", "eq-6"),
            order(89, OrderStatus.DEVOLVIDO, "20/10/2026", "23/10/2026", "eq-5"),
            order(74, OrderStatus.ARQUIVADO, "05/10/2026", "08/10/2026", "eq-1", "eq-3"),
        )
    )
    override val orders: StateFlow<List<Order>> = _orders.asStateFlow()
}