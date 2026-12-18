package com.tiltedev.springreactive.controller;

import com.tiltedev.springreactive.exception.ApiForbiddenException;
import com.tiltedev.springreactive.model.projection.AppUser;
import com.tiltedev.springreactive.model.request.AddDestinationRequest;
import com.tiltedev.springreactive.model.response.DestinationResponse;
import com.tiltedev.springreactive.security.Permission;
import com.tiltedev.springreactive.security.RequirePermission;
import com.tiltedev.springreactive.service.DestinationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/destinations")
@RequiredArgsConstructor
public class DestinationController {

  private final DestinationService service;

  @GetMapping
  @RequirePermission(permission = Permission.DESTINATION_READ)
  public Flux<DestinationResponse> findAll() {
    return service.findAll();
  }

  @GetMapping("/{id}")
  @RequirePermission(permission = Permission.DESTINATION_READ)
  public Mono<DestinationResponse> findById(@PathVariable Long id) {
    return service.findById(id);
  }

  @PostMapping
  @RequirePermission(permission = Permission.DESTINATION_WRITE)
  @ResponseStatus(HttpStatus.CREATED)
  public Mono<DestinationResponse> create(
      @RequestBody @Valid AddDestinationRequest request, @AuthenticationPrincipal AppUser caller) {
    return requireLocation(caller, request.getLocationId()).then(service.create(request));
  }

  @DeleteMapping("/{id}")
  @RequirePermission(permission = Permission.DESTINATION_DELETE)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public Mono<Void> delete(@PathVariable Long id, @AuthenticationPrincipal AppUser caller) {
    return service
        .findById(id)
        .flatMap(d -> requireLocation(caller, d.getLocationId()))
        .then(service.delete(id));
  }

  private Mono<Void> requireLocation(AppUser caller, Long locationId) {
    return caller.canAccessLocation(locationId)
        ? Mono.empty()
        : Mono.error(
            new ApiForbiddenException(
                "/api/destinations", "You are not assigned to this location"));
  }
}
