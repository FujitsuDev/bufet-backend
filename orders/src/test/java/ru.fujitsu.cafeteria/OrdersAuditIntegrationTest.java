package ru.fujitsu.cafeteria;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.dto.order.CreateOrderDto;
import ru.fujitsu.cafeteria.dto.order.UpdateOrderDto;
import ru.fujitsu.cafeteria.dto.order.orderitem.CreateOrderItemDto;
import ru.fujitsu.cafeteria.dto.order.orderitem.OrderItemDto;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;
import ru.fujitsu.cafeteria.exception.InvalidOrderStatusUpdateException;
import ru.fujitsu.cafeteria.exception.OrderRequestException.StockShortage;
import ru.fujitsu.cafeteria.exception.OrderRequestException;
import ru.fujitsu.cafeteria.security.auth.UserPrincipal;
import ru.fujitsu.cafeteria.service.OrderService;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = OrdersAuditIntegrationTest.Application.class, properties = {"spring.jpa.open-in-view=false", "cafeteria.seller-sync.enabled=false", "cafeteria.order-expiration.delay-ms=3600000"})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfEnvironmentVariable(named = "CAFETERIA_TEST_DATABASE_URL", matches = "jdbc:postgresql:.+")
class OrdersAuditIntegrationTest {
    @org.springframework.boot.SpringBootConfiguration
    @org.springframework.boot.autoconfigure.EnableAutoConfiguration
    @org.springframework.context.annotation.ComponentScan(basePackages = {
        "ru.fujitsu.cafeteria.service", "ru.fujitsu.cafeteria.mapper", "ru.fujitsu.cafeteria.guard"})
    static class Application {}
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    ru.fujitsu.cafeteria.client.KeycloakClient keycloak;
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    java.time.Clock clock;
    @Autowired ru.fujitsu.cafeteria.service.OrderExpiration expiration;
    private static final java.time.Instant NOW = java.time.Instant.parse("2026-11-28T10:00:00Z");


    private static final String SCHEMA = "reservation_test_" + UUID.randomUUID().toString().replace("-", "");
    private static final UserPrincipal CLIENT = principal();
    private static final UserPrincipal OTHER = principal();
    private static final UserPrincipal SELLER = principal();
    private static final Long CAFETERIA = 101L;
    private static final Long COFFEE = 201L;
    private static final Long TEA = 202L;
    private static final Long WATER = 203L;
    private static final Long COFFEE_POSITION = 301L;
    private static final Long TEA_POSITION = 302L;
    private static final Long WATER_POSITION = 303L;

    @Autowired
    OrderService service;

