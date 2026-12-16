package com.tiltedev.springmvc.service;

import com.tiltedev.springmvc.model.entity.Country;
import com.tiltedev.springmvc.repository.CountryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CountrySyncService {

  private final CountryRepository countryRepository;
  private final CountryApiService countryApiService;
  private final JdbcAggregateTemplate template;

  public Country ensureExists(String countryCode) {
    return countryRepository.findById(countryCode).orElseGet(() -> sync(countryCode));
  }

  private Country sync(String countryCode) {
    var result = countryApiService.fetchByCode(countryCode);
    var country =
        Country.builder()
            .code(countryCode.toUpperCase())
            .name(result.getCommonName())
            .capital(result.getCapitalCity())
            .region(result.getRegion())
            .population(result.getPopulation())
            .flagUrl(result.getFlags() != null ? result.getFlags().getPng() : null)
            .build();
    log.info("Synced country to DB: {}", country.getCode());
    return template.insert(country);
  }
}
