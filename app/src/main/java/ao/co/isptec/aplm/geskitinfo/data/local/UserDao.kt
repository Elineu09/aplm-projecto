package ao.co.isptec.aplm.geskitinfo.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteConstraintException
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile

class UserDao(private val helper: GesKitDbHelper) {

    class Row(val profile: UserProfile, val hash: String, val salt: String)

    fun findByEmail(email: String): Row? =
        helper.readableDatabase.rawQuery(
            "SELECT id, email, name, department, role, password_hash, password_salt FROM users WHERE email = ? LIMIT 1",
            arrayOf(email.trim()),
        ).use { c ->
            if (!c.moveToFirst()) null
            else Row(
                profile = UserProfile(
                    name = c.getString(2), email = c.getString(1), department = c.getString(3),
                    role = ProfileRole.valueOf(c.getString(4)), id = c.getLong(0),
                ),
                hash = c.getString(5), salt = c.getString(6),
            )
        }

    fun exists(email: String): Boolean =
        helper.readableDatabase.rawQuery(
            "SELECT 1 FROM users WHERE email = ? LIMIT 1", arrayOf(email.trim())
        ).use { it.moveToFirst() }

    /** Devolve o id novo, ou null se o email já existir. */
    fun insert(name: String, email: String, department: String, role: ProfileRole, hash: String, salt: String): Long? =
        try {
            helper.writableDatabase.insertOrThrow("users", null, ContentValues().apply {
                put("email", email); put("name", name); put("department", department)
                put("role", role.name); put("password_hash", hash); put("password_salt", salt)
                put("created_at", System.currentTimeMillis())
            })
        } catch (e: SQLiteConstraintException) {
            null
        }
}