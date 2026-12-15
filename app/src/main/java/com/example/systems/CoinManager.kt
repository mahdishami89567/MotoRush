package com.example.systems

object CoinManager {
    fun canAfford(balance: Int, cost: Int): Boolean = cost >= 0 && balance >= cost

    fun spend(balance: Int, cost: Int): Int? {
        if (!canAfford(balance, cost)) return null
        return balance - cost
    }

    fun credit(balance: Int, amount: Int): Int {
        if (amount <= 0) return balance
        return balance + amount
    }
}
