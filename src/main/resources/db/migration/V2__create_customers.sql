CREATE TABLE customers (
    id        UUID         NOT NULL,
    nombre    VARCHAR(255) NOT NULL,
    apellido  VARCHAR(255) NOT NULL,
    email     VARCHAR(254) NOT NULL,
    telefono  VARCHAR(20)  NOT NULL,
    direccion VARCHAR(255) NOT NULL,
    CONSTRAINT pk_customers PRIMARY KEY (id),
    CONSTRAINT uq_customers_email UNIQUE (email)
);
