package com.example.entities

data class Coin(
    val x: Float,
    val y: Float,
    val value: Int = 5,
    val radius: Float = 0.42f,
    val bobPhase: Float = 0f,
    var collected: Boolean = false,
)
