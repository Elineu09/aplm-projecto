package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.core.OperationException
import ao.co.isptec.aplm.geskitinfo.data.model.Order
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile
import ao.co.isptec.aplm.geskitinfo.location.DtiPresence
import kotlinx.coroutines.flow.StateFlow

/**
 * Regras verificadas na app antes de chamar o servidor: perfil de técnico (RN05) e presença no DTI (RN06).
 * Fica aqui, e não nos ecrãs, para nenhum caminho as poder saltar.
 */
class GuardedLoanRepository(
    private val loans: LoanRepository,
    private val presence: DtiPresence,
    private val currentUser: StateFlow<UserProfile?>,
) : LoanRepository by loans {

    override suspend fun createOrder(
        requesterEmail: String, codes: List<String>, dueAt: Long, careNote: String?,
    ): Order {
        requireTechnician()
        presence.requireAtDti()
        return loans.createOrder(requesterEmail, codes, dueAt, careNote)
    }

    override suspend fun updateOrder(id: String, codes: List<String>, dueAt: Long, careNote: String?): Order {
        requireTechnician()
        return loans.updateOrder(id, codes, dueAt, careNote)
    }

    override suspend fun pickup(id: String): Order {
        presence.requireAtDti()
        return loans.pickup(id)
    }

    override suspend fun registerReturn(id: String): Order {
        requireTechnician()
        presence.requireAtDti()
        return loans.registerReturn(id)
    }

    private fun requireTechnician() {
        if (currentUser.value?.role != ProfileRole.TECNICO) {
            throw OperationException("Só um técnico do DTI pode fazer esta operação.")
        }
    }
}
