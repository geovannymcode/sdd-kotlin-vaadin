package com.geovannycode.customer.ui

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class CustomerFormModel(
    @field:NotBlank
    @field:Size(max = 255)
    var nombre: String = "",

    @field:NotBlank
    @field:Size(max = 255)
    var apellido: String = "",

    @field:NotBlank
    @field:Email
    @field:Size(max = 254)
    var email: String = "",

    @field:NotBlank
    @field:Size(max = 255)
    var direccion: String = "",

    @field:NotBlank
    @field:Size(max = 20)
    @field:Pattern(regexp = "^\\+?[0-9]+\$")
    var telefono: String = ""
    )
