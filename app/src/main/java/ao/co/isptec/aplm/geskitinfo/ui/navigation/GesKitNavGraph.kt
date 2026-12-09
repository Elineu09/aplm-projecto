package ao.co.isptec.aplm.geskitinfo.ui.navigation

import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole
import ao.co.isptec.aplm.geskitinfo.ui.components.NavTab
import ao.co.isptec.aplm.geskitinfo.ui.screens.auth.LoginScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.auth.RegisterScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.home.RequesterHomeScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.orders.OrdersScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.placeholder.ComingSoonScreen
import ao.co.isptec.aplm.geskitinfo.ui.screens.profile.ProfileScreen
import ao.co.isptec.aplm.geskitinfo.viewmodel.GesKitAppStateViewModel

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
                onOpenOrder = { soon("Detalhes do pedido") },
            )
        }

        composable(Routes.ORDERS) {
            OrdersScreen(onNavigateTab = onTab, onOpenOrder = { soon("Detalhes do pedido") })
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
            ComingSoonScreen("Início do técnico", { navController.popBackStack() }, NavTab.INICIO, onTab)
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