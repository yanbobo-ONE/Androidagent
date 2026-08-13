package com.yanbo.faketicket.ui.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yanbo.faketicket.ui.components.FakeTicketTestTags

private val PageBackground = Color(0xFFF6F7F9)
private val SurfaceColor = Color(0xFFFFFFFF)
private val PrimaryText = Color(0xFF17181C)
private val SecondaryText = Color(0xFF686B73)
private val AccentRed = Color(0xFFE53B38)
private val BorderColor = Color(0xFFE4E6EB)

@Composable
fun HomeDiscoveryScreen(onSearch: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val submit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        onSearch(query.trim())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .testTag(FakeTicketTestTags.PAGE_HOME),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceColor)
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "首页",
                    color = PrimaryText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = DiscoveryContent.homeCity,
                    color = PrimaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(FakeTicketTestTags.INPUT_HOME_SEARCH),
                placeholder = { Text("搜索演出、艺人或场馆") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { if (query.isNotBlank()) submit() },
                ),
                shape = RoundedCornerShape(6.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentRed,
                    unfocusedBorderColor = BorderColor,
                    focusedContainerColor = PageBackground,
                    unfocusedContainerColor = PageBackground,
                ),
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = submit,
                enabled = query.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(FakeTicketTestTags.ACTION_HOME_SEARCH),
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
            ) {
                Text("搜索", letterSpacing = 0.sp)
            }
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
            Text(
                text = "近期热门",
                color = PrimaryText,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "演唱会  ·  音乐节  ·  话剧歌剧  ·  体育赛事",
                color = SecondaryText,
                fontSize = 14.sp,
                lineHeight = 22.sp,
            )
        }
    }
}

