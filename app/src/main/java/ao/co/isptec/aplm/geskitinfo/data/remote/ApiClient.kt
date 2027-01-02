package ao.co.isptec.aplm.geskitinfo.data.remote

import ao.co.isptec.aplm.geskitinfo.core.OperationException
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Erro com mensagem pronta a mostrar. code = 0 quando não houve resposta do servidor. */
class ApiException(val code: Int, message: String) : OperationException(message)

/** Único sítio da app que fala HTTP. Corre sempre fora da UI thread. */
class ApiClient(
    private val baseUrl: String,
    private val sessionId: () -> String?,
    private val onSessionExpired: (String) -> Unit,
) {
    suspend fun get(path: String): JSONObject = parse { JSONObject(send("GET", path, null)) }

    suspend fun getList(path: String): JSONArray = parse { JSONArray(send("GET", path, null)) }

    suspend fun post(path: String, body: JSONObject? = null): JSONObject =
        parse { send("POST", path, body).let { if (it.isBlank()) JSONObject() else JSONObject(it) } }

    suspend fun put(path: String, body: JSONObject): JSONObject = parse { JSONObject(send("PUT", path, body)) }

    /** Logout: a sessão local já foi apagada, por isso o ID vem de fora. */
    suspend fun postWithSession(path: String, session: String) {
        send("POST", path, null, session)
    }

    private inline fun <T> parse(block: () -> T): T = try {
        block()
    } catch (e: JSONException) {
        throw ApiException(0, "Resposta inesperada do servidor.")
    }

    private suspend fun send(
        method: String, path: String, body: JSONObject?, session: String? = sessionId(),
    ): String = withContext(Dispatchers.IO) {
        val connection = URL(baseUrl + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            session?.let { connection.setRequestProperty("X-Session-Id", it) }
            if (method != "GET") {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write((body?.toString() ?: "").toByteArray()) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code in 200..299) return@withContext text

            if (code == 401 && session != null) onSessionExpired(session)
            throw ApiException(code, errorMessage(text))
        } catch (e: IOException) {
            throw ApiException(0, "Sem ligação ao servidor. Verifique a rede e tente de novo.")
        } finally {
            connection.disconnect()
        }
    }

    private fun errorMessage(text: String): String = try {
        JSONObject(text).getString("message")
    } catch (e: JSONException) {
        "O servidor não conseguiu responder. Tente de novo."
    }
}
