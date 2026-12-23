package com.example.hr;

import com.example.hr.persistence.DataSeeder;
import com.example.hr.persistence.Database;
import jakarta.persistence.EntityManagerFactory;

import java.util.UUID;

/** Private in-memory H2 databases for tests, so tests never see each other's data. */
public final class TestDatabase {

    private TestDatabase() {
    }

    /** @return a factory for a new, empty database */
    public static EntityManagerFactory empty() {
        return Database.createForUrl("jdbc:h2:mem:test-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    }

    /** @return a factory for a new database with the sample data */
    public static EntityManagerFactory seeded() {
        EntityManagerFactory emf = empty();
        DataSeeder.seed(emf);
        return emf;
    }
}
