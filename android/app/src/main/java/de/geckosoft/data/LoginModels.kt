package de.geckosoft.data

data class LoginRequest (
    val email: String,
    val password: String
)

data class LoginResponse(
    val accessToken: String
)