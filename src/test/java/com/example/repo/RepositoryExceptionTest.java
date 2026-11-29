package com.example.repo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;

class RepositoryExceptionTest {

  @Test
  void preservesMessageAndCause() {
    SQLException cause = new SQLException("underlying");
    RepositoryException ex = new RepositoryException("operation failed", cause);

    assertEquals("operation failed", ex.getMessage());
    assertSame(cause, ex.getCause());
  }
}
