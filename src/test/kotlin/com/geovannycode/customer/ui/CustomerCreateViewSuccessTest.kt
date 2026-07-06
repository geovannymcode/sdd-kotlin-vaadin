package com.geovannycode.customer.ui

import com.geovannycode.customer.api.CustomerRequest
import com.geovannycode.customer.api.CustomerResponse
import com.geovannycode.customer.api.CustomerService
import com.github.mvysny.kaributesting.v10.MockVaadin
import com.github.mvysny.kaributesting.v10._click
import com.github.mvysny.kaributesting.v10.expectNoNotifications
import com.github.mvysny.kaributesting.v10.expectNotifications
import com.github.mvysny.kaributesting.v10.getNotifications
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.UUID

class CustomerCreateViewSuccessTest {

    private val customerService: CustomerService = mock()

    @BeforeEach
    fun setUp() {
        MockVaadin.setup()
        whenever(customerService.create(any())).thenReturn(CustomerResponse(id = UUID.randomUUID()))
    }

    @AfterEach
    fun tearDown() {
        MockVaadin.tearDown()
    }

    private fun validView(): CustomerCreateView {
        val view = CustomerCreateView(customerService)
        view.nombreField.value = "Juan García"
        view.emailField.value = "juan@example.com"
        view.telefonoField.value = "+573001234567"
        view.apellidoField.value = "Pérez"
        view.direccionField.value = "Calle 123 #45-67"
        return view
    }

    @Test
    fun `submit valid form calls customer service`() {
        val view = validView()

        view.submitButton._click()

        verify(customerService).create(
            CustomerRequest(
                nombre = "Juan García",
                email = "juan@example.com",
                telefono = "+573001234567",
                apellido = "Pérez",
                direccion = "Calle 123 #45-67"
            )
        )
    }

    @Test
    fun `submit valid form shows success notification`() {
        val view = validView()

        view.submitButton._click()

        expectNotifications("Cliente creado correctamente")
    }

    @Test
    fun `success notification is autocloseable`() {
        val view = validView()

        view.submitButton._click()

        val notification = getNotifications().single()
        assertThat(notification.duration).isGreaterThan(0)
    }

    @Test
    fun `form resets after successful creation`() {
        val view = validView()

        view.submitButton._click()

        assertThat(view.nombreField.value).isEmpty()
        assertThat(view.emailField.value).isEmpty()
        assertThat(view.telefonoField.value).isEmpty()
        assertThat(view.apellidoField.value).isEmpty()
        assertThat(view.direccionField.value).isEmpty()
    }

    @Test
    fun `invalid form does not call customer service`() {
        val view = CustomerCreateView(customerService)
        view.emailField.value = "juan@example.com"
        view.telefonoField.value = "+573001234567"
        view.apellidoField.value = "Pérez"
        view.direccionField.value = "Calle 123 #45-67"
        // nombreField blank

        view.submitButton._click()

        verify(customerService, never()).create(any())
        expectNoNotifications()
    }
}
