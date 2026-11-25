package com.example.repo;

import javax.sql.DataSource;
import java.lang.reflect.Proxy;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Objects;
/** Minimal test double: {@link DataSource#getConnection()} always fails. */
final class JdbcTestSupport {

    private JdbcTestSupport() {
    }

    static DataSource dataSourceRejectingConnections(SQLException failure) {
        Objects.requireNonNull(failure);
        return (DataSource) Proxy.newProxyInstance(
                DataSource.class.getClassLoader(),
                new Class<?>[] {DataSource.class},
                (proxy, method, args) -> {
                    if ("getConnection".equals(method.getName())) {
                        throw failure;
                    }
                    if ("isWrapperFor".equals(method.getName())) {
                        return false;
                    }
                    if ("unwrap".equals(method.getName())) {
                        throw new SQLFeatureNotSupportedException();
                    }
                    if ("getParentLogger".equals(method.getName())) {
                        throw new SQLFeatureNotSupportedException();
                    }
                    Class<?> type = method.getReturnType();
                    if (type == boolean.class) {
                        return false;
                    }
                    if (type == int.class) {
                        return 0;
                    }
                    return null;
                }
        );
    }
}