CREATE SEQUENCE user_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE cafeteria_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE product_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE menu_position_id_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE order_id_seq START WITH 1 INCREMENT BY 10;
CREATE SEQUENCE order_item_id_seq START WITH 1 INCREMENT BY 10;

CREATE TABLE users (
    id            BIGINT PRIMARY KEY,
    keycloak_id   UUID NOT NULL UNIQUE,
    username      VARCHAR(255) NOT NULL UNIQUE,
    email         VARCHAR(255) NOT NULL UNIQUE,
    first_name    VARCHAR(255) NOT NULL,
    last_name     VARCHAR(255) NOT NULL,
    role          VARCHAR(50)
);

CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    title       VARCHAR(255),
    description VARCHAR(1024)
);

CREATE TABLE products (
    id          BIGINT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    name        VARCHAR(255),
    picture_url VARCHAR(1024),
    description VARCHAR(2048),
    CONSTRAINT fk_products_category
        FOREIGN KEY (category_id) REFERENCES categories(id)
);

CREATE TABLE cafeterias (
    id        BIGINT PRIMARY KEY,
    seller_id BIGINT NOT NULL,
    title     VARCHAR(255),
    address   VARCHAR(512),
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE menu_positions (
    id              BIGINT PRIMARY KEY,
    product_id      BIGINT NOT NULL,
    cafeteria_id    BIGINT NOT NULL,
    available_count INTEGER,
    price           NUMERIC(19, 2),
    CONSTRAINT product_menu_position_constraint
        UNIQUE (product_id, cafeteria_id),
    CONSTRAINT fk_menu_positions_product
        FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT fk_menu_positions_cafeteria
        FOREIGN KEY (cafeteria_id) REFERENCES cafeterias(id) ON DELETE CASCADE
);

CREATE TABLE orders (
    id                BIGINT PRIMARY KEY,
    cafeteria_id      BIGINT NOT NULL,
    cafeteria_address VARCHAR(512) NOT NULL,
    client_id         BIGINT NOT NULL,
    client_name       VARCHAR(255) NOT NULL,
    pickup_time       TIMESTAMP,
    status            VARCHAR(50)
);

CREATE TABLE order_items (
    id             BIGINT PRIMARY KEY,
    order_id       BIGINT NOT NULL,
    product_id     BIGINT NOT NULL,
    product_name   VARCHAR(255) NOT NULL,
    price_per_unit NUMERIC(19, 2) NOT NULL,
    count          INTEGER NOT NULL,
    total_price    NUMERIC(19, 2) NOT NULL DEFAULT 0,
    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
);