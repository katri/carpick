package com.example.repo;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class RepositoryExceptionTest {

    @Test
    void preservesMessageAndCause() {
        SQLException cause = new SQLException("underlying");
        RepositoryException ex = new RepositoryException("operation failed", cause);

        assertEquals("operation failed", ex.getMessage());
        assertSame(cause, ex.getCause());
    }
}