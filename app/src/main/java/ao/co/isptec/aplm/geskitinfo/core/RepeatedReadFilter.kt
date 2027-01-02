package ao.co.isptec.aplm.geskitinfo.core

/**
 * A câmara lê o mesmo QR várias vezes por segundo. Só a primeira leitura conta; o mesmo código volta a ser
 * aceite depois de sair da imagem durante [quietMs].
 */
class RepeatedReadFilter(private val quietMs: Long = 2_000) {
    private var lastText: String? = null
    private var lastSeenAt = 0L

    fun accept(text: String, now: Long): Boolean {
        val repeated = text == lastText && now - lastSeenAt < quietMs
        lastText = text
        lastSeenAt = now
        return !repeated
    }
}
