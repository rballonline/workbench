package com.tiltedev.springmvc.controller;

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
  public DestinationResponse create(@RequestBody @Valid AddDestinationRequest request) {
    return service.create(request);
  }

  @DeleteMapping("/{id}")
  @RequirePermission(permission = Permission.DESTINATION_DELETE)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable Long id) {
    service.delete(id);
  }
}
