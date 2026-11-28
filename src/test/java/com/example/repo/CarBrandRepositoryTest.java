package com.example.repo;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CarBrandRepositoryTest {

    @Test
    void findAllForLocaleWrapsSqlException() {
        SQLException cause = new SQLException("read failed");
        var repo = new CarBrandRepository(JdbcTestSupport.dataSourceRejectingConnections(cause), "en");

        RepositoryException error = assertThrows(
                RepositoryException.class,
                () -> repo.findAllForLocale("et")
        );

        assertEquals("Failed to load car brands for locale et (fallback en)", error.getMessage());
        assertSame(cause, error.getCause());
    }

    @Test
    void findAllIdsWrapsSqlException() {
        SQLException cause = new SQLException("ids failed");
        var repo = new CarBrandRepository(JdbcTestSupport.dataSourceRejectingConnections(cause), "en");

        RepositoryException error = assertThrows(RepositoryException.class, repo::findAllIds);

        assertEquals("Failed to load car brand ids", error.getMessage());
        assertSame(cause, error.getCause());
    }
}