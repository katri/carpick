package com.example.repo;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Singleton
@Requires(beans = DataSource.class)
public class ContactSubmissionRepository {

    private static final String FIND_BY_SESSION = """
            SELECT id, session_id, full_name, phone, valid_driving_license, created_at, updated_at
            FROM contact_submission
            WHERE session_id = ?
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

    private static final String UPDATE_SUBMISSION = """
            UPDATE contact_submission
            SET full_name = ?, phone = ?, valid_driving_license = ?, updated_at = ?
            WHERE session_id = ?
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

    public Optional<ContactSubmission> findBySessionId(String sessionId) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_SESSION)) {
            statement.setString(1, sessionId);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                long id = rs.getLong("id");
                List<Long> brandIds = loadInterests(connection, id);
                return Optional.of(mapRow(rs, brandIds));
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load contact submission", e);
        }
    }

    public void save(
            String sessionId,
            String fullName,
            String phone,
            boolean validDrivingLicense,
            List<Long> carBrandIds
    ) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                Instant now = Instant.now();
                Optional<Long> existing = findSubmissionId(connection, sessionId);
                long submissionId;
                if (existing.isPresent()) {
                    submissionId = existing.get();
                    updateSubmission(connection, sessionId, fullName, phone, validDrivingLicense, now);
                } else {
                    submissionId = insertSubmission(
                            connection, sessionId, fullName, phone, validDrivingLicense, now
                    );
                }
                replaceInterests(connection, submissionId, carBrandIds);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save contact submission", e);
        }
    }

    private static Optional<Long> findSubmissionId(Connection connection, String sessionId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM contact_submission WHERE session_id = ?")) {
            statement.setString(1, sessionId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(rs.getLong("id"));
                }
                return Optional.empty();
            }
        }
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
            Timestamp ts = Timestamp.from(now);
            statement.setTimestamp(5, ts);
            statement.setTimestamp(6, ts);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new SQLException("No generated key for contact submission");
        }
    }

    private static void updateSubmission(
            Connection connection,
            String sessionId,
            String fullName,
            String phone,
            boolean validDrivingLicense,
            Instant now
    ) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(UPDATE_SUBMISSION)) {
            statement.setString(1, fullName);
            statement.setString(2, phone);
            statement.setBoolean(3, validDrivingLicense);
            statement.setTimestamp(4, Timestamp.from(now));
            statement.setString(5, sessionId);
            statement.executeUpdate();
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

    private static ContactSubmission mapRow(ResultSet rs, List<Long> brandIds) throws SQLException {
        return new ContactSubmission(
                rs.getLong("id"),
                rs.getString("session_id"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getBoolean("valid_driving_license"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant(),
                brandIds
        );
    }
}