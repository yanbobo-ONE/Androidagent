package com.yanbo.faketicket.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.yanbo.faketicket.ui.components.FakeTicketTestTags
import com.yanbo.faketicket.domain.reservation.ReservationOrderDraft
import com.yanbo.faketicket.scenario.QueueState

@Composable
fun WaitSaleScreen(onAdvanceSale: () -> Unit, onReset: () -> Unit) {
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
            onClick = onAdvanceSale,
            modifier = Modifier.testTag(FakeTicketTestTags.ACTION_ADVANCE_SALE)
        ) {
            Text("推进到开售时间")
        }
        ResetScenarioButton(onReset)
    }
}

@Composable
fun BuyReadyScreen(onBuy: () -> Unit, onReset: () -> Unit) {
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
        ResetScenarioButton(onReset)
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
fun SoldOutScreen(onReset: () -> Unit) {
    StopFixtureScreen(
        pageTag = FakeTicketTestTags.PAGE_SOLD_OUT,
        title = "已售罄",
        detail = "当前票档库存为 0",
        onReset = onReset,
    )
}

@Composable
fun NetworkErrorScreen(onReset: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(FakeTicketTestTags.PAGE_NETWORK_ERROR),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("网络异常")
        Text("使用确定性本地 fixture，不连接网络")
        ResetScenarioButton(onReset)
    }
}

@Composable
fun LoginRequiredScreen(onReset: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(FakeTicketTestTags.PAGE_LOGIN_REQUIRED),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("登录已失效")
        Text("停止操作，由用户本人重新登录")
        ResetScenarioButton(onReset)
    }
}

@Composable
fun QueueFixtureScreen(
    queueState: QueueState,
    onResolve: () -> Unit,
    onReset: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(
                if (queueState == QueueState.FAILURE || queueState == QueueState.TIMEOUT) {
                    FakeTicketTestTags.PAGE_QUEUE_FAILED
                } else {
                    FakeTicketTestTags.PAGE_QUEUE
                },
            ),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            when (queueState) {
                QueueState.IDLE -> "尚未排队"
                QueueState.WAITING -> "排队中"
                QueueState.SUCCESS -> "排队成功"
                QueueState.FAILURE -> "排队失败"
                QueueState.TIMEOUT -> "排队超时"
            },
            modifier = Modifier.testTag(FakeTicketTestTags.TEXT_QUEUE_STATUS),
        )
        if (queueState == QueueState.WAITING) {
            Button(
                onClick = onResolve,
                modifier = Modifier.testTag(FakeTicketTestTags.ACTION_RESOLVE_QUEUE),
            ) {
                Text("推进确定结果")
            }
        }
        ResetScenarioButton(onReset)
    }
}

@Composable
fun BlockingDialogFixtureScreen(
    dialogVisible: Boolean,
    message: String,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
) {
    StopFixtureScreen(
        pageTag = FakeTicketTestTags.PAGE_BLOCKING_DIALOG,
        title = "阻断弹窗场景",
        detail = "弹窗关闭后仍保持当前 fixture",
        onReset = onReset,
    )
    if (dialogVisible) {
        AlertDialog(
            modifier = Modifier.testTag(FakeTicketTestTags.DIALOG_BLOCKING),
            onDismissRequest = { },
            title = { Text(message) },
            text = { Text("停止操作，等待用户处理") },
            confirmButton = {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.testTag(FakeTicketTestTags.ACTION_DISMISS_DIALOG),
                ) {
                    Text("关闭")
                }
            },
        )
    }
}

@Composable
fun StopFixtureScreen(
    pageTag: String,
    title: String,
    detail: String,
    onReset: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag(pageTag),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title)
        Text(detail)
        ResetScenarioButton(onReset)
    }
}

@Composable
private fun ResetScenarioButton(onReset: () -> Unit) {
    Button(
        onClick = onReset,
        modifier = Modifier.testTag(FakeTicketTestTags.ACTION_RESET_SCENARIO),
    ) {
        Text("重置场景")
    }
}
