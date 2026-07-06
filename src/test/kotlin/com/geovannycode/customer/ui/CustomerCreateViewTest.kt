package com.geovannycode.customer.ui

import com.geovannycode.customer.api.CustomerService
import com.github.mvysny.kaributesting.v10.MockVaadin
import com.github.mvysny.kaributesting.v10._get
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.textfield.TextField
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

class CustomerCreateViewTest {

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
    fun `view has nombre email telefono fields and submit button`() {
        val view = CustomerCreateView(customerService)

        view._get<TextField> { label = "Nombre" }
        view._get<TextField> { label = "Email" }
        view._get<TextField> { label = "Teléfono" }
        view._get<TextField> { label = "Apellido" }
        view._get<TextField> { label = "Dirección" }
        view._get<Button> { text = "Crear cliente" }
    }
}
