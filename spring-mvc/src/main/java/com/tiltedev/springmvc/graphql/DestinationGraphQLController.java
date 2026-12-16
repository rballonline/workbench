package com.tiltedev.springmvc.graphql;

import com.tiltedev.springmvc.model.request.AddDestinationRequest;
import com.tiltedev.springmvc.model.response.DestinationResponse;
import com.tiltedev.springmvc.service.DestinationService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

@Slf4j
@Controller
@RequiredArgsConstructor
public class DestinationGraphQLController {

  private final DestinationService service;

  @QueryMapping
  public List<DestinationResponse> destinations() {
    return service.findAll();
  }

  @QueryMapping
  public DestinationResponse destination(@Argument Long id) {
    return service.findById(id);
  }

  @MutationMapping
  public DestinationResponse addDestination(
      @Argument String cityName,
      @Argument String countryCode,
      @Argument Double latitude,
      @Argument Double longitude,
      @Argument String addedBy) {

    AddDestinationRequest request = new AddDestinationRequest();
    request.setCityName(cityName);
    request.setCountryCode(countryCode);
    request.setLatitude(latitude);
    request.setLongitude(longitude);
    request.setAddedBy(addedBy);
    return service.create(request);
  }

  @MutationMapping
  public Boolean removeDestination(@Argument Long id) {
    service.delete(id);
    return true;
  }
}
