package com.tiltedev.springmvc.service;

import com.tiltedev.springmvc.model.entity.Destination;
import com.tiltedev.springmvc.model.event.DestinationEvent;
import com.tiltedev.springmvc.model.projection.DestinationWithCountry;
import com.tiltedev.springmvc.model.request.AddDestinationRequest;
import com.tiltedev.springmvc.model.response.CountryResponse;
import com.tiltedev.springmvc.model.response.DestinationResponse;
import com.tiltedev.springmvc.repository.DestinationCountryRepository;
import com.tiltedev.springmvc.repository.DestinationRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DestinationService {

  private final DestinationRepository destinationRepository;
  private final DestinationCountryRepository destinationCountryRepository;
  private final CountrySyncService countrySyncService;
  private final ApplicationEventPublisher eventPublisher;

  public List<DestinationResponse> findAll() {
    return destinationCountryRepository.findAll().stream().map(this::toResponse).toList();
  }

  public DestinationResponse findById(Long id) {
    return destinationCountryRepository
        .findById(id)
        .map(this::toResponse)
        .orElseThrow(() -> new RuntimeException("Destination not found: " + id));
  }

  public DestinationResponse create(AddDestinationRequest request) {
    countrySyncService.ensureExists(request.getCountryCode());
    var destination =
        Destination.builder()
            .cityName(request.getCityName())
            .countryCode(request.getCountryCode().toUpperCase())
            .latitude(request.getLatitude())
            .longitude(request.getLongitude())
            .addedBy(request.getAddedBy())
            .locationId(request.getLocationId())
            .build();
    var saved = destinationRepository.save(destination);
    log.info("Destination created: {} (id={})", saved.getCityName(), saved.getId());
    var response = findById(saved.getId());
    eventPublisher.publishEvent(new DestinationEvent(DestinationEvent.Action.CREATED, saved));
    return response;
  }

  public void delete(Long id) {
    var destination =
        destinationRepository
            .findById(id)
            .orElseThrow(() -> new RuntimeException("Destination not found: " + id));
    destinationRepository.deleteById(id);
    log.info("Destination deleted: {} (id={})", destination.getCityName(), id);
    eventPublisher.publishEvent(new DestinationEvent(DestinationEvent.Action.DELETED, destination));
  }

  private DestinationResponse toResponse(DestinationWithCountry d) {
    return DestinationResponse.builder()
        .id(d.getId())
        .cityName(d.getCityName())
        .latitude(d.getLatitude())
        .longitude(d.getLongitude())
        .addedBy(d.getAddedBy())
        .locationId(d.getLocationId())
        .createdAt(d.getCreatedAt())
        .country(
            CountryResponse.builder()
                .code(d.getCountryCode())
                .name(d.getCountryName())
                .capital(d.getCapital())
                .region(d.getRegion())
                .population(d.getPopulation())
                .flagUrl(d.getFlagUrl())
                .build())
        .build();
  }
}
