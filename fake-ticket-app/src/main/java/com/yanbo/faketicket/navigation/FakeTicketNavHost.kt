package com.yanbo.faketicket.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.yanbo.faketicket.scenario.FakeTicketScenario
import com.yanbo.faketicket.ui.FakeTicketViewModel
import com.yanbo.faketicket.ui.screens.BuyReadyScreen
import com.yanbo.faketicket.ui.screens.DetailScreen
import com.yanbo.faketicket.ui.screens.HomeScreen
import com.yanbo.faketicket.ui.screens.LoginRequiredScreen
import com.yanbo.faketicket.ui.screens.NetworkErrorScreen
import com.yanbo.faketicket.ui.screens.OrderConfirmScreen
import com.yanbo.faketicket.ui.screens.PaymentScreen
import com.yanbo.faketicket.ui.screens.SearchResultsScreen
import com.yanbo.faketicket.ui.screens.SearchScreen
import com.yanbo.faketicket.ui.screens.SoldOutScreen
import com.yanbo.faketicket.ui.screens.SuccessScreen
import com.yanbo.faketicket.ui.screens.TicketSelectScreen
import com.yanbo.faketicket.ui.screens.WaitSaleScreen

@Composable
fun FakeTicketNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    viewModel: FakeTicketViewModel? = null
) {
    val currentRoute = viewModel?.let { vm ->
        val state by vm.scenarioState.collectAsState()
        state.scenario
    } ?: FakeTicketScenario.NORMAL

    LaunchedEffect(currentRoute) {
        when (currentRoute) {
            FakeTicketScenario.SOLD_OUT -> {
                navController.navigate(FakeTicketRoute.SOLD_OUT) {
                    popUpTo(FakeTicketRoute.HOME) { inclusive = true }
                }
            }
            FakeTicketScenario.NETWORK_ERROR -> {
                navController.navigate(FakeTicketRoute.NETWORK_ERROR) {
                    popUpTo(FakeTicketRoute.HOME) { inclusive = true }
                }
            }
            FakeTicketScenario.LOGIN_REQUIRED -> {
                navController.navigate(FakeTicketRoute.LOGIN_REQUIRED) {
                    popUpTo(FakeTicketRoute.HOME) { inclusive = true }
                }
            }
            FakeTicketScenario.UNKNOWN_PAGE -> {
                navController.navigate(FakeTicketRoute.SOLD_OUT) {
                    popUpTo(FakeTicketRoute.HOME) { inclusive = true }
                }
            }
            FakeTicketScenario.NORMAL -> {}
        }
    }

    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = FakeTicketRoute.HOME
    ) {
        composable(FakeTicketRoute.HOME) {
            HomeScreen(
                onOpenSearch = { navController.navigate(FakeTicketRoute.SEARCH) }
            )
        }
        composable(FakeTicketRoute.SEARCH) {
            SearchScreen(
                onSubmit = { navController.navigate(FakeTicketRoute.SEARCH_RESULTS) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(FakeTicketRoute.SEARCH_RESULTS) {
            SearchResultsScreen(
                onResultClick = { navController.navigate(FakeTicketRoute.DETAIL) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(FakeTicketRoute.DETAIL) {
            DetailScreen(
                onEnterSale = { navController.navigate(FakeTicketRoute.WAIT_SALE) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(FakeTicketRoute.WAIT_SALE) {
            WaitSaleScreen(
                onBuyReady = { navController.navigate(FakeTicketRoute.BUY_READY) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(FakeTicketRoute.BUY_READY) {
            BuyReadyScreen(
                onBuy = { navController.navigate(FakeTicketRoute.TICKET_SELECT) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(FakeTicketRoute.TICKET_SELECT) {
            TicketSelectScreen(
                onConfirm = { navController.navigate(FakeTicketRoute.ORDER_CONFIRM) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(FakeTicketRoute.ORDER_CONFIRM) {
            OrderConfirmScreen(
                onSubmit = { navController.navigate(FakeTicketRoute.PAYMENT) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(FakeTicketRoute.PAYMENT) {
            PaymentScreen(
                onPay = { navController.navigate(FakeTicketRoute.SUCCESS) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(FakeTicketRoute.SUCCESS) {
            SuccessScreen(
                onBackHome = {
                    navController.popBackStack(FakeTicketRoute.HOME, inclusive = false)
                }
            )
        }
        composable(FakeTicketRoute.SOLD_OUT) {
            SoldOutScreen()
        }
        composable(FakeTicketRoute.NETWORK_ERROR) {
            NetworkErrorScreen()
        }
        composable(FakeTicketRoute.LOGIN_REQUIRED) {
            LoginRequiredScreen()
        }
    }
}