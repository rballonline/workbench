package com.tiltedev.springmvc.repository;

import com.tiltedev.springmvc.model.entity.Location;
import java.util.List;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LocationRepository extends ListCrudRepository<Location, Long> {

  List<Location> findAllByOrderByNameAsc();
}
