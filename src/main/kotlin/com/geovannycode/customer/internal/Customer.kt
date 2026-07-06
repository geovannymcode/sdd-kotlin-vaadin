package com.geovannycode.customer.internal

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.util.UUID

@Entity
@Table(
    name = "customers",
    uniqueConstraints = [UniqueConstraint(name = "uq_customers_email", columnNames = ["email"])]
)
class Customer(
    @Column(nullable = false, length = 255)
    val nombre: String,
    @Column(nullable = false, length = 254)
    val email: String,
    @Column(nullable = false, length = 20)
    val telefono: String,
    @Column(nullable = false, length = 255)
    val apellido: String = "",
    @Column(nullable = false, length = 255)
    val direccion: String = "",
    @Id
    val id: UUID = UUID.randomUUID()
)
