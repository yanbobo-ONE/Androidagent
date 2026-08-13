package com.yanbo.faketicket.ui.discovery

data class CityCardContent(
    val name: String,
    val dateRange: String,
    val actionText: String,
)

object DiscoveryContent {
    const val homeCity = "南京"
    const val performanceTitle = "周杰伦【嘉年华】世界巡回演唱会"
    const val tourSummary = "以下3个城市巡演中"
    const val detailTitle = "三亚·阳光 三亚 嘉年华2026周杰伦演唱会"
    const val station = "三亚站"
    const val fullDateRange = "2026.12.18-12.20"
    const val priceRange = "¥580-2380"
    const val venue = "三亚市体育中心白鹭体育场"
    const val reserveAction = "预约抢票"

    val cities = listOf(
        CityCardContent("青岛", "待公布", "预约抢票"),
        CityCardContent("三亚", "12.18-12.20", "预约抢票"),
        CityCardContent("南京", "待公布", "缺货登记"),
    )
}
