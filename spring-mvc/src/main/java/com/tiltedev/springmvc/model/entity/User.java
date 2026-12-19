package com.tiltedev.springmvc.model.entity;

import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Table("app_user")
public class User {

  @Id private String cardId;
  private String name;

  @MappedCollection(idColumn = "card_id")
  private Set<UserRole> roles = Set.of();

  @MappedCollection(idColumn = "card_id")
  private Set<UserLocation> locations = Set.of();
}
