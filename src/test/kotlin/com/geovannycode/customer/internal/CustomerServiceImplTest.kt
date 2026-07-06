package com.geovannycode.customer.internal

import com.geovannycode.customer.api.CustomerRequest
import com.geovannycode.customer.api.DuplicateEmailException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class CustomerServiceImplTest {

    private val repository: CustomerRepository = mock()
    private lateinit var service: CustomerServiceImpl

    @BeforeEach
    fun setUp() {
        service = CustomerServiceImpl(repository)
    }

    @Test
    fun `should create customer and return id`() {
        val request = CustomerRequest(
            nombre = "Juan García",
            email = "Juan@Example.com",
            telefono = "+573001234567",
            apellido = "Pérez",
            direccion = "Calle 123 #45-67"
        )
        whenever(repository.existsByEmailIgnoreCase("juan@example.com")).thenReturn(false)
        whenever(repository.save(any())).thenAnswer { it.arguments[0] as Customer }

        val response = service.create(request)

        assertThat(response.id).isNotNull()
        val captor = argumentCaptor<Customer>()
        verify(repository).save(captor.capture())
        assertThat(captor.firstValue.email).isEqualTo("juan@example.com")
        assertThat(captor.firstValue.nombre).isEqualTo("Juan García")
        assertThat(captor.firstValue.apellido).isEqualTo("Pérez")
        assertThat(captor.firstValue.direccion).isEqualTo("Calle 123 #45-67")
    }

    @Test
    fun `should throw DuplicateEmailException on duplicate email`() {
        val request = CustomerRequest(
            nombre = "Juan García",
            email = "juan@example.com",
            telefono = "+573001234567",
            apellido = "Pérez",
            direccion = "Calle 123 #45-67"
        )
        whenever(repository.existsByEmailIgnoreCase("juan@example.com")).thenReturn(true)

        assertThrows<DuplicateEmailException> {
            service.create(request)
        }
        verify(repository, never()).save(any())
    }
}
