package com.geovannycode.customer.api

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class CustomerRequest(
    @field:NotBlank
    @field:Size(max = 255)
    val nombre: String,

    @field:NotBlank
    @field:Email
    @field:Size(max = 254)
    val email: String,

    @field:NotBlank
    @field:Size(max = 20)
    @field:Pattern(regexp = "^\\+?[0-9]+$")
    val telefono: String,

    @field:NotBlank
    @field:Size(max = 255)
    val apellido: String = "",

    @field:NotBlank
    @field:Size(max = 255)
    val direccion: String = ""
)
