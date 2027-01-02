package ao.co.isptec.aplm.geskitinfo.core

/** Tipos de código que o "Ler código" reconhece. O prefixo diz o que o código abre. */
enum class CodeType(val prefix: String) {
    /** Pedido registado pelo técnico, por levantar. */
    ORDER("PED-"),

    /** Repasse gerado por outro solicitante. */
    TRANSFER("REP-"),

    /** Equipamento que o Ajudador está a devolver ao solicitante. */
    HELP_RETURN("AJU-"),
}

data class ScannedCode(val type: CodeType, val number: String) {
    val value: String get() = type.prefix + number
}

private val NUMBER = Regex("\\d{4,}")

/** Devolve null se o texto lido não for um código do GesKitInfo. */
fun parseScannedCode(raw: String): ScannedCode? {
    val text = raw.trim().uppercase()
    val type = CodeType.entries.firstOrNull { text.startsWith(it.prefix) } ?: return null
    val number = text.removePrefix(type.prefix)
    return if (NUMBER.matches(number)) ScannedCode(type, number) else null
}

private val EQUIPMENT = Regex("EQ-\\d{4,}")

/** Código da etiqueta de um equipamento (ex.: EQ-0482), ou null se o QR for de outra coisa. */
fun parseEquipmentCode(raw: String): String? = raw.trim().uppercase().takeIf { EQUIPMENT.matches(it) }

/**
 * Código de repasse ou de ajuda derivado do número do pedido.
 * Provisório: quando o repasse e a ajuda forem gravados, cada um terá o seu próprio número.
 */
fun codeForOrder(type: CodeType, orderCode: String): String =
    type.prefix + orderCode.removePrefix(CodeType.ORDER.prefix)
