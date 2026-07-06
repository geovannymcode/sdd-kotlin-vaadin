package com.geovannycode.customer.ui

import com.github.mvysny.kaributesting.v10.KaribuConfig
import com.github.mvysny.kaributesting.v10.MockVaadin
import com.github.mvysny.kaributesting.v10.Routes
import com.github.mvysny.kaributesting.v10._get
import com.vaadin.flow.component.applayout.DrawerToggle
import com.vaadin.flow.component.html.H1
import com.vaadin.flow.component.sidenav.SideNav
import com.vaadin.flow.component.sidenav.SideNavItem
import com.vaadin.flow.router.RouteConfiguration
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class MainLayoutTest {

    @BeforeEach
    fun setUp() {
        // CustomerCreateView requires a CustomerService (no no-arg constructor), so
        // MockVaadin's automatic navigation to "" on setup must be disabled here:
        // this test only inspects route registration, it never triggers a real navigation.
        KaribuConfig.initDefaultRoute = false
        MockVaadin.setup(Routes().autoDiscoverViews("com.geovannycode.customer.ui"))
    }

    @AfterEach
    fun tearDown() {
        MockVaadin.tearDown()
        KaribuConfig.initDefaultRoute = true
    }

    @Test
    fun `main layout has navbar with drawer toggle and title`() {
        val layout = MainLayout()

        layout._get<DrawerToggle>()
        val title = layout._get<H1>()
        assertThat(title.text).isEqualTo("Gestión de clientes")
    }

    @Test
    fun `main layout drawer has side nav item for crear cliente`() {
        val layout = MainLayout()

        val sideNav = layout._get<SideNav>()
        val item = sideNav._get<SideNavItem>()
        assertThat(item.label).isEqualTo("Crear cliente")
    }

    @Test
    fun `root path navigates to customer create view`() {
        val target = RouteConfiguration.forApplicationScope().getRoute("")

        assertThat(target).contains(CustomerCreateView::class.java)
    }
}
