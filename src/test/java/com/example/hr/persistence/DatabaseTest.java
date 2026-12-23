package com.example.hr.persistence;

import com.example.hr.TestDatabase;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseTest {

    @Test
    void profileDefaultsToH2AndPrefersTheSystemProperty() {
        assertEquals("h2", Database.profile(k -> null, k -> null));
        assertEquals("postgres", Database.profile(k -> null, k -> "HR_DB".equals(k) ? " Postgres " : null));
        assertEquals("h2", Database.profile(k -> "h2", k -> "postgres"));
    }

    @Test
    void postgresNeedsAPasswordFromTheEnvironment() {
        assertThrows(IllegalStateException.class, () -> Database.settings("postgres", k -> null));
        Map<String, Object> settings = Database.settings("postgres", k -> "HR_DB_PASSWORD".equals(k) ? "x" : null);
        assertEquals("jdbc:postgresql://localhost:5432/testdb", settings.get("jakarta.persistence.jdbc.url"));
        assertEquals("testuser", settings.get("jakarta.persistence.jdbc.user"));
        assertEquals("update", settings.get("jakarta.persistence.schema-generation.database.action"));
        assertTrue(Database.settings("h2", k -> null).isEmpty());
        assertThrows(IllegalStateException.class, () -> Database.settings("oracle", k -> null));
    }

    @Test
    void seedingLoadsDataOnce() {
        EntityManagerFactory emf = TestDatabase.empty();
        try {
            assertTrue(DataSeeder.seed(emf));
            assertFalse(DataSeeder.seed(emf));
            long employees = emf.callInTransaction(em ->
                    em.createQuery("select count(e) from Employee e", Long.class).getSingleResult());
            assertEquals(DataSeeder.EMPLOYEES, employees);
        } finally {
            emf.close();
        }
    }
}
