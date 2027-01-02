package ao.co.isptec.aplm.geskitinfo.data.model

enum class ProfileRole { SOLICITANTE, TECNICO }
enum class OrderStatus(val label: String) {
    PENDENTE("Pendente"), DEVOLVIDO("Devolvido"), REPASSADO("Repassado"), ARQUIVADO("Arquivado")
}
enum class DeliveryStatus { NORMAL, ATRASADA }
enum class ConnectionMode { ONLINE, WIFI_DIRECT, OFFLINE }
enum class EquipmentType { PORTATIL, PROJECTOR, CABO, ADAPTADOR, EXTENSAO }
enum class ProblemType(val label: String) {
    NAO_LIGA("Não liga"), ECRA_DANIFICADO("Ecrã danificado"), FALTA_ACESSORIO("Falta acessório"),
    BATERIA("Bateria"), TECLADO_RATO("Teclado ou rato"), OUTRO("Outro")
}
enum class OrderSort(val label: String) {
    RECENTES("Mais recentes"), ANTIGOS("Mais antigos"), ENTREGA("Entrega mais próxima")
}

data class UserProfile(
    val name: String,
    val email: String,
    val department: String,
    val role: ProfileRole,
    val id: Long = 0L,
) {
    val firstName: String get() = name.substringBefore(" ")
    val initials: String
        get() = name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
}

enum class OrderEventType { REGISTADO, LEVANTADO, DEVOLVIDO, REPASSADO, ARQUIVADO }

data class OrderEvent(
    val type: OrderEventType,
    val date: String,
    val time: String,
    val actorName: String?,
    val targetName: String?,
)
/** Problema relatado num equipamento, no levantamento ou na devolução. */
data class ProblemReport(val equipmentId: String, val type: ProblemType, val description: String)

data class Equipment(val id: String, val code: String, val name: String, val type: EquipmentType)

/** Zona do DTI definida no servidor (RN06). */
data class DtiArea(val latitude: Double, val longitude: Double, val radiusMeters: Double)

data class AvailableEquipment(val equipment: Equipment, val available: Boolean)

data class Order(
    val id: String,
    val code: String,
    val status: OrderStatus,
    val delivery: DeliveryStatus,
    val requesterName: String,
    val equipment: List<Equipment>,
    val registeredDate: String,   // dd/MM/yyyy
    val dueDate: String,          // dd/MM/yyyy
    val dueTime: String = "16:00",
    val location: String = "Balcão do DTI, Reitoria",
    val overdueDays: Int = 0,
    val technicianName: String = "",
    val careNote: String? = null,
    val events: List<OrderEvent> = emptyList(),
    /** Comparar o dono do pedido por aqui, nunca pelo nome. */
    val requesterId: Long = 0L,
    val requesterDepartment: String = "",
    val registeredAt: Long = 0L,
    val dueAt: Long = 0L,
    val pickedUpAt: Long? = null,         // null = por levantar
    val cancelledAt: Long? = null,
    val returnedAt: Long? = null,
    /** Técnico que registou a recepção. */
    val receivedByName: String? = null,
    val problems: List<ProblemReport> = emptyList(),
) {
    val summary: String
        get() = equipment.first().name + if (equipment.size > 1) " e mais ${equipment.size - 1}" else ""
    val dueLabel: String
        get() = if (delivery == DeliveryStatus.ATRASADA)
            "Atrasado há $overdueDays ${if (overdueDays == 1) "dia" else "dias"}. Devolva hoje."
        else "Devolver até $dueDate, $dueTime"
    fun problemsOf(item: Equipment): List<ProblemReport> = problems.filter { it.equipmentId == item.id }
    val registeredKey: Int get() = dateKey(registeredDate)
    val dueKey: Int get() = dateKey(dueDate)
}

private fun dateKey(d: String): Int {
    val p = d.split("/")
    return p[2].toInt() * 10000 + p[1].toInt() * 100 + p[0].toInt()
}

data class UserSettings(val remindersInOffice: Boolean = true, val overdueAlerts: Boolean = true)

sealed interface AuthResult {
    data class Success(val user: UserProfile) : AuthResult
    data class Failure(val message: String, val onEmailField: Boolean = false) : AuthResult

    /** Primeira entrada com Google: falta escolher o departamento. */
    data object NeedsDepartment : AuthResult
}
