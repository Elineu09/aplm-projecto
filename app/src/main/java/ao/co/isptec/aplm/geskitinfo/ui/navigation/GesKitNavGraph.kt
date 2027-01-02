package ao.co.isptec.aplm.geskitinfo.ui.navigation

import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ao.co.isptec.aplm.geskitinfo.core.CodeType
import ao.co.isptec.aplm.geskitinfo.data.model.DeliveryStatus
import ao.co.isptec.aplm.geskitinfo.data.model.OrderSort
import ao.co.isptec.aplm.geskitinfo.data.model.OrderStatus
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole
import ao.co.isptec.aplm.geskitinfo.ui.components.NavTab
import ao.co.isptec.aplm.geskitinfo.ui.screens.home.RequesterHomeScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.home.TechnicianHomeScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.home.TechnicianPreset
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.OrderDetailScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.OrdersScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.OrdersViewModel
import ao.co.isptec.aplm.geskitinfo.ui.screens.placeholder.ComingSoonScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.profile.ProfileScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.viewmodel.GesKitAppStateViewModel
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.pickup.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.returnflow.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.transfer.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.notifications.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.locations.*
import ao.co.isptec.aplm.geskitinfo.ui.screens.auth.*



/** Pedidos (E13) com filtros opcionais vindos do início do técnico (E06). */
private const val ORDERS_PATTERN = "orders?preset={preset}&query={query}&sort={sort}&delivery={delivery}"

/** Detalhe do pedido (E14). */
private const val ORDER_DETAIL_PATTERN = "order_detail/{orderId}"
private fun orderDetailRoute(orderId: String) = "order_detail/${Uri.encode(orderId)}"

private const val SPLASH = "splash"
private const val ONBOARDING = "onboarding"

/** Com orderId, altera um pedido já registado (RF3.5). */
private const val NEW_ORDER = "new_order"
private const val NEW_ORDER_PATTERN = "$NEW_ORDER?orderId={orderId}"
private fun editOrderRoute(orderId: String) = "$NEW_ORDER?orderId=${Uri.encode(orderId)}"

private const val ORDER_CODE_PATTERN = "order_code/{orderId}"

private const val REVIEW_PICKUP_PATTERN = "review_pickup/{orderId}"

private const val PICKUP_CONFIRMED_PATTERN = "pickup_confirmed/{orderId}?isTransfer={isTransfer}"
private fun pickupConfirmedRoute(orderId: String, isTransfer: Boolean = false) =
    "pickup_confirmed/${Uri.encode(orderId)}?isTransfer=$isTransfer"

private const val RETURN_CODE_PATTERN = "return_code/{orderId}"
private fun returnCodeRoute(orderId: String) = "return_code/${Uri.encode(orderId)}"

private const val SCAN_RETURN = "scan_return"
private const val TECH_RECEIPT_PATTERN = "tech_receipt/{orderId}"

private const val CHECK_RETURN_PATTERN = "check_return/{orderId}"
private fun checkReturnRoute(orderId: String) = "check_return/${Uri.encode(orderId)}"

private const val RETURN_COMPLETED_PATTERN = "return_completed/{orderId}"
private fun returnCompletedRoute(orderId: String) = "return_completed/${Uri.encode(orderId)}"

private const val TRANSFER_ORDER_PATTERN = "transfer_order/{orderId}"
private fun transferOrderRoute(orderId: String) = "transfer_order/${Uri.encode(orderId)}"

private const val ASK_HELP_PATTERN = "ask_help/{orderId}"
private fun askHelpRoute(orderId: String) = "ask_help/${Uri.encode(orderId)}"

private const val NOTIFICATIONS = "notifications"

private const val LOCATION_DETAIL_PATTERN = "location_detail/{locationId}"
private fun locationDetailRoute(id: String) = "location_detail/${Uri.encode(id)}"
private const val LOCATION_NEW = "location_new"

private fun techReceiptRoute(orderId: String) = "tech_receipt/${Uri.encode(orderId)}"

private fun reviewPickupRoute(orderId: String) = "review_pickup/${Uri.encode(orderId)}"

