package com.tiltedev.springmvc.repository;

import com.tiltedev.springmvc.model.entity.Destination;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DestinationRepository extends CrudRepository<Destination, Long> {}
