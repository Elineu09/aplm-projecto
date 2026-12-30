package ao.co.isptec.aplm.geskitinfo.ui.screens.auth

import androidx.lifecycle.ViewModel
import ao.co.isptec.aplm.geskitinfo.data.repository.AuthRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ChooseDepartmentUiState(
    val departments: List<String> = emptyList(),
    val selected: String? = null,
) {
    val canSubmit: Boolean get() = selected != null
}

class ChooseDepartmentViewModel(auth: AuthRepository = ServiceLocator.auth) : ViewModel() {

    private val _state = MutableStateFlow(ChooseDepartmentUiState(departments = auth.departments))
    val state: StateFlow<ChooseDepartmentUiState> = _state.asStateFlow()

    fun select(department: String) = _state.update { it.copy(selected = department) }
}
