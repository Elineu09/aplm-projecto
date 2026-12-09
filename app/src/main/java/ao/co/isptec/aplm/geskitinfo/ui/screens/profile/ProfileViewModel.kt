package ao.co.isptec.aplm.geskitinfo.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.*
import ao.co.isptec.aplm.geskitinfo.data.repository.*
import kotlinx.coroutines.flow.*

data class ProfileUiState(
    val user: UserProfile? = null,
    val connection: ConnectionMode = ConnectionMode.ONLINE,
    val settings: UserSettings = UserSettings(),
    val info: String? = null,
)

class ProfileViewModel(
    private val auth: AuthRepository = MockRepository,
    private val status: AppStatusRepository = MockRepository,
) : ViewModel() {

    private val _info = MutableStateFlow<String?>(null)

    val state: StateFlow<ProfileUiState> = combine(
        auth.currentUser, status.connection, status.settings, _info
    ) { user, conn, settings, info -> ProfileUiState(user, conn, settings, info) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun setRemindersInOffice(v: Boolean) = status.setRemindersInOffice(v)
    fun setOverdueAlerts(v: Boolean) = status.setOverdueAlerts(v)
    fun showInfo(message: String) { _info.value = message }
    fun dismissInfo() { _info.value = null }
    fun logout() = auth.logout()
}