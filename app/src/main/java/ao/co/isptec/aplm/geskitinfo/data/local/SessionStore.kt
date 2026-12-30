package ao.co.isptec.aplm.geskitinfo.data.local

import android.content.Context
import ao.co.isptec.aplm.geskitinfo.data.model.UserProfile
import ao.co.isptec.aplm.geskitinfo.data.remote.toJson
import ao.co.isptec.aplm.geskitinfo.data.remote.toUserProfile
import org.json.JSONException
import org.json.JSONObject

/** Guarda o ID de sessão e o utilizador, para continuar com sessão ao reabrir a app. Cifrar na etapa 5. */
class SessionStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("session", Context.MODE_PRIVATE)

    val sessionId: String? get() = prefs.getString("sessionId", null)

    fun user(): UserProfile? = try {
        prefs.getString("user", null)?.let { JSONObject(it).toUserProfile() }
    } catch (e: JSONException) {
        null
    }

    fun save(sessionId: String, user: UserProfile) {
        prefs.edit().putString("sessionId", sessionId).putString("user", user.toJson().toString()).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
