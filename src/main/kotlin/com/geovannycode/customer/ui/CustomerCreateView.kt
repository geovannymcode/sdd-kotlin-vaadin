package com.geovannycode.customer.ui

import com.geovannycode.customer.api.CustomerRequest
import com.geovannycode.customer.api.CustomerService
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.notification.Notification
import com.vaadin.flow.component.notification.NotificationVariant
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.component.textfield.TextField
import com.vaadin.flow.data.binder.BeanValidationBinder
import com.vaadin.flow.router.Route
import com.vaadin.flow.router.RouteAlias

@Route(value = "crear-cliente", layout = MainLayout::class)
@RouteAlias(value = "", layout = MainLayout::class)
class CustomerCreateView(
    private val customerService: CustomerService
) : VerticalLayout() {

    internal val nombreField = TextField("Nombre")
    internal val apellidoField = TextField("Apellido")
    internal val emailField = TextField("Email")
    internal val direccionField = TextField("Dirección")
    internal val telefonoField = TextField("Teléfono")
    internal val submitButton = Button("Crear cliente")

    private val binder = BeanValidationBinder(CustomerFormModel::class.java)

    init {
        binder.forField(nombreField).bind("nombre")
        binder.forField(apellidoField).bind("apellido")
        binder.forField(emailField).bind("email")
        binder.forField(direccionField).bind("direccion")
        binder.forField(telefonoField).bind("telefono")

        submitButton.addClickListener {
            val model = CustomerFormModel()
            if (binder.writeBeanIfValid(model)) {
                customerService.create(
                    CustomerRequest(
                        nombre = model.nombre,
                        apellido = model.apellido,
                        email = model.email,
                        direccion = model.direccion,
                        telefono = model.telefono
                    )
                )
                val notification = Notification.show("Cliente creado correctamente", 3000, Notification.Position.TOP_CENTER)
                notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS)
                binder.readBean(CustomerFormModel())
            }
        }

        add(nombreField,  apellidoField, emailField, direccionField, telefonoField,  submitButton)
    }
}
