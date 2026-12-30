package ao.co.isptec.aplm.geskitinfo.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Um local é GPS (coordenadas e raio) ou uma lista de IDs WiFi em [LocationWifiIdEntity]. */
@Entity(
    tableName = "locations",
    foreignKeys = [ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["createdById"])],
    indices = [Index(value = ["createdById"])],
)
data class LocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Int? = null,
    val createdById: Long,
    val createdAt: Long,
)

/** O SSID de um beacon entra nesta mesma lista (RN31). */
@Entity(
    tableName = "location_wifi_ids",
    primaryKeys = ["locationId", "wifiId"],
    foreignKeys = [
        ForeignKey(
            entity = LocationEntity::class, parentColumns = ["id"], childColumns = ["locationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class LocationWifiIdEntity(val locationId: Long, val wifiId: String)
