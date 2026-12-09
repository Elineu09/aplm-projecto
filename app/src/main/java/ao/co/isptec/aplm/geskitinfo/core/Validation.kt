package ao.co.isptec.aplm.geskitinfo.core

private const val DOMAIN = "@isptec.co.ao"

fun String.isInstitutionalEmail(): Boolean {
    val e = trim().lowercase()
    return e.endsWith(DOMAIN) && e.length > DOMAIN.length
}

/** Mínimo 8 caracteres, com número. */
fun String.isValidPassword(): Boolean = length >= 8 && any { it.isDigit() }

/** 0..4 */
fun passwordStrength(p: String): Int {
    var s = 0
    if (p.length >= 8) s++
    if (p.any { it.isDigit() }) s++
    if (p.any { it.isUpperCase() } && p.any { it.isLowerCase() }) s++
    if (p.any { !it.isLetterOrDigit() } || p.length >= 12) s++
    return s
}