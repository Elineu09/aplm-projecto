package ao.co.isptec.aplm.geskitinfo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole

/** O hash e o salt saem daqui quando o login passar para o servidor (etapa 3). */
@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val email: String,
    val name: String,
    val department: String,
    val role: ProfileRole,
    val passwordHash: String,
    val passwordSalt: String,
    val createdAt: Long,
)
