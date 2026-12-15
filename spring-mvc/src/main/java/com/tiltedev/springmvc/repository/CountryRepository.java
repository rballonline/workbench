package com.tiltedev.springmvc.repository;

import com.tiltedev.springmvc.model.Country;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CountryRepository extends CrudRepository<Country, String> {}
