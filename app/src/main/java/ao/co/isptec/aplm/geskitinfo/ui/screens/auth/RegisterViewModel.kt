package ao.co.isptec.aplm.geskitinfo.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.core.*
import ao.co.isptec.aplm.geskitinfo.data.model.AuthResult
import ao.co.isptec.aplm.geskitinfo.data.repository.AuthRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val department: String? = null,
    val password: String = "",
    val confirm: String = "",
    val loading: Boolean = false,
    val emailError: String? = null,
    val formError: String? = null,
    val showDepartmentSheet: Boolean = false,
    val registered: Boolean = false,
) {
    val strength: Int get() = passwordStrength(password)
    val confirmError: String? get() = if (confirm.isNotEmpty() && confirm != password) "As palavras-passe não coincidem." else null
    val canSubmit: Boolean
        get() = name.isNotBlank() && email.isInstitutionalEmail() && emailError == null &&
                department != null && password.isValidPassword() && confirm == password && !loading
}

class RegisterViewModel(private val auth: AuthRepository = ServiceLocator.auth) : ViewModel() {

    val departments: List<String> = auth.departments

    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun onName(v: String) = _state.update { it.copy(name = v, formError = null) }
    fun onEmail(v: String) = _state.update { it.copy(email = v, emailError = null, formError = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, formError = null) }
    fun onConfirm(v: String) = _state.update { it.copy(confirm = v, formError = null) }

    fun onEmailFocusLost() {
        val e = _state.value.email
        if (e.isBlank()) return
        if (!e.isInstitutionalEmail()) {
            _state.update { it.copy(emailError = "Use o email @isptec.co.ao.") }
            return
        }
        viewModelScope.launch {
            if (auth.emailExists(e)) _state.update { it.copy(emailError = "Este email já tem conta.") }
        }
    }

    fun openDepartmentSheet() = _state.update { it.copy(showDepartmentSheet = true) }
    fun closeDepartmentSheet() = _state.update { it.copy(showDepartmentSheet = false) }
    fun onDepartmentSelected(d: String) = _state.update { it.copy(department = d, showDepartmentSheet = false) }

    fun submit() {
        val s = _state.value
        viewModelScope.launch {
            _state.update { it.copy(loading = true, formError = null) }
            when (val r = auth.register(s.name, s.email, s.department!!, s.password)) {
                is AuthResult.Success -> _state.update { it.copy(loading = false, registered = true) }
                is AuthResult.Failure -> _state.update {
                    if (r.onEmailField) it.copy(loading = false, emailError = r.message)
                    else it.copy(loading = false, formError = "Não foi possível criar a conta. Verifique os campos e tente de novo.")
                }
            }
        }
    }

    fun registerWithGoogle() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            auth.registerWithGoogle()
            _state.update { it.copy(loading = false, registered = true) }
        }
    }
}