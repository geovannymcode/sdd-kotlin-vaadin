package com.geovannycode.customer.ui

import com.geovannycode.customer.api.CustomerService
import com.github.mvysny.kaributesting.v10.MockVaadin
import com.github.mvysny.kaributesting.v10._click
import com.github.mvysny.kaributesting.v10.expectNoNotifications
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyNoInteractions

class CustomerCreateViewValidationTest {

    private val customerService: CustomerService = mock()

    @BeforeEach
    fun setUp() {
        MockVaadin.setup()
    }

    @AfterEach
    fun tearDown() {
        MockVaadin.tearDown()
    }

    @Test
    fun `submit with blank nombre shows inline error no notification`() {
        val view = CustomerCreateView(customerService)
        view.emailField.value = "valid@example.com"
        view.telefonoField.value = "+573001234567"
        view.apellidoField.value = "Pérez"
        view.direccionField.value = "Calle 123 #45-67"
        // nombreField.value = "" por defecto

        view.submitButton._click()

        assertThat(view.nombreField.isInvalid).isTrue()
        expectNoNotifications()
        verifyNoInteractions(customerService)
    }

    @Test
    fun `submit with invalid email shows inline error`() {
        val view = CustomerCreateView(customerService)
        view.nombreField.value = "Juan García"
        view.emailField.value = "not-an-email"
        view.telefonoField.value = "+573001234567"
        view.apellidoField.value = "Pérez"
        view.direccionField.value = "Calle 123 #45-67"

        view.submitButton._click()

        assertThat(view.emailField.isInvalid).isTrue()
        assertThat(view.nombreField.isInvalid).isFalse()
    }

    @Test
    fun `submit with invalid telefono shows inline error`() {
        val view = CustomerCreateView(customerService)
        view.nombreField.value = "Juan García"
        view.emailField.value = "valid@example.com"
        view.telefonoField.value = "300-123-4567"
        view.apellidoField.value = "Pérez"
        view.direccionField.value = "Calle 123 #45-67"

        view.submitButton._click()

        assertThat(view.telefonoField.isInvalid).isTrue()
        assertThat(view.nombreField.isInvalid).isFalse()
        assertThat(view.emailField.isInvalid).isFalse()
    }

    @Test
    fun `submit with blank apellido shows inline error`() {
        val view = CustomerCreateView(customerService)
        view.nombreField.value = "Juan García"
        view.emailField.value = "valid@example.com"
        view.telefonoField.value = "+573001234567"
        view.direccionField.value = "Calle 123 #45-67"
        // apellidoField.value = "" por defecto

        view.submitButton._click()

        assertThat(view.apellidoField.isInvalid).isTrue()
        expectNoNotifications()
        verifyNoInteractions(customerService)
    }

    @Test
    fun `submit with blank direccion shows inline error`() {
        val view = CustomerCreateView(customerService)
        view.nombreField.value = "Juan García"
        view.emailField.value = "valid@example.com"
        view.telefonoField.value = "+573001234567"
        view.apellidoField.value = "Pérez"
        // direccionField.value = "" por defecto

        view.submitButton._click()

        assertThat(view.direccionField.isInvalid).isTrue()
        expectNoNotifications()
        verifyNoInteractions(customerService)
    }
}
