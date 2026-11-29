package com.example.repo;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ContactSubmissionRepositoryTest {

    @Test
    void findLatestBySessionIdWrapsSqlExceptionWhenConnectionFails() {
        SQLException cause = new SQLException("load failed");
        var repo = new ContactSubmissionRepository(JdbcTestSupport.dataSourceRejectingConnections(cause));

        RepositoryException error = assertThrows(
                RepositoryException.class,
                () -> repo.findLatestBySessionId("session-1")
        );

        assertEquals("Failed to load contact submission", error.getMessage());
        assertSame(cause, error.getCause());
    }

    @Test
    void findByIdAndSessionIdWrapsSqlExceptionWhenConnectionFails() {
        SQLException cause = new SQLException("find by id failed");
        var repo = new ContactSubmissionRepository(JdbcTestSupport.dataSourceRejectingConnections(cause));

        RepositoryException error = assertThrows(
                RepositoryException.class,
                () -> repo.findByIdAndSessionId(1L, "session-1")
        );

        assertEquals("Failed to load contact submission", error.getMessage());
        assertSame(cause, error.getCause());
    }

    @Test
    void updateWrapsSqlExceptionWhenConnectionFails() {
        SQLException cause = new SQLException("update failed");
        var repo = new ContactSubmissionRepository(JdbcTestSupport.dataSourceRejectingConnections(cause));

        RepositoryException error = assertThrows(
                RepositoryException.class,
                () -> repo.update(1L, "s", "N", "+1", true, List.of(1L))
        );

        assertEquals("Failed to update contact submission", error.getMessage());
        assertSame(cause, error.getCause());
    }

    @Test
    void insertWrapsSqlExceptionWhenConnectionFails() {
        SQLException cause = new SQLException("connect failed");
        var repo = new ContactSubmissionRepository(JdbcTestSupport.dataSourceRejectingConnections(cause));

        RepositoryException error = assertThrows(
                RepositoryException.class,
                () -> repo.insert("s", "Name", "+372", true, List.of(1L))
        );

        assertEquals("Failed to save contact submission", error.getMessage());
        assertSame(cause, error.getCause());
    }
}