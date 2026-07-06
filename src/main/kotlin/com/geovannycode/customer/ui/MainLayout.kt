package com.geovannycode.customer.ui

import com.vaadin.flow.component.applayout.AppLayout
import com.vaadin.flow.component.applayout.DrawerToggle
import com.vaadin.flow.component.html.H1
import com.vaadin.flow.component.icon.VaadinIcon
import com.vaadin.flow.component.orderedlayout.Scroller
import com.vaadin.flow.component.sidenav.SideNav
import com.vaadin.flow.component.sidenav.SideNavItem
import com.vaadin.flow.router.Layout

@Layout
class MainLayout : AppLayout() {

    init {
        val toggle = DrawerToggle()

        val title = H1("Gestión de clientes")
        title.style.set("font-size", "1.125rem").set("margin", "0")

        val nav = SideNav()
        nav.style.set("margin", "var(--lumo-space-s)")
        nav.addItem(
            SideNavItem("Crear cliente", CustomerCreateView::class.java, VaadinIcon.USER.create())
        )

        val scroller = Scroller(nav)

        addToDrawer(scroller)
        addToNavbar(toggle, title)
    }
}
