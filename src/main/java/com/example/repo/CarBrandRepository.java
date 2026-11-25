package com.example.repo;

import com.example.domain.CarBrand;
import io.micronaut.context.annotation.Requires;
import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Singleton
@Requires(beans = DataSource.class)
public class CarBrandRepository {

    private static final String SELECT_BRANDS_FOR_CATALOG = """
            SELECT b.id, b.parent_id, b.code,
                   COALESCE(t.name, fb.name, b.code) AS name
            FROM car_brand b
            LEFT JOIN car_brand_translation t
                ON t.car_brand_id = b.id AND t.locale = ?
            LEFT JOIN car_brand_translation fb
                ON fb.car_brand_id = b.id AND fb.locale = ?
            ORDER BY COALESCE(t.name, fb.name, b.code), b.id
            """;

    private static final String SELECT_ALL_BRAND_IDS = "SELECT id FROM car_brand ORDER BY id";

    private final DataSource dataSource;
    private final String catalogLocale;
    private final String fallbackLocale;

    public CarBrandRepository(
            DataSource dataSource,
            @Value("${carpick.catalog.locale:et}") String catalogLocale,
            @Value("${carpick.catalog.fallback-locale:en}") String fallbackLocale
    ) {
        this.dataSource = dataSource;
        this.catalogLocale = catalogLocale;
        this.fallbackLocale = fallbackLocale;
    }

    public List<CarBrand> findAllForLocale() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BRANDS_FOR_CATALOG)) {
            statement.setString(1, catalogLocale);
            statement.setString(2, fallbackLocale);
            try (ResultSet rs = statement.executeQuery()) {
                List<CarBrand> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(mapRow(rs));
                }
                return rows;
            }
        } catch (SQLException e) {
            throw new RepositoryException(
                    "Failed to load car brands for locale " + catalogLocale
                            + " (fallback " + fallbackLocale + ")",
                    e
            );
        }
    }

    public Set<Long> findAllIds() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_BRAND_IDS);
             ResultSet rs = statement.executeQuery()) {
            Set<Long> ids = new HashSet<>();
            while (rs.next()) {
                ids.add(rs.getLong("id"));
            }
            return ids;
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load car brand ids", e);
        }
    }

    private static CarBrand mapRow(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        Long parentId = rs.getObject("parent_id", Long.class);
        return new CarBrand(id, parentId, rs.getString("code"), rs.getString("name"), 0);
    }
}