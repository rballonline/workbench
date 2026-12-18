package com.tiltedev.springmvc.repository;

import com.tiltedev.springmvc.model.projection.DestinationWithCountry;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DestinationCountryRepository {

  private final JdbcClient db;

  private static final String JOIN_SQL =
      """
            SELECT d.id, d.city_name, d.latitude, d.longitude, d.added_by, d.location_id, d.created_at,
                   c.code AS country_code, c.name AS country_name, c.capital, c.region,
                   c.population, c.flag_url
            FROM destinations d
            LEFT JOIN countries c ON d.country_code = c.code
            """;

  public List<DestinationWithCountry> findAll() {
    return db.sql(JOIN_SQL).query(DestinationWithCountry.class).list();
  }

  public Optional<DestinationWithCountry> findById(Long id) {
    return db.sql(JOIN_SQL + "WHERE d.id = :id")
        .param("id", id)
        .query(DestinationWithCountry.class)
        .optional();
  }
}
