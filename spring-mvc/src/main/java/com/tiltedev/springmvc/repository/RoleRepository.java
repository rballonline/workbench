package com.tiltedev.springmvc.repository;

import com.tiltedev.springmvc.model.entity.Role;
import java.util.List;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RoleRepository extends ListCrudRepository<Role, String> {

  List<Role> findAllByOrderByNameAsc();
}
