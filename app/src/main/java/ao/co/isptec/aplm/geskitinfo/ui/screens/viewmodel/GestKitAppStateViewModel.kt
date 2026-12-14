package ao.co.isptec.aplm.geskitinfo.ui.screens.viewmodel

import androidx.lifecycle.ViewModel
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile
import ao.co.isptec.aplm.geskitinfo.data.repository.AuthRepository
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator
import kotlinx.coroutines.flow.StateFlow

/** Estado global mínimo: quem está autenticado (para a navegação saber o perfil). */
class GesKitAppStateViewModel(auth: AuthRepository = ServiceLocator.auth) : ViewModel() {
    val user: StateFlow<UserProfile?> = auth.currentUser
}