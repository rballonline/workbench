package com.tiltedev.springmvc.controller;

import com.tiltedev.springmvc.exception.ApiForbiddenException;
import com.tiltedev.springmvc.model.projection.AppUser;
import com.tiltedev.springmvc.model.request.AddDestinationRequest;
import com.tiltedev.springmvc.model.response.DestinationResponse;
import com.tiltedev.springmvc.security.Permission;
import com.tiltedev.springmvc.security.RequirePermission;
import com.tiltedev.springmvc.service.DestinationService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/destinations")
@RequiredArgsConstructor
public class DestinationController {

  private final DestinationService service;

  @GetMapping
  @RequirePermission(permission = Permission.DESTINATION_READ)
  public List<DestinationResponse> findAll() {
    return service.findAll();
  }

  @GetMapping("/{id}")
  @RequirePermission(permission = Permission.DESTINATION_READ)
  public DestinationResponse findById(@PathVariable Long id) {
    return service.findById(id);
  }

  @PostMapping
  @RequirePermission(permission = Permission.DESTINATION_WRITE)
  @ResponseStatus(HttpStatus.CREATED)
  public DestinationResponse create(
      @RequestBody @Valid AddDestinationRequest request, @AuthenticationPrincipal AppUser caller) {
    requireLocation(caller, request.getLocationId());
    return service.create(request);
  }

  @DeleteMapping("/{id}")
  @RequirePermission(permission = Permission.DESTINATION_DELETE)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable Long id, @AuthenticationPrincipal AppUser caller) {
    requireLocation(caller, service.findById(id).getLocationId());
    service.delete(id);
  }

  private void requireLocation(AppUser caller, Long locationId) {
    if (!caller.canAccessLocation(locationId)) {
      throw new ApiForbiddenException("/api/destinations", "You are not assigned to this location");
    }
  }
}
