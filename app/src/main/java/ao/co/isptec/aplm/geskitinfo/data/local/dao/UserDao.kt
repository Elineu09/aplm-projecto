package ao.co.isptec.aplm.geskitinfo.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import ao.co.isptec.aplm.geskitinfo.data.local.entity.UserEntity
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole

@Dao
interface UserDao {

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM users WHERE email = :email)")
    suspend fun exists(email: String): Boolean

    @Query("SELECT id FROM users WHERE role = :role ORDER BY id LIMIT 1")
    suspend fun firstIdByRole(role: ProfileRole): Long?

    /** Devolve o id novo, ou -1 se o email já existir. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(user: UserEntity): Long
}
