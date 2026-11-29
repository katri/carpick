package com.example.repo;

import com.example.SubmissionNotFoundException;
import com.example.domain.ContactSubmission;
import io.micronaut.context.annotation.Requires;
import jakarta.inject.Singleton;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Calendar;
import java.util.TimeZone;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Singleton
@Requires(beans = DataSource.class)
public class ContactSubmissionRepository {

    private static final Calendar UTC = Calendar.getInstance(TimeZone.getTimeZone("UTC"));

    private static final String FIND_BY_ID_AND_SESSION = """
            SELECT id, session_id, full_name, phone, valid_driving_license, created_at, updated_at
            FROM contact_submission
            WHERE id = ? AND session_id = ?
            """;

    private static final String FIND_LATEST_BY_SESSION = """
            SELECT id, session_id, full_name, phone, valid_driving_license, created_at, updated_at
            FROM contact_submission
            WHERE session_id = ?
            ORDER BY id DESC
            FETCH FIRST 1 ROW ONLY
            """;

    private static final String SELECT_INTERESTS = """
            SELECT car_brand_id FROM contact_interest WHERE contact_submission_id = ?
            ORDER BY car_brand_id
            """;

    private static final String INSERT_SUBMISSION = """
            INSERT INTO contact_submission
                (session_id, full_name, phone, valid_driving_license, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_SUBMISSION_BY_ID = """
            UPDATE contact_submission
            SET full_name = ?, phone = ?, valid_driving_license = ?, updated_at = ?
            WHERE id = ? AND session_id = ?
            """;

    private static final String DELETE_INTERESTS = """
            DELETE FROM contact_interest WHERE contact_submission_id = ?
            """;

    private static final String INSERT_INTEREST = """
            INSERT INTO contact_interest (contact_submission_id, car_brand_id) VALUES (?, ?)
            """;

    private final DataSource dataSource;

    public ContactSubmissionRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public Optional<ContactSubmission> findByIdAndSessionId(long id, String sessionId) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_ID_AND_SESSION)) {
            statement.setLong(1, id);
            statement.setString(2, sessionId);
            SubmissionHeader header;
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                header = readHeader(rs);
            }
            List<Long> brandIds = loadInterests(connection, header.id());
            return Optional.of(header.toSubmission(brandIds));
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load contact submission", e);
        }
    }

    public Optional<ContactSubmission> findLatestBySessionId(String sessionId) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_LATEST_BY_SESSION)) {
            statement.setString(1, sessionId);
            SubmissionHeader header;
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                header = readHeader(rs);
            }
            List<Long> brandIds = loadInterests(connection, header.id());
            return Optional.of(header.toSubmission(brandIds));
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load contact submission", e);
        }
    }

    public void insert(
            String sessionId,
            String fullName,
            String phone,
            boolean validDrivingLicense,
            List<Long> carBrandIds
    ) {
        transactionalWrite(
                connection -> {
                    Instant now = Instant.now();
                    long submissionId = insertSubmission(
                            connection, sessionId, fullName, phone, validDrivingLicense, now
                    );
                    replaceInterests(connection, submissionId, carBrandIds);
                },
                "Failed to save contact submission"
        );
    }

    public void update(
            long submissionId,
            String sessionId,
            String fullName,
            String phone,
            boolean validDrivingLicense,
            List<Long> carBrandIds
    ) {
        transactionalWrite(
                connection -> {
                    Instant now = Instant.now();
                    int updated = updateSubmissionById(
                            connection, submissionId, sessionId, fullName, phone, validDrivingLicense, now
                    );
                    if (updated == 0) {
                        throw new SubmissionNotFoundException();
                    }
                    replaceInterests(connection, submissionId, carBrandIds);
                },
                "Failed to update contact submission"
        );
    }

    private void transactionalWrite(TransactionWork work, String failureMessage) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                work.execute(connection);
                connection.commit();
            } catch (SQLException failure) {
                rollbackAndThrowSql(failure, connection);
            } catch (RuntimeException failure) {
                rollbackAndThrowRuntime(failure, connection);
            }
        } catch (SQLException e) {
            throw new RepositoryException(failureMessage, e);
        }
    }

    private static void rollbackAndThrowSql(SQLException failure, Connection connection) throws SQLException {
        rollbackSuppressingFailures(failure, connection);
        throw failure;
    }

    private static void rollbackAndThrowRuntime(RuntimeException failure, Connection connection) {
        rollbackSuppressingFailures(failure, connection);
        throw failure;
    }

    private static void rollbackSuppressingFailures(Throwable failure, Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }

    @FunctionalInterface
    private interface TransactionWork {
        void execute(Connection connection) throws SQLException;
    }

    private static long insertSubmission(
            Connection connection,
            String sessionId,
            String fullName,
            String phone,
            boolean validDrivingLicense,
            Instant now
    ) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_SUBMISSION, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, sessionId);
            statement.setString(2, fullName);
            statement.setString(3, phone);
            statement.setBoolean(4, validDrivingLicense);
            setTimestampUtc(statement, 5, now);
            setTimestampUtc(statement, 6, now);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new SQLException("No generated key for contact submission");
        }
    }

    private static int updateSubmissionById(
            Connection connection,
            long submissionId,
            String sessionId,
            String fullName,
            String phone,
            boolean validDrivingLicense,
            Instant now
    ) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(UPDATE_SUBMISSION_BY_ID)) {
            statement.setString(1, fullName);
            statement.setString(2, phone);
            statement.setBoolean(3, validDrivingLicense);
            setTimestampUtc(statement, 4, now);
            statement.setLong(5, submissionId);
            statement.setString(6, sessionId);
            return statement.executeUpdate();
        }
    }

    private static void replaceInterests(
            Connection connection,
            long submissionId,
            List<Long> carBrandIds
    ) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement(DELETE_INTERESTS)) {
            delete.setLong(1, submissionId);
            delete.executeUpdate();
        }
        try (PreparedStatement insert = connection.prepareStatement(INSERT_INTEREST)) {
            for (Long brandId : carBrandIds) {
                insert.setLong(1, submissionId);
                insert.setLong(2, brandId);
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private static List<Long> loadInterests(Connection connection, long submissionId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SELECT_INTERESTS)) {
            statement.setLong(1, submissionId);
            try (ResultSet rs = statement.executeQuery()) {
                List<Long> ids = new ArrayList<>();
                while (rs.next()) {
                    ids.add(rs.getLong("car_brand_id"));
                }
                return ids;
            }
        }
    }

    private static SubmissionHeader readHeader(ResultSet rs) throws SQLException {
        return new SubmissionHeader(
                rs.getLong("id"),
                rs.getString("session_id"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getBoolean("valid_driving_license"),
                readInstant(rs, "created_at"),
                readInstant(rs, "updated_at")
        );
    }

    private static void setTimestampUtc(PreparedStatement statement, int index, Instant instant)
            throws SQLException {
        statement.setTimestamp(index, Timestamp.from(instant), UTC);
    }

    private static Instant readInstant(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column, UTC);
        if (timestamp == null) {
            throw new SQLException("Null timestamp for column: " + column);
        }
        return timestamp.toInstant();
    }

    private record SubmissionHeader(
            long id,
            String sessionId,
            String fullName,
            String phone,
            boolean validDrivingLicense,
            Instant createdAt,
            Instant updatedAt
    ) {
        ContactSubmission toSubmission(List<Long> carBrandIds) {
            return new ContactSubmission(
                    id,
                    sessionId,
                    fullName,
                    phone,
                    validDrivingLicense,
                    createdAt,
                    updatedAt,
                    carBrandIds
            );
        }
    }
}