package com.yanbo.faketicket.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.yanbo.faketicket.ui.components.FakeTicketTestTags
import com.yanbo.faketicket.domain.reservation.ReservationOrderDraft

@Composable
fun WaitSaleScreen(onBuyReady: () -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(FakeTicketTestTags.PAGE_WAIT_SALE),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("等待开售")
        Button(
            onClick = onBuyReady,
            modifier = Modifier.testTag(FakeTicketTestTags.ACTION_BUY)
        ) {
            Text("已开售")
        }
        Button(onClick = onBack) {
            Text("返回")
        }
    }
}

@Composable
fun BuyReadyScreen(onBuy: () -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(FakeTicketTestTags.PAGE_BUY_READY),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("可购买")
        Button(
            onClick = onBuy,
            modifier = Modifier.testTag(FakeTicketTestTags.ACTION_BUY)
        ) {
            Text("立即购买")
        }
        Button(onClick = onBack) {
            Text("返回")
        }
    }
}

@Composable
fun TicketSelectScreen(onConfirm: () -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(FakeTicketTestTags.PAGE_TICKET_SELECT),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("选择票档")
        Button(
            onClick = onConfirm,
            modifier = Modifier.testTag(FakeTicketTestTags.ACTION_CONFIRM_TICKET)
        ) {
            Text("确认选票")
        }
        Button(onClick = onBack) {
            Text("返回")
        }
    }
}

@Composable
fun OrderConfirmScreen(
    draft: ReservationOrderDraft?,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(FakeTicketTestTags.PAGE_ORDER_CONFIRM),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("订单确认")
        if (draft == null) {
            Text("订单信息不完整")
        } else {
            Text(draft.performanceTitle)
            Text(draft.session.displayText)
            Text("票档 ¥${draft.tier.priceYuan} × ${draft.quantity}")
            Text("票款 ¥${draft.ticketSubtotalYuan}")
            Text("服务费 ¥${draft.serviceFeeYuan}")
            Text("观演人 ${draft.attendeeProfiles.joinToString { it.displayName }}")
            Text(
                "合计 ¥${draft.totalPriceYuan}",
                modifier = Modifier.testTag(FakeTicketTestTags.TEXT_ORDER_SUMMARY),
            )
        }
        Button(
            onClick = onSubmit,
            enabled = draft != null,
            modifier = Modifier.testTag(FakeTicketTestTags.ACTION_SUBMIT_ORDER)
        ) {
            Text("提交订单")
        }
        Button(onClick = onBack) {
            Text("返回")
        }
    }
}

@Composable
fun PaymentScreen(draft: ReservationOrderDraft?, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(FakeTicketTestTags.PAGE_PAYMENT),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("订单已提交")
        Text(
            "支付请由用户本人处理",
            modifier = Modifier.testTag(FakeTicketTestTags.TEXT_PAYMENT_DISCLAIMER)
        )
        draft?.let { Text("待支付 ¥${it.totalPriceYuan}") }
        Button(onClick = onBack) {
            Text("返回复核")
        }
    }
}

@Composable
fun SuccessScreen(onBackHome: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(FakeTicketTestTags.PAGE_SUCCESS),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("购票成功")
        Text(
            "订单号：FT-000001",
            modifier = Modifier.testTag(FakeTicketTestTags.TEXT_ORDER_NUMBER)
        )
        Button(
            onClick = onBackHome,
            modifier = Modifier.testTag(FakeTicketTestTags.ACTION_BACK_HOME)
        ) {
            Text("返回首页")
        }
    }
}

@Composable
fun SoldOutScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(FakeTicketTestTags.PAGE_SOLD_OUT),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("已售罄")
    }
}

@Composable
fun NetworkErrorScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(FakeTicketTestTags.PAGE_NETWORK_ERROR),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("网络异常")
        Button(
            onClick = { },
            modifier = Modifier.testTag(FakeTicketTestTags.ACTION_RETRY_NETWORK)
        ) {
            Text("重试")
        }
    }
}

@Composable
fun LoginRequiredScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(FakeTicketTestTags.PAGE_LOGIN_REQUIRED),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("需要登录")
        Button(
            onClick = { },
            modifier = Modifier.testTag(FakeTicketTestTags.ACTION_RELOGIN)
        ) {
            Text("重新登录")
        }
    }
}
