package com.geovannycode.customer.api

import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.UUID

@WebMvcTest(CustomerController::class)
class CustomerControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var customerService: CustomerService

    @Test
    fun `POST valid request returns 201 with id`() {
        val id = UUID.randomUUID()
        whenever(customerService.create(any())).thenReturn(CustomerResponse(id = id))

        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"nombre":"Juan García","email":"juan@example.com","telefono":"+573001234567","apellido":"Pérez","direccion":"Calle 123 #45-67"}"""
                )
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").value(id.toString()))
            .andExpect(header().string("Location", "/api/customers/$id"))
    }

    @Test
    fun `POST blank nombre returns 400 with ProblemDetail`() {
        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"nombre":"","email":"juan@example.com","telefono":"+573001234567"}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
    }

    @Test
    fun `POST blank email returns 400 with ProblemDetail`() {
        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"nombre":"Juan García","email":"","telefono":"+573001234567"}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
    }

    @Test
    fun `POST invalid email format returns 400`() {
        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"nombre":"Juan García","email":"not-an-email","telefono":"+573001234567"}""")
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `POST blank telefono returns 400 with ProblemDetail`() {
        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"nombre":"Juan García","email":"juan@example.com","telefono":""}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
    }

    @Test
    fun `POST invalid telefono chars returns 400`() {
        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"nombre":"Juan García","email":"juan@example.com","telefono":"300-123-4567"}""")
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `POST nombre too long returns 400`() {
        val longNombre = "A".repeat(256)
        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"nombre":"$longNombre","email":"juan@example.com","telefono":"+573001234567"}""")
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `POST telefono too long returns 400`() {
        val longTelefono = "1".repeat(21)
        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"nombre":"Juan García","email":"juan@example.com","telefono":"$longTelefono"}""")
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `POST blank apellido returns 400 with ProblemDetail`() {
        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"nombre":"Juan García","email":"juan@example.com","telefono":"+573001234567","apellido":"","direccion":"Calle 123 #45-67"}"""
                )
        )
            .andExpect(status().isBadRequest)
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
    }

    @Test
    fun `POST apellido too long returns 400`() {
        val longApellido = "A".repeat(256)
        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"nombre":"Juan García","email":"juan@example.com","telefono":"+573001234567","apellido":"$longApellido","direccion":"Calle 123 #45-67"}"""
                )
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `POST blank direccion returns 400 with ProblemDetail`() {
        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"nombre":"Juan García","email":"juan@example.com","telefono":"+573001234567","apellido":"Pérez","direccion":""}"""
                )
        )
            .andExpect(status().isBadRequest)
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
    }

    @Test
    fun `POST direccion too long returns 400`() {
        val longDireccion = "A".repeat(256)
        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"nombre":"Juan García","email":"juan@example.com","telefono":"+573001234567","apellido":"Pérez","direccion":"$longDireccion"}"""
                )
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `POST duplicate email returns 409 with ProblemDetail`() {
        whenever(customerService.create(any())).thenThrow(DuplicateEmailException("juan@example.com"))

        mockMvc.perform(
            post("/api/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"nombre":"Juan García","email":"juan@example.com","telefono":"+573001234567","apellido":"Pérez","direccion":"Calle 123 #45-67"}"""
                )
        )
            .andExpect(status().isConflict)
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
    }
}
