package ao.co.isptec.aplm.geskitinfo.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.core.isInstitutionalEmail
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.data.remote.GoogleSignInResult
import ao.co.isptec.aplm.geskitinfo.data.repository.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val emailError: String? = null,
    val formError: String? = null,
    val infoMessage: String? = null,
    val offline: Boolean = false,
    val loggedInRole: ProfileRole? = null,
    /** Conta Google nova: o ecrã abre a escolha do departamento. */
    val needsDepartment: Boolean = false,
) {
    val canSubmit: Boolean get() = email.isNotBlank() && password.isNotBlank() && !loading && !offline
}

class LoginViewModel(
    private val auth: AuthRepository = ServiceLocator.auth,
    status: AppStatusRepository = ServiceLocator.status,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> =
        combine(_state, status.connection) { s, c -> s.copy(offline = c == ConnectionMode.OFFLINE) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoginUiState())

    fun onEmailChange(v: String) = _state.update { it.copy(email = v, emailError = null, formError = null) }
    fun onPasswordChange(v: String) = _state.update { it.copy(password = v, formError = null) }

    fun onForgotPassword() = _state.update {
        it.copy(infoMessage = "Contacte o balcão do DTI para repor a palavra-passe institucional.")
    }

    fun login() {
        val s = _state.value
        if (!s.email.isInstitutionalEmail()) {
            _state.update { it.copy(emailError = "Use o email @isptec.co.ao.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, formError = null, infoMessage = null) }
            when (val r = auth.login(s.email, s.password)) {
                is AuthResult.Success -> _state.update { it.copy(loading = false, loggedInRole = r.user.role) }
                is AuthResult.Failure -> _state.update { it.copy(loading = false, formError = r.message) }
                AuthResult.NeedsDepartment -> _state.update { it.copy(loading = false) } // só acontece com Google
            }
        }
    }

    private var googleToken: String? = null

    fun onGoogleStarted() = _state.update { it.copy(loading = true, formError = null, infoMessage = null) }

    fun onGoogleResult(result: GoogleSignInResult) {
        when (result) {
            is GoogleSignInResult.Success -> { googleToken = result.idToken; sendGoogleToken(null) }
            is GoogleSignInResult.Failure -> _state.update { it.copy(loading = false, formError = result.message) }
            GoogleSignInResult.Cancelled -> _state.update { it.copy(loading = false) }
        }
    }

    /** O ecrã do departamento já abriu. */
    fun onDepartmentRequested() = _state.update { it.copy(needsDepartment = false) }

    fun onDepartmentChosen(department: String) = sendGoogleToken(department)

    private fun sendGoogleToken(department: String?) {
        val token = googleToken ?: return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, formError = null) }
            when (val r = auth.loginWithGoogle(token, department)) {
                is AuthResult.Success -> {
                    googleToken = null
                    _state.update { it.copy(loading = false, loggedInRole = r.user.role) }
                }
                is AuthResult.Failure -> _state.update { it.copy(loading = false, formError = r.message) }
                AuthResult.NeedsDepartment -> _state.update { it.copy(loading = false, needsDepartment = true) }
            }
        }
    }

    fun onNavigated() = _state.update { it.copy(loggedInRole = null) }
}