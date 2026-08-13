package com.yanbo.faketicket.ui.discovery

import org.junit.Assert.assertEquals
import org.junit.Test

class DiscoveryContentTest {
    @Test
    fun `target performance keeps Sanya inside the three-city card`() {
        assertEquals("周杰伦【嘉年华】世界巡回演唱会", DiscoveryContent.performanceTitle)
        assertEquals(listOf("青岛", "三亚", "南京"), DiscoveryContent.cities.map { it.name })
        assertEquals(
            "12.18-12.20",
            DiscoveryContent.cities.single { it.name == "三亚" }.dateRange,
        )
        assertEquals(
            "预约抢票",
            DiscoveryContent.cities.single { it.name == "三亚" }.actionText,
        )
    }

    @Test
    fun `Sanya detail matches the approved recognition baseline`() {
        assertEquals("三亚站", DiscoveryContent.station)
        assertEquals("2026.12.18-12.20", DiscoveryContent.fullDateRange)
        assertEquals("¥580-2380", DiscoveryContent.priceRange)
        assertEquals("三亚市体育中心白鹭体育场", DiscoveryContent.venue)
    }
}
