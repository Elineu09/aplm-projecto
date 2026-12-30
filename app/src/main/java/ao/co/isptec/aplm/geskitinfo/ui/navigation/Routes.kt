package ao.co.isptec.aplm.geskitinfo.ui.navigation

import android.net.Uri
import ao.co.isptec.aplm.geskitinfo.core.CodeType

object Routes {
    const val LOGIN_PATTERN = "login?banner={banner}&variant={variant}"
    const val REGISTER = "register"
    const val HOME_REQUESTER = "home_requester"
    const val HOME_TECHNICIAN = "home_technician"
    const val ORDERS = "orders"
    const val LOCATIONS = "locations"
    const val PROFILE = "profile"
    /** Ainda sem ligação: abre a seguir ao registo Google, na etapa 3. */
    const val CHOOSE_DEPARTMENT = "choose_department"
    const val HELP_REQUESTS = "help_requests"
    const val SCAN_CODE_PATTERN = "scan_code?type={type}"
    const val RECEIVE_TRANSFER_PATTERN = "receive_transfer/{code}"
    const val RECEIVE_FROM_HELPER_PATTERN = "receive_from_helper/{code}"
    const val COMING_SOON = "coming_soon/{title}"

    fun login(banner: String? = null, variant: String? = null): String =
        if (banner == null) "login" else "login?banner=${Uri.encode(banner)}&variant=${variant ?: "info"}"

    /** [type] pré-selecciona o tipo de código; sem ele, o ecrã abre em "Pedido". */
    fun scanCode(type: CodeType? = null): String =
        if (type == null) "scan_code" else "scan_code?type=${type.name}"

    fun receiveTransfer(code: String) = "receive_transfer/${Uri.encode(code)}"
    fun receiveFromHelper(code: String) = "receive_from_helper/${Uri.encode(code)}"
    fun comingSoon(title: String) = "coming_soon/${Uri.encode(title)}"
}