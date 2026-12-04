package com.example.crocanti_chiken_s5.data.remote.dto

data class LoginRequestDto(
    val correo: String,
    val clave: String
)

data class LoginResponseDto(
    val id: Int = 0,
    val token: String,
    val nombre: String,
    val correo: String,
    val rol: String
)

data class RegisterRequestDto(
    val nombre: String,
    val correo: String,
    val clave: String,
    val rol: String
)
