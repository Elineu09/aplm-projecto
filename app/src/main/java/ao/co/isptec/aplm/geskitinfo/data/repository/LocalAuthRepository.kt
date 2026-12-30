package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.core.isInstitutionalEmail
import ao.co.isptec.aplm.geskitinfo.core.isValidPassword
import ao.co.isptec.aplm.geskitinfo.data.local.DemoSeeder
import ao.co.isptec.aplm.geskitinfo.data.local.PasswordHasher
import ao.co.isptec.aplm.geskitinfo.data.local.dao.UserDao
import ao.co.isptec.aplm.geskitinfo.data.local.entity.UserEntity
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

    override suspend fun emailExists(email: String): Boolean = users.exists(email.trim())

    // O Room trata das suas próprias threads; Dispatchers.Default é para o cálculo do hash.
    override suspend fun login(email: String, password: String): AuthResult = withContext(Dispatchers.Default) {
        val row = users.findByEmail(email.trim())
        if (row == null || !PasswordHasher.verify(password, row.passwordSalt, row.passwordHash)) {
            return@withContext AuthResult.Failure("Email ou palavra-passe incorrectos. Verifique e tente de novo.")
        }
        val profile = row.toModel()
        _currentUser.value = profile
        AuthResult.Success(profile)
    }

    override suspend fun register(name: String, email: String, department: String, password: String): AuthResult =
        withContext(Dispatchers.Default) {
            val key = email.trim().lowercase()
            if (!key.isInstitutionalEmail()) return@withContext AuthResult.Failure("Use o email @isptec.co.ao.", true)
            if (!password.isValidPassword()) return@withContext AuthResult.Failure("Mínimo 8 caracteres, com número.")
            val salt = PasswordHasher.newSalt()
            val user = UserEntity(
                email = key, name = name.trim(), department = department, role = ProfileRole.SOLICITANTE,
                passwordHash = PasswordHasher.hash(password, salt), passwordSalt = salt,
                createdAt = System.currentTimeMillis(),
            )
            val id = users.insert(user)
            if (id == -1L) return@withContext AuthResult.Failure("Este email já tem conta.", true)
            demoSeeder?.seedOrdersFor(id)
            AuthResult.Success(user.copy(id = id).toModel())
        }

    // Google fica para mais tarde
    override suspend fun loginWithGoogle(): AuthResult =
        AuthResult.Failure("Entrar com Google ainda não está disponível.")
    override suspend fun registerWithGoogle(): AuthResult =
        AuthResult.Failure("Registar com Google ainda não está disponível.")

    override fun logout() { _currentUser.value = null }
}