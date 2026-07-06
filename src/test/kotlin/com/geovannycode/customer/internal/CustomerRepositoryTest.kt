package com.geovannycode.customer.internal

import com.geovannycode.TestcontainersConfiguration
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration::class)
class CustomerRepositoryTest {

    @Autowired
    private lateinit var repository: CustomerRepository

    @AfterEach
    fun cleanup() {
        repository.deleteAll()
    }

    @Test
    fun `should persist customer with all fields`() {
        val customer = Customer(
            nombre = "Juan García",
            email = "juan@example.com",
            telefono = "+573001234567",
            apellido = "Pérez",
            direccion = "Calle 123 #45-67"
        )

        val saved = repository.save(customer)

        assertThat(saved.id).isNotNull()
        assertThat(saved.nombre).isEqualTo("Juan García")
        assertThat(saved.email).isEqualTo("juan@example.com")
        assertThat(saved.telefono).isEqualTo("+573001234567")
        assertThat(saved.apellido).isEqualTo("Pérez")
        assertThat(saved.direccion).isEqualTo("Calle 123 #45-67")
    }

    @Test
    fun `should find customer by email case insensitive`() {
        repository.save(
            Customer(
                nombre = "Juan García",
                email = "juan@example.com",
                telefono = "3001234567",
                apellido = "Pérez",
                direccion = "Calle 123 #45-67"
            )
        )

        assertThat(repository.existsByEmailIgnoreCase("juan@example.com")).isTrue()
        assertThat(repository.existsByEmailIgnoreCase("JUAN@EXAMPLE.COM")).isTrue()
        assertThat(repository.existsByEmailIgnoreCase("other@example.com")).isFalse()
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    fun `should reject duplicate email at db level`() {
        try {
            repository.saveAndFlush(
                Customer(
                    nombre = "Juan García",
                    email = "dup@example.com",
                    telefono = "3001234567",
                    apellido = "Pérez",
                    direccion = "Calle 123 #45-67"
                )
            )
            assertThrows<DataIntegrityViolationException> {
                repository.saveAndFlush(
                    Customer(
                        nombre = "Otra Persona",
                        email = "dup@example.com",
                        telefono = "9876543210",
                        apellido = "Gómez",
                        direccion = "Carrera 8 #10-20"
                    )
                )
            }
        } finally {
            repository.deleteAll()
        }
    }
}
