package ao.co.isptec.aplm.geskitinfo.ui.navigation

import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.OrderSort
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole
import ao.co.isptec.aplm.geskitinfo.ui.components.NavTab
import ao.co.isptec.aplm.geskitinfo.ui.screens.auth.LoginScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.auth.RegisterScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.home.RequesterHomeScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.home.TechnicianHomeScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.home.TechnicianPreset
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.OrderDetailScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.OrdersScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.OrdersViewModel
import ao.co.isptec.aplm.geskitinfo.ui.screens.placeholder.ComingSoonScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.profile.ProfileScreen
import ao.co.isptec.aplm.geskitinfo.viewmodel.GesKitAppStateViewModel

/** Pedidos (E13) com filtros opcionais vindos do início do técnico (E06). */
private const val ORDERS_PATTERN = "orders?preset={preset}&query={query}&sort={sort}&delivery={delivery}"

/** Detalhe do pedido (E14). */
private const val ORDER_DETAIL_PATTERN = "order_detail/{orderId}"
private fun orderDetailRoute(orderId: String) = "order_detail/${Uri.encode(orderId)}"

private fun ordersRoute(
    preset: String? = null, query: String? = null,
    sort: OrderSort? = null, delivery: DeliveryStatus? = null,
): String {
    val args = buildList {
        preset?.let { add("preset=${Uri.encode(it)}") }
        query?.let { add("query=${Uri.encode(it)}") }
        sort?.let { add("sort=${it.name}") }
        delivery?.let { add("delivery=${it.name}") }
    }
    return if (args.isEmpty()) Routes.ORDERS else "${Routes.ORDERS}?${args.joinToString("&")}"
}

@Composable
fun GesKitNavGraph(
    navController: NavHostController = rememberNavController(),
    appVm: GesKitAppStateViewModel = viewModel(),
) {
    val user by appVm.user.collectAsState()
    val homeRoute = if (user?.role == ProfileRole.TECNICO) Routes.HOME_TECHNICIAN else Routes.HOME_REQUESTER

    val onTab: (NavTab) -> Unit = { tab ->
        val route = when (tab) {
            NavTab.INICIO -> homeRoute
            NavTab.PEDIDOS -> Routes.ORDERS
            NavTab.LOCAIS -> Routes.LOCATIONS
            NavTab.PERFIL -> Routes.PROFILE
        }
        navController.navigate(route) {
            popUpTo(homeRoute) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val soon: (String) -> Unit = { navController.navigate(Routes.comingSoon(it)) }

    NavHost(navController, startDestination = Routes.LOGIN_PATTERN) {

        composable(
            Routes.LOGIN_PATTERN,
            arguments = listOf(
                navArgument("banner") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("variant") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) { entry ->
            LoginScreen(
                banner = entry.arguments?.getString("banner"),
                bannerVariant = entry.arguments?.getString("variant"),
                onLoggedIn = { role ->
                    val dest = if (role == ProfileRole.TECNICO) Routes.HOME_TECHNICIAN else Routes.HOME_REQUESTER
                    navController.navigate(dest) { popUpTo(Routes.LOGIN_PATTERN) { inclusive = true } }
                },
                onCreateAccount = { navController.navigate(Routes.REGISTER) },
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                onBack = { navController.popBackStack() },
                onRegistered = {
                    navController.navigate(Routes.login("Conta criada. Já pode entrar.", "success")) {
                        popUpTo(Routes.LOGIN_PATTERN) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.HOME_REQUESTER) {
            RequesterHomeScreen(
                onNavigateTab = onTab,
                onOpenNotifications = { soon("Notificações") },
                onScanCode = { soon("Ler código") },
                onReturn = { soon("Devolver") },
                onTransfer = { soon("Repassar pedido") },
                onOpenOrder = { id -> navController.navigate(orderDetailRoute(id)) },
            )
        }

        composable(
            ORDERS_PATTERN,
            arguments = listOf(
                navArgument("preset") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("query") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("sort") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("delivery") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) { entry ->
            val ordersVm: OrdersViewModel = viewModel()
            val preset = entry.arguments?.getString("preset")
            val query = entry.arguments?.getString("query")
            val sort = entry.arguments?.getString("sort")
            val delivery = entry.arguments?.getString("delivery")

            // Só mexe nos filtros quando a navegação trouxe argumentos (E06); pelo separador não altera nada.
            LaunchedEffect(preset, query, sort, delivery) {
                if (preset != null || query != null || sort != null || delivery != null) {
                    ordersVm.clearFilters()
                    when (preset) {
                        TechnicianPreset.PENDING -> ordersVm.onStatus(OrderStatus.PENDENTE)
                        TechnicianPreset.TODAY -> {
                            ordersVm.onStatus(OrderStatus.PENDENTE)
                            ordersVm.applyFilters(OrderSort.ENTREGA, null)
                        }
                        TechnicianPreset.OVERDUE -> ordersVm.applyFilters(OrderSort.RECENTES, DeliveryStatus.ATRASADA)
                    }
                    query?.let { ordersVm.onQuery(it) }
                    if (sort != null || delivery != null) {
                        ordersVm.applyFilters(
                            sort?.let { runCatching { OrderSort.valueOf(it) }.getOrNull() } ?: OrderSort.RECENTES,
                            delivery?.let { runCatching { DeliveryStatus.valueOf(it) }.getOrNull() },
                        )
                    }
                }
            }
            OrdersScreen(onNavigateTab = onTab, onOpenOrder = { id -> navController.navigate(orderDetailRoute(id)) }, vm = ordersVm)
        }

        composable(Routes.PROFILE) {
            ProfileScreen(
                onNavigateTab = onTab,
                onLoggedOut = {
                    navController.navigate(Routes.login()) { popUpTo(navController.graph.id) { inclusive = true } }
                },
            )
        }

        composable(Routes.HOME_TECHNICIAN) {
            TechnicianHomeScreen(
                onNavigateTab = onTab,
                onOpenNotifications = { soon("Notificações") },
                onNewOrder = { soon("Novo pedido") },
                onReceiveEquipment = { soon("Receber equipamento") },
                onOpenTodayRow = { preset ->
                    navController.navigate(ordersRoute(preset = preset)) { launchSingleTop = true }
                },
                onSearch = { q ->
                    navController.navigate(ordersRoute(query = q)) { launchSingleTop = true }
                },
                onApplyFilters = { sort, delivery ->
                    navController.navigate(ordersRoute(sort = sort, delivery = delivery)) { launchSingleTop = true }
                },
                onSeeAll = { onTab(NavTab.PEDIDOS) },
                onOpenMovement = { id -> navController.navigate(orderDetailRoute(id)) },
            )
        }
        composable(
            ORDER_DETAIL_PATTERN,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
        ) { entry ->
            OrderDetailScreen(
                orderId = entry.arguments?.getString("orderId").orEmpty(),
                onBack = { navController.popBackStack() },
                onReturn = { soon("Devolver") },
                onTransfer = { soon("Repassar pedido") },
                onAskHelp = { soon("Pedir ajuda para devolver") },
                onReceive = { soon("Receber equipamento") },
            )
        }
        composable(Routes.LOCATIONS) {
            ComingSoonScreen("Locais", { navController.popBackStack() }, NavTab.LOCAIS, onTab)
        }
        composable(
            Routes.COMING_SOON,
            arguments = listOf(navArgument("title") { type = NavType.StringType }),
        ) { entry ->
            ComingSoonScreen(entry.arguments?.getString("title").orEmpty(), { navController.popBackStack() })
        }
    }
}