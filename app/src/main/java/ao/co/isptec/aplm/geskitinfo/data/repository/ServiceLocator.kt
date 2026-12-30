package ao.co.isptec.aplm.geskitinfo.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.room.Room
import ao.co.isptec.aplm.geskitinfo.data.local.DemoSeeder
import ao.co.isptec.aplm.geskitinfo.data.local.GesKitDatabase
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
        val db = Room.databaseBuilder(context.applicationContext, GesKitDatabase::class.java, GesKitDatabase.NAME)
            .addCallback(DemoSeeder.ReferenceData)
            .build()
        val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val demoSeeder = if (debuggable) DemoSeeder(db.userDao(), db.equipmentDao(), db.orderDao()) else null
        auth = LocalAuthRepository(db.userDao(), demoSeeder)
        orders = LocalOrderRepository(db.orderDao(), auth)
    }
}