private fun orderCodeRoute(orderId: String) = "order_code/${Uri.encode(orderId)}"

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

    // Sessão terminada (logout ou 401 do servidor): volta ao login a partir de qualquer ecrã
    var hadSession by remember { mutableStateOf(false) }
    LaunchedEffect(user) {
        if (user != null) {
            hadSession = true
        } else if (hadSession) {
            hadSession = false
            navController.navigate(Routes.login()) { popUpTo(navController.graph.id) { inclusive = true } }
        }
    }

    NavHost(navController, startDestination = SPLASH) {
        composable(SPLASH) {
            SplashScreen(
                hasSession = user != null,
                onHome = { navController.navigate(homeRoute) { popUpTo(SPLASH) { inclusive = true } } },
                onOnboarding = {
                    navController.navigate(ONBOARDING) { popUpTo(SPLASH) { inclusive = true } }
                },
                onLogin = { banner ->
                    navController.navigate(if (banner == null) Routes.login() else Routes.login(banner, "info")) {
                        popUpTo(SPLASH) { inclusive = true }
                    }
                },
            )
        }
        composable(ONBOARDING) {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(Routes.login()) { popUpTo(ONBOARDING) { inclusive = true } }
                },
            )
        }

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
                onNeedsDepartment = { navController.navigate(Routes.CHOOSE_DEPARTMENT) },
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

        composable(Routes.CHOOSE_DEPARTMENT) { entry ->
            // O token da Google está no LoginViewModel, que continua vivo por baixo deste ecrã
            val loginEntry = remember(entry) { navController.getBackStackEntry(Routes.LOGIN_PATTERN) }
            val loginVm = remember(loginEntry) { ViewModelProvider(loginEntry)[LoginViewModel::class.java] }
            ChooseDepartmentScreen(
                onBack = { navController.popBackStack() },
                onConfirmed = { department ->
                    loginVm.onDepartmentChosen(department)
                    navController.popBackStack()
                },
            )
        }

        composable(Routes.HOME_REQUESTER) {
            RequesterHomeScreen(
                onNavigateTab = onTab,
                onOpenNotifications = { navController.navigate(NOTIFICATIONS) },
                onScanCode = { navController.navigate(Routes.scanCode()) },
                onOpenHelpRequests = { navController.navigate(Routes.HELP_REQUESTS) },
                onReturn = { id -> navController.navigate(returnCodeRoute(id)) },
                onTransfer = { id -> navController.navigate(transferOrderRoute(id)) },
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
                        TechnicianPreset.OVERDUE -> {
                            // Um pedido devolvido tarde também é ATRASADA; aqui só interessam os que faltam devolver.
                            ordersVm.onStatus(OrderStatus.PENDENTE)
                            ordersVm.applyFilters(OrderSort.RECENTES, DeliveryStatus.ATRASADA)
                        }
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
                onLoggedOut = {}, // a navegação é feita pelo LaunchedEffect(user)
            )
        }

        composable(Routes.HOME_TECHNICIAN) {
            TechnicianHomeScreen(
                onNavigateTab = onTab,
                onOpenNotifications = { navController.navigate(NOTIFICATIONS) },
                onNewOrder = { navController.navigate(NEW_ORDER) },
                onReceiveEquipment = { navController.navigate(SCAN_RETURN) },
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
            val orderId = entry.arguments?.getString("orderId").orEmpty()
            OrderDetailScreen(
                orderId = orderId,
                onBack = { navController.popBackStack() },
                onReturn = { navController.navigate(returnCodeRoute(orderId)) },
                onTransfer = { navController.navigate(transferOrderRoute(orderId)) },
                onAskHelp = { navController.navigate(askHelpRoute(orderId)) },
                onReceive = { navController.navigate(checkReturnRoute(orderId)) },
            )
        }
        // O registo e o código substituem-se um ao outro: o pedido vem sempre do servidor
        composable(
            NEW_ORDER_PATTERN,
            arguments = listOf(
                navArgument("orderId") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) { entry ->
            NewOrderScreen(
                orderId = entry.arguments?.getString("orderId"),
                onBack = { navController.popBackStack() },
                onSaved = { id -> navController.navigate(orderCodeRoute(id)) { popUpTo(Routes.HOME_TECHNICIAN) } },
                onCancelled = { navController.popBackStack(Routes.HOME_TECHNICIAN, inclusive = false) },
            )
        }
        composable(
            ORDER_CODE_PATTERN,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
        ) { entry ->
            val orderId = entry.arguments?.getString("orderId").orEmpty()
            OrderCodeScreen(
                orderId = orderId,
                onEdit = {
                    navController.navigate(editOrderRoute(orderId)) { popUpTo(Routes.HOME_TECHNICIAN) }
                },
                onPickedUp = {
                    navController.navigate(techReceiptRoute(orderId)) { popUpTo(Routes.HOME_TECHNICIAN) }
                },
                onCancelled = { navController.popBackStack(Routes.HOME_TECHNICIAN, inclusive = false) },
            )
        }
        composable(
            Routes.SCAN_CODE_PATTERN,
            arguments = listOf(
                navArgument("type") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) { entry ->
            ScanPickupScreen(
                onBack = { navController.popBackStack() },
                onOrder = { id -> navController.navigate(reviewPickupRoute(id)) },
                onTransfer = { code -> navController.navigate(Routes.receiveTransfer(code)) },
                onHelpReturn = { code -> navController.navigate(Routes.receiveFromHelper(code)) },
                initialType = entry.arguments?.getString("type")
                    ?.let { name -> CodeType.entries.firstOrNull { it.name == name } },
            )
        }
        composable(
            REVIEW_PICKUP_PATTERN,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
        ) { entry ->
            ReviewPickupScreen(
                orderId = entry.arguments?.getString("orderId").orEmpty(),
                onBack = { navController.popBackStack() },
                // E11 pickup_confirmed/{orderId}?isTransfer=false ainda não existe
                onConfirmed = { id ->
                    navController.navigate(pickupConfirmedRoute(id)) { popUpTo(homeRoute) }
                },
                onCancelled = { navController.popBackStack(homeRoute, inclusive = false) },
            )
        }
        composable(
            PICKUP_CONFIRMED_PATTERN,
            arguments = listOf(
                navArgument("orderId") { type = NavType.StringType },
                navArgument("isTransfer") { type = NavType.BoolType; defaultValue = false },
            ),
        ) { entry ->
            val orderId = entry.arguments?.getString("orderId").orEmpty()
            PickupConfirmedScreen(
                orderId = orderId,
                isTransfer = entry.arguments?.getBoolean("isTransfer") ?: false,
                onViewOrder = {
                    navController.navigate(orderDetailRoute(orderId)) { popUpTo(homeRoute) }
                },
                onHome = { navController.popBackStack(homeRoute, inclusive = false) },
            )
        }
        composable(
            TECH_RECEIPT_PATTERN,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
        ) { entry ->
            TechnicianReceiptScreen(
                orderId = entry.arguments?.getString("orderId").orEmpty(),
                onNewOrder = { navController.navigate(NEW_ORDER) },
                onHome = { navController.popBackStack(Routes.HOME_TECHNICIAN, inclusive = false) },
            )
        }
        composable(
            RETURN_CODE_PATTERN,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
        ) { entry ->
            val orderId = entry.arguments?.getString("orderId").orEmpty()
            ReturnCodeScreen(
                orderId = orderId,
                onBack = { navController.popBackStack() },
                onBackToOrder = {
                    if (!navController.popBackStack(ORDER_DETAIL_PATTERN, inclusive = false)) {
                        navController.navigate(orderDetailRoute(orderId))
                    }
                },
                onHome = { navController.popBackStack(homeRoute, inclusive = false) },
            )
        }
        composable(SCAN_RETURN) {
            ScanReturnScreen(
                onBack = { navController.popBackStack() },
                onFound = { id -> navController.navigate(checkReturnRoute(id)) },
            )
        }
        composable(
            CHECK_RETURN_PATTERN,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
        ) { entry ->
            CheckReturnScreen(
                orderId = entry.arguments?.getString("orderId").orEmpty(),
                onBack = { navController.popBackStack() },
                onRegistered = { id ->
                    navController.navigate(returnCompletedRoute(id)) { popUpTo(Routes.HOME_TECHNICIAN) }
                },
            )
        }
        composable(
            RETURN_COMPLETED_PATTERN,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
        ) { entry ->
            ReturnCompletedScreen(
                orderId = entry.arguments?.getString("orderId").orEmpty(),
                onReceiveAnother = {
                    navController.navigate(SCAN_RETURN) { popUpTo(Routes.HOME_TECHNICIAN) }
                },
                onHome = { navController.popBackStack(Routes.HOME_TECHNICIAN, inclusive = false) },
            )
        }
        composable(
            TRANSFER_ORDER_PATTERN,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
        ) { entry ->
            val orderId = entry.arguments?.getString("orderId").orEmpty()
            TransferOrderScreen(
                orderId = orderId,
                onBack = { navController.popBackStack() },
                onCancelled = {
                    navController.navigate(orderDetailRoute(orderId)) { popUpTo(homeRoute) }
                },
            )
        }
        composable(
            Routes.RECEIVE_TRANSFER_PATTERN,
            arguments = listOf(navArgument("code") { type = NavType.StringType }),
        ) { entry ->
            ReceiveTransferScreen(
                code = entry.arguments?.getString("code").orEmpty(),
                onBack = { navController.popBackStack() },
                onConfirmed = { id ->
                    navController.navigate(pickupConfirmedRoute(id, isTransfer = true)) {
                        popUpTo(homeRoute)
                    }
                },
                onCancelled = { navController.popBackStack(homeRoute, inclusive = false) },
            )
        }
        composable(
            ASK_HELP_PATTERN,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
        ) { entry ->
            val orderId = entry.arguments?.getString("orderId").orEmpty()
            AskHelpScreen(
                orderId = orderId,
                onBack = { navController.popBackStack() },
                onBackToOrder = {
                    if (!navController.popBackStack(ORDER_DETAIL_PATTERN, inclusive = false)) {
                        navController.navigate(orderDetailRoute(orderId))
                    }
                },
                onReceiveBack = { navController.navigate(Routes.scanCode(CodeType.HELP_RETURN)) },
            )
        }
        composable(Routes.HELP_REQUESTS) {
            HelpRequestsScreen(onBack = { navController.popBackStack() })
        }
        composable(
            Routes.RECEIVE_FROM_HELPER_PATTERN,
            arguments = listOf(navArgument("code") { type = NavType.StringType }),
        ) { entry ->
            ReceiveFromHelperScreen(
                code = entry.arguments?.getString("code").orEmpty(),
                onBack = { navController.popBackStack() },
                onHome = { navController.popBackStack(homeRoute, inclusive = false) },
            )
        }
        composable(NOTIFICATIONS) {
            NotificationsScreen(
                onBack = { navController.popBackStack() },
                onOpenOrder = { id -> navController.navigate(orderDetailRoute(id)) },
                onReturn = { id -> navController.navigate(returnCodeRoute(id)) },
            )
        }
        composable(Routes.LOCATIONS) {
            if (user?.role == ProfileRole.TECNICO) {
                LocationsScreen(
                    onNavigateTab = onTab,
                    onOpenLocation = { id -> navController.navigate(locationDetailRoute(id)) },
                    onNewLocation = { navController.navigate(LOCATION_NEW) },
                )
            } else {
                LaunchedEffect(Unit) { navController.popBackStack()}
            }
        }
        composable(
            LOCATION_DETAIL_PATTERN,
            arguments = listOf(navArgument("locationId") { type = NavType.StringType }),
        ) { entry ->
            LocationDetailScreen(
                locationId = entry.arguments?.getString("locationId").orEmpty(),
                onBack = { navController.popBackStack() },
                onDeleted = { navController.popBackStack(Routes.LOCATIONS, inclusive = false) },
            )
        }
        composable(LOCATION_NEW) {
            NewLocationScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack(Routes.LOCATIONS, inclusive = false) },
            )
        }
    }
}
