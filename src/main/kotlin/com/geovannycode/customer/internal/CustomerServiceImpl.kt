package com.geovannycode.customer.internal

import com.geovannycode.customer.api.CustomerRequest
import com.geovannycode.customer.api.CustomerResponse
import com.geovannycode.customer.api.CustomerService
import com.geovannycode.customer.api.DuplicateEmailException
import org.springframework.stereotype.Service

@Service
class CustomerServiceImpl(
    private val repository: CustomerRepository
) : CustomerService {

    override fun create(request: CustomerRequest): CustomerResponse {
        val normalizedEmail = request.email.lowercase()

        if (repository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw DuplicateEmailException(normalizedEmail)
        }

        val customer = Customer(
            nombre = request.nombre,
            email = normalizedEmail,
            telefono = request.telefono,
            apellido = request.apellido,
            direccion = request.direccion
        )

        val saved = repository.save(customer)
        return CustomerResponse(id = saved.id)
    }
}
