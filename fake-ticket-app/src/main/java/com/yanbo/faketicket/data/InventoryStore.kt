package com.yanbo.faketicket.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class InventoryStore {
    private val mutex = Mutex()
    private val initialInventory = listOf(580, 780, 980, 1280, 1680, 1980, 2380)
        .associate { price -> "tier-$price" to 2 }
    private val inventory = initialInventory.toMutableMap()

    suspend fun getStock(tierId: String): Int = mutex.withLock {
        inventory[tierId] ?: 0
    }

    suspend fun hasStock(tierId: String): Boolean = mutex.withLock {
        (inventory[tierId] ?: 0) > 0
    }

    suspend fun tryDeduct(tierId: String, quantity: Int): Boolean = mutex.withLock {
        val current = inventory[tierId] ?: 0
        if (current >= quantity) {
            inventory[tierId] = current - quantity
            true
        } else {
            false
        }
    }

    suspend fun reset() = mutex.withLock {
        inventory.clear()
        inventory.putAll(initialInventory)
    }

    suspend fun clear() = mutex.withLock {
        inventory.keys.forEach { tierId -> inventory[tierId] = 0 }
    }

    fun getAll(): Map<String, Int> = inventory.toMap()
}
