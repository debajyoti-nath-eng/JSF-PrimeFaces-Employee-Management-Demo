package com.example.hr.persistence;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Builds the {@link EntityManagerFactory} for the {@code hr} persistence unit ({@code META-INF/persistence.xml}).
 *
 * <p>The database is chosen with the {@code hr.db} system property (or the {@code HR_DB} environment variable):
 * <ul>
 *   <li>{@code h2} (default): in-memory H2, schema dropped and created on every start, sample data loaded.</li>
 *   <li>{@code postgres}: PostgreSQL. Connection from {@code HR_DB_URL} (default
 *       {@code jdbc:postgresql://localhost:5432/testdb}), {@code HR_DB_USER} (default {@code testuser}) and
 *       {@code HR_DB_PASSWORD} (required). The schema is created or updated, never dropped; all tables start
 *       with {@code hr_}.</li>
 * </ul>
 * Passwords are read from the environment only, never from files in this repository.
 */
public final class Database {

    /** Name of the persistence unit in persistence.xml. */
    public static final String UNIT = "hr";

    private Database() {
    }

    /** @return the active profile, {@code h2} or {@code postgres} */
    public static String profile() {
        return profile(System::getProperty, System::getenv);
    }

    static String profile(UnaryOperator<String> sysProps, UnaryOperator<String> env) {
        String value = sysProps.apply("hr.db");
        if (value == null || value.isBlank()) {
            value = env.apply("HR_DB");
        }
        return value == null || value.isBlank() ? "h2" : value.trim().toLowerCase(Locale.ROOT);
    }

    /** @return a factory for the active profile */
    public static EntityManagerFactory create() {
        return Persistence.createEntityManagerFactory(UNIT, settings(profile(), System::getenv));
    }

    /**
     * @param jdbcUrl a JDBC URL that replaces the one in persistence.xml (tests use a private H2 database)
     * @return a factory with the H2 defaults and the given URL
     */
    public static EntityManagerFactory createForUrl(String jdbcUrl) {
        return Persistence.createEntityManagerFactory(UNIT, Map.of("jakarta.persistence.jdbc.url", jdbcUrl));
    }

    static Map<String, Object> settings(String profile, UnaryOperator<String> env) {
        Map<String, Object> settings = new HashMap<>();
        switch (profile) {
            case "h2" -> {
                // the defaults in persistence.xml
            }
            case "postgres", "postgresql" -> {
                String password = env.apply("HR_DB_PASSWORD");
                if (password == null || password.isEmpty()) {
                    throw new IllegalStateException("hr.db=postgres needs the HR_DB_PASSWORD environment variable");
                }
                settings.put("jakarta.persistence.jdbc.driver", "org.postgresql.Driver");
                settings.put("jakarta.persistence.jdbc.url",
                        orDefault(env.apply("HR_DB_URL"), "jdbc:postgresql://localhost:5432/testdb"));
                settings.put("jakarta.persistence.jdbc.user", orDefault(env.apply("HR_DB_USER"), "testuser"));
                settings.put("jakarta.persistence.jdbc.password", password);
                // Hibernate also accepts "update" here: create missing tables and columns, never drop anything
                settings.put("jakarta.persistence.schema-generation.database.action", "update");
            }
            default -> throw new IllegalStateException("Unknown hr.db profile: " + profile);
        }
        return settings;
    }

    private static String orDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
