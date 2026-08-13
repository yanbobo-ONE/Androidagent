package com.yanbo.faketicket.data

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InventoryStoreTest {
    @Test
    fun `initial stock covers all seven reservation tiers`() = runBlocking {
        val store = InventoryStore()
        assertEquals(
            setOf("tier-580", "tier-780", "tier-980", "tier-1280", "tier-1680", "tier-1980", "tier-2380"),
            store.getAll().keys,
        )
        assertTrue(store.getAll().values.all { it == 2 })
    }

    @Test
    fun `tryDeduct reduces stock`() = runBlocking {
        val store = InventoryStore()
        val result = store.tryDeduct("tier-580", 1)
        assertTrue(result)
        assertEquals(1, store.getStock("tier-580"))
    }

    @Test
    fun `tryDeduct fails when insufficient stock`() = runBlocking {
        val store = InventoryStore()
        val result = store.tryDeduct("tier-580", 3)
        assertFalse(result)
        assertEquals(2, store.getStock("tier-580"))
    }

    @Test
    fun `stock never goes negative`() = runBlocking {
        val store = InventoryStore()
        store.tryDeduct("tier-580", 2)
        val result = store.tryDeduct("tier-580", 1)
        assertFalse(result)
        assertEquals(0, store.getStock("tier-580"))
    }

    @Test
    fun `reset restores initial stock`() = runBlocking {
        val store = InventoryStore()
        store.tryDeduct("tier-580", 2)
        store.reset()
        assertEquals(2, store.getStock("tier-580"))
        assertTrue(store.getAll().values.all { it == 2 })
    }

    @Test
    fun `hasStock returns true when stock available`() = runBlocking {
        val store = InventoryStore()
        assertTrue(store.hasStock("tier-580"))
    }

    @Test
    fun `hasStock returns false when no stock`() = runBlocking {
        val store = InventoryStore()
        store.tryDeduct("tier-580", 2)
        assertFalse(store.hasStock("tier-580"))
    }
}
