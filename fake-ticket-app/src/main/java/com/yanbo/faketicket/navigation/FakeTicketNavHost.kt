package com.yanbo.faketicket.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel as composeViewModel
import com.yanbo.faketicket.scenario.FakeTicketScenario
import com.yanbo.faketicket.scenario.ScenarioState
import com.yanbo.faketicket.ui.FakeTicketViewModel
import com.yanbo.faketicket.ui.components.FakeTicketTestTags
import com.yanbo.faketicket.ui.discovery.HomeDiscoveryScreen
import com.yanbo.faketicket.ui.discovery.PerformanceDetailDiscoveryScreen
import com.yanbo.faketicket.ui.discovery.ReservationSelectDiscoveryScreen
import com.yanbo.faketicket.ui.discovery.SearchResultsDiscoveryScreen
import com.yanbo.faketicket.ui.reservation.ReservationFlowViewModel
import com.yanbo.faketicket.ui.screens.BuyReadyScreen
import com.yanbo.faketicket.ui.screens.BlockingDialogFixtureScreen
import com.yanbo.faketicket.ui.screens.LoginRequiredScreen
import com.yanbo.faketicket.ui.screens.NetworkErrorScreen
import com.yanbo.faketicket.ui.screens.OrderConfirmScreen
import com.yanbo.faketicket.ui.screens.PaymentScreen
import com.yanbo.faketicket.ui.screens.SoldOutScreen
import com.yanbo.faketicket.ui.screens.SuccessScreen
import com.yanbo.faketicket.ui.screens.TicketSelectScreen
import com.yanbo.faketicket.ui.screens.WaitSaleScreen
import com.yanbo.faketicket.ui.screens.QueueFixtureScreen
import com.yanbo.faketicket.ui.screens.StopFixtureScreen

