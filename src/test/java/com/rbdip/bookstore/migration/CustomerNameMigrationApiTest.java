package com.rbdip.bookstore.migration;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.BookstoreApplication;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class CustomerNameMigrationApiTest {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void listsOrdersWhileMigrationRemovesFullName() throws Exception {
        var dataSource = new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());

        try (var app = new SpringApplicationBuilder(BookstoreApplication.class).run(
                "--server.port=0",
                "--spring.datasource.url=" + postgres.getJdbcUrl(),
                "--spring.datasource.username=" + postgres.getUsername(),
                "--spring.datasource.password=" + postgres.getPassword(),
                "--spring.flyway.target=4")) {
            var jdbc = new JdbcTemplate(dataSource);
            Long customerId = jdbc.queryForObject("""
                    INSERT INTO customers (first_name, last_name)
                    VALUES ('Ivan', 'Petrov')
                    RETURNING id
                    """, Long.class);
            jdbc.update("INSERT INTO orders (customer_id) VALUES (?)", customerId);

            int port = ((ServletWebServerApplicationContext) app).getWebServer().getPort();
            var api = new TestRestTemplate(new RestTemplateBuilder()
                    .rootUri("http://localhost:" + port)
                    .setConnectTimeout(Duration.ofSeconds(5))
                    .setReadTimeout(Duration.ofSeconds(5)));

            var running = new AtomicBoolean(true);
            var firstResponse = new CountDownLatch(1);
            var executor = Executors.newSingleThreadExecutor();
            var reader = executor.submit(() -> {
                while (running.get()) {
                    assertOrderIsVisible(api);
                    firstResponse.countDown();
                }
            });

            try {
                assertThat(firstResponse.await(5, TimeUnit.SECONDS)).isTrue();
                Flyway.configure().dataSource(dataSource).target("5").load().migrate();
            } finally {
                running.set(false);
                executor.shutdown();
            }

            reader.get(10, TimeUnit.SECONDS);
            assertOrderIsVisible(api);
        }
    }

    private void assertOrderIsVisible(TestRestTemplate api) {
        var response = api.getForEntity("/orders", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Ivan Petrov");
    }
}