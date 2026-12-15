package com.example.entities

data class Wheel(
    var worldX: Float = 0f,
    var worldY: Float = 0f,
    var radius: Float = 0.36f,
    var spinAngleRad: Float = 0f,
    var angularVelocity: Float = 0f,
    var suspensionCompression: Float = 0f,
    var suspensionVelocity: Float = 0f,
    var isGrounded: Boolean = false,
    var groundNormalX: Float = 0f,
    var groundNormalY: Float = 1f,
)
