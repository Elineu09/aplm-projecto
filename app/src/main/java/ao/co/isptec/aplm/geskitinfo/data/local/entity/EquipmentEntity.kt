package ao.co.isptec.aplm.geskitinfo.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ao.co.isptec.aplm.geskitinfo.data.model.EquipmentType

@Entity(tableName = "equipment", indices = [Index(value = ["code"], unique = true)])
data class EquipmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val type: EquipmentType,
    val brandModel: String? = null,
    val serialNumber: String? = null,
)
