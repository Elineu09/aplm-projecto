package ao.co.isptec.aplm.geskitinfo.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ao.co.isptec.aplm.geskitinfo.data.model.ProblemType

@Entity(
    tableName = "problem_reports",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class, parentColumns = ["id"], childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(entity = EquipmentEntity::class, parentColumns = ["id"], childColumns = ["equipmentId"]),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["reporterId"]),
    ],
    indices = [Index(value = ["orderId"]), Index(value = ["equipmentId"]), Index(value = ["reporterId"])],
)
data class ProblemReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val equipmentId: Long,
    val reporterId: Long,
    val type: ProblemType,
    val description: String,
    val reportedAt: Long,
)
