package ao.co.isptec.aplm.geskitinfo.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import ao.co.isptec.aplm.geskitinfo.data.local.dao.EquipmentDao
import ao.co.isptec.aplm.geskitinfo.data.local.dao.OrderDao
import ao.co.isptec.aplm.geskitinfo.data.local.dao.UserDao
import ao.co.isptec.aplm.geskitinfo.data.local.entity.EquipmentEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.LocationEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.LocationWifiIdEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.NotificationEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderEventEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.OrderItemEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.ProblemReportEntity
import ao.co.isptec.aplm.geskitinfo.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class, EquipmentEntity::class,
        OrderEntity::class, OrderItemEntity::class, OrderEventEntity::class,
        ProblemReportEntity::class, LocationEntity::class, LocationWifiIdEntity::class,
        NotificationEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class GesKitDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun equipmentDao(): EquipmentDao
    abstract fun orderDao(): OrderDao

    companion object {
        /** Ficheiro novo: o "geskitinfo.db" antigo era do SQLiteOpenHelper e não é lido pelo Room. */
        const val NAME = "geskitinfo-room.db"
    }
}
