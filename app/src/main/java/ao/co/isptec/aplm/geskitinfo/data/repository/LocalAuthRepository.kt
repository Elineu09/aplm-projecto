package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.core.isInstitutionalEmail
import ao.co.isptec.aplm.geskitinfo.core.isValidPassword
import ao.co.isptec.aplm.geskitinfo.data.local.DemoSeeder
import ao.co.isptec.aplm.geskitinfo.data.local.PasswordHasher
import ao.co.isptec.aplm.geskitinfo.data.local.UserDao
import ao.co.isptec.aplm.geskitinfo.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class LocalAuthRepository(
    private val users: UserDao,
    private val demoSeeder: DemoSeeder?,          // null fora de debug
) : AuthRepository {

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    override val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()
    override val departments: List<String> = Departments.all

    override suspend fun emailExists(email: String): Boolean =
        withContext(Dispatchers.IO) { users.exists(email) }

    override suspend fun login(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val row = users.findByEmail(email)
        if (row == null || !PasswordHasher.verify(password, row.salt, row.hash)) {
            return@withContext AuthResult.Failure("Email ou palavra-passe incorrectos. Verifique e tente de novo.")
        }
        _currentUser.value = row.profile
        AuthResult.Success(row.profile)
    }

    override suspend fun register(name: String, email: String, department: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            val key = email.trim().lowercase()
            if (!key.isInstitutionalEmail()) return@withContext AuthResult.Failure("Use o email @isptec.co.ao.", true)
            if (!password.isValidPassword()) return@withContext AuthResult.Failure("Mínimo 8 caracteres, com número.")
            val salt = PasswordHasher.newSalt()
            val id = users.insert(
                name.trim(), key, department, ProfileRole.SOLICITANTE,
                PasswordHasher.hash(password, salt), salt,
            ) ?: return@withContext AuthResult.Failure("Este email já tem conta.", true)
            demoSeeder?.seedOrdersFor(id)
            AuthResult.Success(UserProfile(name.trim(), key, department, ProfileRole.SOLICITANTE, id))
        }

    // Google fica para mais tarde
    override suspend fun loginWithGoogle(): AuthResult =
        AuthResult.Failure("Entrar com Google ainda não está disponível.")
    override suspend fun registerWithGoogle(): AuthResult =
        AuthResult.Failure("Registar com Google ainda não está disponível.")

    override fun logout() { _currentUser.value = null }
}