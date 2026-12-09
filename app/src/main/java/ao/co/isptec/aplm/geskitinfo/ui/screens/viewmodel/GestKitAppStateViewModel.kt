package ao.co.isptec.aplm.geskitinfo.viewmodel

import androidx.lifecycle.ViewModel
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile
import ao.co.isptec.aplm.geskitinfo.data.repository.AuthRepository
import kotlinx.coroutines.flow.StateFlow

/** Estado global mínimo: quem está autenticado (para a navegação saber o perfil). */
class GesKitAppStateViewModel(auth: AuthRepository = MockRepository) : ViewModel() {
    val user: StateFlow<UserProfile?> = auth.currentUser
}