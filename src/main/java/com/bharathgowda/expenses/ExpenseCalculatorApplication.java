package com.bharathgowda.expenses;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ExpenseCalculatorApplication {

    public static void main(String[] args) {
        applyDatabaseUrl();
        SpringApplication.run(ExpenseCalculatorApplication.class, args);
    }

    /**
     * Render (and most PaaS providers) expose the database as a single
     * {@code DATABASE_URL} like {@code postgres://user:pass@host:5432/dbname},
     * which Spring/JDBC cannot use directly. Convert it into the standard
     * {@code spring.datasource.*} properties before the context starts.
     * When {@code DATABASE_URL} is unset, application.properties falls back
     * to a local H2 file database for development.
     */
    static void applyDatabaseUrl() {
        String databaseUrl = System.getenv("DATABASE_URL");
        if (databaseUrl == null || databaseUrl.isBlank() || databaseUrl.startsWith("jdbc:")) {
            return;
        }
        URI uri = URI.create(databaseUrl);
        String userInfo = uri.getUserInfo();
        if (userInfo != null && userInfo.contains(":")) {
            String[] parts = userInfo.split(":", 2);
            System.setProperty("spring.datasource.username",
                    URLDecoder.decode(parts[0], StandardCharsets.UTF_8));
            System.setProperty("spring.datasource.password",
                    URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
        }
        int port = uri.getPort() == -1 ? 5432 : uri.getPort();
        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://")
                .append(uri.getHost()).append(':').append(port).append(uri.getPath());
        String sslMode = System.getenv("PGSSLMODE");
        if (sslMode != null && !sslMode.isBlank()) {
            jdbc.append("?sslmode=").append(sslMode);
        }
        System.setProperty("spring.datasource.url", jdbc.toString());
    }
}
