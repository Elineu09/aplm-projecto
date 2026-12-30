package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.data.local.SessionStore
import ao.co.isptec.aplm.geskitinfo.data.model.AuthResult
import ao.co.isptec.aplm.geskitinfo.data.model.Departments
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile
import ao.co.isptec.aplm.geskitinfo.data.remote.ApiClient
import ao.co.isptec.aplm.geskitinfo.data.remote.ApiException
import ao.co.isptec.aplm.geskitinfo.data.remote.toUserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

class RemoteAuthRepository(
    baseUrl: String,
    private val store: SessionStore,
    private val scope: CoroutineScope,
) : AuthRepository {

    private val _currentUser = MutableStateFlow(store.user())
    override val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()
    override val departments: List<String> = Departments.all

    /** Partilhado com os outros repositórios. Uma resposta 401 termina a sessão na app. */
    val api = ApiClient(baseUrl, sessionId = { store.sessionId }, onSessionExpired = { expired ->
        if (store.sessionId == expired) clearSession()
    })

    override suspend fun login(email: String, password: String): AuthResult = attempt {
        openSession(api.post("/auth/login", JSONObject().put("email", email.trim()).put("password", password)))
    }

    override suspend fun loginWithGoogle(idToken: String, department: String?): AuthResult = attempt {
        val body = JSONObject().put("idToken", idToken)
        department?.let { body.put("department", it) }
        val response = api.post("/auth/google", body)
        if (response.getBoolean("needsDepartment")) AuthResult.NeedsDepartment else openSession(response)
    }

    override suspend fun register(name: String, email: String, department: String, password: String): AuthResult =
        attempt {
            val body = JSONObject().put("name", name.trim()).put("email", email.trim())
                .put("department", department).put("password", password)
            AuthResult.Success(api.post("/auth/register", body).toUserProfile())
        }

    /** Sai logo na app e avisa o servidor em segundo plano. */
    override fun logout() {
        val session = store.sessionId
        clearSession()
        if (session != null) scope.launch {
            try {
                api.postWithSession("/auth/logout", session)
            } catch (e: ApiException) {
                // Sem rede: a sessão já não existe neste telemóvel
            }
        }
    }

    private fun openSession(response: JSONObject): AuthResult {
        val user = response.getJSONObject("user").toUserProfile()
        store.save(response.getString("sessionId"), user)
        _currentUser.value = user
        return AuthResult.Success(user)
    }

    private fun clearSession() {
        store.clear()
        _currentUser.value = null
    }

    private suspend fun attempt(block: suspend () -> AuthResult): AuthResult = try {
        block()
    } catch (e: ApiException) {
        AuthResult.Failure(e.message, onEmailField = e.code == 409)
    }
}