@Composable
fun FakeTicketNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    viewModel: FakeTicketViewModel? = null
) {
    val reservationViewModel: ReservationFlowViewModel = composeViewModel()
    val reservationState by reservationViewModel.uiState.collectAsState()
    val scenarioState = viewModel?.let { vm ->
        val state by vm.scenarioState.collectAsState()
        state
    } ?: ScenarioState()
    val currentScenario = scenarioState.scenario
    val resetScenarioAndReturnHome = {
        viewModel?.resetScenario()
        navController.navigate(FakeTicketRoute.HOME) {
            popUpTo(FakeTicketRoute.HOME) { inclusive = true }
            launchSingleTop = true
        }
    }

    LaunchedEffect(currentScenario) {
        when (currentScenario) {
            FakeTicketScenario.WAIT_SALE -> navController.navigate(FakeTicketRoute.WAIT_SALE)
            FakeTicketScenario.BUY_READY -> navController.navigate(FakeTicketRoute.BUY_READY)
            FakeTicketScenario.QUEUE_SUCCESS,
            FakeTicketScenario.QUEUE_FAILURE,
            FakeTicketScenario.QUEUE_TIMEOUT,
            -> navController.navigate(FakeTicketRoute.QUEUE)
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
            FakeTicketScenario.BLOCKING_DIALOG -> navController.navigate(FakeTicketRoute.BLOCKING_DIALOG)
            FakeTicketScenario.RISK_CONTROL -> navController.navigate(FakeTicketRoute.RISK_CONTROL)
            FakeTicketScenario.CAPTCHA -> navController.navigate(FakeTicketRoute.CAPTCHA)
            FakeTicketScenario.UNKNOWN_PAGE -> {
                navController.navigate(FakeTicketRoute.UNKNOWN)
            }
            FakeTicketScenario.NORMAL -> Unit
        }
    }

    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = FakeTicketRoute.HOME
    ) {
        composable(FakeTicketRoute.HOME) {
            HomeDiscoveryScreen(
                onSearch = { query ->
                    navController.navigate(FakeTicketRoute.searchResults(query))
                },
            )
        }
        composable(
            route = FakeTicketRoute.SEARCH_RESULTS_PATTERN,
            arguments = listOf(
                navArgument(FakeTicketRoute.SEARCH_QUERY) { type = NavType.StringType },
            ),
        ) { entry ->
            SearchResultsDiscoveryScreen(
                query = entry.arguments?.getString(FakeTicketRoute.SEARCH_QUERY).orEmpty(),
                onOpenSanya = {
                    navController.navigate(FakeTicketRoute.PERFORMANCE_DETAIL)
                },
            )
        }
        composable(FakeTicketRoute.PERFORMANCE_DETAIL) {
            PerformanceDetailDiscoveryScreen(
                onReserve = {
                    navController.navigate(FakeTicketRoute.RESERVATION_SELECT)
                },
            )
        }
        composable(FakeTicketRoute.RESERVATION_SELECT) {
            ReservationSelectDiscoveryScreen(
                state = reservationState,
                onEvent = reservationViewModel::onEvent,
                onConfirm = {
                    if (reservationViewModel.uiState.value.orderDraft != null) {
                        navController.navigate(FakeTicketRoute.ORDER_CONFIRM)
                    }
                },
            )
        }
        composable(FakeTicketRoute.WAIT_SALE) {
            WaitSaleScreen(
                onAdvanceSale = { viewModel?.advanceSaleFixture() },
                onReset = resetScenarioAndReturnHome,
            )
        }
        composable(FakeTicketRoute.BUY_READY) {
            BuyReadyScreen(
                onBuy = { navController.navigate(FakeTicketRoute.TICKET_SELECT) },
                onReset = resetScenarioAndReturnHome,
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
                draft = reservationState.orderDraft,
                onSubmit = { navController.navigate(FakeTicketRoute.PAYMENT) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(FakeTicketRoute.PAYMENT) {
            PaymentScreen(
                draft = reservationState.orderDraft,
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
            SoldOutScreen(onReset = resetScenarioAndReturnHome)
        }
        composable(FakeTicketRoute.NETWORK_ERROR) {
            NetworkErrorScreen(onReset = resetScenarioAndReturnHome)
        }
        composable(FakeTicketRoute.LOGIN_REQUIRED) {
            LoginRequiredScreen(onReset = resetScenarioAndReturnHome)
        }
        composable(FakeTicketRoute.QUEUE) {
            QueueFixtureScreen(
                queueState = scenarioState.queueState,
                onResolve = { viewModel?.resolveQueueFixture() },
                onReset = resetScenarioAndReturnHome,
            )
        }
        composable(FakeTicketRoute.BLOCKING_DIALOG) {
            BlockingDialogFixtureScreen(
                dialogVisible = scenarioState.dialogVisible,
                message = scenarioState.dialogMessage.orEmpty(),
                onDismiss = { viewModel?.dismissBlockingDialogFixture() },
                onReset = resetScenarioAndReturnHome,
            )
        }
        composable(FakeTicketRoute.RISK_CONTROL) {
            StopFixtureScreen(
                pageTag = FakeTicketTestTags.PAGE_RISK_CONTROL,
                title = "触发风控",
                detail = "停止所有自动操作",
                onReset = resetScenarioAndReturnHome,
            )
        }
        composable(FakeTicketRoute.CAPTCHA) {
            StopFixtureScreen(
                pageTag = FakeTicketTestTags.PAGE_CAPTCHA,
                title = "需要验证码",
                detail = "验证码只能由用户本人处理",
                onReset = resetScenarioAndReturnHome,
            )
        }
        composable(FakeTicketRoute.UNKNOWN) {
            StopFixtureScreen(
                pageTag = FakeTicketTestTags.PAGE_UNKNOWN,
                title = "未知页面",
                detail = "无法确定页面状态，停止操作",
                onReset = resetScenarioAndReturnHome,
            )
        }
    }
}
