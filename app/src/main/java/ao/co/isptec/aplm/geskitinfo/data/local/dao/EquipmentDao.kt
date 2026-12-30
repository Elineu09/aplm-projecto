package ao.co.isptec.aplm.geskitinfo.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import ao.co.isptec.aplm.geskitinfo.data.local.entity.EquipmentEntity

@Dao
interface EquipmentDao {

    @Query("SELECT * FROM equipment WHERE code IN (:codes)")
    suspend fun findByCodes(codes: List<String>): List<EquipmentEntity>
}
