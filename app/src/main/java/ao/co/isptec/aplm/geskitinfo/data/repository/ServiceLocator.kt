package ao.co.isptec.aplm.geskitinfo.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import ao.co.isptec.aplm.geskitinfo.data.local.*
import ao.co.isptec.aplm.geskitinfo.data.mock.MockRepository

object ServiceLocator {
    lateinit var auth: AuthRepository
        private set
    lateinit var orders: OrderRepository
        private set

    /** Ainda no MockRepository: ligação, notificações por ler e definições. */
    val status: AppStatusRepository get() = MockRepository

    fun init(context: Context) {
        if (::auth.isInitialized) return
        val helper = GesKitDbHelper(context)
        val orderDao = OrderDao(helper)
        val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        auth = LocalAuthRepository(UserDao(helper), if (debuggable) DemoSeeder(helper, orderDao) else null)
        orders = LocalOrderRepository(orderDao, auth)
    }
}