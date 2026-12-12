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
import org.springframework.test.context.ActiveProfiles;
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
import ru.fujitsu.cafeteria.service.OrderPaymentService;
import ru.fujitsu.cafeteria.service.OrderService;
import ru.fujitsu.cafeteria.service.SellerShiftService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "spring.jpa.open-in-view=false")
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfEnvironmentVariable(named = "CAFETERIA_TEST_DATABASE_URL", matches = "jdbc:postgresql:.+")
class StockReservationIntegrationTest {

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
    OrderPaymentService payments;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired SellerShiftService shifts;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("CAFETERIA_TEST_DATABASE_URL"));
        registry.add("spring.datasource.username", () -> System.getenv("CAFETERIA_TEST_DATABASE_USER"));
        registry.add("spring.datasource.password", () -> System.getenv("CAFETERIA_TEST_DATABASE_PASSWORD"));
        registry.add("spring.datasource.hikari.connection-init-sql", () -> "SET search_path TO " + SCHEMA);
        registry.add("spring.flyway.default-schema", () -> SCHEMA);
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> SCHEMA);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @BeforeEach
    void seedMenu() {
        jdbc.execute("TRUNCATE order_payments, stock_reservations, order_items, orders, menu_positions, seller_shifts, cafeteria_sellers, cafeterias, products, categories");
        jdbc.update("INSERT INTO cafeterias (id, address, is_active) VALUES (?, 'Office', true)", CAFETERIA);
        jdbc.update("INSERT INTO cafeteria_sellers (cafeteria_id, seller_id) VALUES (?, ?)", CAFETERIA, SELLER.getId());
        jdbc.update("""
                INSERT INTO users (id, username, email, first_name, last_name, role)
                VALUES (?, 'shift-seller', 'shift-seller@example.test', 'Test', 'Seller', 'SELLER')
                ON CONFLICT (id) DO NOTHING
                """, SELLER.getId());
        shifts.open(SELLER.getId(), Instant.now().minusSeconds(60), Instant.now().plusSeconds(3600));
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
    void pauseAndLastShiftBlockNewOrdersButPreserveExistingOrders() {
        Long orderId = service.create(createRequest(item(COFFEE, 1)), CLIENT).getId();
        shifts.setBreak(SELLER.getId(), true);
        assertError("CAFETERIA_INACTIVE", () -> service.create(createRequest(item(COFFEE, 1)), CLIENT));
        payments.pay(orderId, CLIENT);
        service.accept(orderId, SELLER);
        shifts.setBreak(SELLER.getId(), false);
        UUID backup = UUID.randomUUID();
        jdbc.update("INSERT INTO users (id, username, email, first_name, last_name, role) VALUES (?, ?, ?, 'Test', 'Backup', 'SELLER')",
                backup, backup.toString(), backup + "@example.test");
        jdbc.update("INSERT INTO cafeteria_sellers (cafeteria_id, seller_id) VALUES (?, ?)", CAFETERIA, backup);
        shifts.open(backup, Instant.now().minusSeconds(10), Instant.now().plusSeconds(3600));
        shifts.end(SELLER.getId());
        assertThat(shifts.running(CAFETERIA)).isTrue();
        jdbc.update("UPDATE seller_shifts SET starts_at = now() - interval '1 hour', ends_at = now() - interval '1 second' WHERE seller_id = ?", backup);
        assertError("CAFETERIA_INACTIVE", () -> service.create(createRequest(item(COFFEE, 1)), CLIENT));
        assertThat(service.findById(orderId).getStatus()).isEqualTo(OrderStatus.ACCEPTED);
    }

    @Test
    void twoAssignedSellersCanProcessTheSameOrder() {
        var colleague = principal();
        jdbc.update("INSERT INTO cafeteria_sellers (cafeteria_id, seller_id) VALUES (?, ?)", CAFETERIA, colleague.getId());
        Long orderId = service.create(createRequest(item(COFFEE, 1)), CLIENT).getId();
        payments.pay(orderId, CLIENT);
        service.accept(orderId, SELLER);
        service.ready(orderId, colleague);
        jdbc.update("DELETE FROM cafeteria_sellers WHERE seller_id=?", SELLER.getId());
        assertError("FORBIDDEN", () -> service.handOver(orderId, SELLER));
        service.handOver(orderId, colleague);
        assertThat(service.findById(orderId).getStatus()).isEqualTo(OrderStatus.DONE);
    }

    @Test
    void usesMenuSnapshotsAndReturnsExistingOrderOnRetry() {
        CreateOrderDto request = createRequest(item(COFFEE, 3), item(TEA, 1));
        request.setIdempotencyKey("checkout-1");

        Order order = service.create(request, CLIENT);
        Order replay = service.create(request, CLIENT);

        assertThat(replay.getId()).isEqualTo(order.getId());
        assertThat(replay.getStatus()).isEqualTo(OrderStatus.NOT_PAID);
        assertThat(replay.getCafeteriaAddress()).isEqualTo("Office");
        assertThat(replay.getTotalPrice()).isEqualByComparingTo("9.00");
        assertThat(replay.getItems()).allSatisfy(orderItem -> {
            assertThat(orderItem.getMenuPositionId()).isNotNull();
            assertThat(orderItem.getPricePerUnit()).isLessThan(new BigDecimal("999.00"));
        });
        assertThat(replay.getItems()).extracting("productName").containsExactlyInAnyOrder("Coffee", "Tea");
        assertThat(available(COFFEE_POSITION)).isEqualTo(2);
        assertThat(available(TEA_POSITION)).isEqualTo(5);
        assertActiveReservationsMatchItems(order.getId());

        request.setItems(List.of(item(COFFEE, 1)));
        Order otherOrder = service.create(request, OTHER);
        assertThat(otherOrder.getId()).isNotEqualTo(order.getId());
        assertThat(available(COFFEE_POSITION)).isEqualTo(1);
        assertActiveReservationsMatchItems(otherOrder.getId());
    }

    @Test
    void rejectsInactiveCafeteriaInvalidItemsDuplicatesAndMissingPositions() {
        jdbc.update("UPDATE cafeterias SET is_active = false WHERE id = ?", CAFETERIA);
        assertError("CAFETERIA_INACTIVE", () -> service.create(createRequest(item(COFFEE, 1)), CLIENT));
        jdbc.update("UPDATE cafeterias SET is_active = true WHERE id = ?", CAFETERIA);

        assertError("INVALID_ORDER_ITEM", () -> service.create(createRequest(item(COFFEE, 0)), CLIENT));
        assertError("INVALID_ORDER_ITEM", () -> service.create(createRequest(item(null, 1)), CLIENT));
        assertError("INVALID_ORDER_ITEM", () -> service.create(createRequest(item(COFFEE, null)), CLIENT));
        assertError("DUPLICATE_PRODUCT_IN_ORDER",
                () -> service.create(createRequest(item(COFFEE, 1), item(COFFEE, 2)), CLIENT));
        assertError("MENU_POSITION_NOT_FOUND", () -> service.create(createRequest(item(999L, 1)), CLIENT));

        assertThat(count("orders")).isZero();
        assertThat(count("stock_reservations")).isZero();
        assertThat(available(COFFEE_POSITION)).isEqualTo(5);
    }

    @Test
    void reportsAllShortagesAndRollsBackTheEntireOrder() {
        CreateOrderDto request = createRequest(item(WATER, 1), item(TEA, 9), item(COFFEE, 8));
        request.setIdempotencyKey("retry-after-restock");

        assertThatThrownBy(() -> service.create(request, CLIENT)).isInstanceOfSatisfying(OrderRequestException.class,
                error -> {
                    assertThat(error.getCode()).isEqualTo("INSUFFICIENT_STOCK");
                    assertThat(error.getShortages()).containsExactly(
                            new StockShortage(COFFEE_POSITION, COFFEE, 8, 5),
                            new StockShortage(TEA_POSITION, TEA, 9, 6));
                });

        assertThat(count("orders")).isZero();
        assertThat(count("order_items")).isZero();
        assertThat(count("stock_reservations")).isZero();
        assertThat(available(WATER_POSITION)).isEqualTo(7);
        request.setItems(List.of(item(WATER, 1)));
        service.create(request, CLIENT);
        assertThat(available(WATER_POSITION)).isEqualTo(6);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"NOT_PAID", "PAID", "ACCEPTED", "READY"})
    void cancellationOrRefundRestoresStockExactlyOnceFromEveryActiveStatus(OrderStatus status) {
        Long orderId = service.create(createRequest(item(COFFEE, 3)), CLIENT).getId();
        advanceTo(orderId, status);
        assertActiveReservationsMatchItems(orderId);

        assertError("FORBIDDEN", () -> service.cancelByClient(orderId, OTHER));
        assertError("FORBIDDEN", () -> service.cancelBySeller(orderId, OTHER));
        if (status == OrderStatus.NOT_PAID) {
            service.cancelBySeller(orderId, SELLER);
        } else {
            assertError("PAID_ORDER_CANNOT_BE_CANCELLED", () -> service.cancelBySeller(orderId, SELLER));
            assertError("PAID_ORDER_CANNOT_BE_CANCELLED", () -> service.cancelByClient(orderId, CLIENT));
            payments.refund(orderId);
            payments.refund(orderId);
            assertThat(jdbc.queryForObject("SELECT state FROM order_payments WHERE order_id = ?", String.class,
                    orderId)).isEqualTo("REFUNDED");
        }
        service.cancelByClient(orderId, CLIENT);

        assertThat(service.findById(orderId).getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(states(orderId)).containsExactly("RELEASED");
        assertThat(available(COFFEE_POSITION)).isEqualTo(5);
    }

    @Test
    void concurrentPaymentRequestsShareOnePaymentWithoutChangingTheReservation() throws Exception {
        Long orderId = service.create(createRequest(item(COFFEE, 3)), CLIENT).getId();
        Callable<String> pay = () -> {
            payments.pay(orderId, CLIENT);
            return "paid";
        };

        assertThat(race(pay, pay)).containsExactly("paid", "paid");
        assertThat(service.findById(orderId).getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(jdbc.queryForObject("SELECT amount FROM order_payments WHERE order_id = ?", BigDecimal.class,
                orderId)).isEqualByComparingTo("7.50");
        assertThat(states(orderId)).containsExactly("ACTIVE");
        assertThat(available(COFFEE_POSITION)).isEqualTo(2);
    }

    @Test
    void resumesPersistedPaymentAndRefundWithoutAllowingConflictingOrderChanges() {
        Long orderId = service.create(createRequest(item(COFFEE, 3)), CLIENT).getId();
        UUID chargeKey = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO order_payments (order_id, charge_key, amount, state)
                VALUES (?, ?, 7.50, 'CHARGE_PENDING')
                """, orderId, chargeKey);

        assertError("PAYMENT_IN_PROGRESS", () -> service.cancelByClient(orderId, CLIENT));
        assertError("PAYMENT_IN_PROGRESS", () -> service.update(orderId, update(), CLIENT));
        payments.pay(orderId, CLIENT);
        assertThat(jdbc.queryForObject("SELECT payment_reference FROM order_payments WHERE order_id = ?",
                String.class, orderId)).isEqualTo("test-" + chargeKey);

        service.accept(orderId, SELLER);
        service.ready(orderId, SELLER);
        UUID refundKey = UUID.randomUUID();
        jdbc.update("UPDATE order_payments SET state = 'REFUND_PENDING', refund_key = ? WHERE order_id = ?",
                refundKey, orderId);

        assertError("PAYMENT_IN_PROGRESS", () -> service.handOver(orderId, SELLER));
        payments.refund(orderId);
        assertThat(jdbc.queryForObject("SELECT refund_key FROM order_payments WHERE order_id = ?",
                UUID.class, orderId)).isEqualTo(refundKey);
        assertThat(service.findById(orderId).getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(states(orderId)).containsExactly("RELEASED");
        assertThat(available(COFFEE_POSITION)).isEqualTo(5);
    }

    @Test
    void handOverCommitsReservationAndInvalidTransitionsLeaveStockAndStatusIntact() {
        Long orderId = service.create(createRequest(item(COFFEE, 3)), CLIENT).getId();
        assertThatThrownBy(() -> service.ready(orderId, SELLER))
                .isInstanceOf(InvalidOrderStatusUpdateException.class)
                .hasMessageContaining("NOT_PAID", "READY");
        assertThat(service.findById(orderId).getStatus()).isEqualTo(OrderStatus.NOT_PAID);
        assertActiveReservationsMatchItems(orderId);

        advanceTo(orderId, OrderStatus.READY);
        int beforeHandOver = available(COFFEE_POSITION);
        service.handOver(orderId, SELLER);
        assertThatThrownBy(() -> service.cancelByClient(orderId, CLIENT))
                .isInstanceOf(InvalidOrderStatusUpdateException.class);
        assertThat(service.findById(orderId).getStatus()).isEqualTo(OrderStatus.DONE);
        assertThat(states(orderId)).containsExactly("COMMITTED");
        assertThat(available(COFFEE_POSITION)).isEqualTo(beforeHandOver);
    }

    @Test
    void updatesQuantitiesAndHandlesAddedAndRemovedItemsAtomically() {
        Order order = service.create(createRequest(item(COFFEE, 2), item(TEA, 3)), CLIENT);
        Long coffeeItem = order.getItems().getFirst().getId();

        service.update(order.getId(), update(change(coffeeItem, COFFEE, 4), change(null, WATER, 2)), CLIENT);

        assertThat(available(COFFEE_POSITION)).isEqualTo(1);
        assertThat(available(TEA_POSITION)).isEqualTo(6);
        assertThat(available(WATER_POSITION)).isEqualTo(5);
        assertThat(states(order.getId())).containsExactlyInAnyOrder("ACTIVE", "ACTIVE", "RELEASED");
        assertThat(service.findById(order.getId()).getTotalPrice()).isEqualByComparingTo("12.00");
        assertActiveReservationsMatchItems(order.getId());

        UpdateOrderDto decrease = update(change(coffeeItem, COFFEE, 1));
        service.update(order.getId(), decrease, CLIENT);
        assertThat(available(COFFEE_POSITION)).isEqualTo(4);
        assertThat(available(WATER_POSITION)).isEqualTo(7);
        assertActiveReservationsMatchItems(order.getId());
    }

    @Test
    void rejectsInvalidEditsAndRollsBackSuccessfulDeltasWhenStockIsInsufficient() {
        Order order = service.create(createRequest(item(COFFEE, 2), item(TEA, 3)), CLIENT);
        Long orderId = order.getId();
        Long coffeeItem = order.getItems().getFirst().getId();
        Long teaItem = order.getItems().getLast().getId();

        assertError("INVALID_ORDER_ITEM", () -> service.update(orderId, update(change(coffeeItem, WATER, 2)), CLIENT));
        assertError("INVALID_ORDER_ITEM", () -> service.update(orderId, new UpdateOrderDto(), CLIENT));
        assertError("INVALID_ORDER_ITEM", () -> service.update(orderId, update(change(coffeeItem, COFFEE, 0)), CLIENT));
        assertError("DUPLICATE_PRODUCT_IN_ORDER",
                () -> service.update(orderId, update(change(coffeeItem, COFFEE, 2), change(null, COFFEE, 1)), CLIENT));

        assertThatThrownBy(() -> service.update(orderId,
                update(change(coffeeItem, COFFEE, 1), change(teaItem, TEA, 7)), CLIENT))
                .isInstanceOfSatisfying(OrderRequestException.class, error ->
                        assertThat(error.getShortages()).containsExactly(new StockShortage(TEA_POSITION, TEA, 4, 3)));

        assertThat(available(COFFEE_POSITION)).isEqualTo(3);
        assertThat(available(TEA_POSITION)).isEqualTo(3);
        assertThat(service.findById(orderId).getTotalPrice()).isEqualByComparingTo("9.50");
        assertActiveReservationsMatchItems(orderId);
        payments.pay(orderId, CLIENT);
        assertError("ORDER_ITEMS_LOCKED", () -> service.update(orderId, update(), CLIENT));
    }

    @Test
    void replacesAnItemWithTheSameProductAndKeepsReservationHistory() {
        Order order = service.create(createRequest(item(COFFEE, 2)), CLIENT);
        Long originalItemId = order.getItems().getFirst().getId();
        service.update(order.getId(), update(change(null, COFFEE, 2)), CLIENT);

        assertThat(available(COFFEE_POSITION)).isEqualTo(3);
        assertThat(states(order.getId())).containsExactlyInAnyOrder("ACTIVE", "RELEASED");
        assertThat(jdbc.queryForObject("SELECT id FROM order_items WHERE order_id = ?", Long.class, order.getId()))
                .isNotEqualTo(originalItemId);
        assertThat(service.findById(order.getId()).getVersion()).isGreaterThan(order.getVersion());
        assertActiveReservationsMatchItems(order.getId());
    }

    @Test
    void concurrentOrdersCompetingForTheSameStockHaveExactlyOneWinner() throws Exception {
        List<String> outcomes = race(
                () -> createOutcome(createRequest(item(COFFEE, 4), item(TEA, 4)), CLIENT),
                () -> createOutcome(createRequest(item(TEA, 4), item(COFFEE, 4)), OTHER));

        assertThat(outcomes).containsExactlyInAnyOrder("created", "INSUFFICIENT_STOCK");
        assertThat(count("orders")).isEqualTo(1);
        assertThat(count("stock_reservations")).isEqualTo(2);
        assertThat(available(COFFEE_POSITION)).isEqualTo(1);
        assertThat(available(TEA_POSITION)).isEqualTo(2);
        assertActiveReservationsMatchItems(jdbc.queryForObject("SELECT id FROM orders", Long.class));
    }

    @Test
    void concurrentRetriesAndConcurrentCancellationsAreIdempotent() throws Exception {
        CreateOrderDto request = createRequest(item(COFFEE, 4));
        request.setIdempotencyKey("same-key");
        List<Long> orderIds = race(() -> service.create(request, CLIENT).getId(),
                () -> service.create(request, CLIENT).getId());

        Long orderId = orderIds.getFirst();
        assertThat(orderIds).containsOnly(orderId);
        assertThat(available(COFFEE_POSITION)).isEqualTo(1);
        assertThat(count("orders")).isEqualTo(1);
        assertActiveReservationsMatchItems(orderId);

        race(() -> {
            service.cancelByClient(orderId, CLIENT);
            return true;
        }, () -> {
            service.cancelBySeller(orderId, SELLER);
            return true;
        });
        assertThat(available(COFFEE_POSITION)).isEqualTo(5);
        assertThat(states(orderId)).containsExactly("RELEASED");
    }

    @Test
    void migrationBackfillsActiveOrdersAndRollsBackWhenOldStockIsInsufficient() {
        String schema = SCHEMA + "_legacy";
        try {
            flyway(schema).target("2").load().migrate();
            jdbc.execute("INSERT INTO " + schema + ".categories (id) VALUES (1)");
            jdbc.execute("INSERT INTO " + schema + ".products (id, category_id) VALUES (1, 1)");
            jdbc.execute("INSERT INTO " + schema + ".cafeterias (id) VALUES (1)");
            jdbc.execute("INSERT INTO " + schema + ".menu_positions"
                    + " (id, product_id, cafeteria_id, available_count, price_per_unit) VALUES (1, 1, 1, 2, 1)");
            jdbc.update("INSERT INTO " + schema + ".orders"
                    + " (id, cafeteria_id, cafeteria_address, client_id, client_name, status)"
                    + " VALUES (1, 1, 'Office', ?, 'Client', 'PAID'), (2, 1, 'Office', ?, 'Client', 'DONE')",
                    CLIENT.getId(), CLIENT.getId());
            jdbc.execute("INSERT INTO " + schema + ".order_items (id, order_id, product_id, product_name,"
                    + " price_per_unit, count) VALUES (1, 1, 1, 'Coffee', 1, 3), (2, 2, 1, 'Coffee', 1, 5)");

            assertThatThrownBy(() -> flyway(schema).load().migrate())
                    .isInstanceOf(FlywayException.class)
                    .hasMessageContaining("insufficient stock for existing active orders");
            assertThat(jdbc.queryForObject("SELECT available_count FROM " + schema + ".menu_positions", Integer.class))
                    .isEqualTo(2);

            jdbc.execute("UPDATE " + schema + ".menu_positions SET available_count = 4");
            flyway(schema).load().migrate();

            assertThat(jdbc.queryForObject("SELECT available_count FROM " + schema + ".menu_positions", Integer.class))
                    .isEqualTo(1);
            assertThat(jdbc.queryForList("SELECT menu_position_id FROM " + schema + ".order_items ORDER BY id",
                    Long.class)).containsExactly(1L, null);
            assertThat(jdbc.queryForList("SELECT state || ':' || quantity FROM " + schema + ".stock_reservations",
                    String.class)).containsExactly("ACTIVE:3");
        } finally {
            jdbc.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    private FluentConfiguration flyway(String schema) {
        return Flyway.configure()
                .dataSource(System.getenv("CAFETERIA_TEST_DATABASE_URL"), System.getenv("CAFETERIA_TEST_DATABASE_USER"),
                        System.getenv("CAFETERIA_TEST_DATABASE_PASSWORD"))
                .schemas(schema)
                .defaultSchema(schema);
    }

    private void addMenuPosition(Long id, Long productId, int count, String price) {
        jdbc.update("INSERT INTO menu_positions (id, product_id, cafeteria_id, available_count, price_per_unit)"
                + " VALUES (?, ?, ?, ?, ?)", id, productId, CAFETERIA, count, new BigDecimal(price));
    }

    private int available(Long position) {
        return jdbc.queryForObject("SELECT available_count FROM menu_positions WHERE id = ?", Integer.class, position);
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }

    private List<String> states(Long orderId) {
        return jdbc.queryForList("SELECT state FROM stock_reservations WHERE order_id = ?", String.class, orderId);
    }

    private void assertActiveReservationsMatchItems(Long orderId) {
        List<String> items = jdbc.queryForList("""
                SELECT menu_position_id || ':' || count FROM order_items WHERE order_id = ?
                """, String.class, orderId);
        List<String> active = jdbc.queryForList("""
                SELECT menu_position_id || ':' || sum(quantity) FROM stock_reservations
                WHERE order_id = ? AND state = 'ACTIVE' GROUP BY menu_position_id
                """, String.class, orderId);
        assertThat(items).doesNotContainNull().containsExactlyInAnyOrderElementsOf(active);
        assertThat(jdbc.queryForObject("SELECT min(available_count) FROM menu_positions", Integer.class))
                .isNotNegative();
    }

    private void advanceTo(Long id, OrderStatus status) {
        if (status == OrderStatus.NOT_PAID) {
            return;
        }
        payments.pay(id, CLIENT);
        if (status == OrderStatus.PAID) {
            return;
        }
        service.accept(id, SELLER);
        if (status == OrderStatus.READY) {
            service.ready(id, SELLER);
        }
    }

    private static void assertError(String code, Runnable request) {
        assertThatThrownBy(request::run).isInstanceOfSatisfying(OrderRequestException.class,
                error -> assertThat(error.getCode()).isEqualTo(code));
    }

    private String createOutcome(CreateOrderDto request, UserPrincipal principal) {
        try {
            service.create(request, principal);
            return "created";
        } catch (OrderRequestException error) {
            return error.getCode();
        }
    }

    private static <T> List<T> race(Callable<T> first, Callable<T> second) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var firstResult = executor.submit(awaitStart(first, ready, start));
            var secondResult = executor.submit(awaitStart(second, ready, start));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            return List.of(firstResult.get(15, TimeUnit.SECONDS), secondResult.get(15, TimeUnit.SECONDS));
        }
    }

    private static <T> Callable<T> awaitStart(Callable<T> task, CountDownLatch ready, CountDownLatch start) {
        return () -> {
            ready.countDown();
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent requests could not start");
            }
            return task.call();
        };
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
