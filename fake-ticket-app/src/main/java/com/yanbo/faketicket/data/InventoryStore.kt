package com.yanbo.faketicket.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class InventoryStore {
    private val mutex = Mutex()
    private val inventory = mutableMapOf(
        "tier-580" to 2,
        "tier-880" to 2
    )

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
        inventory["tier-580"] = 2
        inventory["tier-880"] = 2
    }

    fun getAll(): Map<String, Int> = inventory.toMap()
}
