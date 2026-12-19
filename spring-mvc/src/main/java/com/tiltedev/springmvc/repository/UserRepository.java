package com.tiltedev.springmvc.repository;

import com.tiltedev.springmvc.model.entity.User;
import java.util.List;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends ListCrudRepository<User, String> {

  List<User> findAllByOrderByNameAsc();
}
