package ao.co.isptec.aplm.geskitinfo.ui.navigation

import android.net.Uri

object Routes {
    const val LOGIN_PATTERN = "login?banner={banner}&variant={variant}"
    const val REGISTER = "register"
    const val HOME_REQUESTER = "home_requester"
    const val HOME_TECHNICIAN = "home_technician"
    const val ORDERS = "orders"
    const val LOCATIONS = "locations"
    const val PROFILE = "profile"
    const val COMING_SOON = "coming_soon/{title}"

    fun login(banner: String? = null, variant: String? = null): String =
        if (banner == null) "login" else "login?banner=${Uri.encode(banner)}&variant=${variant ?: "info"}"

    fun comingSoon(title: String) = "coming_soon/${Uri.encode(title)}"
}