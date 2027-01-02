package ao.co.isptec.aplm.geskitinfo.data.repository

import android.content.Context
import ao.co.isptec.aplm.geskitinfo.BuildConfig
import ao.co.isptec.aplm.geskitinfo.data.local.SessionStore
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository
import ao.co.isptec.aplm.geskitinfo.location.DtiPresence
import ao.co.isptec.aplm.geskitinfo.location.LocationManagerSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

object ServiceLocator {
    lateinit var auth: AuthRepository
        private set
    lateinit var orders: OrderRepository
        private set
    lateinit var loans: LoanRepository
        private set

    /** Ainda no MockRepository: ligação, notificações por ler e definições. */
    val status: AppStatusRepository get() = MockRepository

    fun init(context: Context) {
        if (::auth.isInitialized) return
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val remoteAuth = RemoteAuthRepository(BuildConfig.SERVER_URL, SessionStore(context), scope)
        val remoteOrders = RemoteOrderRepository(remoteAuth.api, remoteAuth.currentUser, scope)
        auth = remoteAuth
        orders = remoteOrders
        val presence = DtiPresence(
            RemoteConfigRepository(remoteAuth.api), LocationManagerSource(context.applicationContext),
        )
        loans = GuardedLoanRepository(remoteOrders, presence, remoteAuth.currentUser)
    }
}
