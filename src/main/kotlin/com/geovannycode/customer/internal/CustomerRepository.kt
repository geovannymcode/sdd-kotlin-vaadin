package com.geovannycode.customer.internal

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface CustomerRepository : JpaRepository<Customer, UUID> {
    fun existsByEmailIgnoreCase(email: String): Boolean
}
