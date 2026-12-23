package com.example.hr.persistence;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.persistence.EntityManagerFactory;

/**
 * CDI producer for the application-wide {@link EntityManagerFactory}.
 *
 * <p>Jetty is a servlet container, not a full Jakarta EE server, so there is no container-managed persistence
 * context. The services use the Jakarta Persistence 3.2 methods {@code runInTransaction} and
 * {@code callInTransaction} instead, which open an {@code EntityManager}, run the work in a resource-local
 * transaction and close it again.
 */
@ApplicationScoped
public class JpaProducer {

    @Produces
    @ApplicationScoped
    EntityManagerFactory entityManagerFactory() {
        return Database.create();
    }

    void close(@Disposes EntityManagerFactory emf) {
        if (emf.isOpen()) {
            emf.close();
        }
    }
}
