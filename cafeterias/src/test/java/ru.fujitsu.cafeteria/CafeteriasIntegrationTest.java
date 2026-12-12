package ru.fujitsu.cafeteria;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import ru.fujitsu.cafeteria.client.KeycloakClient;
import ru.fujitsu.cafeteria.config.SecurityConfig;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.dto.cafeteria.ChangeSellerDto;
import ru.fujitsu.cafeteria.dto.product.ProductFilter;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.security.converter.JwtAuthenticationConverter;
import ru.fujitsu.cafeteria.service.*;

import java.util.*;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@SpringBootTest(classes = CafeteriasIntegrationTest.Application.class,
        properties = {"spring.jpa.hibernate.ddl-auto=validate", "spring.jpa.open-in-view=false",
                "cafeteria.seller-sync.enabled=false"})
@EnabledIfEnvironmentVariable(named = "CAFETERIA_TEST_DATABASE_URL", matches = "jdbc:postgresql:.+")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CafeteriasIntegrationTest {
    private static final String SCHEMA = "cafeterias_test_" + UUID.randomUUID().toString().replace("-", "");
    private static final UUID A = UUID.randomUUID(), B = UUID.randomUUID(), C = UUID.randomUUID();

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @ComponentScan(basePackages = {"ru.fujitsu.cafeteria.service", "ru.fujitsu.cafeteria.mapper",
            "ru.fujitsu.cafeteria.controller"}, excludeFilters =
            @ComponentScan.Filter(type = org.springframework.context.annotation.FilterType.REGEX,
                    pattern = "ru.fujitsu.cafeteria.service.client.*"))
    @Import({SecurityConfig.class, JwtAuthenticationConverter.class})
    static class Application {}

    @Autowired JdbcTemplate jdbc;
    @Autowired CafeteriaService cafeterias;
    @Autowired ProductService products;
    @Autowired MenuPositionService menu;
    @Autowired SellerAssignmentDelivery delivery;
    @Autowired SellerAssignmentOutbox outbox;
    @Autowired PlatformTransactionManager transactions;
    @Autowired WebApplicationContext context;
    @MockitoBean KeycloakClient keycloak;
    @MockitoBean UserService users;
    @MockitoBean JwtDecoder decoder;
    MockMvc http;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("CAFETERIA_TEST_DATABASE_URL"));
        registry.add("spring.datasource.username", () -> System.getenv("CAFETERIA_TEST_DATABASE_USER"));
        registry.add("spring.datasource.password", () -> System.getenv("CAFETERIA_TEST_DATABASE_PASSWORD"));
        registry.add("spring.datasource.hikari.connection-init-sql", () -> "SET search_path TO " + SCHEMA);
        registry.add("spring.flyway.default-schema", () -> SCHEMA);
        registry.add("spring.flyway.locations", () -> "filesystem:" + System.getProperty("cafeteria.test.migrations"));
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> SCHEMA);
    }

    @BeforeEach
    void seed() {
        reset(keycloak, users, decoder);
        for (var id : List.of(A, B, C)) {
            var seller = new User();
            seller.setId(id);
            seller.setRole(Role.SELLER);
            seller.setUsername("seller");
            when(users.lockAccount(id)).thenReturn(Optional.of(seller));
        }
        http = webAppContextSetup(context).apply(springSecurity()).build();
        jdbc.execute("""
                TRUNCATE order_payments, stock_reservations, order_items, orders, menu_positions,
                         seller_shifts, cafeteria_sellers, cafeterias, products, categories, seller_assignment_outbox
                """);
        jdbc.execute("INSERT INTO cafeterias (id, title, address, is_active) VALUES (1, 'Open', 'Office', true), (2, 'Closed', 'Home', false)");
        jdbc.update("INSERT INTO cafeteria_sellers (cafeteria_id, seller_id) VALUES (1, ?)", A);
        jdbc.execute("INSERT INTO categories (id, title) VALUES (1, 'Drinks')");
        jdbc.execute("ALTER TABLE categories ALTER COLUMN id RESTART WITH 100");
        jdbc.execute("INSERT INTO products (id, category_id, name) VALUES (1, 1, 'Coffee'), (2, 1, 'Tea')");
        jdbc.execute("INSERT INTO menu_positions (id, product_id, cafeteria_id, available_count, price_per_unit) VALUES (1, 1, 1, 5, 10)");
        jdbc.execute("SELECT setval('menu_position_id_seq', 100, false)");
    }

    @AfterAll
    void cleanup() { jdbc.execute("DROP SCHEMA " + SCHEMA + " CASCADE"); }

    void token(String token, UUID id, String role, String cafeteriaClaim) {
        var builder = Jwt.withTokenValue(token).header("alg", "RS256").subject(id.toString())
                .claim("role", role).claim("preferred_username", role.toLowerCase());
        if (cafeteriaClaim != null) builder.claim("cafeteria_id", cafeteriaClaim);
        when(decoder.decode(token)).thenReturn(builder.build());
        when(users.findById(id)).thenReturn(Optional.of(new ru.fujitsu.cafeteria.db.User()));
    }

    @Test
    void enforcesJwtAndRolesForAllProtectedRoutes() throws Exception {
        token("client", B, "CLIENT", null);
        token("admin", B, "ADMIN", null);
        token("seller", A, "SELLER", null);
        for (String path : List.of("/admin/cafeterias", "/admin/products", "/admin/categories")) {
            http.perform(post(path).contentType("application/json").content("{}"))
                    .andExpect(status().isUnauthorized());
            http.perform(post(path).header("Authorization", "Bearer client")
                    .contentType("application/json").content("{}"))
                    .andExpect(status().isForbidden());
        }
        http.perform(post("/admin/categories").header("Authorization", "Bearer admin")
                .contentType("application/json").content("{\"title\":\"Food\"}"))
                .andExpect(status().isOk());
        for (String path : List.of("/seller/my-cafeteria/switch-status?newActiveState=false",
                "/seller/my-cafeteria/menu-positions/1")) {
            http.perform(patch(path)).andExpect(status().isUnauthorized());
            http.perform(patch(path).header("Authorization", "Bearer client")).andExpect(status().isForbidden());
        }
        // No cafeteria claim is needed: current ownership is read from the database.
        http.perform(patch("/seller/my-cafeteria/switch-status?newActiveState=false")
                .header("Authorization", "Bearer seller")).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT is_active FROM cafeterias WHERE id=1", Boolean.class)).isFalse();
    }

    @Test
    void staleJwtCannotModifyPreviousCafeteria() throws Exception {
        token("old", A, "SELLER", "1");
        cafeterias.changeSeller(1L, seller(B));
        http.perform(patch("/seller/my-cafeteria/switch-status?newActiveState=false")
                .header("Authorization", "Bearer old")).andExpect(status().isForbidden());
        http.perform(put("/seller/my-cafeteria/menu-positions/1").header("Authorization", "Bearer old")
                .contentType("application/json").content("{\"availableCount\":3}"))
                .andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("SELECT available_count FROM menu_positions WHERE id=1", Integer.class)).isEqualTo(5);
        cafeterias.changeSeller(2L, seller(A));
        http.perform(put("/seller/my-cafeteria/menu-positions/1").header("Authorization", "Bearer old")
                .contentType("application/json").content("{\"availableCount\":3}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void validatesPricesAndStockAndPreservesOmittedPrice() throws Exception {
        token("seller", A, "SELLER", "1");
        var invalid = new ru.fujitsu.cafeteria.dto.cafeteria.menuposition.UpdateMenuPositionDto();
        invalid.setPricePerUnit(java.math.BigDecimal.ZERO);
        assertThatThrownBy(() -> menu.update(1L, A, invalid))
                .isInstanceOf(jakarta.validation.ConstraintViolationException.class);
        http.perform(post("/seller/my-cafeteria/menu-positions").header("Authorization", "Bearer seller")
                .contentType("application/json").content("{\"productId\":2}"))
                .andExpect(status().isBadRequest());
        for (String body : List.of("{\"pricePerUnit\":-1}", "{\"pricePerUnit\":0}",
                "{\"pricePerUnit\":1.001}", "{\"pricePerUnit\":100000000000000000}", "{\"availableCount\":-1}")) {
            http.perform(put("/seller/my-cafeteria/menu-positions/1").header("Authorization", "Bearer seller")
                    .contentType("application/json").content(body)).andExpect(status().isBadRequest());
        }
        http.perform(put("/seller/my-cafeteria/menu-positions/1").header("Authorization", "Bearer seller")
                .contentType("application/json").content("{\"availableCount\":3}"))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT price_per_unit FROM menu_positions WHERE id=1", java.math.BigDecimal.class))
                .isEqualByComparingTo("10.00");
        assertThatThrownBy(() -> jdbc.update("UPDATE menu_positions SET price_per_unit=0 WHERE id=1"))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        http.perform(post("/seller/my-cafeteria/menu-positions").header("Authorization", "Bearer seller")
                .contentType("application/json").content("{\"productId\":2,\"availableCount\":2,\"pricePerUnit\":1.25}"))
                .andExpect(status().isOk());
        http.perform(delete("/seller/my-cafeteria/menu-positions/100").header("Authorization", "Bearer seller"))
                .andExpect(status().isOk());
    }

    @Test
    void paginatesFullAndIncompletePagesAndFiltersClosedCafeterias() {
        assertThat(products.getWithFilters(new ProductFilter(), PageRequest.of(0, 1)).getTotalElements()).isEqualTo(2);
        assertThat(products.getWithFilters(new ProductFilter(), PageRequest.of(0, 3)).getTotalElements()).isEqualTo(2);
        assertThat(cafeterias.findAll()).extracting(Cafeteria::getId).containsExactly(1L, 2L);
    }

    @Test
    void adminListIncludesClosedCafeteriaAndAssignedSeller() throws Exception {
        token("admin", B, "ADMIN", null);
        token("client", C, "CLIENT", null);
        var seller = users.lockAccount(A).orElseThrow();
        when(users.findByIds(List.of(A))).thenReturn(List.of(seller));

        http.perform(get("/admin/cafeterias")).andExpect(status().isUnauthorized());
        http.perform(get("/admin/cafeterias").header("Authorization", "Bearer client"))
                .andExpect(status().isForbidden());
        http.perform(get("/admin/cafeterias").header("Authorization", "Bearer admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Closed"))
                .andExpect(jsonPath("$[0].active").value(false))
                .andExpect(jsonPath("$[1].sellers[0].id").value(A.toString()))
                .andExpect(jsonPath("$[1].sellers[0].username").value("seller"));
    }

    @Test
    void multipleSellersShareAccessAndMovingOneKeepsTheRest() throws Exception {
        token("admin", UUID.randomUUID(), "ADMIN", null);
        token("seller-a", A, "SELLER", null);
        token("seller-b", B, "SELLER", null);

        http.perform(put("/admin/cafeterias/1/sellers").header("Authorization", "Bearer admin")
                .contentType("application/json").content("""
                        {"sellerIds":["%s","%s"]}
                        """.formatted(A, B))).andExpect(status().isOk());
        for (String token : List.of("seller-a", "seller-b")) {
            http.perform(get("/seller/my-cafeteria").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        }
        when(users.findByIds(any())).thenReturn(List.of());
        http.perform(get("/admin/cafeterias").header("Authorization", "Bearer admin"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[1].sellers.length()").value(2));
        http.perform(patch("/admin/cafeterias/1/remove-seller").header("Authorization", "Bearer admin"))
                .andExpect(status().isConflict());
        cafeterias.replaceSellers(2L, Set.of(B));
        assertThat(jdbc.queryForObject("SELECT cafeteria_id FROM cafeteria_sellers WHERE seller_id=?", Long.class, B)).isEqualTo(2L);
        assertThat(sellerIds(1L)).containsExactly(A);
        cafeterias.replaceSellers(1L, Set.of());
        http.perform(get("/seller/my-cafeteria").header("Authorization", "Bearer seller-a"))
                .andExpect(status().isForbidden());
    }

    @Test
    void retriesKeycloakFailureAndResolvesLatestAssignment() {
        cafeterias.changeSeller(1L, seller(B));
        doThrow(new IllegalStateException("offline")).when(keycloak).setUserCafeteriaId(B, 1L);
        delivery.deliver(B);
        assertThat(jdbc.queryForObject("SELECT attempts FROM seller_assignment_outbox WHERE seller_id=?", Integer.class, B)).isEqualTo(1);
        cafeterias.changeSeller(2L, seller(B));
        reset(keycloak);
        delivery.deliver(B);
        verify(keycloak).setUserCafeteriaId(B, 2L);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM seller_assignment_outbox WHERE seller_id=?", Integer.class, B)).isZero();
        delivery.deliver(A);
        verify(keycloak).setUserCafeteriaId(A, null);
    }

    @Test
    void rolledBackAssignmentNeverReachesKeycloakOrOutbox() {
        new TransactionTemplate(transactions).executeWithoutResult(tx -> {
            cafeterias.changeSeller(1L, seller(B));
            tx.setRollbackOnly();
        });
        assertThat(sellerIds(1L)).containsExactly(A);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM seller_assignment_outbox", Integer.class)).isZero();
        verifyNoInteractions(keycloak);
    }

    @Test
    void serializesConcurrentSellerChangesAndClearsAllFormerSellers() throws Exception {
        var external = new ConcurrentHashMap<UUID, Long>();
        external.put(A, 1L);
        doAnswer(call -> {
            UUID seller = call.getArgument(0); Long cafeteria = call.getArgument(1);
            if (cafeteria == null) external.remove(seller); else external.put(seller, cafeteria);
            return null;
        }).when(keycloak).setUserCafeteriaId(any(), any());
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> { await(start); cafeterias.changeSeller(1L, seller(B)); });
            var second = pool.submit(() -> { await(start); cafeterias.changeSeller(1L, seller(C)); });
            start.countDown(); first.get(10, TimeUnit.SECONDS); second.get(10, TimeUnit.SECONDS);
        }
        for (UUID id : List.of(A, B, C)) delivery.deliver(id);
        UUID current = sellerIds(1L).getFirst();
        assertThat(external).containsOnly(entry(current, 1L));
    }

    @Test
    void returns404And409ForExpectedFailuresWithoutExternalChanges() throws Exception {
        token("admin", B, "ADMIN", null);
        http.perform(put("/admin/cafeterias/999").header("Authorization", "Bearer admin")
                .contentType("application/json").content("{\"title\":\"Cafe\",\"address\":\"Office\"}"))
                .andExpect(status().isNotFound());
        http.perform(delete("/admin/categories/1").header("Authorization", "Bearer admin"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONFLICT"));
        jdbc.update("INSERT INTO orders (id, cafeteria_id, cafeteria_address, client_id, client_name) VALUES (1, 1, 'Office', ?, 'Client')", B);
        jdbc.execute("INSERT INTO stock_reservations (order_id, menu_position_id, quantity, state, created_at, updated_at) VALUES (1,1,1,'ACTIVE',now(),now())");
        http.perform(delete("/admin/cafeterias/1").header("Authorization", "Bearer admin"))
                .andExpect(status().isConflict());
        assertThat(sellerIds(1L)).containsExactly(A);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM seller_assignment_outbox", Integer.class)).isZero();
        verifyNoInteractions(keycloak);
    }

    private List<UUID> sellerIds(Long id) {
        return jdbc.queryForList("SELECT seller_id FROM cafeteria_sellers WHERE cafeteria_id=?", UUID.class, id);
    }

    private static ChangeSellerDto seller(UUID id) {
        var dto = new ChangeSellerDto(); dto.setNewSellerId(id); return dto;
    }
    private static void await(CountDownLatch latch) {
        try { latch.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new RuntimeException(e); }
    }
}