@Composable
fun SearchResultsDiscoveryScreen(
    query: String,
    onOpenSanya: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .testTag(FakeTicketTestTags.PAGE_SEARCH_RESULTS),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceColor)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Text(
                    text = "搜索结果",
                    color = PrimaryText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = query,
                    color = SecondaryText,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (query == DiscoveryContent.performanceTitle) {
            item {
                TargetPerformanceCard(
                    onOpenSanya = onOpenSanya,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "未找到匹配演出",
                        color = PrimaryText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "请检查演出名称后重新搜索",
                        color = SecondaryText,
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun TargetPerformanceCard(
    onOpenSanya: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag(FakeTicketTestTags.CARD_TARGET_PERFORMANCE),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = DiscoveryContent.performanceTitle,
                    color = PrimaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 25.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = DiscoveryContent.tourSummary,
                    color = SecondaryText,
                    fontSize = 13.sp,
                )
            }
            HorizontalDivider(color = BorderColor)
            DiscoveryContent.cities.forEachIndexed { index, city ->
                CityRow(city = city, onOpenSanya = onOpenSanya)
                if (index != DiscoveryContent.cities.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 16.dp),
                        color = BorderColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun CityRow(
    city: CityCardContent,
    onOpenSanya: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(start = 16.dp, end = 10.dp)
            .then(
                if (city.name == "三亚") {
                    Modifier.testTag(FakeTicketTestTags.CITY_SANYA)
                } else {
                    Modifier
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = city.name,
            modifier = Modifier.width(52.dp),
            color = PrimaryText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = city.dateRange,
            modifier = Modifier.weight(1f),
            color = SecondaryText,
            fontSize = 13.sp,
        )
        if (city.name == "三亚") {
            TextButton(
                onClick = onOpenSanya,
                modifier = Modifier
                    .width(92.dp)
                    .testTag(FakeTicketTestTags.ACTION_CITY_RESERVE),
                colors = ButtonDefaults.textButtonColors(contentColor = AccentRed),
            ) {
                Text(city.actionText, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
            }
        } else {
            Box(
                modifier = Modifier.width(92.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = city.actionText,
                    color = SecondaryText,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
fun PerformanceDetailDiscoveryScreen(onReserve: () -> Unit) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val rootModifier = Modifier
        .fillMaxSize()
        .background(PageBackground)
        .testTag(FakeTicketTestTags.PAGE_PERFORMANCE_DETAIL)

    if (isLandscape) {
        Row(modifier = rootModifier) {
            PerformanceDetailContent(modifier = Modifier.weight(1f))
            ReservePanel(
                onReserve = onReserve,
                isLandscape = true,
                modifier = Modifier
                    .fillMaxHeight()
                    .width(248.dp),
            )
        }
    } else {
        Column(modifier = rootModifier) {
            PerformanceDetailContent(modifier = Modifier.weight(1f))
            ReservePanel(
                onReserve = onReserve,
                isLandscape = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PerformanceDetailContent(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier,
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceColor)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Text(
                    text = "演出详情",
                    color = SecondaryText,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = DiscoveryContent.detailTitle,
                    modifier = Modifier.testTag(FakeTicketTestTags.TEXT_PERFORMANCE_TITLE),
                    color = PrimaryText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 30.sp,
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = DiscoveryContent.priceRange,
                    color = AccentRed,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceColor)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                DetailLine(
                    label = "城市",
                    value = DiscoveryContent.station,
                    valueModifier = Modifier.testTag(FakeTicketTestTags.TEXT_CITY),
                )
                Spacer(Modifier.height(16.dp))
                DetailLine(
                    label = "日期",
                    value = DiscoveryContent.fullDateRange,
                    valueModifier = Modifier.testTag(FakeTicketTestTags.TEXT_DATE_RANGE),
                )
                Spacer(Modifier.height(16.dp))
                DetailLine(label = "场馆", value = DiscoveryContent.venue)
            }
        }
    }
}

@Composable
private fun ReservePanel(
    onReserve: () -> Unit,
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
) {
    val panelModifier = modifier
        .background(SurfaceColor)
        .padding(horizontal = 16.dp, vertical = 12.dp)

    if (isLandscape) {
        Column(
            modifier = panelModifier,
            verticalArrangement = Arrangement.Center,
        ) {
            ReservePrompt()
            Spacer(Modifier.height(16.dp))
            ReserveButton(onReserve = onReserve, modifier = Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = panelModifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ReservePrompt(modifier = Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            ReserveButton(onReserve = onReserve, modifier = Modifier.width(132.dp))
        }
    }
}

@Composable
private fun ReservePrompt(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = DiscoveryContent.reserveAction,
            color = PrimaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "提前选票档 抢票更丝滑",
            color = SecondaryText,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun ReserveButton(
    onReserve: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onReserve,
        modifier = modifier
            .height(48.dp)
            .testTag(FakeTicketTestTags.ACTION_RESERVE_OR_BUY),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
    ) {
        Text(DiscoveryContent.reserveAction, letterSpacing = 0.sp)
    }
}

@Composable
private fun DetailLine(
    label: String,
    value: String,
    valueModifier: Modifier = Modifier,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            modifier = Modifier.width(54.dp),
            color = SecondaryText,
            fontSize = 14.sp,
        )
        Text(
            text = value,
            modifier = valueModifier.weight(1f),
            color = PrimaryText,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        )
    }
}

@Composable
fun ReservationSelectDiscoveryScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .testTag(FakeTicketTestTags.PAGE_RESERVATION_SELECT),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceColor)
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Text(
                text = "选择预约",
                color = PrimaryText,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = DiscoveryContent.detailTitle,
                color = PrimaryText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 23.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${DiscoveryContent.station}  ·  ${DiscoveryContent.fullDateRange}",
                color = SecondaryText,
                fontSize = 13.sp,
            )
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceColor)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Button(
                onClick = {},
                enabled = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(FakeTicketTestTags.ACTION_CONFIRM_RESERVATION),
                shape = RoundedCornerShape(6.dp),
            ) {
                Text("确定", letterSpacing = 0.sp)
            }
        }
    }
}