    @Autowired
    JdbcTemplate jdbc;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("CAFETERIA_TEST_DATABASE_URL"));
        registry.add("spring.datasource.username", () -> System.getenv("CAFETERIA_TEST_DATABASE_USER"));
        registry.add("spring.datasource.password", () -> System.getenv("CAFETERIA_TEST_DATABASE_PASSWORD"));
        registry.add("spring.datasource.hikari.connection-init-sql", () -> "SET search_path TO " + SCHEMA);
        registry.add("spring.flyway.default-schema", () -> SCHEMA);
        registry.add("spring.flyway.locations", () -> "filesystem:" + System.getProperty("cafeteria.test.migrations"));
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> SCHEMA);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @BeforeEach
    void seedMenu() {
        org.mockito.Mockito.when(clock.instant()).thenReturn(NOW);
        jdbc.execute("TRUNCATE stock_reservations, order_items, orders, menu_positions, cafeterias, products, categories");
        jdbc.update("INSERT INTO cafeterias (id, seller_id, address, is_active) VALUES (?, ?, 'Office', true)",
                CAFETERIA, SELLER.getId());
        jdbc.execute("INSERT INTO categories (id, title) VALUES (1, 'Drinks')");
        jdbc.update("INSERT INTO products (id, category_id, name) VALUES (?, 1, 'Coffee'), (?, 1, 'Tea'), (?, 1, 'Water')",
                COFFEE, TEA, WATER);
        addMenuPosition(COFFEE_POSITION, COFFEE, 5, "2.50");
        addMenuPosition(TEA_POSITION, TEA, 6, "1.50");
        addMenuPosition(WATER_POSITION, WATER, 7, "1.00");
    }

    @AfterAll
    void dropTestSchema() {
        jdbc.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
    }

    @Test
    void rejectsEmptyOrdersAndPreservesReservationsOnEmptyUpdate() {
        assertError("INVALID_ORDER_ITEM", () -> service.create(createRequest(), CLIENT));
        var order = service.create(createRequest(item(COFFEE, 2)), CLIENT);
        assertError("INVALID_ORDER_ITEM", () -> service.update(order.getId(), update(), CLIENT));
        assertThat(available(COFFEE_POSITION)).isEqualTo(3);
    }

    @Test
    void closedCafeteriaAllowsReductionButRejectsMixedIncrease() {
        var order = service.create(createRequest(item(COFFEE, 2), item(TEA, 1)), CLIENT);
        jdbc.update("UPDATE cafeterias SET is_active=false WHERE id=?", CAFETERIA);
        var coffee = order.getItems().stream().filter(i -> i.getProductId().equals(COFFEE)).findFirst().orElseThrow();
        var tea = order.getItems().stream().filter(i -> i.getProductId().equals(TEA)).findFirst().orElseThrow();
        assertError("CAFETERIA_INACTIVE", () -> service.update(order.getId(), update(
            change(coffee.getId(), COFFEE, 1), change(tea.getId(), TEA, 2)), CLIENT));
        service.update(order.getId(), update(change(coffee.getId(), COFFEE, 1)), CLIENT);
        assertThat(available(COFFEE_POSITION)).isEqualTo(4);
        assertThat(available(TEA_POSITION)).isEqualTo(6);
        service.cancelByClient(order.getId(), CLIENT);
        assertThat(available(COFFEE_POSITION)).isEqualTo(5);
    }

    @Test
    void expiresAtExactDeadlineAndCommitsReleaseDespitePaymentRejection() {
        var order = service.create(createRequest(item(COFFEE, 2)), CLIENT);
        org.mockito.Mockito.when(clock.instant()).thenReturn(NOW.plusSeconds(7200));
        assertError("ORDER_EXPIRED", () -> service.markPaid(order.getId()));
        assertThat(service.findById(order.getId()).getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(available(COFFEE_POSITION)).isEqualTo(5);
        expiration.expire(order.getId());
        assertThat(available(COFFEE_POSITION)).isEqualTo(5);
    }

    @Test
    void paymentBeforeDeadlineWinsOverLaterExpiration() {
        var order = service.create(createRequest(item(COFFEE, 2)), CLIENT);
        org.mockito.Mockito.when(clock.instant()).thenReturn(NOW.plusSeconds(7199));
        service.markPaid(order.getId());
        org.mockito.Mockito.when(clock.instant()).thenReturn(NOW.plusSeconds(7200));
        expiration.expire(order.getId());
        assertThat(service.findById(order.getId()).getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(available(COFFEE_POSITION)).isEqualTo(3);
    }

    @Test
    void expiredEditReleasesStockAndCannotExtendDeadline() {
        var order = service.create(createRequest(item(COFFEE, 2)), CLIENT);
        org.mockito.Mockito.when(clock.instant()).thenReturn(NOW.plusSeconds(7201));
        assertError("ORDER_EXPIRED", () -> service.update(order.getId(), update(change(null, COFFEE, 3)), CLIENT));
        assertThat(available(COFFEE_POSITION)).isEqualTo(5);
    }

    @Test
    void concurrentExpirationAndPaymentReleaseStockOnlyOnce() throws Exception {
        var order = service.create(createRequest(item(COFFEE, 2)), CLIENT);
        org.mockito.Mockito.when(clock.instant()).thenReturn(NOW.plusSeconds(7200));
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var payment = pool.submit(() -> {
                start.await();
                try { service.markPaid(order.getId()); }
                catch (OrderRequestException | InvalidOrderStatusUpdateException expected) { }
                return true;
            });
            var expiry = pool.submit(() -> { start.await(); expiration.expire(order.getId()); return true; });
            start.countDown();
            payment.get(10, TimeUnit.SECONDS);
            expiry.get(10, TimeUnit.SECONDS);
        }
        assertThat(service.findById(order.getId()).getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(available(COFFEE_POSITION)).isEqualTo(5);
    }

    @Test
    void listsWithoutDatesAndValidatesRanges() {
        var order = service.create(createRequest(item(COFFEE, 1)), CLIENT);
        var filter = new ru.fujitsu.cafeteria.dto.filter.OrderFilter();
        var page = org.springframework.data.domain.PageRequest.of(0, 1);
        assertThat(service.getWithPaginationByClient(page, filter, CLIENT.getId()).getTotalElements()).isEqualTo(1);
        assertThat(service.getWithPaginationBySeller(page, filter, SELLER.getId()).getTotalElements()).isEqualTo(1);
        jdbc.update("UPDATE orders SET pickup_time='2026-11-28 12:00:00' WHERE id=?", order.getId());
        filter.setPickupTimeFrom(java.time.LocalDateTime.parse("2026-11-28T11:00:00"));
        assertThat(service.getWithPaginationByClient(page, filter, CLIENT.getId()).getTotalElements()).isEqualTo(1);
        filter.setPickupTimeTo(java.time.LocalDateTime.parse("2026-11-28T13:00:00"));
        assertThat(service.getWithPaginationByClient(page, filter, CLIENT.getId()).getTotalElements()).isEqualTo(1);
        filter.setPickupTimeFrom(null);
        assertThat(service.getWithPaginationByClient(page, filter, CLIENT.getId()).getTotalElements()).isEqualTo(1);
        filter.setPickupTimeFrom(java.time.LocalDateTime.parse("2026-11-29T11:00:00"));
        assertError("INVALID_DATE_RANGE", () -> service.getWithPaginationByClient(page, filter, CLIENT.getId()));
    }

    private void addMenuPosition(Long id, Long productId, int count, String price) {
        jdbc.update("INSERT INTO menu_positions (id, product_id, cafeteria_id, available_count, price_per_unit)"
                + " VALUES (?, ?, ?, ?, ?)", id, productId, CAFETERIA, count, new BigDecimal(price));
    }

    private int available(Long position) {
        return jdbc.queryForObject("SELECT available_count FROM menu_positions WHERE id = ?", Integer.class, position);
    }

    private static void assertError(String code, Runnable request) {
        assertThatThrownBy(request::run).isInstanceOfSatisfying(OrderRequestException.class,
                error -> assertThat(error.getCode()).isEqualTo(code));
    }

    private static CreateOrderDto createRequest(CreateOrderItemDto... items) {
        CreateOrderDto dto = new CreateOrderDto();
        dto.setCafeteriaId(CAFETERIA);
        dto.setItems(List.of(items));
        return dto;
    }

    private static CreateOrderItemDto item(Long product, Integer count) {
        CreateOrderItemDto item = new CreateOrderItemDto();
        item.setProductId(product);
        item.setProductName("Client-supplied product");
        item.setCount(count);
        item.setPricePerUnit(new BigDecimal("999.00"));
        return item;
    }

    private static UpdateOrderDto update(OrderItemDto... items) {
        UpdateOrderDto dto = new UpdateOrderDto();
        dto.setItems(List.of(items));
        return dto;
    }

    private static OrderItemDto change(Long id, Long product, int count) {
        OrderItemDto item = new OrderItemDto();
        item.setId(id);
        item.setProductId(product);
        item.setCount(count);
        item.setPricePerUnit(new BigDecimal("999.00"));
        return item;
    }

    private static UserPrincipal principal() {
        return UserPrincipal.builder().id(UUID.randomUUID()).firstName("Test").lastName("User").build();
    }
}
